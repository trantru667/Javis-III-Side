package vn.javis.iii;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
/** Exact GUI routes managed by the session adapter, independent of original root backend. */
final class ShizukuAgentPolicy {
    private static final Set<String> GUI=new HashSet<>(Arrays.asList(
        "launch_app","observe_screen","get_current_context","tap","tap_element","tap_area","long_press","long_press_element",
        "swipe","scroll","scroll_element","type_text","input_text","replace_text","clear_text","press_key","get_clipboard",
        "set_clipboard","paste_text","wait_for_text","wait_for_package","open_uri","present_to_user","open_system_panel",
        "release_gui","browser_use","app_functions"));
    static boolean intercept(boolean selected,boolean active,String tool){return (selected||active)&&GUI.contains(tool);}
    static boolean validOwner(String bound,String current,String session){return bound!=null&&bound.equals(current)&&(session==null||bound.equals(session));}
    static boolean acceptsDisplay(String display){return "auto".equals(display)||"virtual".equals(display);}
}
