package vn.javis.iii;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.ContextThemeWrapper;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.TextView;

/** Common palette/surfaces for Side dialogs. Resolve light/dark from the host's live bars. */
final class SideUi {
    final boolean dark;
    final int surface, inset, text, muted, accent, line;
    private final Activity activity;
    SideUi(Activity a) {
        activity=a;
        WindowInsetsController bars=a.getWindow().getInsetsController();
        dark=bars!=null ? (bars.getSystemBarsAppearance() & WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)==0 :
            (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        surface=dark?0xff202124:0xfffdfdff;
        inset=dark?0xff303136:0xfff0f1f5;
        text=dark?0xfff2f2f5:0xff202124;
        muted=dark?0xffb7bac1:0xff686c76;
        line=dark?0xff42434a:0xffe1e2e8;
        int resolved=dark?0xffa8c7fa:0xff4285f4;
        try { resolved=a.getColor(dark?android.R.color.system_accent1_200:android.R.color.system_accent1_600); }
        catch(RuntimeException ignored) {}
        accent=resolved;
    }
    int dp(float n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
    Context context(){return new ContextThemeWrapper(activity,dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);}
    static AlertDialog.Builder builder(Activity a){
        final SideUi palette=new SideUi(a);
        return new AlertDialog.Builder(palette.context()){
            @Override public AlertDialog show(){AlertDialog dialog=super.show();palette.style(dialog);return dialog;}
        };
    }
    GradientDrawable rounded(int fill,float radius,boolean stroke){
        GradientDrawable g=new GradientDrawable();
        g.setColor(fill);g.setCornerRadius(dp(radius));
        if(stroke)g.setStroke(dp(1),line);
        return g;
    }
    TextView label(String s,int size,boolean strong){
        TextView t=new TextView(context()); t.setText(s);t.setTextSize(size);t.setTextColor(strong?text:muted);
        if(strong)t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        return t;
    }
    Button button(String s,boolean primary){
        Button b=new Button(context());
        b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(primary?(dark?0xff16243b:Color.WHITE):accent);
        b.setBackground(rounded(primary?accent:inset,18,false));
        b.setMinHeight(dp(48)); b.setPadding(dp(14),dp(8),dp(14),dp(8));return b;
    }
    void style(AlertDialog d){
        if(d.getWindow()!=null)d.getWindow().setBackgroundDrawable(rounded(surface,26,true));
        for(int which:new int[]{-1,-2,-3}){
            Button b=d.getButton(which);
            if(b!=null){b.setAllCaps(false);b.setTextColor(accent);}
        }
    }
}
