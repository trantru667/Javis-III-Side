package vn.javis.iii;

import android.app.*;
import android.content.*;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.*;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Collections;

/** Session policy only. The original AgentRuntimeOverlayHost owns all windows and input. */
public final class FloatSession {
    public interface Host {
        Object lock();
        Object token();
        android.accessibilityservice.AccessibilityService inputService();
        long inputGeneration();
        boolean enabled();
        int id();
        void manual(boolean value);
        void modeChanged(boolean pinned);
        void overlay(boolean show);
        void close(Context context, Object token);
        Object createSide(Context context);
        String rootState();
        void requestRoot(Context context);
        boolean hookConnected();
        boolean running();
        boolean revealSide(int displayId);
        void caption(int displayId, String title, String packageName);
    }
    static final String KEY="agent_virtual_display_enabled", ACTION="vn.javis.iii.DISPLAY";
    private static final DisplayState state=new DisplayState();
    static final Handler main=new Handler(Looper.getMainLooper());
    private static volatile Host host;
    static Context app;
    static SharedPreferences prefs;
    private static WeakReference<Activity> last=new WeakReference<>(null);
    private static WeakReference<AlertDialog> dialog=new WeakReference<>(null);
    private static final SharedPreferences.OnSharedPreferenceChangeListener listener=(s,k)->{
        if (KEY.equals(k)) main.post(()->{
            if (!host.enabled()){ ShizukuDisplayPanel.disable();closeIdle(); }
            else showOptions(last.get());
        });
    };
    private static volatile Object slow;
    private static volatile Object sidePin;
    private static volatile boolean opening;
    private static final Object paneOwner=new Object();
    private static volatile SideTarget target;

    // Main thread, from the actual composer. Scheduled jobs and background chats never claim drafts.
    public static void selection(String id) { target=new SideTarget(id); }
    public static void sentDraft(String id) {
        SideTarget old=target;
        if (old!=null && old.promotes(id) && host!=null) {
            synchronized(host.lock()) { state.promoteDraft(old.key,id); }
        }
        if(old!=null&&old.promotes(id))ShizukuDisplayPanel.promote(old.key,id);
        selection(id);
    }
    public static void sidebar() {
        SideTarget chosen=target;
        if (chosen==null) { toast("Chờ tải cuộc trò chuyện rồi thử lại.");return; }
        SideLauncher.show(last.get(),chosen);
    }
    static boolean current(Activity a,SideTarget chosen) {
        return a!=null && last.get()==a && !a.isDestroyed() && !a.isFinishing() && target==chosen;
    }
    static boolean restoreRunning(SideTarget chosen) {
        int id;
        synchronized(host.lock()) {
            if (opening || chosen!=target || !host.enabled() ||
                    !state.canReveal(chosen.key,host.token()) || state.parked(host.token())) return false;
            id=host.id();
        }
        // Reopen the existing surface only. Do not pause or switch the current task.
        return id>0 && host.revealSide(id);
    }
    static boolean owns(SideTarget chosen,Object token) {
        synchronized(host.lock()) {
            return token!=null && host.token()==token && state.canOpen(chosen.key,token);
        }
    }
    static boolean reserve(SideTarget chosen,Object current) {
        synchronized(host.lock()) {
            if (opening || target!=chosen || host.token()!=current ||
                (current!=null && !state.canOpen(chosen.key,current))) return false;
            opening=true;
            return true;
        }
    }
    static void completeOpening() { opening=false; }
    static int attachSide(SideTarget chosen,Object token,boolean fresh) {
        synchronized(host.lock()) {
            int id=host.id();
            if (!opening || target!=chosen || token==null || host.token()!=token ||
                    !host.enabled() || !state.attachPane(chosen.key,token,id,fresh)) return 0;
            sidePin=slow=token; // Do not change the default for future Agent-created sessions.
            ScreenLink.bind(paneOwner,token,id);
            ScreenLink.launched(id);
            return id;
        }
    }
    public static String screenContext(Object tools,String previous) {
        if (host==null || (previous!=null && !previous.isEmpty())) return previous;
        synchronized(host.lock()) {
            if (!state.linked(tools,host.token()) || !host.enabled()) return previous;
            return "Virtual display already open in this chat. For screen tasks observe_screen reads it directly.";
        }
    }

