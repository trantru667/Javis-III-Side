package vn.javis.iii;


public final class StageTest {
    static int n;
    static void ok(boolean value) {
        if (!value) throw new AssertionError("stage test "+n);
        n++;
    }
    public static void main(String[] args) {
        for (int[] screen : new int[][]{{393,873},{360,720},{873,393},{840,1280},{320,540}}) {
            float[] layout=StagePolicy.fit(screen[0],screen[1],8,34,8,28,1080,2400);
            ok(layout[0]+layout[2]+layout[4]*.45f<=screen[0]+.01f);
            ok(layout[1]+layout[3]+layout[4]+46<=screen[1]+.01f);
            ok(layout[4]>0);
            if (screen[1]>=720) ok(layout[4]>336);
        }
        System.out.println("PASS: "+n+" zoom layout checks");
        n=0;
        for (String reason:new String[]{"virtual_disabled","main_only_package","already_on_main"}) {
            ok(StagePolicy.mainLaunchBlock("AUTO",reason)==null);
            ok(StagePolicy.mainLaunchBlock("VIRTUAL",reason).contains(reason));
        }
        for (String reason:new String[]{"backend_unavailable","requested_virtual","auto_virtual"}) {
            for (String request:new String[]{"AUTO","VIRTUAL"}) {
                String error=StagePolicy.mainLaunchBlock(request,reason);
                ok(error.contains(reason.equals("backend_unavailable")?reason:"virtual_create_failed"));
                ok(error.contains("\"main_fallback\":false")&&!error.contains("\"display_id\""));
            }
        }
        ok(StagePolicy.mainLaunchBlock("MAIN","backend_unavailable")==null);
        ok(StagePolicy.mainLaunchBlock("MAIN","virtual_disabled")==null);
        System.out.println("PASS: "+n+" physical launch guard checks");
    }
}
