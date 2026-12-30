package vn.javis.iii;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayList;
import java.util.List;

/** Read only the selected display. A manually armed tap must hit an exact launch-dialog action. */
final class HyperOsLaunchPrompt {
    final int display,window,layer;
    final String packageName;
    final ArrayList<Rect> actions;
    private HyperOsLaunchPrompt(int d,int w,int l,String p,ArrayList<Rect> a){
        display=d;window=w;layer=l;packageName=p;actions=a;
    }
    private static boolean system(Context ctx,String pkg){
        if(!LaunchPromptPolicy.knownSystemPackage(pkg))return false;
        try{
            ApplicationInfo info=ctx.getPackageManager().getApplicationInfo(pkg,0);
            return (info.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
        }catch(Exception ignored){return false;}
    }
    private static final class Scan {
        final StringBuilder text=new StringBuilder();
        final ArrayList<Rect> rects=new ArrayList<>();
        int mask,labelMask,count;
    }
    private static void scan(AccessibilityNodeInfo node,Scan out,int width,int height,int depth){
        if(node==null||depth>12||out.count++>=160||node.isPassword()||node.isEditable())return;
        CharSequence label=node.getText();
        CharSequence desc=node.getContentDescription();
        if(label!=null&&out.text.length()<8192)out.text.append(label).append(' ');
        if(desc!=null&&out.text.length()<8192)out.text.append(desc).append(' ');
        int action=LaunchPromptPolicy.action(label==null?String.valueOf(desc):label.toString());
        if(action!=0&&node.isVisibleToUser()&&node.isEnabled()){
            out.labelMask|=1<<action;
            AccessibilityNodeInfo clickable=node;
            for(int i=0;i<2&&clickable!=null&&!clickable.isClickable();i++)clickable=clickable.getParent();
            Rect r=new Rect();
            if(clickable!=null&&clickable.isClickable()&&clickable.isVisibleToUser()&&clickable.isEnabled()){
                clickable.getBoundsInScreen(r);
                // Refuse large containers that may cover multiple choices.
                if(r.left>=0&&r.top>=0&&r.right<=width&&r.bottom<=height&&r.width()>0&&r.height()>0&&r.height()<=height/3){
                    out.mask|=1<<action;out.rects.add(r);
                }
            }
        }
        for(int i=0;i<node.getChildCount()&&out.count<160;i++)scan(node.getChild(i),out,width,height,depth+1);
    }
    /** Read-only check for the exact launch question. No coordinates or input on display zero.
     * Only known installed system packages are inspected; unrelated windows' text is never read.
     */
    static final class Observation {
        final int display,windows,systemWindows,window;
        final String packageName;
        Observation(int d,int n,int sys,int w,String p){display=d;windows=n;systemWindows=sys;window=w;packageName=p;}
        boolean matched(){return packageName!=null;}
        String description(){
            if(matched())return "Display #"+display+" · "+packageName+" · cửa sổ #"+window;
            return "Display #"+display+" · "+(windows<0?"không đọc được Trợ năng":windows+" cửa sổ, "+systemWindows+" cửa sổ hệ thống nhận biết được");
        }
    }
    static Observation observe(Context ctx,AccessibilityService svc,int display,String targetName){
        if(svc==null||display<0)return new Observation(display,-1,0,-1,null);
        try{
            List<AccessibilityWindowInfo> ws=svc.getWindowsOnAllDisplays().get(display);
            if(ws==null)return new Observation(display,-1,0,-1,null);
            String source=ctx.getApplicationInfo().loadLabel(ctx.getPackageManager()).toString();
            int sys=0,window=-1,layer=Integer.MIN_VALUE;String matched=null;
            for(AccessibilityWindowInfo w:ws){
                if(w.getDisplayId()!=display||(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION&&w.getType()!=AccessibilityWindowInfo.TYPE_SYSTEM))continue;
                AccessibilityNodeInfo root=w.getRoot();
                if(root==null||root.getPackageName()==null)continue;
                String pkg=root.getPackageName().toString();
                if(!system(ctx,pkg))continue;
                sys++;
                Scan scan=new Scan();scan(root,scan,0,0,0);
                if((scan.labelMask&(1<<3))==0||(scan.labelMask&((1<<1)|(1<<2)))==0)continue;
                if(!LaunchPromptPolicy.launchQuestion(scan.text.toString(),source,targetName))continue;
                if(w.getLayer()>layer){window=w.getId();layer=w.getLayer();matched=pkg;}
            }
            return new Observation(display,ws.size(),sys,window,matched);
        }catch(RuntimeException unavailable){return new Observation(display,-1,0,-1,null);}
    }
    static HyperOsLaunchPrompt find(Context ctx,AccessibilityService svc,int id,SideDisplayProfile profile,String targetName){
        if(svc==null||id<=0)return null;
        try{
            List<AccessibilityWindowInfo> ws=svc.getWindowsOnAllDisplays().get(id);
            if(ws==null)return null;
            String source=ctx.getApplicationInfo().loadLabel(ctx.getPackageManager()).toString();
            HyperOsLaunchPrompt best=null;
            for(AccessibilityWindowInfo w:ws){
                if(w.getDisplayId()!=id||(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION&&w.getType()!=AccessibilityWindowInfo.TYPE_SYSTEM))continue;
                AccessibilityNodeInfo root=w.getRoot();
                if(root==null||root.getPackageName()==null)continue;
                String pkg=root.getPackageName().toString();
                if(!system(ctx,pkg))continue;
                Scan scan=new Scan();scan(root,scan,profile.width,profile.height,0);
                if((scan.mask&(1<<3))==0||(scan.mask&((1<<1)|(1<<2)))==0)continue;
                if(!LaunchPromptPolicy.launchQuestion(scan.text.toString(),source,targetName))continue;
                if(best==null||w.getLayer()>best.layer)best=new HyperOsLaunchPrompt(id,w.getId(),w.getLayer(),pkg,scan.rects);
            }
            return best;
        }catch(RuntimeException unavailable){return null;}
    }
    boolean hits(AccessibilityService svc,float x,float y){
        int ix=(int)x,iy=(int)y;
        boolean hit=false;for(Rect r:actions)if(r.contains(ix,iy)){hit=true;break;}
        if(!hit)return false;
        try{
            List<AccessibilityWindowInfo> ws=svc.getWindowsOnAllDisplays().get(display);if(ws==null)return false;
            boolean seen=false;
            for(AccessibilityWindowInfo w:ws){
                if(w.getDisplayId()!=display)continue;
                if(w.getId()==window){seen=true;continue;}
                if(w.getLayer()>layer){Rect r=new Rect();w.getBoundsInScreen(r);if(r.contains(ix,iy))return false;}
            }
            return seen;
        }catch(RuntimeException e){return false;}
    }
}
