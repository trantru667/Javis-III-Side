package vn.javis.iii;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.Dialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicReference;

/** Single interactive text-to-image job. No API credentials, screenshots or account data. */
public final class GeminiPilot {
    public interface Host {
        boolean enabled();
        AccessibilityService service();
        int open(Context ctx);
        void close(Context ctx);
        void check(Object controller);
    }
    public static final class Result {
        public final byte[] data;
        public final String mime, error;
        Result(byte[] data,String mime,String error) { this.data=data;this.mime=mime;this.error=error; }
        static Result fail(String problem) { return new Result(null,null,problem); }
    }
    static final class Halt extends RuntimeException { private static final long serialVersionUID=1L; Halt(String msg) {super(msg);} }
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final AtomicReference<GeminiPilot> CURRENT=new AtomicReference<>();
    private static volatile WeakReference<Activity> owner=new WeakReference<>(null);
    public static void attach(Activity a) { owner=new WeakReference<>(a); }
    public static Result run(Host host,Object ctl,String description,String ratio,int count,int references) {
        if (Looper.myLooper()==Looper.getMainLooper()) return Result.fail("Cần chạy trên luồng nền.");
        if (references!=0 || count!=1) return Result.fail("Gemini App thử nghiệm chỉ tạo 1 ảnh từ văn bản. Hãy bỏ ảnh tham chiếu hoặc chọn Gemini API.");
        Activity a=owner.get();
        if (a==null || a.isFinishing() || a.isDestroyed()) return Result.fail("Hãy mở Javis III để xem và duyệt yêu cầu.");
        String prompt;
        try { prompt=GeminiRules.prompt(description,ratio); }
        catch (IllegalArgumentException e) { return Result.fail(e.getMessage()); }
        GeminiPilot job=new GeminiPilot(host,ctl,a,prompt);
        if (!CURRENT.compareAndSet(null,job)) return Result.fail("Đang có một yêu cầu Gemini App khác.");
        try {
            return job.execute();
        } catch (Halt e) {
            return Result.fail(e.getMessage());
        } catch (RuntimeException e) {
            host.check(ctl);
            return Result.fail("Gemini App · "+job.step+" · "+e.getClass().getSimpleName()+". Không tự gửi lại.");
        } finally {
            job.done=true;
            MAIN.post(()->{ if (job.dialog!=null) job.dialog.dismiss(); });
            try { if (job.display>0) host.close(a.getApplicationContext()); }
            finally { CURRENT.compareAndSet(job,null); }
        }
    }
    private final long jobId=System.nanoTime();
    private final Host host;
    private final Activity activity;
    private final Object ctl;
    private final String prompt;
    private final GeminiFiles files;
    private volatile boolean done, cancel, checking, approved, picking, submitted;
    private volatile Uri chosen;
    private volatile String uiError;
    private long until;
    private volatile int display=-1;
    private String step="khởi động";
    private Dialog dialog;
    private TextView info, badge;
    private Button action;
    private GeminiPilot(Host h,Object c,Activity a,String p) {
        host=h;ctl=c;activity=a;prompt=p;files=new GeminiFiles(a.getContentResolver());
    }
    static boolean canPick(long id) {
        GeminiPilot j=CURRENT.get();
        return j!=null && !j.done && j.jobId==id && j.submitted && j.picking;
    }
    static void picked(long id,Uri uri) {
        GeminiPilot j=CURRENT.get();
        if (j!=null && j.jobId==id && j.picking && j.submitted && !j.done) {
            j.chosen=uri; j.picking=false;
        }
    }
    private int dp(int i) { return Math.round(activity.getResources().getDisplayMetrics().density*i); }
    private GradientDrawable card(int color,int radius) {
        GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(radius));bg.setColor(color);return bg;
    }
    private TextView label(String s,int size,int color) {
        TextView t=new TextView(activity);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setLineSpacing(dp(2),1); t.setPadding(0,dp(5),0,dp(7)); return t;
    }
    private Button button(String s,boolean primary) {
        Button b=new Button(activity); b.setAllCaps(false); b.setText(s); b.setTextSize(16);
        b.setTextColor(primary ? Color.WHITE : 0xff245d94);
        b.setBackground(card(primary?0xff105fa6:0xffe8f1ff,16));
        b.setMinHeight(dp(50)); b.setFilterTouchesWhenObscured(true); return b;
    }
    private void show() {
        if (done) return;
        if (!activity.hasWindowFocus() || activity.isFinishing() || activity.isDestroyed()) {
            uiError="Mở Javis III ở màn hình chính để duyệt thao tác Gemini."; return;
        }
        dialog=new Dialog(activity,android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        Window win=dialog.getWindow();
        win.setBackgroundDrawable(card(Color.TRANSPARENT,0));
        win.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout body=new LinearLayout(activity);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22),dp(20),dp(22),dp(18));body.setBackground(card(0xfff8fbff,26));
        badge=label("JAVIS III    /    THỬ NGHIỆM",12,0xff1261a3);
        badge.setLetterSpacing(.09f);body.addView(badge);
        TextView title=label("Gemini App",25,0xff112e4d);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);body.addView(title);
        TextView description=label(prompt,16,0xff173857);
        description.setBackground(card(0xffe7f0fc,14));description.setPadding(dp(14),dp(12),dp(14),dp(12));
        ScrollView promptView=new ScrollView(activity);promptView.addView(description);
        int height=activity.getResources().getDisplayMetrics().heightPixels;
        body.addView(promptView,new LinearLayout.LayoutParams(-1,Math.min(dp(165),height/5)));
        info=label("Dùng tài khoản đang mở trong Gemini. Bước kiểm tra chỉ mở ứng dụng và tìm ô nhập trên màn hình ảo, chưa gửi mô tả.",15,0xff37536e);
        info.setPadding(0,dp(16),0,dp(18));body.addView(info);
        action=button("Kiểm tra màn hình ảo",true);
        action.setOnClickListener(v->{checking=true;action.setEnabled(false);action.setText("Đang kiểm tra…");});
        body.addView(action,new LinearLayout.LayoutParams(-1,-2));
        Button stop=button("Dừng",false);stop.setOnClickListener(v->{cancel=true; action.setEnabled(false);stop.setText("Đang dừng…");});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);body.addView(stop,lp);
        ScrollView outer=new ScrollView(activity);outer.addView(body);dialog.setContentView(outer);
        dialog.setCanceledOnTouchOutside(false);dialog.setOnCancelListener(d->cancel=true);
        dialog.setOnDismissListener(d->{if (!done) cancel=true;});
        dialog.show(); win.setGravity(Gravity.CENTER);
        win.setLayout(Math.min(dp(428),activity.getResources().getDisplayMetrics().widthPixels-dp(30)),-2);
    }
    private void status(String msg,int phase) {
        MAIN.post(()->{
            if (done || dialog==null || cancel) return;
            info.setText(msg);
            badge.setText(display>0 ? "GEMINI    /    MÀN HÌNH ẢO "+display : "JAVIS III    /    THỬ NGHIỆM");
            action.setEnabled(phase!=0);
            if (phase==1) {
                action.setText("Gửi một lần");
                action.setOnClickListener(v->{action.setEnabled(false);action.setText("Đang gửi…");approved=true;});
            } else if (phase==2) {
                action.setText("Chọn ảnh đã lưu");
                action.setOnClickListener(v->{
                    if (done || !submitted || picking) return;
                    picking=true;
                    try { activity.startActivity(new Intent(activity,GeminiPicker.class).putExtra("job",jobId)); }
                    catch (RuntimeException e) {picking=false;info.setText("Không mở được trình chọn ảnh.");}
                });
            }
        });
    }
    private void tick() {
        host.check(ctl);
        if (uiError!=null) throw new Halt(uiError);
        if (cancel || activity.isFinishing() || activity.isDestroyed() || Thread.currentThread().isInterrupted())
            throw new Halt(submitted?"Đã dừng theo dõi. Gemini có thể vẫn tạo ảnh.":"Đã dừng trước khi gửi.");
        if (SystemClock.elapsedRealtime()>=until)
            throw new Halt(submitted?"Đã hết thời gian chờ. Kiểm tra ảnh trong Gemini. Javis không tự gửi lại.":"Đã hết thời gian chờ xác nhận. Chưa gửi.");
        if (activity.getSystemService(KeyguardManager.class).isDeviceLocked())
            throw new Halt("Điện thoại đang khóa. Đã dừng thao tác Gemini.");
        if (display>0 && (!host.enabled() || activity.getSystemService(DisplayManager.class).getDisplay(display)==null))
            throw new Halt("Màn hình ảo đã đóng hoặc bị tắt.");
    }
    private void pause(int ms) {
        tick();
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt();throw new Halt("Đã dừng Gemini."); }
        tick();
    }
    private long now() { return SystemClock.elapsedRealtime(); }
    private AccessibilityService service() {
        AccessibilityService svc=host.service();
        if (svc==null) throw new Halt("Cần bật Trợ năng → Trợ lý Javis III trong cài đặt Android rồi thử lại.");
        return svc;
    }
    private GeminiWindow preflight() {
        step="kiểm tra";
        if (!host.enabled()) throw new Halt("Hãy bật Cài đặt → Công cụ → Màn hình ảo chạy nền trong Javis III.");
        if (GeminiWindow.onMain(service())) throw new Halt("Đóng Gemini hoặc cửa sổ Google trên màn hình chính rồi thử lại.");
        PackageManager pm=activity.getPackageManager();
        Intent intent=pm.getLaunchIntentForPackage(GeminiRules.APP);
        if (intent==null || intent.getComponent()==null || !GeminiRules.APP.equals(intent.getComponent().getPackageName()))
            throw new Halt("Không tìm thấy ứng dụng Gemini chính thức. Hãy cài, mở và đăng nhập trong Gemini trước.");
        step="tạo màn hình ảo";
        display=host.open(activity.getApplicationContext());
        if (display==-2) throw new Halt("Màn hình ảo đang được dùng. Kết thúc tác vụ còn lại rồi thử lại.");
        if (display<=0) throw new Halt("Không tạo được màn hình ảo. Kiểm tra quyền root hoặc LSPosed của Javis III.");
        tick();
        step="mở Gemini";
        status("Đang kiểm tra cửa sổ Gemini và ô nhập trống…",0);
        ActivityOptions options=ActivityOptions.makeBasic().setLaunchDisplayId(display);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent,options.toBundle());
        long deadline=now()+18000;
        boolean seen=false, openedNew=false;
        while (now()<deadline) {
            pause(420);
            if (GeminiWindow.onMain(service())) throw new Halt("Gemini mở ở màn hình chính. Chưa nhập hoặc gửi nội dung.");
            GeminiWindow view=GeminiWindow.find(service(),display,null);
            if (view==null) continue;
            seen=true;
            if (view.blocked) throw new Halt("Gemini cần bạn xác nhận hoặc đăng nhập trực tiếp. Chưa gửi.");
            if (view.ready()) {
                pause(550);
                GeminiWindow confirmed=checked(view);
                if (confirmed.ready()) return confirmed;
            }
            if (!openedNew && !view.generating && view.newChat!=null && view.editor!=null &&
                (view.editor.isShowingHintText() || GeminiWindow.str(view.editor.getText()).isEmpty()) && view.hasResponse) {
                tick();openedNew=view.tap(view.newChat);
            }
        }
        throw new Halt(seen?"Chưa tìm thấy ô nhập trống. Mở một cuộc trò chuyện mới trong Gemini rồi quay lại Javis.":
            "Không xác nhận được cửa sổ Gemini trên màn hình ảo "+display+". Chưa gửi. Kiểm tra Trợ năng và ứng dụng Google.");
    }
    private GeminiWindow checked(GeminiWindow original) {
        tick();
        if (GeminiWindow.onMain(service())) throw new Halt("Gemini xuất hiện ở màn hình chính. Đã dừng.");
        GeminiWindow view=GeminiWindow.find(service(),display,original);
        if (view==null || view.window!=original.window || view.blocked)
            throw new Halt("Cửa sổ Gemini thay đổi. Đã dừng trước khi gửi.");
        return view;
    }
    private Result execute() {
        until=now()+120000;
        MAIN.post(()->{try {show();} catch (RuntimeException e) {uiError="Không thể mở cửa sổ duyệt. Hãy mở lại Javis III.";}});
        while (!checking) pause(150);
        GeminiWindow original=preflight();
        until=now()+120000;
        status("Đã nhận diện Gemini và ô nhập trống. Kiểm tra mô tả ở trên. Gửi sẽ dùng lượt tạo ảnh trên tài khoản Gemini đang đăng nhập.",1);
        while (!approved) pause(130);
        long floor=-1;
        step="nhập mô tả";
        GeminiWindow v=checked(original);
        if (!v.fill(prompt)) throw new Halt("Gemini không nhận văn bản. Chưa bấm gửi.");
        long readyBy=now()+6000;
        while (true) {
            pause(280);
            v=checked(original);
            if (v.canSend(prompt)) break;
            if (now()>=readyBy) throw new Halt("Không xác nhận được nội dung hoặc nút Gửi. Đã dừng, có thể còn bản nháp.");
        }
        tick();step="gửi mô tả";
        long savedAt=0;
        if (!v.canSend(prompt) || !v.tap(v.send)) throw new Halt("Gemini chưa xác nhận thao tác gửi. Hãy kiểm tra cuộc trò chuyện, không tự gửi lại.");
        submitted=true;
        until=now()+180000;
        step="chờ ảnh";
        status("Đã bấm gửi. Đang chờ Gemini tạo ảnh trong tối đa 3 phút. Nếu đã lưu ảnh, bạn có thể chọn ảnh bên dưới.",2);
        boolean menu=false, saved=false, saveTried=false;
        long retryHelp=now()+45000;
        while (true) {
            pause(850);
            Uri uri=chosen;
            if (picking) continue;
            if (uri==null && saved) uri=files.candidate(floor,savedAt);
            if (uri!=null) {
                chosen=null;
                try {
                    Result result=files.load(uri);tick();return result;
                } catch (IOException|SecurityException e) {
                    floor=-1; status("Không đọc được ảnh này. Chọn một ảnh PNG, JPEG hoặc WebP, tối đa 24 MiB.",2);
                }
            }
            if (now()>retryHelp) {
                retryHelp=Long.MAX_VALUE;
                status("Chưa lấy được ảnh tự động. Bạn có thể mở Gemini, lưu ảnh về máy và quay lại đây chọn ảnh. Javis không gửi lại yêu cầu.",2);
            }
            if (saveTried || GeminiWindow.onMain(service())) continue;
            GeminiWindow view=GeminiWindow.find(service(),display,original);
            if (view==null || view.blocked || view.generating || view.duplicateSave) continue;
            if (view.window!=original.window && !menu) continue;
            if (menu && view.download==null && !view.duplicateMenu) view.download=view.menuSave;
            if (view.download!=null) {
                floor=files.watermark();
                savedAt=System.currentTimeMillis()/1000;
                tick();
                saveTried=true;
                saved=view.tap(view.download);
                if (saved) status("Đã yêu cầu Gemini lưu ảnh. Đang chờ tệp gốc. Nếu Android giới hạn quyền đọc, hãy chọn ảnh đã lưu.",2);
            } else if (!menu && view.generated!=null) {
                tick();menu=view.openImage();
            }
        }
    }
}
