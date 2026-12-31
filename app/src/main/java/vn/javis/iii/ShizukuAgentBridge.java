package vn.javis.iii;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.os.Looper;
import android.os.SystemClock;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Agent GUI routing after the existing executor's authorization checks.
 * The main-thread panel remains the single display owner. No native/root fallback.
 */
public final class ShizukuAgentBridge {
    private static final Map<Object,String> chats=Collections.synchronizedMap(new WeakHashMap<>());
    static void bind(Object tools,String chat){if(tools!=null&&chat!=null)chats.put(tools,chat);}
    static boolean selected(Context c){
        return c!=null&&SideBackend.fromPreference(c.getSharedPreferences("javis_side_backend",0).getString("preferred_backend",null))==SideBackend.SHIZUKU;
    }
    private static String error(String code,String message){return error(code,message,-1);}
    private static String error(String code,String message,int display){
        try{
            JSONObject out=new JSONObject().put("ok",false).put("code",code).put("canvas","virtual").put("backend","shizuku_adb")
                .put("main_fallback",false).put("message",message);
            if(display>0)out.put("tool","launch_app").put("launch_status","unconfirmed").put("display_id",display);
            return out.toString();
        }
        catch(JSONException impossible){return "{\"ok\":false,\"code\":\"SHIZUKU_ERROR\"}";}
    }
    private static <T>T onMain(AtomicBoolean cancelled,Callable<T> work) throws Exception{
        if(cancelled.get())throw new CancellationException();
        if(Looper.myLooper()==Looper.getMainLooper())return work.call();
        FutureTask<T> task=new FutureTask<>(()->{if(cancelled.get())throw new CancellationException();return work.call();});
        FloatSession.main.post(task);
        try{return task.get(3000,TimeUnit.MILLISECONDS);}
        catch(Exception e){task.cancel(false);throw e;}
    }
    public static Long observationGeneration(Object tools,String tool,Long nativeGeneration){
        ShizukuDisplayPanel p=ShizukuDisplayPanel.session();
        if(p==null||!("tap".equals(tool)||"tap_element".equals(tool)))return nativeGeneration;
        return p.agentGeneration(tools);
    }
    public static String route(Context context,Object tools,String tool,JSONObject args,AtomicBoolean cancelled,Long generation){
        if("release_gui".equals(tool)){
            ShizukuDisplayPanel p=ShizukuDisplayPanel.session();
            if(p!=null)p.releaseAgent(tools);
            return null; // The original executor owns and releases the shared GUI lock.
        }
        // An executor can run before FloatSession has attached to a chat.
        if(!ShizukuAgentPolicy.intercept(selected(context),ShizukuDisplayPanel.active(),tool))return null;
        final String who=chats.get(tools);
        if(!ShizukuAgentPolicy.validOwner(who,FloatSession.currentChat(),null))return error("SHIZUKU_CHAT_REQUIRED","Mở đúng chat Javis đang chạy trên màn chính. Phiên khác không được dùng display.");
        if(cancelled==null||cancelled.get())return error("SHIZUKU_CANCELLED","Tác vụ đã dừng.");
        if(Looper.myLooper()==Looper.getMainLooper())return error("SHIZUKU_WORKER_REQUIRED","Không chặn luồng giao diện.");
        try{
            if("launch_app".equals(tool))return launch(context,who,args,cancelled);
            if("get_current_context".equals(tool)){
                JSONObject status=onMain(cancelled,()->{
                    ShizukuDisplayPanel p=owned(who);return p==null?null:p.agentStatus(who);
                });
                return status==null?notReady():status.toString();
            }
            if("observe_screen".equals(tool)||"tap".equals(tool)||"tap_element".equals(tool)){
                ShizukuDisplayPanel.AgentRead read=onMain(cancelled,()->{
                    ShizukuDisplayPanel p=owned(who);
                    return p==null?null:p.beginRead(tools,who,tool,args,generation,cancelled);
                });
                ShizukuAgentSnapshot.Snapshot fresh=read==null?null:read.scan();
                if("observe_screen".equals(tool)){
                    JSONObject result=read==null?null:onMain(cancelled,()->read.observe(fresh));
                    return result==null?notReady():result.toString();
                }
                CompletableFuture<String> completion=new CompletableFuture<>();
                String result;
                try{
                    boolean queued=read!=null&&onMain(cancelled,()->read.tap(fresh,completion));
                    if(!queued)return error("SHIZUKU_TAP_REFUSED","Nút chưa được quan sát, đã thay đổi, hoặc app đích chưa được xác nhận. Dùng observe_screen.");
                    result=completion.get(2500,TimeUnit.MILLISECONDS);
                }finally{completion.cancel(false);}
                if(!"completed".equals(result))return error("SHIZUKU_TAP_NOT_CONFIRMED","Android không xác nhận thao tác. Quan sát lại; không lặp tự động.");
                return new JSONObject().put("ok",true).put("tool",tool).put("canvas","virtual")
                    .put("backend","shizuku_adb").put("note","Chạm hoàn tất. Dùng observe_screen trước bước tiếp theo.").toString();
            }
            return error("SHIZUKU_TOOL_UNSUPPORTED","Backend thử nghiệm chỉ hỗ trợ mở app, quan sát cây giao diện và chạm nút. Không chuyển sang màn chính.");
        }catch(InterruptedException interrupted){Thread.currentThread().interrupt();return error("SHIZUKU_CANCELLED","Tác vụ đã dừng.");}
        catch(Exception e){return error("SHIZUKU_UNAVAILABLE","Không xác nhận được thao tác. Không có fallback màn chính.");}
    }
    private static String notReady(){
        return error("SHIZUKU_NOT_READY","Mở màn ảo, xác nhận app đích và bật Cho Agent. Không đọc màn chính.");
    }
    private static ShizukuDisplayPanel owned(String who){
        ShizukuDisplayPanel p=ShizukuDisplayPanel.session();
        return p!=null&&ShizukuAgentPolicy.validOwner(who,FloatSession.currentChat(),p.agentChat())&&who.equals(p.agentChat())?p:null;
    }
    private static final class Target {
        final ComponentName component;final String label;
        Target(ComponentName c,String l){component=c;label=l;}
    }
    private static Target resolve(Context c,JSONObject args){
        String pkg=args.optString("package_name","").trim(),label=args.optString("app_name","").trim();
        if(pkg.isEmpty()&&label.isEmpty())return null;
        PackageManager pm=c.getPackageManager();
        if(pkg.isEmpty()){
            Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            Set<String> matches=new HashSet<>();
            for(ResolveInfo ri:pm.queryIntentActivities(query,0)){
                if(ri.activityInfo!=null&&ri.activityInfo.enabled&&ri.activityInfo.exported&&label.equalsIgnoreCase(ri.loadLabel(pm).toString().trim()))matches.add(ri.activityInfo.packageName);
            }
            if(matches.size()!=1)return null;pkg=matches.iterator().next();
        }
        if(pkg.equals(c.getPackageName()))return null; // Self-test remains a manual prerequisite.
        Intent i=pm.getLaunchIntentForPackage(pkg);if(i==null)return null;
        ComponentName component=i.getComponent();if(component==null)component=i.resolveActivity(pm);
        if(component==null||!pkg.equals(component.getPackageName()))return null;
        try{
            ActivityInfo ai=pm.getActivityInfo(component,0);if(!ai.enabled||!ai.exported)return null;
            return new Target(component,pm.getApplicationLabel(ai.applicationInfo).toString());
        }catch(PackageManager.NameNotFoundException absent){return null;}
    }
    private static String launch(Context c,String who,JSONObject args,AtomicBoolean cancelled)throws Exception{
        if(!ShizukuAgentPolicy.acceptsDisplay(args.optString("display","auto")))return error("SHIZUKU_MAIN_DISABLED","Bạn đã chọn Shizuku. Chọn backend khác trong giao diện nếu muốn dùng màn chính.");
        FloatSession.Host h=FloatSession.touchHost();
        if(c==null||h==null||!h.enabled())return error("SHIZUKU_DISABLED","Bật Màn hình ảo chạy nền trong Javis.");
        Target target=resolve(c,args);if(target==null)return error("SHIZUKU_APP_NOT_FOUND","Chỉ định đúng package hoặc tên app duy nhất trong danh sách.");
        String requestedPackage=target.component.getPackageName();
        String state=onMain(cancelled,()->{
            if(!who.equals(FloatSession.currentChat()))return "other";
            ShizukuDisplayPanel p=ShizukuDisplayPanel.session();
            if(p!=null){
                if(owned(who)==null||!requestedPackage.equals(p.agentPackage()))return "busy";
                return "existing";
            }
            if(h.token()!=null)return "busy";
            if(!ShizukuDisplayPanel.checked())return "check";
            Activity a=FloatSession.foregroundActivity();if(a==null)return "foreground";
            return ShizukuDisplayPanel.showAgent(a,h,target.component,target.label,who)?"requested":"foreground";
        });
        if("check".equals(state))return error("SHIZUKU_SELF_TEST_REQUIRED","Trong thanh bên: Màn hình ảo → Shizuku → Kiểm tra bằng Javis; chạm bộ đếm rồi đóng phiên thử.");
        if("foreground".equals(state))return error("SHIZUKU_FOREGROUND_REQUIRED","Mở Javis và tạo phiên Shizuku từ thanh bên; bật Cho Agent, rồi gửi lại yêu cầu.");
        if("busy".equals(state)||"other".equals(state))return error("SHIZUKU_SESSION_BUSY","Phiên khác/app khác đang giữ display. Người dùng cần đóng phiên trước khi đổi app.");
        long deadline=SystemClock.uptimeMillis()+25000;
        while(true){
            if(cancelled.get()||!who.equals(FloatSession.currentChat()))return error("SHIZUKU_CANCELLED","Đã dừng chờ kết nối.");
            String result=onMain(cancelled,()->{
                ShizukuDisplayPanel p=owned(who);
                if(p==null||!requestedPackage.equals(p.agentPackage()))
                    return error("SHIZUKU_LAUNCH_UNCONFIRMED","Phiên bị đóng hoặc Android chưa xác nhận ứng dụng. Kiểm tra trạng thái trong bảng Shizuku.");
                if(!p.agentPending()){
                    if("SHIZUKU_WINDOWS_UNAVAILABLE".equals(p.launchIssue()))
                        return error("SHIZUKU_WINDOWS_UNAVAILABLE","Trợ năng chưa xác nhận cửa sổ Javis trên màn ảo. Chưa gửi lệnh mở ứng dụng. Kiểm tra bảng Shizuku.");
                    return error("SHIZUKU_LAUNCH_UNCONFIRMED","Kết nối đã dừng. Kiểm tra trạng thái trong bảng Shizuku.");
                }
                JSONObject ready=p.agentStatus(who);
                if(ready!=null)return ready.put("tool","launch_app").put("canvas_reason","shizuku_backend_selected").toString();
                if(SystemClock.uptimeMillis()<deadline)return null;
                int display=p.agentLaunchDisplay();
                if(display<=0)return error("SHIZUKU_CONFIRMATION_REQUIRED","Chờ người dùng xác nhận kết nối và quyền Agent trong bảng Shizuku. Không tự thử lại.");
                String issue=p.launchIssue();
                if("SHIZUKU_USER_ACTION_REQUIRED".equals(issue))return error(issue,"HyperOS đang chờ người dùng chọn quyền. Mở bảng Shizuku để xem vị trí popup. Không tự bấm hoặc mở lại.",display);
                if("SHIZUKU_WINDOWS_UNAVAILABLE".equals(issue))return error(issue,"Trợ năng chưa thấy cửa sổ màn ảo. Bấm Đọc lại cửa sổ trong bảng Shizuku. Không mở lại ứng dụng.",display);
                return error("SHIZUKU_LAUNCH_UNCONFIRMED","Đã có màn ảo nhưng chưa xác nhận được cửa sổ cho Agent. Kiểm tra Trợ năng, thông báo giữ phiên và popup HyperOS. Không mở lại trên màn chính.",display);
            });
            if(result!=null)return result;
            Thread.sleep(300);
        }
    }
}
