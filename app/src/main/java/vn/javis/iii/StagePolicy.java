package vn.javis.iii;


public final class StagePolicy {
    // Called only on the physical branch, before it can reset the active display.
    public static String mainLaunchBlock(String requested, String reason) {
        if ("MAIN".equals(requested)) return null;
        boolean automatic = "AUTO".equals(requested);
        String message;
        switch (reason) {
            case "backend_unavailable":
                message = "Root / LSPosed chưa sẵn sàng. Nếu dùng Shizuku, chọn Màn hình ảo → Shizuku trong đúng bản Javis rồi kiểm tra kết nối.";
                break;
            case "virtual_disabled":
                if (automatic) return null;
                message = "Bật Màn hình ảo chạy nền trong Cài đặt → Công cụ.";
                break;
            case "already_on_main":
            case "main_only_package":
                if (automatic) return null;
                message = "Ứng dụng đang ở màn chính hoặc chỉ hỗ trợ màn chính.";
                break;
            default:
                reason = "virtual_create_failed";
                message = "Không tạo được màn hình ảo hoặc không mở được ứng dụng trên đó.";
        }
        return "{\"ok\":false,\"code\":\"VIRTUAL_LAUNCH_BLOCKED\",\"launch_status\":\"blocked\","
             + "\"main_fallback\":false,\"canvas_reason\":\"" + reason + "\","
             + "\"message\":\"" + message + " Không mở trên màn chính. Dừng và chờ người dùng, không thử lại bằng main.\"}";
    }

    // The pinned window remains usable. Do not report a successful migration
    // or reset the tool target to display 0 when an agent requests a handoff.
    public static String handoffBlock(boolean pinned) {
        if (!pinned) return null;
        return "{\"ok\":false,\"tool\":\"present_to_user\",\"code\":\"DISPLAY_PINNED\","
             + "\"canvas\":\"virtual\",\"presented\":false,"
             + "\"message\":\"Đang ghim. Giữ nguyên màn hình ảo. Không thử chuyển lại khi chưa bỏ ghim.\"}";
    }

    public static float[] fit(float width, float height, float l, float t, float r, float b, int w, int h) {
        float ratio=w>0 && h>0 ? Math.max(.38f,Math.min(.75f,(float)w/h)) : .4625f;
        float space=Math.max(1f,height-t-b-54f);
        float canvas=Math.max(1f,Math.min(space,(width-l-r-12f)/ratio));
        float extra=(space-canvas)/2f;
        return new float[]{l+6,t+extra+4,r+6,b+4,canvas};
    }
}
