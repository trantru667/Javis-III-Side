package vn.javis.iii;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.net.Uri;
import android.provider.Settings;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONException;
import org.json.JSONObject;
import rikka.shizuku.Shizuku;

/** An explicitly started, bounded Shizuku session with a detachable manual preview. */
final class ShizukuDisplayPanel implements Application.ActivityLifecycleCallbacks {
    private static volatile ShizukuDisplayPanel live;
    private static volatile int testId=-1;
    private static volatile boolean testPassed;
    static void selfTestPressed(int id){if(isTestDisplay(id))testPassed=true;}
    static boolean active(){return live!=null;}
    static boolean isTestDisplay(int id){return id>0 && id==testId && active();}
    private static final int REQ=4214,DPI=280;
    private final Application app;
    private final FloatSession.Host host;
    private final ComponentName component;
    private final String name;
    private String chat;
    private final boolean agentRequested;
    private boolean agentConsent,manualTouch;
    private CompletableFuture<String> pendingTap;
    private CheckBox agentSwitch;
    private volatile ShizukuAgentSnapshot.Snapshot agentSnapshot;
    private volatile AgentRead reading;
    private long snapshotAt;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Shizuku.UserServiceArgs args;
    private final SharedPreferences profilePrefs;
    private SideDisplayProfile profile;
    private RadioGroup profileSelect;
    private Button permissionButton;
    private LaunchPromptPolicy.Permit promptPermit;
    private Activity owner;
    private java.lang.ref.WeakReference<Activity> launchOwner;
    private long observeUntil;
    private HyperOsLaunchPrompt.Observation lastMain,lastSecondary,seenMain,seenSecondary;
    private TextView locationStatus;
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
        final SideDisplayProfile geometry=profile;
        ShizukuLaunchActivity launcher;
        long launchUntil,refreshAt;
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
    static void show(Activity a,FloatSession.Host h,ComponentName c,String name){showInternal(a,h,c,name,false,FloatSession.currentChat());}
    static boolean showAgent(Activity a,FloatSession.Host h,ComponentName c,String name,String chat){
        if(a==null||h==null||chat==null||!chat.equals(FloatSession.currentChat())||!h.enabled()||!h.running()||!a.hasWindowFocus())return false;
        showInternal(a,h,c,name,true,chat);
        return live!=null&&live.agentRequested&&chat.equals(live.chat)&&live.component.equals(c);
    }
    static boolean checked(){return testPassed;}
    static ShizukuDisplayPanel session(){return live;}
    static void promote(String old,String id){ShizukuDisplayPanel p=live;if(p!=null&&old.equals(p.chat))p.chat=id;}
    static void disable(){ShizukuDisplayPanel p=live;if(p!=null)p.close();}
    private static void showInternal(Activity a,FloatSession.Host h,ComponentName c,String name,boolean agent,String chat){
        if(active()||(!agent&&h.running())||h.token()!=null){FloatSession.toast("Đóng phiên cũ trước khi thử Shizuku.");return;}
        if(!c.getPackageName().equals(a.getPackageName())&&!testPassed){
            FloatSession.toast("Hãy kiểm tra bằng Javis và chạm bộ đếm thành công trước.");return;
        }
        ShizukuDisplayPanel p=new ShizukuDisplayPanel(a,h,c,name,agent,chat);live=p;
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
        if(p.chat!=null&&!p.chat.equals(FloatSession.currentChat())){FloatSession.toast("Phiên thuộc cuộc trò chuyện khác.");return;}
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
    private ShizukuDisplayPanel(Activity a,FloatSession.Host h,ComponentName c,String name,boolean agent,String chat){
        app=a.getApplication();host=h;component=c;this.name=name;this.chat=chat;agentRequested=agent;
        profilePrefs=app.getSharedPreferences("javis_side_display_profiles",Context.MODE_PRIVATE);
        int orientation=-1;
        try{orientation=app.getPackageManager().getActivityInfo(c,0).screenOrientation;}catch(PackageManager.NameNotFoundException ignored){}
        profile=SideDisplayProfile.choose(profilePrefs.getString(c.flattenToString(),null),orientation);
        args=new Shizuku.UserServiceArgs(new ComponentName(a,ShizukuDisplayService.class))
            .tag("javis-side-display-d").processNameSuffix("side_display").daemon(false).version(2026123102);
    }
    private boolean current(Attempt a){return !closed&&!stopping&&attempt==a;}
    private void open(Activity a){
        if(closed||a.isFinishing()||a.isDestroyed())return;
        if(dialog!=null&&dialog.isShowing()&&owner==a){setVisible(true);return;}
        detachUi();
        owner=a;SideUi ui=new SideUi(a);
        LinearLayout box=new LinearLayout(ui.context());box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(ui.dp(22),ui.dp(20),ui.dp(22),ui.dp(16));
        LinearLayout header=new LinearLayout(ui.context());header.setOrientation(LinearLayout.HORIZONTAL);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=ui.label("Màn hình ảo · Shizuku",19,true);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton hide=ui.icon("Ẩn bảng",false);hide.setOnClickListener(v->hidePanel());
        ImageButton end=ui.icon("Đóng phiên",true);end.setOnClickListener(v->close());
        LinearLayout.LayoutParams hi=new LinearLayout.LayoutParams(ui.dp(44),ui.dp(44));hi.leftMargin=ui.dp(4);header.addView(hide,hi);
        LinearLayout.LayoutParams ei=new LinearLayout.LayoutParams(ui.dp(44),ui.dp(44));ei.leftMargin=ui.dp(6);header.addView(end,ei);
        box.addView(header);
        box.addView(ui.label(name+"  ·  Không root  /  ADB",13,false));
        profileSelect=new RadioGroup(ui.context());profileSelect.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton portrait=new RadioButton(ui.context());portrait.setId(1201);portrait.setText("Dọc · 720×1280");
        RadioButton landscape=new RadioButton(ui.context());landscape.setId(1202);landscape.setText("Ngang · 1280×720");
        for(RadioButton rb:new RadioButton[]{portrait,landscape}){
            rb.setTextSize(13);rb.setTextColor(ui.text);
            rb.setButtonTintList(android.content.res.ColorStateList.valueOf(ui.accent));
            profileSelect.addView(rb,new RadioGroup.LayoutParams(0,-2,1));
        }
        profileSelect.check(profile==SideDisplayProfile.LANDSCAPE?1202:1201);box.addView(profileSelect);
        profileSelect.setOnCheckedChangeListener((group,checked)->{
            if(attempt!=null||waiting||stopping)return;
            if(checked!=1201&&checked!=1202)return;
            profile=checked==1202?SideDisplayProfile.LANDSCAPE:SideDisplayProfile.PORTRAIT;
            profilePrefs.edit().putString(component.flattenToString(),profile.key).apply();
            updatePreviewSize(a,ui);
        });
        status=ui.label(report,14,false);status.setPadding(0,ui.dp(7),0,ui.dp(8));box.addView(status);
        locationStatus=ui.label("",12,false);locationStatus.setVisibility(View.GONE);box.addView(locationStatus);
        preview=new ImageView(ui.context());preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(ui.rounded(ui.inset,16,false));
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,ui.dp(100));lp.gravity=Gravity.CENTER_HORIZONTAL;
        box.addView(preview,lp);updatePreviewSize(a,ui);
        if(lastFrame!=null)preview.setImageBitmap(lastFrame);
        preview.setOnTouchListener(new View.OnTouchListener(){
            float downX,downY;boolean armed;
            final int slop=ViewConfiguration.get(a).getScaledTouchSlop();
            @Override public boolean onTouch(View v,MotionEvent event){
                int action=event.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){manualTouch=true;invalidateAgent();downX=event.getX();downY=event.getY();armed=event.getPointerCount()==1;}
                else if(action==MotionEvent.ACTION_MOVE){
                    if(event.getPointerCount()!=1||Math.abs(event.getX()-downX)>slop||Math.abs(event.getY()-downY)>slop)armed=false;
                }else if(action==MotionEvent.ACTION_UP){
                    manualTouch=false;
                    if(armed&&event.getPointerCount()==1&&Math.abs(event.getX()-downX)<=slop&&Math.abs(event.getY()-downY)<=slop)tap(event.getX(),event.getY());
                    armed=false;
                }else if(action==MotionEvent.ACTION_CANCEL){armed=false;manualTouch=false;}
                else if(action==MotionEvent.ACTION_POINTER_DOWN)armed=false;
                return true;
            }
        });
        if(!component.getPackageName().equals(app.getPackageName())){
            agentSwitch=new CheckBox(ui.context());agentSwitch.setText(GeminiRules.APP.equals(agentPackage())?
                "Cho Agent đọc và chạm trong Gemini, kể cả cửa sổ Gemini do ứng dụng Google hiển thị":
                "Cho Agent đọc nội dung và chạm trong ứng dụng này");
            agentSwitch.setTextColor(ui.text);agentSwitch.setButtonTintList(android.content.res.ColorStateList.valueOf(ui.accent));
            agentSwitch.setChecked(agentConsent);agentSwitch.setOnCheckedChangeListener((v,selected)->{
                agentConsent=selected;invalidateAgent();
            });box.addView(agentSwitch);
            if(agentRequested)box.addView(ui.label("Agent yêu cầu mở app này. Kết nối cho Agent sẽ giới hạn thao tác trong phiên và ứng dụng đã chọn.",12,false));
        }
        connect=ui.button("Kết nối & kiểm tra",true);connect.setOnClickListener(v->{
            if(attempt!=null){refreshWindows();updateEvidence();return;}
            if(agentRequested&&agentSwitch!=null)agentSwitch.setChecked(true);
            start();
        });
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,ui.dp(48));bp.topMargin=ui.dp(12);box.addView(connect,bp);
        permissionButton=ui.button("Quyền HyperOS",false);
        permissionButton.setOnClickListener(v->permissionOptions());
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,ui.dp(44));pp.topMargin=ui.dp(8);box.addView(permissionButton,pp);
        ScrollView scroll=new ScrollView(ui.context());scroll.setFillViewport(true);scroll.addView(box);
        final AlertDialog d=SideUi.builder(a).setView(scroll).create();dialog=d;
        d.setOnDismissListener(which->{if(dialog==d){
            if(attempt==null&&!waiting&&!stopping){close();}else detachUi();
        }});
        d.show();ui.style(d);setVisible(true);refreshUi();
    }
    private void updatePreviewSize(Activity a,SideUi ui){
        if(preview==null)return;
        boolean wide=profile==SideDisplayProfile.LANDSCAPE;
        int width=Math.max(ui.dp(120),Math.min(a.getResources().getDisplayMetrics().widthPixels-ui.dp(76),ui.dp(wide?560:285)));
        int height=Math.min((int)(width*(float)profile.height/profile.width),a.getResources().getDisplayMetrics().heightPixels*39/100);
        width=(int)(height*(float)profile.width/profile.height);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);lp.gravity=Gravity.CENTER_HORIZONTAL;
        preview.setLayoutParams(lp);
    }
    private void hidePanel(){if(attempt==null&&!waiting){close();return;}detachUi();}
    private void detachUi(){
        setVisible(false);AlertDialog old=dialog;dialog=null;preview=null;status=null;connect=null;profileSelect=null;permissionButton=null;agentSwitch=null;locationStatus=null;owner=null;
        if(old!=null){old.setOnDismissListener(null);try{old.dismiss();}catch(RuntimeException ignored){}}
    }
    private void setVisible(boolean value){
        visible=value;verified=false;if(!value){promptPermit=null;manualTouch=false;}
        if(frames!=null)frames.visible(value);
        if(value&&preview!=null&&lastFrame!=null)preview.setImageBitmap(lastFrame);
        if(value&&attempt!=null&&id>0)updateEvidence();
    }
    private void refreshUi(){
        if(status!=null)status.setText(report+(inputFault==null?"":"\n"+inputFault)+(attempt!=null&&!holdReady?(holdUnavailable?"\nDịch vụ nền chưa được cấp; chỉ kiểm tra khi Javis đang hiển thị.":"\nĐang chờ dịch vụ giữ phiên nền."):""));
        if(locationStatus!=null){
            String info=locationEvidence();
            locationStatus.setVisibility(info.isEmpty()?View.GONE:View.VISIBLE);
            locationStatus.setText(info);
        }
        if(profileSelect!=null){
            boolean enabled=attempt==null&&!waiting&&!stopping&&!closed;
            for(int i=0;i<profileSelect.getChildCount();i++)profileSelect.getChildAt(i).setEnabled(enabled);
        }
        if(connect!=null){
            boolean retry=attempt!=null&&attempt.launchUntil==0&&lastSecondary!=null&&lastSecondary.windows<=0;
            connect.setEnabled(!closed&&!waiting&&!stopping&&(attempt==null||retry));
            connect.setText(attempt==null?(agentRequested?"Kết nối cho Agent":"Kết nối & kiểm tra"):retry?"Đọc lại cửa sổ":"Phiên đang chạy");
        }
    }
    private void setReport(String msg){if(attempt==null||!msg.equals(report)){report=msg;refreshUi();}}
    private void start(){
        if(closed||!visible||attempt!=null||waiting||stopping||owner==null||chat==null||!chat.equals(FloatSession.currentChat()))return;
        fault=null;inputFault=null;promptPermit=null;clearObservation();
        try{
            if(!Shizuku.pingBinder()){setReport("SHIZUKU_OFFLINE · Khởi động bằng Wireless Debugging.");return;}
            if(Shizuku.isPreV11()||Shizuku.getVersion()<13){setReport("SHIZUKU_OLD · Cần UserService v13+.");return;}
            if(Shizuku.getUid()!=2000){setReport("SHIZUKU_NOT_ADB · Chỉ chấp nhận UID 2000, không dùng root.");return;}
            if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
                if(Shizuku.shouldShowRequestPermissionRationale()){setReport("SHIZUKU_DENIED · Cấp quyền cho Javis Side D trong Shizuku.");return;}
                waiting=true;refreshUi();Shizuku.requestPermission(REQ);return;
            }
            profilePrefs.edit().putString(component.flattenToString(),profile.key).apply();
            final Attempt a=new Attempt();attempt=a;rendered=false;lastFrame=null;
            if(preview!=null)preview.setImageDrawable(null);
            frames=new ShizukuFrames(a.geometry.width,a.geometry.height,main,new ShizukuFrames.Sink(){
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
                data.writeStrongBinder(a.lease);data.writeInt(a.geometry.width);data.writeInt(a.geometry.height);data.writeInt(DPI);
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
            boolean test=component.equals(new ComponentName(app,StandardDisplayTestActivity.class));
            Intent intent=test?Intent.makeMainActivity(component):new Intent(app,ShizukuLaunchActivity.class).putExtra("lease",holdToken);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ActivityManager am=owner.getSystemService(ActivityManager.class);
            if(am==null||!am.isActivityStartAllowedOnDisplay(owner,id,intent)){fail("APP_LAUNCH_DENIED · Android từ chối mở app.");return;}
            if(test)testId=id;
            else a.launchUntil=SystemClock.uptimeMillis()+6000L;
            a.refreshAt=SystemClock.uptimeMillis()+750L;
            owner.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
            setReport("Display #"+id+" · Đang xác nhận cửa sổ…");
            watch(a);
        }catch(RuntimeException e){fail("APP_LAUNCH_FAILED · "+e.getClass().getSimpleName());}
    }
    boolean attachLauncher(ShizukuLaunchActivity caller){
        Attempt a=attempt;
        if(a==null||!current(a)||a.launchUntil==0||a.launcher!=null||!valid()||holdToken==0||
                caller.getIntent().getLongExtra("lease",0)!=holdToken||caller.getDisplay()==null||caller.getDisplay().getDisplayId()!=id)return false;
        a.launcher=caller;
        return true;
    }
    private void launchTarget(Attempt a){
        if(!visible||owner==null||!host.enabled()||host.token()!=null||!testPassed||
                chat==null||!chat.equals(FloatSession.currentChat())||(agentRequested&&!agentConsent)){
            fail("LAUNCH_PAUSED · Phiên đã thay đổi. Chưa gửi yêu cầu mở ứng dụng.");return;
        }
        ShizukuLaunchActivity caller=a.launcher;
        if(SystemClock.uptimeMillis()>=a.launchUntil){
            fail(caller==null?"LAUNCHER_UNAVAILABLE · Chưa xác nhận cửa sổ Javis trên màn ảo.":
                "SHIZUKU_WINDOWS_UNAVAILABLE · Trợ năng chưa xác nhận Javis trên Display #"+id+". Chưa gửi lệnh mở "+name+".");return;
        }
        if(caller==null||!rendered||!geometryMatches()||!targetVisible(app.getPackageName()))return;
        if(caller.isFinishing()||caller.isDestroyed()||caller.getDisplay()==null||caller.getDisplay().getDisplayId()!=id){
            fail("LAUNCHER_UNAVAILABLE · Cửa sổ Javis đã đổi màn hình.");return;
        }
        // Consume before dispatch. Returning from an OEM prompt must never replay the launch.
        a.launchUntil=0;
        try{
            Intent intent=Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ActivityManager am=caller.getSystemService(ActivityManager.class);
            if(am==null||!am.isActivityStartAllowedOnDisplay(caller,id,intent)){fail("APP_LAUNCH_DENIED · Android từ chối mở app.");return;}
            if(owner.getDisplay()!=null&&owner.getDisplay().getDisplayId()==Display.DEFAULT_DISPLAY){
                launchOwner=new java.lang.ref.WeakReference<>(owner);
                observeUntil=SystemClock.uptimeMillis()+30000L;
            }
            caller.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
            a.refreshAt=SystemClock.uptimeMillis()+750L;
        }catch(RuntimeException e){fail("APP_LAUNCH_FAILED · "+e.getClass().getSimpleName());}
    }
    private void refreshWindows(){
        promptPermit=null;verified=false;invalidateAgent();inputFault=null;
        AccessibilityService svc=host.inputService();
        if(svc!=null)try{svc.clearCache();}catch(RuntimeException ignored){}
    }
    private void clearObservation(){
        observeUntil=0;launchOwner=null;lastMain=null;lastSecondary=null;seenMain=null;seenSecondary=null;
    }
    private void observeLaunch(boolean mapped){
        Activity foreground=launchOwner==null?null:launchOwner.get();
        AccessibilityService svc=host.inputService();
        if(foreground!=null&&!foreground.isDestroyed()&&!foreground.isFinishing()&&SystemClock.uptimeMillis()<observeUntil){
            lastMain=HyperOsLaunchPrompt.observe(app,svc,Display.DEFAULT_DISPLAY,name,null);
            if(seenMain==null&&lastMain.matched())seenMain=lastMain;
        }else lastMain=null;
        lastSecondary=HyperOsLaunchPrompt.observe(app,svc,id,name,mapped?profile:null);
        if(seenSecondary==null&&lastSecondary.matched())seenSecondary=lastSecondary;
    }
    private String locationEvidence(){
        if(lastSecondary==null||verified||id<=0)return "";
        if(lastMain==null)return lastSecondary.description();
        String result=seenMain!=null&&seenSecondary!=null?"Đã thấy câu hỏi trên cả hai màn":
            seenMain!=null?"Đã thấy popup trên màn chính":seenSecondary!=null?"Đã thấy popup trên màn ảo":"Chưa định vị được popup qua Trợ năng";
        return result+"\n"+lastMain.description()+"\n"+lastSecondary.description();
    }
    private boolean targetVisible(){return targetVisible(agentPackage());}
    private boolean targetVisible(String expected){
        if(!valid())return false;
        try{
            AccessibilityService svc=host.inputService();if(svc==null)return false;
            List<AccessibilityWindowInfo> windows=svc.getWindowsOnAllDisplays().get(id);
            if(windows==null)return false;
            for(AccessibilityWindowInfo win:windows){
                if(win.getDisplayId()!=id||win.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION)continue;
                AccessibilityNodeInfo root=win.getRoot();
                return ShizukuAgentSnapshot.matchesTarget(expected,id,win,root);
            }
        }catch(RuntimeException ignored){}
        return false;
    }
    private boolean geometryMatches(){
        if(!valid())return false;
        try{
            DisplayManager dm=app.getSystemService(DisplayManager.class);
            Display d=dm==null?null:dm.getDisplay(id);
            if(d==null)return false;
            Point size=new Point();d.getRealSize(size);
            return profile.matchesLogical(size.x,size.y,d.getRotation());
        }catch(RuntimeException e){return false;}
    }
    private HyperOsLaunchPrompt prompt(){
        if(!visible||!geometryMatches())return null;
        return HyperOsLaunchPrompt.observe(app,host.inputService(),id,name,profile).actionable();
    }
    private boolean targetAt(AccessibilityService svc,float x,float y,ShizukuAgentSnapshot.Node selected){
        try{
            List<AccessibilityWindowInfo> ws=svc.getWindowsOnAllDisplays().get(id);if(ws==null)return false;
            AccessibilityWindowInfo top=null;
            for(AccessibilityWindowInfo w:ws){
                if(w.getDisplayId()!=id)continue;
                Rect r=new Rect();w.getBoundsInScreen(r);
                if(r.contains((int)x,(int)y)&&(top==null||w.getLayer()>top.getLayer()))top=w;
            }
            if(top==null||top.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION||(selected!=null&&top.getId()!=selected.window))return false;
            AccessibilityNodeInfo root=top.getRoot();
            return ShizukuAgentSnapshot.matchesTarget(agentPackage(),id,top,root)&&
                (selected==null||selected.host.contentEquals(root.getPackageName()));
        }catch(RuntimeException e){return false;}
    }
    private void permissionOptions(){
        if(closed||owner==null||!visible)return;
        if(lastMain!=null&&lastMain.matched()&&SystemClock.uptimeMillis()<observeUntil){
            detachUi();return;
        }
        HyperOsLaunchPrompt p=prompt();
        if(p!=null&&(inputFault==null||!inputFault.startsWith("HYPEROS_INPUT_DENIED"))){
            // This button only arms the next physical tap; it never chooses a permission action.
            verified=false;
            promptPermit=new LaunchPromptPolicy.Permit(p.display,p.window,p.packageName,SystemClock.uptimeMillis());
            inputFault=null;updateEvidence();return;
        }
        promptPermit=null;
        final Activity a=owner;
        SideUi.builder(a).setTitle("Quyền HyperOS · Tự xử lý")
            .setMessage("Nếu HyperOS hỏi ở màn chính, hãy ẩn bảng để chạm trực tiếp, không cần về Home. Bạn cũng có thể mở Cài đặt để tự quản lý quyền khởi chạy liên kết.")
            .setPositiveButton("Quyền Javis",(d,w)->openPermissionSettings(a,app.getPackageName()))
            .setNeutralButton("Quyền app đích",(d,w)->openPermissionSettings(a,component.getPackageName()))
            .setNegativeButton("Xem màn chính",(d,w)->detachUi()).show();
    }
    private void openPermissionSettings(Activity a,String pkg){
        if(closed||owner!=a||a.isDestroyed())return;
        try{
            Intent intent=pkg==null?new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS):
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg));
            // This is an explicit user-selected official Settings handoff, not a target-app fallback.
            a.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY).toBundle());
        }catch(RuntimeException e){inputFault="SETTINGS_UNAVAILABLE · Mở Cài đặt → Ứng dụng → Quyền.";refreshUi();}
    }
    private void updateEvidence(){
        if(!valid()){verified=false;return;}
        boolean mapped=visible&&geometryMatches();
        String previous=locationEvidence();
        observeLaunch(mapped);
        if(!visible)return;
        boolean primaryPrompt=lastMain!=null&&lastMain.matched()&&SystemClock.uptimeMillis()<observeUntil;
        HyperOsLaunchPrompt p=mapped&&!primaryPrompt?lastSecondary.actionable():null;
        verified=mapped&&!primaryPrompt&&!lastSecondary.matched()&&lastSecondary.windows>0&&targetVisible();
        if(p==null||promptPermit!=null&&!promptPermit.matches(p.display,p.window,p.packageName,SystemClock.uptimeMillis()))promptPermit=null;
        if(permissionButton!=null)permissionButton.setText(primaryPrompt?"Xem popup màn chính":p==null||(inputFault!=null&&inputFault.startsWith("HYPEROS_INPUT_DENIED"))?"Quyền HyperOS":promptPermit==null?"Xử lý popup quyền":"Đã mở 1 lần chạm");
        if(primaryPrompt)setReport("Display #"+id+" · Popup quyền trên màn chính. Ẩn bảng và tự chọn, không cần về Home.");
        else if(!mapped)setReport("Display #"+id+" · Kích thước/hướng thực tế khác preset · Đóng phiên, chọn lại dọc/ngang.");
        else if(attempt.launchUntil>0)setReport("Display #"+id+" · Đang xác nhận cửa sổ Javis trước khi mở "+name+".");
        else if(p!=null)setReport("Display #"+id+" · HyperOS chờ bạn chọn. "+(promptPermit==null?"Bấm Xử lý popup quyền.":"Chạm trực tiếp một nút trong 20 giây."));
        else if(lastSecondary.matched())setReport("HyperOS đang hỏi quyền. Chưa xác nhận được vị trí nút, cảm ứng đang khóa.");
        else if(verified)setReport("Display #"+id+" · "+profile.width+"×"+profile.height+" · Đã xác nhận · Chạm thử (Agent nếu đã cho phép; chưa có bàn phím).");
        else if(lastSecondary.windows==-1)setReport("Bật Trợ năng của đúng bản Javis này, sau đó bấm Đọc lại cửa sổ.");
        else if(rendered&&lastSecondary.windows<=0)setReport("Có hình nhưng thiếu cửa sổ màn ảo. Bấm Đọc lại cửa sổ. Không gửi lại lệnh mở.");
        else if(rendered)setReport("Display #"+id+" · Có hình ảnh, chưa xác nhận Trợ năng · Tạm khóa cảm ứng. Nếu có popup, mở Quyền HyperOS.");
        else setReport("Display #"+id+" · Đang chờ hình ảnh và Trợ năng.");
        if(!previous.equals(locationEvidence()))refreshUi();
    }
    private void watch(Attempt a){
        if(!current(a))return;
        if(!valid()){fail("DISPLAY_LOST · Màn hình phụ đã kết thúc.");return;}
        try{if(!Shizuku.pingBinder()||Shizuku.getUid()!=2000||Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
            fail("SHIZUKU_PERMISSION_LOST · Phiên đã dừng.");return;
        }}catch(RuntimeException e){fail("SHIZUKU_DISCONNECTED · Phiên đã dừng.");return;}
        if(a.refreshAt>0&&rendered&&SystemClock.uptimeMillis()>=a.refreshAt){
            a.refreshAt=0;
            if(lastSecondary==null||lastSecondary.windows<=0)refreshWindows();
        }
        if(a.launchUntil>0)launchTarget(a);
        if(!current(a))return;
        if(visible||SystemClock.uptimeMillis()<observeUntil)updateEvidence();
        main.postDelayed(()->watch(a),a.launchUntil>0||SystemClock.uptimeMillis()<observeUntil?350:750);
    }
    private void tap(float x,float y){
        if(!visible||preview==null||pendingTap!=null||!geometryMatches())return;
        invalidateAgent();
        if(lastMain!=null&&lastMain.matched()&&SystemClock.uptimeMillis()<observeUntil)return;
        float[] point=profile.map(x,y,preview.getWidth(),preview.getHeight());
        if(point==null)return;
        try{
            AccessibilityService svc=host.inputService();if(svc==null)return;
            HyperOsLaunchPrompt p=prompt();
            if(p!=null){
                LaunchPromptPolicy.Permit permit=promptPermit;
                if(permit==null||!permit.matches(p.display,p.window,p.packageName,SystemClock.uptimeMillis())||!p.hits(svc,point[0],point[1])){
                    inputFault="POPUP_NOT_ARMED · Dùng nút Xử lý popup quyền rồi chạm một lựa chọn.";refreshUi();return;
                }
                // Consume one explicitly armed physical tap. No programmatic selection or auto grant.
                promptPermit=null;
            }else{
                promptPermit=null;
                if(!verified||!targetVisible()||!targetAt(svc,point[0],point[1],null)){
                    inputFault="INPUT_NOT_CONFIRMED · Chưa xác nhận cửa sổ tại điểm chạm.";refreshUi();return;
                }
            }
            Path path=new Path();path.moveTo(point[0],point[1]);
            GestureDescription gesture=new GestureDescription.Builder().setDisplayId(id).addStroke(new GestureDescription.StrokeDescription(path,0,60)).build();
            final Attempt a=attempt;final int clicked=id;final boolean popup=p!=null;
            final String denied=popup?"HYPEROS_INPUT_DENIED · Bấm Quyền HyperOS để mở trang cài đặt.":"INPUT_DENIED · Android từ chối cảm ứng.";
            if(!svc.dispatchGesture(gesture,new AccessibilityService.GestureResultCallback(){
                @Override public void onCancelled(GestureDescription gesture){
                    if(current(a)&&id==clicked){inputFault=denied;refreshUi();}
                }
            },main)){inputFault=denied;refreshUi();}
            else {inputFault=null;refreshUi();}
        }catch(RuntimeException e){inputFault="INPUT_DENIED · Không chuyển sang màn hình chính.";refreshUi();}
    }
    String agentChat(){return chat;}
    String agentPackage(){return component.getPackageName();}
    boolean agentPending(){return !closed&&fault==null&&(attempt!=null||waiting||dialog!=null);}
    int agentLaunchDisplay(){return agentConsent&&attempt!=null&&!closed&&id>0?id:-1;}
    String launchIssue(){
        if(fault!=null&&fault.startsWith("SHIZUKU_WINDOWS_UNAVAILABLE"))return "SHIZUKU_WINDOWS_UNAVAILABLE";
        if(agentLaunchDisplay()<=0)return null;
        if((lastMain!=null&&lastMain.matched()&&SystemClock.uptimeMillis()<observeUntil)||
                (lastSecondary!=null&&lastSecondary.matched()))return "SHIZUKU_USER_ACTION_REQUIRED";
        return lastSecondary!=null&&lastSecondary.windows<=0?"SHIZUKU_WINDOWS_UNAVAILABLE":null;
    }
    private void invalidateAgent(){agentSnapshot=null;reading=null;}
    Long agentGeneration(Object tools){
        ShizukuAgentSnapshot.Snapshot s=agentSnapshot;
        return s==null?null:s.generationFor(tools);
    }
    void releaseAgent(Object tools){
        main.post(()->{
            if((agentSnapshot!=null&&agentSnapshot.owns(tools))||(reading!=null&&reading.tools==tools))invalidateAgent();
        });
    }
    private boolean agentReady(String who){
        if(who==null||!who.equals(chat)||!who.equals(FloatSession.currentChat())||!agentConsent||closed||manualTouch||pendingTap!=null||!holdReady||!rendered||
                (lastMain!=null&&lastMain.matched()&&SystemClock.uptimeMillis()<observeUntil)||
                (lastSecondary!=null&&lastSecondary.matched())||
                !host.enabled()||host.token()!=null||!geometryMatches()||!targetVisible())return false;
        try{return Shizuku.pingBinder()&&Shizuku.getUid()==2000&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}
        catch(RuntimeException denied){return false;}
    }
    JSONObject agentStatus(String who){
        if(!agentReady(who))return null;
        try{return new JSONObject().put("ok",true).put("canvas","virtual").put("backend","shizuku_adb").put("main_fallback",false)
            .put("display_id",id).put("launch_status","window_observed").put("app_name",name).put("package_name",agentPackage())
            .put("width",profile.width).put("height",profile.height);}
        catch(JSONException e){return null;}
    }
    AgentRead beginRead(Object tools,String who,String tool,JSONObject args,Long generation,AtomicBoolean cancelled){
        ShizukuAgentSnapshot.Node selected=null;
        if(!"observe_screen".equals(tool)){
            ShizukuAgentSnapshot.Snapshot previous=agentSnapshot;
            if(previous==null||!previous.owns(tools))return null;
            invalidateAgent();
            if(!java.util.Objects.equals(previous.generationFor(tools),generation)||SystemClock.uptimeMillis()-snapshotAt>20000)return null;
            selected=previous.select(tool,args,profile.width,profile.height);
            if(selected==null)return null;
        }else invalidateAgent();
        if(cancelled.get()||!agentReady(who))return null;
        AgentRead request=new AgentRead(tools,who,generation,cancelled,selected);
        reading=request;
        main.postAtTime(()->{if(reading==request)reading=null;},request.deadline);
        return request;
    }

    // Scan on the existing Agent worker. Only the matching request can publish or dispatch on main.
    final class AgentRead {
        final Object tools;
        final String who;
        final Long generation;
        final AtomicBoolean cancelled;
        final ShizukuAgentSnapshot.Node selected;
        final AccessibilityService svc=host.inputService();
        final Attempt source=attempt;
        final int display=id;
        final long deadline=SystemClock.uptimeMillis()+3000;
        AgentRead(Object tools,String who,Long generation,AtomicBoolean cancelled,ShizukuAgentSnapshot.Node selected){
            this.tools=tools;this.who=who;this.generation=generation;this.cancelled=cancelled;this.selected=selected;
        }
        private boolean valid(){
            return reading==this&&!cancelled.get()&&!Thread.currentThread().isInterrupted()&&
                SystemClock.uptimeMillis()<deadline&&who.equals(FloatSession.currentChat());
        }
        ShizukuAgentSnapshot.Snapshot scan(){
            return ShizukuAgentSnapshot.read(svc,display,agentPackage(),source.geometry.width,source.geometry.height,this::valid);
        }
        private boolean finish(){
            if(!valid())return false;
            reading=null;
            return current(source)&&display==id&&svc==host.inputService();
        }
        JSONObject observe(ShizukuAgentSnapshot.Snapshot observed) throws JSONException {
            if(!finish()||observed==null)return null;
            JSONObject info=agentStatus(who);
            if(info==null||cancelled.get()||SystemClock.uptimeMillis()>=deadline)return null;
            observed.publish(info,tools,generation);
            snapshotAt=SystemClock.uptimeMillis();agentSnapshot=observed;
            return info;
        }
        boolean tap(ShizukuAgentSnapshot.Snapshot fresh,CompletableFuture<String> outcome){
            if(!finish()||fresh==null||!fresh.same(selected)||!agentReady(who)||!targetAt(svc,selected.x(),selected.y(),selected))return false;
            if(cancelled.get()||outcome.isDone()||SystemClock.uptimeMillis()>=deadline||SystemClock.uptimeMillis()-snapshotAt>20000)return false;
            final int clicked=id;
            Path path=new Path();path.moveTo(selected.x(),selected.y());
            GestureDescription gesture=new GestureDescription.Builder().setDisplayId(clicked)
                .addStroke(new GestureDescription.StrokeDescription(path,0,60)).build();
            pendingTap=outcome;
            try{
                boolean sent=svc.dispatchGesture(gesture,new AccessibilityService.GestureResultCallback(){
                    @Override public void onCompleted(GestureDescription g){
                        finishTap(outcome,current(source)&&id==clicked&&!cancelled.get()?"completed":"cancelled");
                    }
                    @Override public void onCancelled(GestureDescription g){finishTap(outcome,"cancelled");}
                },main);
                if(!sent)finishTap(outcome,"denied");
                else main.postDelayed(()->finishTap(outcome,"timeout"),2000);
                return true;
            }catch(RuntimeException e){finishTap(outcome,"denied");return false;}
        }
    }
    private void finishTap(CompletableFuture<String> outcome,String result){
        if(pendingTap!=outcome)return;
        pendingTap=null;outcome.complete(result);
    }
    private void fail(String msg){
        if(closed||stopping)return;
        if(fault==null)fault=msg;setReport(fault);stop();
    }
    private void stop(){
        if(pendingTap!=null)finishTap(pendingTap,"cancelled");
        if(agentSwitch!=null)agentSwitch.setChecked(false);
        verified=false;agentConsent=false;invalidateAgent();clearObservation();testId=-1;id=-1;waiting=false;inputFault=null;promptPermit=null;
        Attempt a=attempt;attempt=null; // Fence callbacks from intentional teardown or previous connection.
        if(a!=null&&a.launcher!=null&&!a.launcher.isDestroyed())a.launcher.finish();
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
    @Override public void onActivityStopped(Activity a){if(a==owner)setVisible(false);if(launchOwner!=null&&a==launchOwner.get()){observeUntil=0;lastMain=null;}}
    @Override public void onActivityDestroyed(Activity a){if(a==owner)detachUi();}
    @Override public void onActivityCreated(Activity a,Bundle b){}
    @Override public void onActivityResumed(Activity a){}
    @Override public void onActivityPaused(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
}
