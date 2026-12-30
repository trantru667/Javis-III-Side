package vn.javis.iii;


public final class StagePolicy {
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
