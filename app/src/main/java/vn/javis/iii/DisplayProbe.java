package vn.javis.iii;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.view.Display;

/** A single sidebar attempt, confined to the creation worker. No raw logs leave the phone. */
public final class DisplayProbe {
    private static final ThreadLocal<DisplayProbe> active=new ThreadLocal<>();
    private final FloatSession.Host host;
    private final Context app;
    private String failure;
    private volatile boolean cancelled;
    final boolean request;
    final boolean standard;
    String root="UNKNOWN";
    boolean hook;
    Object token;

    DisplayProbe(FloatSession.Host h, Context c, boolean explicit) {
        this(h,c,explicit,false);
    }
    DisplayProbe(FloatSession.Host h, Context c, boolean explicit, boolean standard) {
        host=h; app=c; request=explicit; this.standard=standard;
    }
    void cancel() { cancelled=true; }
    boolean cancelled() { return cancelled; }
    private boolean hasSession() {
        synchronized(host.lock()) { return host.token()!=null; }
    }
    void run() {
        active.set(this);
        try {
            hook=host.hookConnected();
            if (cancelled) return;
            if (hasSession()) { failure="SESSION_BUSY";return; }
            // This is the only path that requests root, and only after a button press.
            if (standard) {
                StandardDisplay.beginRequest();
                token=host.createSide(app);
                if (token==null) failure="STANDARD_CREATE_FAILED";
                return;
            }
            if (request) host.requestRoot(app);
            long start=System.nanoTime();
            while ("CHECKING".equals(root=host.rootState()) && (request || !hook)) {
                if (cancelled) return;
                if ((System.nanoTime()-start)/1000000L>=33000L) {
                    failure="ROOT_TIMED_OUT";return;
                }
                Thread.sleep(100);
            }
            if (cancelled) return;
            token=host.createSide(app);
            root=host.rootState();
            hook=host.hookConnected();
            if (token==null && hasSession()) failure="SESSION_BUSY";
        } catch(InterruptedException stopped) {
            Thread.currentThread().interrupt();
            cancelled=true;
        } catch(RuntimeException unavailable) {
            if (failure==null) failure="CONTROLLER_ERROR";
        } finally {if (standard) StandardDisplay.endRequest(); active.remove();}
    }
    public static long bridgeSeconds(long standard) { return active.get()==null?standard:8L; }
    public static void awaitDisplay(DisplayManager manager,int id) {
        DisplayProbe p=active.get();
        if (p==null || id<=0) return;
        // Wait for Android's display registration. The controller still checks all required flags.
        try {
            for(int i=0;i<20 && !p.cancelled;i++) {
                Display d=manager.getDisplay(id);
                if (d!=null && d.isValid()) return;
                Thread.sleep(25);
            }
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            p.cancel();
        } catch(RuntimeException ignored) { /* the controller reports the validation failure */ }
    }
    public static void bridgeUnavailable() { note("code=PROCESS_START_FAILED"); }
    public static void note(String detail) {
        DisplayProbe p=active.get();
        if (p!=null && detail!=null) p.failure=classify(detail);
    }
    // Only predefined categories are copied from the bridge summary. Never include stack traces or tokens.
    static String classify(String detail) {
        if(detail.contains("reason=DISPLAY_NOT_USABLE"))
            return detail.contains("present=false")?"DISPLAY_NOT_VISIBLE":"DISPLAY_NOT_USABLE";
        if(detail.contains("code=DISPLAY_ISOLATION_UNAVAILABLE"))
            return detail.contains("reason=")?"IME_ISOLATION":"DISPLAY_FLAGS";
        for (String key:new String[]{"ROOT_REQUIRED","INVALID_DISPLAY_ID","SURFACE_UNAVAILABLE",
                "CREATE_DISPLAY_FAILED","PROCESS_START_FAILED","BRIDGE_ERROR"})
            if(detail.contains("code="+key)) return key;
        if(detail.contains("awaited=false")) return "BRIDGE_TIMEOUT";
        if(detail.contains("disconnected=true") || detail.contains("alive=false")) return "BRIDGE_EXIT";
        if(detail.contains("Virtual display creation failed")) return "CONTROLLER_ERROR";
        return "BRIDGE_ERROR";
    }
    String code() {
        if (failure!=null) return failure;
        if (hook) return "LS_DISPLAY_FAILED";
        switch (root) {
            case "TIMED_OUT": case "CHECKING":return "ROOT_TIMED_OUT";
            case "GRANTED": return "BRIDGE_UNAVAILABLE";
            case "DENIED": return "ROOT_DENIED";
            case "UNAVAILABLE": return "ROOT_UNAVAILABLE";
            default:return "ROOT_NOT_GRANTED";
        }
    }
    boolean canAsk() {
        return !"SESSION_BUSY".equals(code()) && (!"GRANTED".equals(root)
                || code().equals("ROOT_REQUIRED") || code().equals("PROCESS_START_FAILED"));
    }
    String message() {
        switch(code()) {
            case "STANDARD_CREATE_FAILED":return "Android không tạo được màn hình phụ bằng API chuẩn. Không gọi root. Thử chế độ gốc nếu muốn.";
            case "SESSION_BUSY":return "Một phiên khác đang giữ màn hình ảo. Đóng phiên đó rồi thử lại.";
            case "ROOT_TIMED_OUT":return "Quá thời gian chờ cấp quyền. Kiểm tra thông báo từ trình quản lý root.";
            case "ROOT_DENIED":case "ROOT_REQUIRED":case "ROOT_NOT_GRANTED":
                return "Kiểm tra quyền của Javis III Side trong trình quản lý root. Bản Side dùng gói riêng với Javis III.";
            case "ROOT_UNAVAILABLE":case "PROCESS_START_FAILED":
                return "Chưa chạy được tiến trình root. Kiểm tra quyền của bản Side hoặc kết nối LSPosed.";
            case "BRIDGE_TIMEOUT":case "BRIDGE_EXIT":case "BRIDGE_UNAVAILABLE":case "BRIDGE_ERROR":
                return "Tiến trình tạo màn hình chưa sẵn sàng hoặc đã thoát. Thử lại sau khi máy khởi động xong.";
            case "SURFACE_UNAVAILABLE":return "Không kết nối được vùng hiển thị của bản Side. Đóng rồi mở lại Javis III Side.";
            case "DISPLAY_NOT_VISIBLE":return "Android chưa trả về màn hình vừa tạo. Đợi một lát rồi thử lại.";
            case "IME_ISOLATION":return "Android không xác nhận được cách ly bàn phím. Đã dừng để tránh nhập vào màn hình chính.";
            case "DISPLAY_FLAGS":case "DISPLAY_NOT_USABLE":
                return "Màn hình Android trả về chưa đạt điều kiện cách ly. Javis đã dừng trước khi mở ứng dụng.";
            case "LS_DISPLAY_FAILED":return "LSPosed đã kết nối nhưng chưa tạo được màn hình. Kiểm tra cấu hình của bản Side.";
            default:return "Không khởi tạo được màn hình ảo. Giữ lại mã bên dưới để kiểm tra.";
        }
    }
    String report() {
        return message()+"\n\n"+code()+"\nRoot · "+root+"\nLSPosed · "+(hook?"Đã kết nối":"Chưa kết nối")
                +"\n"+app.getPackageName();
    }
}