    public static synchronized void init(Context c,Host h) {
        if (host!=null) return;
        app=c.getApplicationContext();
        prefs=app.getSharedPreferences("javis_display",0);
        host=h;
        app.getSharedPreferences("eta_agent_preferences",0).registerOnSharedPreferenceChangeListener(listener);
    }

    public static void attach(Activity a,Host h) {
        init(a,h);
        last=new WeakReference<>(a);
        Intent intent=a.getIntent();
        boolean open=intent!=null && ACTION.equals(intent.getAction());
        if (open) intent.setAction(Intent.ACTION_MAIN);
        if (!prefs.getBoolean("shortcut",false)) {
            try {
                ShortcutManager manager=a.getSystemService(ShortcutManager.class);
                ShortcutInfo item=new ShortcutInfo.Builder(a,"javis.display")
                    .setShortLabel("Màn hình ảo").setRank(0)
                    .setIcon(Icon.createWithResource(a,a.getApplicationInfo().icon))
                    .setIntent(new Intent(a,a.getClass()).setAction(ACTION)).build();
                if (manager.addDynamicShortcuts(Collections.singletonList(item)))
                    prefs.edit().putBoolean("shortcut",true).apply();
            } catch (RuntimeException ignored) { /* optional launcher support */ }
        }
        if (open || (host.enabled() && !prefs.contains("introduced")))
            main.post(()->showOptions(a));
        if (parked() && pinned()) host.overlay(true);
    }

    static int mode() { return sidePin!=null ? DisplayState.PIN : prefs.getInt("mode",DisplayState.AUTO); }
    private static void showOptions(Activity a) {
        AlertDialog old=dialog.get();
        if (a==null || a.isFinishing() || a.isDestroyed() || a!=last.get() ||
            (old!=null && old.isShowing() && old.getOwnerActivity()==a)) return;
        String[] titles={"Tự động  ·  Đóng sau mỗi lượt","Giữ phiên  ·  Ẩn cửa sổ khi nghỉ","Ghim cửa sổ  ·  Giữ trên màn hình"};
        AlertDialog.Builder b=SideUi.builder(a)
            .setTitle("Màn hình ảo giữa các lượt")
            .setSingleChoiceItems(titles,mode(),(d,n)->{
                d.dismiss();
                choose(n);
                toast(host.enabled() ? titles[n] : "Hãy bật Màn hình ảo chạy nền.");
            }).setNegativeButton("Xong",null);
        if (parked()) b.setNeutralButton("Đóng phiên",(d,i)->closeIdle());
        AlertDialog box=b.create();
        box.setOwnerActivity(a);
        box.setOnDismissListener(d->{
            if (!prefs.contains("mode")) toast("Đang dùng Tự động. Nhấn giữ biểu tượng Javis III để chọn chế độ.");
        });
        dialog=new WeakReference<>(box);
        box.show();
        new SideUi(a).style(box);
        prefs.edit().putBoolean("introduced",true).apply();
    }

    public static int begin(Object tools,String chat,boolean permitted) {
        ShizukuAgentBridge.bind(tools,chat);
        if(ShizukuAgentBridge.selected(app)||ShizukuDisplayPanel.active())return 0;
        int id;
        synchronized(host.lock()) {
            id=state.begin(tools,chat,host.token(),!opening && (permitted || StandardDisplay.verified(host.id(),host.inputService())) && host.enabled() && mode()!=DisplayState.AUTO);
            if (id>0) {
                slow=null;
                ScreenLink.bind(tools,host.token(),id);
            }
        }
        if (id>0) {
            FrameGate.wakePending();
            host.manual(false);
        }
        return id;
    }

