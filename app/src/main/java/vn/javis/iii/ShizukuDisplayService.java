package vn.javis.iii;

import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.view.Display;
import android.view.Surface;

/** Explicitly authorised ADB UserService. No command execution, settings edits or root fallback. */
public final class ShizukuDisplayService extends Binder {
    static final String DESCRIPTOR="vn.javis.iii.ShizukuDisplayService";
    static final int CREATE=IBinder.FIRST_CALL_TRANSACTION, RELEASE=CREATE+1, DESTROY=16777115;
    // AOSP display flags. The framework validates each flag against the *actual* shell permissions.
    // Never request secure capture, always-unlocked, mirroring, or a new independent display group.
    static final int FLAGS=ShizukuPolicy.FLAGS;
    static final int REQUIRED=ShizukuPolicy.REQUIRED;
    private final Context app;
    private final int callerUid;
    private VirtualDisplay display;
    private boolean retired;
    private Surface ownedSurface;
    private IBinder lease;
    private java.util.Timer expiry;
    private final IBinder.DeathRecipient dead=()->{synchronized(this){ release(); }};
    public ShizukuDisplayService(Context context){
        app=context;
        callerUid=context==null?-1:context.getApplicationInfo().uid;
        attachInterface(null,DESCRIPTOR);
    }
    @Override protected synchronized boolean onTransact(int code,Parcel data,Parcel reply,int flags) throws RemoteException {
        if(code==INTERFACE_TRANSACTION){reply.writeString(DESCRIPTOR);return true;}
        if(code!=CREATE && code!=RELEASE && code!=DESTROY)return super.onTransact(code,data,reply,flags);
        final int caller=Binder.getCallingUid();
        if(!ShizukuPolicy.allowedCaller(Process.myUid(),callerUid,caller,code==DESTROY))
            throw new SecurityException("Not authorised ADB display client");
        data.enforceInterface(DESCRIPTOR);
        final long identity=Binder.clearCallingIdentity();
        try {
            if(code==CREATE){
                Surface surface=data.readTypedObject(Surface.CREATOR);
                IBinder l=data.readStrongBinder();
                int w=data.readInt(),h=data.readInt(),dpi=data.readInt();
                data.enforceNoDataAvail();
                Bundle result=create(surface,l,w,h,dpi);
                reply.writeNoException();reply.writeBundle(result);return true;
            }
            release();
            if(reply!=null)reply.writeNoException();
            if(code==DESTROY)System.exit(0);
            return true;
        }finally{Binder.restoreCallingIdentity(identity);}
    }
    private Bundle create(Surface surface, IBinder client,int w,int h,int dpi){
        Bundle b=new Bundle();
        if(retired || display!=null || surface==null || !surface.isValid() || client==null || !ShizukuPolicy.validSize(w,h,dpi)){
            if(surface!=null)surface.release();b.putString("code","INVALID_REQUEST");return b;
        }
        ownedSurface=surface;
        try {
            if(app==null)throw new IllegalStateException();
            Context shell=app.createPackageContext("com.android.shell",0);
            if(shell.getApplicationInfo().uid!=Process.myUid()){
                b.putString("code","SHELL_CONTEXT_MISMATCH");release();return b;
            }
            if(shell.checkSelfPermission("android.permission.ADD_TRUSTED_DISPLAY")!=PackageManager.PERMISSION_GRANTED){
                b.putString("code","SHELL_NO_TRUSTED_PERMISSION");release();return b;
            }
            client.linkToDeath(dead,0);lease=client;
            DisplayManager manager=shell.getSystemService(DisplayManager.class);
            if(manager==null)throw new IllegalStateException();
            display=manager.createVirtualDisplay("JavisSideShizuku",w,h,dpi,surface,FLAGS);
            Display d=display==null?null:display.getDisplay();
            if(d==null || !d.isValid() || d.getDisplayId()<=0){b.putString("code","CREATE_FAILED");release();return b;}
            b.putInt("flags",d.getFlags());
            if(!ShizukuPolicy.hasRequired(d.getFlags())){
                b.putString("code","FOCUS_ISOLATION_UNVERIFIED");release();return b;
            }
            expiry=new java.util.Timer("side-shizuku-expiry",true);
            expiry.schedule(new java.util.TimerTask(){public void run(){synchronized(ShizukuDisplayService.this){release();}}},10*60*1000L);
            b.putInt("id",d.getDisplayId());b.putString("code","DISPLAY_CREATED");
            return b;
        }catch(SecurityException denied){b.putString("code","ANDROID_DENIED_DISPLAY");release();return b;}
        catch(Exception unavailable){b.putString("code","SHELL_CONTEXT_OR_DISPLAY_ERROR");release();return b;}
    }
    private void release(){
        retired=true;
        if(expiry!=null){expiry.cancel();expiry=null;}
        if(display!=null){try{display.release();}catch(RuntimeException ignored){}display=null;}
        if(ownedSurface!=null){try{ownedSurface.release();}catch(RuntimeException ignored){}ownedSurface=null;}
        if(lease!=null){try{lease.unlinkToDeath(dead,0);}catch(RuntimeException ignored){}lease=null;}
    }
}
