package vn.javis.iii;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Benign self-test. No model, network, account, or third-party app involved. */
public final class StandardDisplayTestActivity extends Activity {
    private int count;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        int id = getDisplay() == null ? 0 : getDisplay().getDisplayId();
        if (!(StandardDisplay.isId(id)||ShizukuDisplayPanel.isTestDisplay(id))) { finish(); return; }
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32,32,32,32);
        TextView text = new TextView(this);
        text.setText("Javis · Kiểm tra không root\nDisplay #"+id+"\nĐã chạm: 0");
        Button button = new Button(this);
        button.setText("Chạm thử");
        button.setOnClickListener(v->{ if (StandardDisplay.isId(id)||ShizukuDisplayPanel.isTestDisplay(id)) {text.setText("Javis · Display #"+id+"\nĐã chạm: "+(++count));ShizukuDisplayPanel.selfTestPressed(id);} });
        layout.addView(text); layout.addView(button);
        setContentView(layout);
    }
}
