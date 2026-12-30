package vn.javis.iii;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.MediaStore;

/** Internal, non-exported picker. Only a UI selection can supply an unverified result. */
public final class GeminiPicker extends Activity {
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if (!GeminiPilot.canPick(getIntent().getLongExtra("job",0))) { finish(); return; }
        if (b == null) {
            try { startActivityForResult(new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"),12); }
            catch (RuntimeException e) { onActivityResult(12, RESULT_CANCELED, null); }
        }
    }
    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code,result,data);
        if (code == 12) {
            GeminiPilot.picked(getIntent().getLongExtra("job",0),result==RESULT_OK && data!=null ? data.getData() : null);
            finish();
        }
    }
}
