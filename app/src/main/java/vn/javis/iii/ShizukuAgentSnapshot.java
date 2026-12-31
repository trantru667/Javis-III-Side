package vn.javis.iii;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.lang.ref.WeakReference;
import java.util.function.BooleanSupplier;
import org.json.*;
import java.util.*;

/** Bounded visible target-only view; never returns passwords, editable values, or another window. */
final class ShizukuAgentSnapshot {
    static final class Node {
        final int index,window;
        final Rect bounds;
        final String label,kind,host;
        final boolean clickable;
        Node(int i,int w,Rect b,String l,String k,boolean c,String host){index=i;window=w;bounds=b;label=l;kind=k;clickable=c;this.host=host;}
        int x(){return bounds.centerX();} int y(){return bounds.centerY();}
        boolean same(Node n){return clickable&&n.clickable&&window==n.window&&host.equals(n.host)&&bounds.equals(n.bounds)&&label.equals(n.label)&&kind.equals(n.kind);}
        JSONObject json() throws JSONException{return new JSONObject().put("index",index).put("label",label).put("text",label)
            .put("class_name",kind).put("clickable",clickable).put("bounds",new JSONArray().put(bounds.left).put(bounds.top).put(bounds.right).put(bounds.bottom))
            .put("center_x",x()).put("center_y",y());}
    }
    static final class Snapshot {
        final ArrayList<Node> nodes=new ArrayList<>();
        private WeakReference<Object> owner;
        private Long generation;
        private String observationId;
        int visited;
        JSONObject publish(JSONObject info,Object tools,Long generation) throws JSONException {
            owner=new WeakReference<>(tools);
            this.generation=generation;
            observationId=UUID.randomUUID().toString();
            JSONArray list=new JSONArray();
            for(Node n:nodes)list.put(n.json());
            return info.put("tool","observe_screen").put("observation_id",observationId)
                .put("coordinate_space","screen").put("ui_nodes",list)
                .put("note","Dùng tap_element với index và observation_id vừa nhận, hoặc tap với coordinate_space=screen. Quan sát lại sau mỗi lần chạm.");
        }
        boolean owns(Object tools){return tools!=null&&owner!=null&&owner.get()==tools;}
        Long generationFor(Object tools){return owns(tools)?generation:null;}
        boolean same(Node n){for(Node f:nodes)if(f.same(n))return true;return false;}
        Node select(String tool,JSONObject args,int width,int height){
            if("tap_element".equals(tool)){
                if(observationId==null||!observationId.equals(args.opt("observation_id")))return null;
                int i=args.optInt("index",-1);
                for(Node n:nodes)if(n.index==i&&n.clickable)return n;
                return null;
            }
            if(!"tap".equals(tool))return null;
            int x=args.optInt("x",-1),y=args.optInt("y",-1);
            String space=args.optString("coordinate_space","").trim().toLowerCase(Locale.ROOT);
            if("normalized".equals(space)){
                if(x<0||y<0||x>=1000||y>=1000)return null;
                x=x*(width-1)/999;y=y*(height-1)/999;
            }else if(!"screen".equals(space)&&!"pixel".equals(space)&&!"pixels".equals(space))return null;
            if(x<0||y<0||x>=width||y>=height)return null;
            Node best=null;for(Node n:nodes)if(n.clickable&&n.bounds.contains(x,y)&&(best==null||
                (long)n.bounds.width()*n.bounds.height()<(long)best.bounds.width()*best.bounds.height()))best=n;
            return best;
        }
    }
    static boolean matchesTarget(String target,int id,AccessibilityWindowInfo window,AccessibilityNodeInfo root){
        if(id<=0||window.getDisplayId()!=id||window.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION||
                root==null||!root.isVisibleToUser()||root.getPackageName()==null)return false;
        if(target.contentEquals(root.getPackageName()))return true;
        // Only the system window title is evidence. A search result containing "Gemini" is not.
        return GeminiRules.APP.equals(target)&&GeminiRules.hostedWindow(target,id,window.getDisplayId(),
            root.getPackageName().toString(),window.getTitle());
    }
    static Snapshot read(AccessibilityService svc,int id,String target,int w,int h,BooleanSupplier allowed){
        if(svc==null||id<=0||target==null||!allowed.getAsBoolean())return null;
        try{
            List<AccessibilityWindowInfo> windows=svc.getWindowsOnAllDisplays().get(id);
            if(windows==null)return null;
            AccessibilityWindowInfo top=null;
            for(AccessibilityWindowInfo window:windows){
                if(window.getDisplayId()!=id||window.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION)continue;
                if(top==null||window.getLayer()>top.getLayer())top=window;
            }
            if(top==null)return null;
            AccessibilityNodeInfo root=top.getRoot();
            if(!matchesTarget(target,id,top,root))return null;
            Rect base=new Rect();top.getBoundsInScreen(base);
            ArrayList<Rect> occluders=new ArrayList<>();
            for(AccessibilityWindowInfo window:windows){
                if(window.getDisplayId()!=id||window.getLayer()<=top.getLayer())continue;
                Rect r=new Rect();window.getBoundsInScreen(r);
                Rect intersection=new Rect(base);
                if(intersection.intersect(r)){
                    if((long)intersection.width()*intersection.height()>(long)base.width()*base.height()/5)return null;
                    occluders.add(r);
                }
            }
            Snapshot result=new Snapshot();scan(root,result,root.getPackageName().toString(),top.getId(),w,h,0,allowed);
            if(!allowed.getAsBoolean())return null;
            result.nodes.removeIf(n->{for(Rect r:occluders)if(r.contains(n.x(),n.y()))return true;return false;});
            return result;
        }catch(RuntimeException e){return null;}
    }
    private static String clean(CharSequence text){
        if(text==null)return "";String s=text.toString().trim();
        return s.length()>160?s.substring(0,160):s;
    }
    private static void scan(AccessibilityNodeInfo n,Snapshot out,String target,int win,int w,int h,int depth,BooleanSupplier allowed){
        if(n==null||depth>14||out.visited++>=180||out.nodes.size()>=60||!allowed.getAsBoolean()||!target.contentEquals(n.getPackageName())||
                !n.isVisibleToUser()||n.isPassword()||n.isEditable())return;
        String label=clean(n.getText());if(label.isEmpty())label=clean(n.getContentDescription());
        String kind=clean(n.getClassName());Rect r=new Rect();n.getBoundsInScreen(r);
        boolean can=n.isClickable()&&n.isEnabled()&&!label.isEmpty()&&r.width()>0&&r.height()>0;
        if((can||!label.isEmpty())&&r.left>=0&&r.top>=0&&r.right<=w&&r.bottom<=h&&r.width()>0&&r.height()>0){
            out.nodes.add(new Node(out.nodes.size(),win,r,label,kind,can,target));
        }
        for(int i=0;i<n.getChildCount()&&out.nodes.size()<60&&out.visited<180&&allowed.getAsBoolean();i++)
            scan(n.getChild(i),out,target,win,w,h,depth+1,allowed);
    }
}
