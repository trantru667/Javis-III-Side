package vn.javis.iii;
import rikka.shizuku.ShizukuProvider;
/** Never initialise the root/Sui transport for this explicitly ADB-only experiment. */
public final class JavisShizukuProvider extends ShizukuProvider {
    @Override public boolean onCreate(){
        ShizukuProvider.disableAutomaticSuiInitialization();
        return super.onCreate();
    }
}
