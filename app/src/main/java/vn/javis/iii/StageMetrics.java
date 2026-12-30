package vn.javis.iii;

import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;

/** Dimensions in dp of the original stage, including safe space for its controls. */
public final class StageMetrics {
    public static float[] measure(View stage, int w, int h) {
        if (stage==null || stage.getHeight()==0) return new float[]{8,40,8,32,336};
        float density=stage.getResources().getDisplayMetrics().density;
        WindowInsets wi=stage.getRootWindowInsets();
        Insets in=wi==null ? Insets.NONE : wi.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        return StagePolicy.fit(stage.getWidth()/density, stage.getHeight()/density,
            in.left/density, in.top/density, in.right/density, in.bottom/density, w,h);
    }
}
