package vn.javis.iii;
/** Persist only a mode choice, never a permission grant or an instruction to launch. */
final class SideBackend {
    static final int ROOT=1001, STANDARD=1002, SHIZUKU=1003;
    static int fromSelection(int position){return position==1?STANDARD:position==2?SHIZUKU:ROOT;}
    static int selection(int mode){return mode==STANDARD?1:mode==SHIZUKU?2:0;}
    static int fromPreference(String value){
        if("shizuku_adb".equals(value))return SHIZUKU;
        if("standard".equals(value))return STANDARD;
        return ROOT;
    }
    static String toPreference(int mode){
        if(mode==SHIZUKU)return "shizuku_adb";
        if(mode==STANDARD)return "standard";
        return "root_lsposed";
    }
    static boolean valid(int mode){return mode==ROOT||mode==STANDARD||mode==SHIZUKU;}
}
