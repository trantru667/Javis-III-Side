package vn.javis.iii;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

/** The source task of the HyperOS prompt must already be on the selected display. */
public final class ShizukuLaunchActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ShizukuDisplayPanel panel=ShizukuDisplayPanel.session();
        if(panel==null||!panel.attachLauncher(this)){finish();return;}
        TextView text=new TextView(this);
        text.setGravity(Gravity.CENTER);
        text.setText("Javis · Đang kiểm tra cửa sổ trên màn ảo…");
        setContentView(text);
    }
}
