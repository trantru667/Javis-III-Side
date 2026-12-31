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
    static final class Observation {
        final int display,windows,systemWindows;
        final HyperOsLaunchPrompt match;
        Observation(int d,int n,int sys,HyperOsLaunchPrompt p){display=d;windows=n;systemWindows=sys;match=p;}
        boolean matched(){return match!=null;}
        HyperOsLaunchPrompt actionable(){return display>0&&matched()&&!match.actions.isEmpty()?match:null;}
        String description(){
            String prefix="Display #"+display+" · ";
            if(matched())return prefix+match.packageName+" · cửa sổ #"+match.window;
            if(windows==-1)return prefix+"Trợ năng Javis chưa kết nối";
            if(windows==-2)return prefix+"Trợ năng chưa liệt kê màn hình này";
            if(windows<0)return prefix+"lỗi đọc cửa sổ Trợ năng";
            return prefix+windows+" cửa sổ, "+systemWindows+" cửa sổ hệ thống nhận biết được";
        }
    }
    // A read-only match may have labels but no verified buttons. Never arm display zero.
    static Observation observe(Context ctx,AccessibilityService svc,int display,String targetName,SideDisplayProfile profile){
        if(svc==null||display<0)return new Observation(display,-1,0,null);
        try{
            List<AccessibilityWindowInfo> ws=svc.getWindowsOnAllDisplays().get(display);
            if(ws==null)return new Observation(display,-2,0,null);
            String source=ctx.getApplicationInfo().loadLabel(ctx.getPackageManager()).toString();
            boolean mapped=display>0&&profile!=null;
            int sys=0;
            HyperOsLaunchPrompt best=null;
            for(AccessibilityWindowInfo w:ws){
                if(w.getDisplayId()!=display||(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION&&w.getType()!=AccessibilityWindowInfo.TYPE_SYSTEM))continue;
                AccessibilityNodeInfo root=w.getRoot();
                if(root==null||root.getPackageName()==null)continue;
                String pkg=root.getPackageName().toString();
                if(!system(ctx,pkg))continue;
                sys++;
                Scan scan=new Scan();scan(root,scan,mapped?profile.width:0,mapped?profile.height:0,0);
                if(!hasChoices(scan.labelMask)||!LaunchPromptPolicy.launchQuestion(scan.text.toString(),source,targetName))continue;
                if(!mapped||!hasChoices(scan.mask))scan.rects.clear();
                if(best==null||w.getLayer()>best.layer)best=new HyperOsLaunchPrompt(display,w.getId(),w.getLayer(),pkg,scan.rects);
            }
            return new Observation(display,ws.size(),sys,best);
        }catch(RuntimeException unavailable){return new Observation(display,-3,0,null);}
    }
    private static boolean hasChoices(int mask){return (mask&(1<<3))!=0&&(mask&((1<<1)|(1<<2)))!=0;}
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
