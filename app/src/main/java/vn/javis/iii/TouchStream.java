package vn.javis.iii;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;

/** One manual finger on the existing virtual canvas. State and callbacks on main. */
public final class TouchStream {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static TouchStream owner;
    private final FloatSession.Host host;
    private final Object token;
    private final AccessibilityService service;
    private final long generation,handle;
    private final int id,w,h,bw,bh;
    private float x,y,tx,ty;
    private boolean accepted,busy,ending,stopped,disabled,fallbackRequested;
    private GestureDescription.StrokeDescription previous;
    private final Runnable hold=()->pump(), expiry=()->cancel(), watchdog=()->stop(false);

    private TouchStream(FloatSession.Host hst,Object token,int id,int w,int h,long size,long point,boolean manual) {
        this.host=hst;this.token=token;this.id=id;this.w=w;this.h=h;
        service=hst.inputService();generation=hst.inputGeneration();
        handle=ScreenLink.down(id);
        disabled=!manual || service==null;
        bw=(int)(size>>>32);bh=(int)size;
        target(point);x=tx;y=ty;
    }
    public static TouchStream begin(int id,int w,int h,long size,long point,boolean manual) {
        FrameGate.input();
        if(id<=0 || w<2 || h<2 || (int)(size>>>32)<1 || (int)size<1 ||
                Looper.myLooper()!=Looper.getMainLooper()) return null;
        FloatSession.Host host=FloatSession.touchHost();
        if(host==null) return null;
        Object token;
        synchronized(host.lock()) {
            token=host.token();
            if(token==null || host.id()!=id) return null;
        }
        if(owner!=null) owner.cancel();
        TouchStream t=new TouchStream(host,token,id,w,h,size,point,manual);
        owner=t;
        if(!t.disabled) MAIN.postDelayed(t.hold,90);
        MAIN.postDelayed(t.expiry,12000);
        return t;
    }
    private static float map(float v,int extent,int pixels) {
        return Float.isFinite(v)?Math.round(Math.max(0f,Math.min(1f,v/extent))*(pixels-1)):0;
    }
    private void target(long point) {
        tx=map(Float.intBitsToFloat((int)(point>>>32)),bw,w);
        ty=map(Float.intBitsToFloat((int)point),bh,h);
    }
    private boolean valid() {
        if(!StandardDisplay.manualAllowed(id,service) || owner!=this || service!=host.inputService() || generation!=host.inputGeneration()) return false;
        synchronized(host.lock()) {return token==host.token() && host.id()==id;}
    }
    public void move(long point) {
        if(stopped || ending) return;
        MAIN.removeCallbacks(hold);
        target(point);FrameGate.input();
        if(tx!=x || ty!=y) pump();
    }
    // Only fall through to the old gesture path if no segment was ever accepted.
    public boolean finish(long point,boolean dragged) {
        FrameGate.input();
        if(stopped || ending) return true;
        if(!valid()) {stop(false);return true;}
        if(disabled) {stop(true);return StandardDisplay.guarded();}
        MAIN.removeCallbacks(hold);
        if(dragged || !accepted) target(point);
        ending=true;
        pump();
        return StandardDisplay.guarded() || !fallbackRequested;
    }
    public void cancel() {
        if(stopped || ending) return;
        if(!accepted) {stop(false);return;}
        ending=true;
        tx=x;ty=y;
        pump();
    }
    private void stop(boolean fallback) {
        stopped=true;
        fallbackRequested=fallback;
        MAIN.removeCallbacks(hold);MAIN.removeCallbacks(expiry);MAIN.removeCallbacks(watchdog);
        if(owner==this) owner=null;
        ScreenLink.end(handle,fallback);
    }
    // At most one dispatch in progress. Pending moves overwrite their predecessor.
    private void pump() {
        if(busy || stopped || disabled) return;
        if(!valid()) {stop(false);return;}
        final float nx=tx,ny=ty;
        final boolean last=ending;
        try {
            Path path=new Path();
            path.moveTo(x,y);path.lineTo(nx,ny);
            long duration=previous==null && last?(nx==x && ny==y?24L:70L):16L;
            GestureDescription.StrokeDescription stroke=previous==null
                ?new GestureDescription.StrokeDescription(path,0L,duration,!last)
                :previous.continueStroke(path,0L,duration,!last);
            GestureDescription desc=new GestureDescription.Builder().setDisplayId(id).addStroke(stroke).build();
            busy=true;
            boolean sent=service.dispatchGesture(desc,new AccessibilityService.GestureResultCallback() {
                @Override public void onCompleted(GestureDescription ignored) {
                    MAIN.removeCallbacks(watchdog);
                    if(stopped) return;
                    busy=false;
                    if(last) {stop(false);return;}
                    if(ending || x!=tx || y!=ty) pump();
                }
                @Override public void onCancelled(GestureDescription ignored) {stop(false);}
            },MAIN);
            if(sent) {
                accepted=true;previous=stroke;x=nx;y=ny;
                MAIN.postDelayed(watchdog,1200);
            } else fail();
        } catch(RuntimeException unavailable) {fail();}
    }
    private void fail() {
        busy=false;
        if(accepted || ending) stop(!accepted);
        else {MAIN.removeCallbacks(hold);disabled=true;}
    }
}
