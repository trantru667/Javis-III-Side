package vn.javis.iii;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.IBinder;

/** User-visible, foreground, bounded trial; closing it never opens another screen. */
public final class ShizukuHoldService extends Service {
    static final String START="vn.javis.iii.side.d.HOLD_SHIZUKU", STOP="vn.javis.iii.side.d.STOP_SHIZUKU";
    private static final String CHANNEL="javis_display_trial";
    private static final int NOTIFICATION_ID=4211;
    private long token;
    static boolean start(Context c,long token){
        try{
            c.startForegroundService(new Intent(c,ShizukuHoldService.class).setAction(START).putExtra("token",token));
            return true;
        }catch(RuntimeException denied){return false;}
    }
    static void stop(Context c){try{c.stopService(new Intent(c,ShizukuHoldService.class));}catch(RuntimeException ignored){}}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null){stopSelf();return START_NOT_STICKY;}
        long t=intent.getLongExtra("token",0);
        if(STOP.equals(intent.getAction())){
            if(t!=0&&t==token){ShizukuDisplayPanel.notificationClose(t);stopSelf();}
            return START_NOT_STICKY;
        }
        if(!START.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        token=t;
        try{
            NotificationManager manager=getSystemService(NotificationManager.class);
            if(manager==null)throw new IllegalStateException();
            manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Phiên màn hình ảo Javis",NotificationManager.IMPORTANCE_LOW));
            Intent open=getPackageManager().getLaunchIntentForPackage(getPackageName());
            PendingIntent back=open==null?null:PendingIntent.getActivity(this,4211,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            PendingIntent end=PendingIntent.getService(this,4212,new Intent(this,ShizukuHoldService.class).setAction(STOP).putExtra("token",token),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification notification=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Javis Side · màn hình ảo Shizuku").setContentText("Phiên thử đang giữ. Chạm để mở Javis; đóng phiên khi xong.")
                .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(back)
                .addAction(new Notification.Action.Builder(null,"Đóng phiên",end).build()).build();
            startForeground(NOTIFICATION_ID,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            if(ShizukuDisplayPanel.wantsHold(token))ShizukuDisplayPanel.holdResult(token,true);
            else {token=0;stopSelf();}
        }catch(RuntimeException denied){ShizukuDisplayPanel.holdResult(token,false);token=0;stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onDestroy(){long t=token;token=0;super.onDestroy();if(t!=0)ShizukuDisplayPanel.holdLost(t);}
    @Override public IBinder onBind(Intent intent){return null;}
}