    public static String conflict(Object tools) {
        if (host==null) return null;
        synchronized(host.lock()) {
            return (opening || state.busy(tools,host.token())) ?
                "{\"ok\":false,\"error\":\"virtual_display_busy\",\"message\":\"Màn hình ảo đang thuộc phiên khác. Hãy đóng phiên đó trước.\"}" : null;
        }
    }
    public static void selected(Object tools,int id) {
        if (host==null || id<=0) return;
        synchronized(host.lock()) {
            if (host.id()!=id) return;
            Object live=host.token();
            state.selected(tools,id,live);
            if(state.valid(live) && !state.busy(tools,live)) ScreenLink.bind(tools,live,id);
            slow=null;
        }
    }
    public static boolean preferred() { return prefs!=null && mode()==DisplayState.PIN; }
    public static boolean pinned() {
        if (host==null || !preferred() || !host.enabled()) return false;
        synchronized(host.lock()) { return state.pinned(mode(),host.token()); }
    }
    public static void toggle() {
        if (host==null) return;
        int next=preferred() ? DisplayState.KEEP : DisplayState.PIN;
        choose(next);
        toast(next==DisplayState.PIN ? "Đã ghim cửa sổ gốc" : "Đã bỏ ghim, vẫn giữ phiên");
    }
    private static void choose(int mode) {
        sidePin=null;
        prefs.edit().putInt("mode",mode).apply();
        host.modeChanged(mode==DisplayState.PIN);
        if (!parked()) return;
        if (mode==DisplayState.AUTO) { closeIdle(); return; }
        host.manual(mode==DisplayState.PIN);
        host.overlay(mode==DisplayState.PIN);
    }

    public static boolean retain() {
        if (host==null) return false;
        boolean keep;
        synchronized(host.lock()) {
            Object live=host.token();
            keep=state.park(mode(),host.enabled(),live);
            slow=keep ? live : null;
        }
        if (keep && pinned()) {
            host.manual(true);
            main.post(()->{ if (parked() && pinned()) host.overlay(true); });
        }
        return keep;
    }

    static Host touchHost() {return host;}
    static Activity foregroundActivity(){Activity a=last.get();return a!=null&&!a.isDestroyed()&&!a.isFinishing()&&a.hasWindowFocus()?a:null;}
    static String currentChat(){SideTarget t=target;return t==null?null:t.key;}
    static boolean resting() {return slow!=null;}
    public static long previewInterval(long original) {
        // When resting, the rate is controlled before full-frame decoding.
        return resting()?0L:FrameGate.activePreview(original);
    }
    static boolean parked() {
        if (host==null) return false;
        synchronized(host.lock()) { return state.parked(host.token()); }
    }
    public static boolean closeIdle() { return closeIdle(null); }
    static boolean closeIdle(Object expected) {
        if (host==null) return false;
        final Object token;
        synchronized(host.lock()) {
            token=host.token();
            if (expected!=null && expected!=token) return false;
            if (!state.finish(token)) return false;
        }
        new Thread(()->{
            try { host.close(app,token); }
            catch (RuntimeException e) {
                synchronized(host.lock()) { state.retry(token); }
                toast("Chưa đóng được phiên. Hãy thử lại.");
            }
        },"javis-display-end").start();
        return true;
    }

    // Called on the controller's release path, including fullscreen handoff or display loss.
    // Never dismiss a replacement session or an active run.
    public static void released() {
        ScreenLink.reset();
        StandardDisplay.clear();
        if (sidePin!=null) {
            sidePin=null;
            main.post(()->host.modeChanged(preferred()));
        }
        if (host==null || slow==null) return;
        Object old=slow;
        main.post(()->{
            synchronized(host.lock()) {
                if (old!=slow || host.token()!=null) return;
                slow=null;
                state.clear();
            }
            host.overlay(false);
        });
    }
    static void toast(String msg) { main.post(()->Toast.makeText(app,msg,Toast.LENGTH_SHORT).show()); }
}
