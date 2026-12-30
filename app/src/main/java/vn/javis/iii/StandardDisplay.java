package vn.javis.iii;

import android.accessibilityservice.AccessibilityService;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.view.Display;
import android.view.Surface;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.List;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Opt-in, unprivileged, own-content display; never marks the Android display trusted. */
public final class StandardDisplay {
    private static final ThreadLocal<Boolean> REQUEST = new ThreadLocal<>();
    private static volatile VirtualDisplay owned;
    private static volatile boolean armed;
    private static volatile boolean shizukuGuard;
    static void setShizukuGuard(boolean active){shizukuGuard=active;}
    private static volatile boolean exitAfterRelease;
    private static volatile String target;
    private static final Set<String> GUI = new HashSet<>(Arrays.asList(
        "observe_screen", "get_current_context", "launch_app", "open_uri", "present_to_user", "tap", "tap_area", "tap_element",
        "long_press", "long_press_element", "swipe", "scroll", "scroll_element", "type_text", "input_text",
        "replace_text", "clear_text", "set_clipboard", "get_clipboard", "paste_text", "press_key",
        "wait_for_text", "wait_for_package", "open_system_panel"));
    private static final String BLOCK = "{\"ok\":false,\"code\":\"STANDARD_DISPLAY_MANUAL_ONLY\",\"message\":\"Phiên không root đang thử nghiệm. Chỉ quan sát đúng màn hình phụ đã xác nhận; thao tác bằng tay. Không chuyển sang màn hình chính.\"}";
    static void beginRequest() { REQUEST.set(Boolean.TRUE); }
    static void endRequest() { REQUEST.remove(); }
    public static boolean requested() { return Boolean.TRUE.equals(REQUEST.get()); }
    public static boolean allowRoot(boolean available) { return available && !requested(); }

    public static VirtualDisplay create(Context ctx, Surface surface, int w, int h, int dpi) {
        if (!requested() || active() || surface == null || !surface.isValid()) return null;
        VirtualDisplay created = null;
        try {
            DisplayManager manager = ctx.getSystemService(DisplayManager.class);
            if (manager == null) return null;
            // Public so Android can authorize other activities. OWN_CONTENT_ONLY forbids mirroring.
            int flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY;
            created = manager.createVirtualDisplay("JavisSideStandard", w, h, dpi, surface, flags);
            if (created == null || created.getDisplay() == null || created.getDisplay().getDisplayId() <= 0) {
                if (created != null) created.release();
                return null;
            }
            target = null;
            exitAfterRelease = false;
            armed = true;
            owned = created;
            return created;
        } catch (RuntimeException denied) {
            if (created != null) created.release();
            return null;
        }
    }
    // The owned handle must remain valid and its positive ID must still be registered.
    // Android can return different Display wrapper objects for the same logical ID.
    public static boolean owns(DisplayManager manager, int id) {
        VirtualDisplay v = owned;
        if (v == null || manager == null || id <= 0) return false;
        try {
            Display local = v.getDisplay(), registered = manager.getDisplay(id);
            return local != null && local.isValid() && local.getDisplayId() == id && registered != null && registered.isValid()
                && registered.getDisplayId() == id;
        } catch (RuntimeException gone) { return false; }
    }
    public static boolean active() {
        VirtualDisplay v = owned;
        if (v == null) return false;
        try { return v.getDisplay() != null && v.getDisplay().isValid() && v.getDisplay().getDisplayId() > 0; }
        catch (RuntimeException gone) { return false; }
    }
    static boolean isId(int id) {
        VirtualDisplay v=owned;
        if(v==null || id<=0) return false;
        try { Display d=v.getDisplay(); return d!=null && d.isValid() && d.getDisplayId()==id; }
        catch(RuntimeException gone) { return false; }
    }
    static void clear() { target = null; owned = null; if(exitAfterRelease){armed=false; exitAfterRelease=false;} }
    static void requestExit() { exitAfterRelease=true; if(!active()) {armed=false; exitAfterRelease=false;} }
    public static boolean guarded() { return armed || shizukuGuard; }
    static void exitExperiment() { if (!active()) armed=false; }
    static boolean allowLaunch(Context ctx, int id, Intent intent) {
        if (!isId(id) || intent.getComponent() == null) return false;
        try { ActivityManager manager=ctx.getSystemService(ActivityManager.class); return manager!=null && manager.isActivityStartAllowedOnDisplay(ctx, id, intent); }
        catch (RuntimeException denied) { return false; }
    }
    static void expect(int id, String pkg) { if (isId(id)) target = pkg; }
    static boolean verified(int id, AccessibilityService service) {
        String expected = target;
        if (!isId(id) || service == null || expected == null) return false;
        try {
            List<AccessibilityWindowInfo> windows = service.getWindowsOnAllDisplays().get(id);
            if (windows == null) return false;
            for (AccessibilityWindowInfo window : windows) {
                if (window.getDisplayId() != id || window.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
                AccessibilityNodeInfo root = window.getRoot();
                return root != null && expected.contentEquals(root.getPackageName()) && root.isVisibleToUser();
            }
        } catch (RuntimeException unavailable) { return false; }
        return false;
    }
    // Manual gestures must go to the confirmed package/display. No privileged or main-screen fallback.
    static boolean manualAllowed(int id, AccessibilityService service) { return !shizukuGuard && (!guarded() || verified(id, service)); }
    static String guard(int id, String name, AccessibilityService service) {
        if (!guarded() || !GUI.contains(name)) return null;
        if(shizukuGuard)return "{\"ok\":false,\"code\":\"SHIZUKU_MANUAL_TEST_ONLY\"}";
        return "observe_screen".equals(name) && verified(id, service) ? null : BLOCK;
    }
}
