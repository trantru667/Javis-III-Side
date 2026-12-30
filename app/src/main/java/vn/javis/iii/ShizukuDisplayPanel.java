package vn.javis.iii;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.List;
import rikka.shizuku.Shizuku;

/** Manual, opt-in live test. Existing pinned and agent display routes are deliberately not changed. */
final class ShizukuDisplayPanel {
    private static volatile ShizukuDisplayPanel live;
    private static volatile int testId=-1;
    private static volatile boolean testPassed;
    static void selfTestPressed(int id){if(isTestDisplay(id))testPassed=true;}
    static boolean active(){return live!=null;}
    static boolean isTestDisplay(int id){return id>0 && id==testId && active();}
    private static final int REQ=4210, W=720,H=1280,DPI=280;
    final Activity activity;
    final FloatSession.Host host;
    final ComponentName component;
    final SideUi ui;
    final Handler main=new Handler(Looper.getMainLooper());
    final IBinder lease=new Binder();
    final Shizuku.UserServiceArgs args;
    private AlertDialog dialog;
    private TextView status;
    private Button connect;
    private TextureView preview;
    private Surface surface;
    private IBinder remote;
    private boolean bound, closed, waiting, verified, stopping;
    private int id=-1;
    private final Shizuku.OnRequestPermissionResultListener permission=(request,grant)->main.post(()->{
        if(closed||request!=REQ||!waiting)return;
        waiting=false;
        if(grant==PackageManager.PERMISSION_GRANTED)start();else report("SHIZUKU_DENIED · Bạn chưa cấp quyền.");
    });
    private final Shizuku.OnBinderDeadListener died=()->main.post(()->{ if(!closed)stopWith("SHIZUKU_DISCONNECTED · Phiên đã dừng."); });
    private final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){main.post(()->{if(closed||!bound){return;}remote=b;create();});}
        public void onServiceDisconnected(ComponentName n){main.post(()->{if(!closed)stopWith("SERVICE_DISCONNECTED · Phiên đã dừng.");});}
    };
    static void show(Activity a,FloatSession.Host h,ComponentName c,String name){
        if(active()||h.running()||h.token()!=null){FloatSession.toast("Đóng phiên cũ trước khi thử Shizuku.");return;}
        if(!c.getPackageName().equals(a.getPackageName())&&!testPassed){
            FloatSession.toast("Hãy kiểm tra bằng Javis và chạm bộ đếm thành công trước.");return;
        }
        ShizukuDisplayPanel p=new ShizukuDisplayPanel(a,h,c);live=p;
        StandardDisplay.setShizukuGuard(true);
        try{p.open(name);}catch(RuntimeException e){p.close();FloatSession.toast("Không mở được bảng thử Shizuku.");}
    }
    private ShizukuDisplayPanel(Activity a,FloatSession.Host h,ComponentName c){
        activity=a;host=h;component=c;ui=new SideUi(a);
        args=new Shizuku.UserServiceArgs(new ComponentName(a,ShizukuDisplayService.class))
            .tag("javis-side-display-d").processNameSuffix("side_display").daemon(false).version(2026123011);
    }
    private void open(String name){
        LinearLayout box=new LinearLayout(ui.context());box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(ui.dp(22),ui.dp(20),ui.dp(22),ui.dp(16));
        TextView title=ui.label("Màn hình ảo · Shizuku",21,true);box.addView(title);
        TextView info=ui.label(name+"  ·  Không root  /  ADB",13,false);box.addView(info);
        status=ui.label("Kết nối Shizuku đã khởi động bằng gỡ lỗi không dây.",14,false);
        status.setPadding(0,ui.dp(12),0,ui.dp(10));box.addView(status);
        preview=new TextureView(ui.context());
        int width=Math.min(activity.getResources().getDisplayMetrics().widthPixels-ui.dp(96),ui.dp(300));
        int height=Math.min((int)(width*(float)H/W),activity.getResources().getDisplayMetrics().heightPixels*49/100);
        width=(int)(height*(float)W/H);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);
        lp.gravity=Gravity.CENTER_HORIZONTAL;
        box.addView(preview,lp);
        preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
            public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){t.setDefaultBufferSize(W,H);surface=new Surface(t);}
            public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture t){close();return true;}
            public void onSurfaceTextureUpdated(SurfaceTexture t){}
        });
        preview.setOnTouchListener((v,event)->{
            if(event.getAction()==android.view.MotionEvent.ACTION_UP)tap(event.getX(),event.getY());
            return true;
        });
        connect=ui.button("Kết nối & kiểm tra",true);connect.setOnClickListener(v->start());
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,ui.dp(48));bp.topMargin=ui.dp(12);
        box.addView(connect,bp);
        Button end=ui.button("Đóng phiên",false);end.setOnClickListener(v->dialog.dismiss());
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,ui.dp(48));ep.topMargin=ui.dp(8);
        box.addView(end,ep);
        dialog=SideUi.builder(activity).setView(box).create();
        dialog.setOnDismissListener(d->close());dialog.show();ui.style(dialog);
        Shizuku.addRequestPermissionResultListener(permission);Shizuku.addBinderDeadListener(died);
    }
    private void report(String msg){ if(!closed){status.setText(msg);connect.setEnabled(!bound&&!waiting&&!stopping);} }
    private void start(){
        if(closed||bound||waiting||stopping)return;
        if(surface==null||!surface.isValid()){report("Chờ vùng hiển thị sẵn sàng rồi thử lại.");return;}
        try{
            if(!Shizuku.pingBinder()){report("SHIZUKU_OFFLINE · Mở Shizuku và khởi động bằng Wireless Debugging.");return;}
            if(Shizuku.isPreV11()||Shizuku.getVersion()<13){report("SHIZUKU_OLD · Cần UserService v13 trở lên.");return;}
            if(Shizuku.getUid()!=2000){report("SHIZUKU_NOT_ADB · Chỉ chấp nhận UID 2000, không dùng root.");return;}
            if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
                if(Shizuku.shouldShowRequestPermissionRationale()){report("SHIZUKU_DENIED · Cấp quyền cho Javis Side D trong Shizuku.");return;}
                waiting=true;connect.setEnabled(false);Shizuku.requestPermission(REQ);return;
            }
            bound=true;connect.setEnabled(false);status.setText("Đã cấp quyền ADB · Đang kết nối UserService…");
            Shizuku.bindUserService(args,connection);
            main.postDelayed(()->{if(!closed&&bound&&remote==null)stopWith("SERVICE_TIMEOUT · UserService chưa kết nối.");},10000);
        }catch(RuntimeException e){stopWith("SHIZUKU_API_ERROR · "+e.getClass().getSimpleName());}
    }
    private void create(){
        if(closed||remote==null||surface==null)return;
        final IBinder b=remote;final Surface s=surface;
        new Thread(()->{
            Bundle result=null;String error=null;
            Parcel data=Parcel.obtain(),reply=Parcel.obtain();
            try{
                data.writeInterfaceToken(ShizukuDisplayService.DESCRIPTOR);data.writeTypedObject(s,0);
                data.writeStrongBinder(lease);data.writeInt(W);data.writeInt(H);data.writeInt(DPI);
                if(!b.transact(ShizukuDisplayService.CREATE,data,reply,0))throw new RemoteException();
                reply.readException();result=reply.readBundle();
            }catch(Exception e){error=e.getClass().getSimpleName();}
            finally{data.recycle();reply.recycle();}
            final Bundle r=result;final String err=error;
            main.post(()->{
                if(closed||!bound||remote!=b){releaseRemote(b);return;}
                if(r==null){stopWith("SERVICE_CREATE_ERROR · "+err);return;}
                String code=r.getString("code","UNKNOWN");id=r.getInt("id",-1);
                if(id<=0||!"DISPLAY_CREATED".equals(code)){stopWith(code+" · Android chưa cấp đủ quyền.");return;}
                launch(0);
            });
        },"side-shizuku-create").start();
    }
    private boolean valid(){
        if(closed||id<=0||remote==null||!remote.isBinderAlive())return false;
        try{DisplayManager dm=activity.getSystemService(DisplayManager.class);Display d=dm==null?null:dm.getDisplay(id);
            return d!=null&&d.isValid()&&(d.getFlags()&ShizukuDisplayService.REQUIRED)==ShizukuDisplayService.REQUIRED;
        }catch(RuntimeException e){return false;}
    }
    private void launch(int attempt){
        if(closed||!bound)return;
        if(!valid()){
            if(attempt>=25){stopWith("DISPLAY_NOT_REGISTERED · Màn hình không hợp lệ.");return;}
            main.postDelayed(()->launch(attempt+1),100);return;
        }
        try{
            if(!activity.getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)){stopWith("SECONDARY_ACTIVITY_UNSUPPORTED");return;}
            Intent intent=Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ActivityManager am=activity.getSystemService(ActivityManager.class);
            if(am==null||!am.isActivityStartAllowedOnDisplay(activity,id,intent)){
                stopWith("APP_LAUNCH_DENIED · Màn hình đã tạo, Android từ chối mở app.");return;
            }
            testId=id;
            activity.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
            status.setText("Display #"+id+" · Đang xác nhận cửa sổ đúng ứng dụng…");
            verify(0);
        }catch(RuntimeException e){stopWith("APP_LAUNCH_FAILED · "+e.getClass().getSimpleName());}
    }
    private boolean targetVisible(){
        if(!valid())return false;
        try{
            AccessibilityService svc=host.inputService();if(svc==null)return false;
            List<AccessibilityWindowInfo> windows=svc.getWindowsOnAllDisplays().get(id);
            if(windows==null)return false;
            for(AccessibilityWindowInfo win:windows){
                if(win.getDisplayId()!=id||win.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION)continue;
                AccessibilityNodeInfo root=win.getRoot();
                return root!=null&&component.getPackageName().contentEquals(root.getPackageName())&&root.isVisibleToUser();
            }
        }catch(RuntimeException ignored){}
        return false;
    }
    private void verify(int attempt){
        if(closed||!bound)return;
        if(!valid()){stopWith("DISPLAY_LOST · Đã dừng.");return;}
        if(targetVisible()){
            verified=true;status.setText("Display #"+id+" · Đã xác nhận · Chạm thử (chưa hỗ trợ bàn phím/agent).");
            main.postDelayed(this::watch,750);return;
        }
        if(attempt>=30){stopWith("TARGET_NOT_OBSERVED · Không xác nhận được app trên màn hình phụ qua Trợ năng.");return;}
        main.postDelayed(()->verify(attempt+1),200);
    }
    private void watch(){
        if(closed||!bound||!verified)return;
        if(!targetVisible()){stopWith("TARGET_LOST · Đã dừng thay vì chuyển sang màn hình chính.");return;}
        main.postDelayed(this::watch,750);
    }
    private void tap(float x,float y){
        if(!verified||!targetVisible())return;
        try{
            AccessibilityService svc=host.inputService();if(svc==null)return;
            Path path=new Path();path.moveTo(Math.max(0,Math.min(W-1,x*W/preview.getWidth())),Math.max(0,Math.min(H-1,y*H/preview.getHeight())));
            GestureDescription g=new GestureDescription.Builder().setDisplayId(id).addStroke(new GestureDescription.StrokeDescription(path,0,60)).build();
            if(!svc.dispatchGesture(g,null,null))report("INPUT_DENIED · Android từ chối cảm ứng.");
        }catch(RuntimeException e){report("INPUT_DENIED · Không chuyển sang màn hình chính.");}
    }
    private void stopWith(String msg){stop();if(!closed)report(msg);}
    private void stop(){
        verified=false;testId=-1;id=-1;waiting=false;
        IBinder b=remote;remote=null;
        if(bound){
            bound=false;stopping=true;
            new Thread(()->{
                if(b!=null)releaseRemote(b);
                try{Shizuku.unbindUserService(args,connection,true);}catch(RuntimeException ignored){}
                main.post(()->{stopping=false;if(closed)finishClose();else connect.setEnabled(true);});
            },"side-shizuku-release").start();
        }
    }
    private static void releaseRemote(IBinder b){
        Parcel data=Parcel.obtain(),reply=Parcel.obtain();
        try{data.writeInterfaceToken(ShizukuDisplayService.DESCRIPTOR);
            if(b.transact(ShizukuDisplayService.RELEASE,data,reply,0))reply.readException();
        }catch(Exception ignored){}finally{data.recycle();reply.recycle();}
    }
    private void close(){
        if(closed)return;closed=true;main.removeCallbacksAndMessages(null);stop();
        try{Shizuku.removeRequestPermissionResultListener(permission);Shizuku.removeBinderDeadListener(died);}catch(RuntimeException ignored){}
        if(surface!=null){surface.release();surface=null;}
        if(!stopping)finishClose();
    }
    private void finishClose(){if(live==this){live=null;StandardDisplay.setShizukuGuard(false);}}
}
