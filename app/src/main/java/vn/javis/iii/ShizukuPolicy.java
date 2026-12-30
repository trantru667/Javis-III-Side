package vn.javis.iii;
/** Pure policy used by the service; Android still grants or denies the flags itself. */
final class ShizukuPolicy {
    static final int FLAGS=1|8|(1<<8)|(1<<10)|(1<<14)|(1<<16);
    static final int REQUIRED=(1<<7)|(1<<11)|(1<<12);
    static boolean allowedCaller(int process,int app,int caller,boolean destroy){
        return process==2000&&app>=10000&&(caller==app||(destroy&&caller==2000));
    }
    static boolean validSize(int w,int h,int dpi){return w>=320&&w<=1440&&h>=320&&h<=2560&&dpi>=120&&dpi<=480;}
    static boolean hasRequired(int flags){return (flags&REQUIRED)==REQUIRED;}
}
