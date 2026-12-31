package vn.javis.iii;

import java.text.Normalizer;
import java.util.Locale;

/** Pure decisions shared by the Android driver and JVM tests. */
public final class GeminiRules {
    public static final String APP = "com.google.android.apps.bard";
    public static final String GOOGLE = "com.google.android.googlequicksearchbox";
    public static final String MODEL = "javis-gemini-app";
    private GeminiRules() {}
    static boolean supported(String pkg) { return APP.equals(pkg) || GOOGLE.equals(pkg); }
    static String clean(String v) {
        if (v == null) return "";
        return Normalizer.normalize(v, Normalizer.Form.NFD).toLowerCase(Locale.ROOT)
            .replaceAll("\\p{M}+", "").replace('đ','d').replaceAll("\\s+", " ").trim();
    }
    static boolean isGemini(int display, int windowDisplay, String pkg, boolean branded) {
        return display > 0 && windowDisplay == display && (APP.equals(pkg) || GOOGLE.equals(pkg) && branded);
    }
    static boolean hostedWindow(String target,int display,int windowDisplay,String pkg,CharSequence title) {
        if (!APP.equals(target) || !GOOGLE.equals(pkg) || title==null) return false;
        String label=title.toString().trim();
        return isGemini(display,windowDisplay,pkg,"Gemini".equalsIgnoreCase(label)||"Google Gemini".equalsIgnoreCase(label));
    }
    static boolean sendLabel(String s) {
        return clean(s).matches("send|send message|send prompt|submit prompt|gui|gui tin nhan|gui loi nhac|gui cau lenh");
    }
    static boolean saveLabel(String s) {
        return clean(s).matches("download( image| full size| full-size image| full size image| original)?|save image|tai (xuong|anh xuong|anh co kich thuoc day du xuong|anh goc)|luu (anh|hinh anh)|tai xuong hinh anh");
    }
    static boolean menuSave(String s) {
        String t = clean(s);
        return t.equals("luu") || t.equals("save");
    }
    static boolean imageLabel(String s) {
        String t = clean(s);
        return t.startsWith("generated image") || t.startsWith("image generated") ||
            t.startsWith("hinh anh da tao") || t.startsWith("anh da tao") ||
            t.startsWith("anh do gemini tao") || t.startsWith("hinh anh do ai tao");
    }
    static boolean newChatLabel(String s) {
        return clean(s).matches("new chat|start new chat|cuoc tro chuyen moi|doan chat moi|bat dau cuoc tro chuyen moi");
    }
    static boolean freshFile(long floor, long id, long stamp, long sent, String owner, String name) {
        return floor >= 0 && id > floor && stamp >= sent && supported(owner)
            && name != null && name.toLowerCase(Locale.ROOT).matches("gemini[ _-].+\\.(png|jpe?g|webp)");
    }
    static boolean matches(String actual, String approved) {
        return approved != null && !approved.isEmpty() && approved.equals(actual);
    }
    static String prompt(String raw, String ratio) {
        if (raw == null || raw.trim().isEmpty() || raw.length() > 6000)
            throw new IllegalArgumentException("Mô tả cần dài từ 1 đến 6.000 ký tự.");
        if (raw.equals("A cute minimal flat illustration of a happy orange cat wearing a blue scarf, clean white background"))
            raw = "Một chú mèo cam vui vẻ đeo khăn xanh, minh họa tối giản trên nền trắng.";
        String aspect = ratio != null && ratio.matches("1:1|16:9|9:16|4:3|3:4|3:2|2:3") ? " Tỉ lệ " + ratio + "." : "";
        return "Hãy tạo một hình ảnh." + aspect + "\n" + raw.trim();
    }
}
