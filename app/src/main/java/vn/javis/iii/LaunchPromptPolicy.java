package vn.javis.iii;

import java.text.Normalizer;
import java.util.Locale;

/** Narrow recognizer for a system inter-app launch question, not generic permissions. */
final class LaunchPromptPolicy {
    static String normalize(CharSequence value){
        if(value==null)return "";
        return Normalizer.normalize(value.toString().toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replace('đ','d').replaceAll("\\s+"," ").trim();
    }
    static boolean knownSystemPackage(String p){
        return "com.miui.securitycenter".equals(p)||"com.miui.securitycore".equals(p)
            ||"com.lbe.security.miui".equals(p)||"com.miui.permission".equals(p)
            ||"com.android.systemui".equals(p)||"com.miui.systemui".equals(p)||"android".equals(p);
    }
    static boolean launchQuestion(String text,String source,String target){
        String t=normalize(text),s=normalize(source),a=normalize(target);
        if(s.isEmpty()||a.isEmpty()||s.equals(a)||!t.contains(s)||!t.contains(a))return false;
        boolean heading=t.contains("da kich hoat khoi chay")||t.contains("khoi chay lien ket")||
            t.contains("triggered launch")||t.contains("chain start")||t.contains("activated launch")||
            t.contains("linked launch")||t.contains("关联启动")||t.contains("已触发启动");
        boolean question=t.contains("cho phep")&&t.contains(" mo ")||t.contains("allow")&&(t.contains(" open ")||t.contains(" launch "))||t.contains("允许")&&(t.contains("启动")||t.contains("打开"));
        return heading&&question;
    }
    static int action(String text){
        String t=normalize(text);
        if(t.equals("cho phep mot lan")||t.equals("allow once")||t.equals("allow one time")||t.equals("仅允许一次")||t.equals("本次允许"))return 1;
        if(t.equals("luon cho phep")||t.equals("always allow")||t.equals("始终允许"))return 2;
        if(t.equals("tu choi")||t.equals("deny")||t.equals("refuse")||t.equals("拒绝"))return 3;
        return 0;
    }
    static final class Permit {
        final int display,window;final String packageName;final long expires;
        Permit(int d,int w,String p,long now){display=d;window=w;packageName=p;expires=now+20000L;}
        boolean matches(int d,int w,String p,long now){
            return d>0&&d==display&&w==window&&packageName.equals(p)&&now>=expires-20000L&&now<expires;
        }
    }
}
