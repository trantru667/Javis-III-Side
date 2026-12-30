package vn.javis.iii;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.List;
import rikka.shizuku.Shizuku;

/** An explicitly started, bounded Shizuku session with a detachable manual preview. */
final class ShizukuDisplayPanel implements Application.ActivityLifecycleCallbacks {
    private static volatile ShizukuDisplayPanel live;
    private static volatile int testId=-1;
    private static volatile boolean testPassed;
    static void selfTestPressed(int id){if(isTestDisplay(id))testPassed=true;}
    static boolean active(){return live!=null;}
    static boolean isTestDisplay(int id){return id>0 && id==testId && active();}
    private static final int REQ=4211,W=720,H=1280,DPI=280;
    private final Application app;
    private final FloatSession.Host host;
    private final ComponentName component;
    private final String name;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Shizuku.UserServiceArgs args;
    private Activity owner;
    private AlertDialog dialog;
    private TextView status;
    private Button connect;
    private ImageView preview;
    private ShizukuFrames frames;
    private Bitmap lastFrame;
    private Attempt attempt;
    private boolean closed,waiting,stopping,visible,verified,rendered,holdReady;
    private long holdToken;
    private int id=-1;
    private String report="Kết nối Shizuku đã khởi động bằng gỡ lỗi không dây.";
    private String fault,inputFault;
    private boolean holdUnavailable;
    private final class Attempt implements ServiceConnection {
        final IBinder lease=new Binder();
        IBinder remote;
        public void onServiceConnected(ComponentName n,IBinder b){main.post(()->{
            if(!current(this)||remote!=null)return;
            remote=b;create(this);
        });}
        public void onServiceDisconnected(ComponentName n){main.post(()->{
            if(current(this))fail("SERVICE_DISCONNECTED · Dịch vụ thực sự mất kết nối.");
        });}
    }
    private final Shizuku.OnRequestPermissionResultListener permission=(request,grant)->main.post(()->{
        if(closed||request!=REQ||!waiting)return;
        waiting=false;
        if(grant==PackageManager.PERMISSION_GRANTED){
            if(visible)start();else setReport("Đã cấp quyền. Mở lại bảng và bấm Kết nối.");
        }else setReport("SHIZUKU_DENIED · Bạn chưa cấp quyền.");
    });
    private final Shizuku.OnBinderDeadListener died=()->main.post(()->{
        if(attempt!=null&&!closed&&!stopping)fail("SHIZUKU_DISCONNECTED · Phiên đã dừng.");
    });
    static void show(Activity a,FloatSession.Host h,ComponentName c,String name){
        if(active()||h.running()||h.token()!=null){FloatSession.toast("Đóng phiên cũ trước khi thử Shizuku.");return;}
        if(!c.getPackageName().equals(a.getPackageName())&&!testPassed){
            FloatSession.toast("Hãy kiểm tra bằng Javis và chạm bộ đếm thành công trước.");return;
        }
        ShizukuDisplayPanel p=new ShizukuDisplayPanel(a,h,c,name);live=p;
        StandardDisplay.setShizukuGuard(true);
        try{
            p.app.registerActivityLifecycleCallbacks(p);
            Shizuku.addRequestPermissionResultListener(p.permission);
            Shizuku.addBinderDeadListener(p.died);
            p.open(a);
        }catch(RuntimeException e){p.close();FloatSession.toast("Không mở được bảng thử Shizuku.");}
    }
    static void reveal(Activity a){
        ShizukuDisplayPanel p=live;
        if(p==null||p.closed){FloatSession.toast("Phiên đã đóng. Mở lại từ thanh bên.");return;}
        try{p.open(a);}catch(RuntimeException unavailable){FloatSession.toast("Chưa hiện được bảng. Phiên vẫn giữ nếu màn hình còn hợp lệ.");}
    }
    static boolean wantsHold(long token){ShizukuDisplayPanel p=live;return p!=null&&!p.closed&&p.attempt!=null&&p.holdToken==token&&token!=0;}
    static void holdResult(long token,boolean ready){ShizukuDisplayPanel p=live;if(p!=null&&p.holdToken==token&&!p.closed){
        p.holdReady=ready;p.holdUnavailable=!ready;p.refreshUi();
    }}
    static void holdLost(long token){ShizukuDisplayPanel p=live;if(p!=null&&p.holdToken==token&&!p.closed&&!p.stopping){
        p.holdToken=0;p.holdReady=false;p.fail("HOLD_SERVICE_LOST · Phiên nền đã dừng.");
    }}
    static void notificationClose(long token){ShizukuDisplayPanel p=live;if(p!=null&&p.holdToken==token)p.close();}
    private ShizukuDisplayPanel(Activity a,FloatSession.Host h,ComponentName c,String name){
        app=a.getApplication();host=h;component=c;this.name=name;
        args=new Shizuku.UserServiceArgs(new ComponentName(a,ShizukuDisplayService.class))
            .tag("javis-side-display-d").processNameSuffix("side_display").daemon(false).version(2026123012);
    }
    private boolean current(Attempt a){return !closed&&!stopping&&attempt==a;}
    private void open(Activity a){
        if(closed||a.isFinishing()||a.isDestroyed())return;
        if(dialog!=null&&dialog.isShowing()&&owner==a){setVisible(true);return;}
        detachUi();
        owner=a;SideUi ui=new SideUi(a);
        LinearLayout box=new LinearLayout(ui.context());box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(ui.dp(22),ui.dp(20),ui.dp(22),ui.dp(16));
        box.addView(ui.label("Màn hình ảo · Shizuku",21,true));
        box.addView(ui.label(name+"  ·  Không root  /  ADB",13,false));
        status=ui.label(report,14,false);status.setPadding(0,ui.dp(10),0,ui.dp(8));box.addView(status);
        preview=new ImageView(ui.context());preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(ui.rounded(ui.inset,16,false));
        preview.setClipToOutline(true);
        int width=Math.min(a.getResources().getDisplayMetrics().widthPixels-ui.dp(96),ui.dp(300));
        int height=Math.min((int)(width*(float)H/W),a.getResources().getDisplayMetrics().heightPixels*43/100);
        width=(int)(height*(float)W/H);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);lp.gravity=Gravity.CENTER_HORIZONTAL;
        box.addView(preview,lp);
        if(lastFrame!=null)preview.setImageBitmap(lastFrame);
        preview.setOnTouchListener((v,event)->{if(event.getAction()==MotionEvent.ACTION_UP)tap(event.getX(),event.getY());return true;});
        connect=ui.button("Kết nối & kiểm tra",true);connect.setOnClickListener(v->start());
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,ui.dp(48));bp.topMargin=ui.dp(12);box.addView(connect,bp);
        LinearLayout row=new LinearLayout(ui.context());row.setOrientation(LinearLayout.HORIZONTAL);
        Button hide=ui.button("Ẩn bảng",false);hide.setOnClickListener(v->{if(attempt==null&&!waiting){close();return;}detachUi();});
        Button end=ui.button("Đóng phiên",false);end.setOnClickListener(v->close());
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,ui.dp(48),1);hp.rightMargin=ui.dp(6);row.addView(hide,hp);
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(0,ui.dp(48),1);ep.leftMargin=ui.dp(6);row.addView(end,ep);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,ui.dp(48));rp.topMargin=ui.dp(8);box.addView(row,rp);
        final AlertDialog d=SideUi.builder(a).setView(box).create();dialog=d;
        d.setOnDismissListener(which->{if(dialog==d){
            if(attempt==null&&!waiting&&!stopping){close();}else detachUi();
        }});
        d.show();ui.style(d);setVisible(true);refreshUi();
    }
    private void detachUi(){
        setVisible(false);AlertDialog old=dialog;dialog=null;preview=null;status=null;connect=null;owner=null;
        if(old!=null){old.setOnDismissListener(null);try{old.dismiss();}catch(RuntimeException ignored){}}
    }
    private void setVisible(boolean value){
        visible=value;verified=false;
        if(frames!=null)frames.visible(value);
        if(value&&preview!=null&&lastFrame!=null)preview.setImageBitmap(lastFrame);
        if(value&&attempt!=null&&id>0)updateEvidence();
    }
    private void refreshUi(){
        if(status!=null)status.setText(report+(inputFault==null?"":"\n"+inputFault)+(attempt!=null&&!holdReady?(holdUnavailable?"\nDịch vụ nền chưa được cấp; chỉ kiểm tra khi Javis đang hiển thị.":"\nĐang chờ dịch vụ giữ phiên nền."):""));
        if(connect!=null){
            connect.setEnabled(!closed&&!waiting&&!stopping&&attempt==null);
            connect.setText(attempt==null?"Kết nối & kiểm tra":"Phiên đang chạy");
        }
    }
    private void setReport(String msg){report=msg;refreshUi();}
    private void start(){
        if(closed||!visible||attempt!=null||waiting||stopping||owner==null)return;
        fault=null;inputFault=null;
        try{
            if(!Shizuku.pingBinder()){setReport("SHIZUKU_OFFLINE · Khởi động bằng Wireless Debugging.");return;}
            if(Shizuku.isPreV11()||Shizuku.getVersion()<13){setReport("SHIZUKU_OLD · Cần UserService v13+.");return;}
            if(Shizuku.getUid()!=2000){setReport("SHIZUKU_NOT_ADB · Chỉ chấp nhận UID 2000, không dùng root.");return;}
            if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
                if(Shizuku.shouldShowRequestPermissionRationale()){setReport("SHIZUKU_DENIED · Cấp quyền cho Javis Side D trong Shizuku.");return;}
                waiting=true;refreshUi();Shizuku.requestPermission(REQ);return;
            }
            final Attempt a=new Attempt();attempt=a;rendered=false;lastFrame=null;
            if(preview!=null)preview.setImageDrawable(null);
            frames=new ShizukuFrames(W,H,main,new ShizukuFrames.Sink(){
                public void frame(Bitmap bitmap){
                    if(!current(a)){bitmap.recycle();return;}
                    lastFrame=bitmap;rendered=true;
                    if(visible&&preview!=null)preview.setImageBitmap(bitmap);
                }
                public void failed(){if(current(a))fail("FRAME_READ_ERROR · Không đọc được bề mặt màn hình.");}
            });
            frames.visible(visible);
            holdToken=SystemClock.elapsedRealtimeNanos();
            if(holdToken==0)holdToken=1;
            holdReady=false;holdUnavailable=false;
            if(!ShizukuHoldService.start(app,holdToken))holdUnavailable=true;
            setReport("Đã cấp quyền ADB · Đang kết nối UserService…");
            Shizuku.bindUserService(args,a);
            main.postDelayed(()->{if(current(a)&&a.remote==null)fail("SERVICE_TIMEOUT · UserService chưa kết nối.");},10000);
        }catch(RuntimeException e){fail("SHIZUKU_API_ERROR · "+e.getClass().getSimpleName());}
    }
    private void create(Attempt a){
        if(!current(a)||a.remote==null||frames==null)return;
        final IBinder b=a.remote;final Surface s=frames.surface();
        new Thread(()->{
            Bundle result=null;String error=null;Parcel data=Parcel.obtain(),reply=Parcel.obtain();
            try{
                data.writeInterfaceToken(ShizukuDisplayService.DESCRIPTOR);data.writeTypedObject(s,0);
                data.writeStrongBinder(a.lease);data.writeInt(W);data.writeInt(H);data.writeInt(DPI);
                if(!b.transact(ShizukuDisplayService.CREATE,data,reply,0))throw new RemoteException();
                reply.readException();result=reply.readBundle();
            }catch(Exception e){error=e.getClass().getSimpleName();}
            finally{data.recycle();reply.recycle();}
            final Bundle r=result;final String err=error;
            main.post(()->{
                if(!current(a))return;
                if(r==null){fail("SERVICE_CREATE_ERROR · "+err);return;}
                String code=r.getString("code","UNKNOWN");id=r.getInt("id",-1);
                if(id<=0||!"DISPLAY_CREATED".equals(code)){fail(code+" · Android chưa cấp đủ quyền.");return;}
                launch(a,0);
            });
        },"side-shizuku-create").start();
    }
    private boolean valid(){
        Attempt a=attempt;if(a==null||closed||id<=0||a.remote==null||!a.remote.isBinderAlive())return false;
        try{DisplayManager dm=app.getSystemService(DisplayManager.class);Display d=dm==null?null:dm.getDisplay(id);
            return d!=null&&d.isValid()&&(d.getFlags()&ShizukuDisplayService.REQUIRED)==ShizukuDisplayService.REQUIRED;
        }catch(RuntimeException e){return false;}
    }
    private void launch(Attempt a,int tries){
        if(!current(a))return;
        if(!valid()){
            if(tries>=25){fail("DISPLAY_NOT_REGISTERED · Màn hình không hợp lệ.");return;}
            main.postDelayed(()->launch(a,tries+1),100);return;
        }
        // Do not initiate a third-party Activity after the user has hidden the UI.
        if(!visible||owner==null){fail("LAUNCH_PAUSED · Mở lại và kết nối để kiểm tra.");return;}
        try{
            if(!app.getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)){fail("SECONDARY_ACTIVITY_UNSUPPORTED");return;}
            Intent intent=Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ActivityManager am=owner.getSystemService(ActivityManager.class);
            if(am==null||!am.isActivityStartAllowedOnDisplay(owner,id,intent)){fail("APP_LAUNCH_DENIED · Android từ chối mở app.");return;}
            testId=id;owner.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
            setReport("Display #"+id+" · Đang xác nhận cửa sổ…");
            watch(a);
        }catch(RuntimeException e){fail("APP_LAUNCH_FAILED · "+e.getClass().getSimpleName());}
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
    private void updateEvidence(){
        if(!valid()){verified=false;return;}
        verified=visible&&targetVisible();
        if(!visible)setReport("Display #"+id+" · Đang giữ phiên · Tạm dừng cảm ứng.");
        else if(verified)setReport("Display #"+id+" · Đã xác nhận · Chạm thử (chưa hỗ trợ bàn phím/agent).");
        else if(rendered)setReport("Display #"+id+" · Có hình ảnh, chưa xác nhận Trợ năng · Tạm khóa cảm ứng.");
        else setReport("Display #"+id+" · Đang chờ hình ảnh và Trợ năng.");
    }
    private void watch(Attempt a){
        if(!current(a))return;
        if(!valid()){fail("DISPLAY_LOST · Màn hình phụ đã kết thúc.");return;}
        try{if(!Shizuku.pingBinder()||Shizuku.getUid()!=2000||Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
            fail("SHIZUKU_PERMISSION_LOST · Phiên đã dừng.");return;
        }}catch(RuntimeException e){fail("SHIZUKU_DISCONNECTED · Phiên đã dừng.");return;}
        updateEvidence();
        main.postDelayed(()->watch(a),750);
    }
    private void tap(float x,float y){
        if(!visible||!verified||preview==null||!targetVisible())return;
        try{
            AccessibilityService svc=host.inputService();if(svc==null)return;
            Path path=new Path();path.moveTo(Math.max(0,Math.min(W-1,x*W/preview.getWidth())),Math.max(0,Math.min(H-1,y*H/preview.getHeight())));
            GestureDescription gesture=new GestureDescription.Builder().setDisplayId(id).addStroke(new GestureDescription.StrokeDescription(path,0,60)).build();
            if(!svc.dispatchGesture(gesture,null,null)){inputFault="INPUT_DENIED · Android từ chối cảm ứng.";refreshUi();}
            else {inputFault=null;refreshUi();}
        }catch(RuntimeException e){inputFault="INPUT_DENIED · Không chuyển sang màn hình chính.";refreshUi();}
    }
    private void fail(String msg){
        if(closed||stopping)return;
        if(fault==null)fault=msg;setReport(fault);stop();
    }
    private void stop(){
        verified=false;testId=-1;id=-1;waiting=false;inputFault=null;
        Attempt a=attempt;attempt=null; // Fence callbacks from intentional teardown or previous connection.
        long oldHold=holdToken;holdToken=0;holdReady=false;
        if(oldHold!=0)ShizukuHoldService.stop(app);
        final ShizukuFrames oldFrames=frames;frames=null;
        lastFrame=null;rendered=false;if(preview!=null)preview.setImageDrawable(null);
        if(a!=null){
            stopping=true;refreshUi();
            new Thread(()->{
                if(a.remote!=null)releaseRemote(a.remote);
                try{Shizuku.unbindUserService(args,a,true);}catch(RuntimeException ignored){}
                if(oldFrames!=null)oldFrames.close();
                main.post(()->{stopping=false;if(closed)finishClose();else refreshUi();});
            },"side-shizuku-release").start();
        }else{
            if(oldFrames!=null)oldFrames.close();
            if(closed&&!stopping)finishClose();else refreshUi();
        }
    }
    private static void releaseRemote(IBinder b){
        Parcel data=Parcel.obtain(),reply=Parcel.obtain();
        try{data.writeInterfaceToken(ShizukuDisplayService.DESCRIPTOR);if(b.transact(ShizukuDisplayService.RELEASE,data,reply,0))reply.readException();}
        catch(Exception ignored){}finally{data.recycle();reply.recycle();}
    }
    private void close(){
        if(closed)return;closed=true;detachUi();
        try{Shizuku.removeRequestPermissionResultListener(permission);Shizuku.removeBinderDeadListener(died);}catch(RuntimeException ignored){}
        app.unregisterActivityLifecycleCallbacks(this);stop();
    }
    private void finishClose(){if(live==this){live=null;StandardDisplay.setShizukuGuard(false);}}
    @Override public void onActivityStarted(Activity a){if(a==owner&&dialog!=null&&dialog.isShowing())setVisible(true);}
    @Override public void onActivityStopped(Activity a){if(a==owner)setVisible(false);}
    @Override public void onActivityDestroyed(Activity a){if(a==owner)detachUi();}
    @Override public void onActivityCreated(Activity a,Bundle b){}
    @Override public void onActivityResumed(Activity a){}
    @Override public void onActivityPaused(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
}
