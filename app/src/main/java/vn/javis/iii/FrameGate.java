package vn.javis.iii;

import android.content.Context;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Same ImageReader worker as 4.2.5. No polling when the surface stops producing frames. */
public final class FrameGate implements ImageReader.OnImageAvailableListener,Runnable {
    public interface Sink {void render(ImageReader r,Image im);}
    private static volatile FrameGate current;
    private static volatile boolean open;
    private static volatile long inputAt=-10000;
    private final ImageReader reader;
    private final Handler handler;
    private final Sink sink;
    private final PowerManager power;
    private boolean screenOn=true,saver,queued;
    private long checked=-10000,last=-1;
    private volatile Image pending;
    private volatile boolean disposed,delivering;
    private final Runnable wake=()->{ if(pending!=null) run(); };
    private FrameGate(ImageReader r,Handler h,Sink s) {
        reader=r;handler=h;sink=s;
        Context app=FloatSession.app;
        power=app==null?null:app.getSystemService(PowerManager.class);
    }
    public static synchronized void attach(ImageReader reader,Sink sink,Handler handler) {
        if(current!=null) current.dispose();
        current=new FrameGate(reader,handler,sink);
        reader.setOnImageAvailableListener(current,handler);
    }
    public static synchronized void detach(ImageReader reader) {
        FrameGate g=current;
        if(g!=null && g.reader==reader) {
            current=null;open=false;inputAt=-10000;
            g.dispose();
        }
    }
    private void dispose() {
        disposed=true;
        handler.removeCallbacks(this);handler.removeCallbacks(wake);
        handler.post(()->{ Image old=pending;pending=null;close(old); });
    }
    private static void close(Image image) {
        if(image!=null) try {image.close();} catch(RuntimeException ignored) {}
    }
    public static void expand(boolean show) {open=show;if(show) input();}
    static void input() {
        long now=SystemClock.uptimeMillis(), previous=inputAt;
        inputAt=now;open=true;
        if(now-previous>=120) wakePending();
    }
    static long activePreview(long original) {
        return open && SystemClock.uptimeMillis()-inputAt<800 ? 16L : original;
    }
    static void wakePending() {
        FrameGate g=current;
        if(g!=null && g.pending!=null && !g.disposed) {
            g.handler.removeCallbacks(g.wake);
            g.handler.post(g.wake);
        }
    }
    // Outside the controller lock. Never block the UI or the capture worker.
    public static void beforeCapture() {
        FrameGate g=current;
        if(g==null || g.disposed || (g.pending==null && !g.delivering)) return;
        if(Looper.myLooper()==g.handler.getLooper()) {g.wake.run();return;}
        if(Looper.myLooper()==Looper.getMainLooper()) {wakePending();return;}
        CountDownLatch done=new CountDownLatch(1);
        if(g.handler.post(()->{try {g.wake.run();} finally {done.countDown();}})) {
            try {done.await(80,TimeUnit.MILLISECONDS);}
            catch(InterruptedException e) {Thread.currentThread().interrupt();}
        }
    }
    private int interval(long now) {
        if(!FloatSession.resting()) return 0;
        if(power!=null && now-checked>=1000) {
            checked=now;
            try {screenOn=power.isInteractive();saver=power.isPowerSaveMode();}
            catch(RuntimeException ignored) {screenOn=true;saver=false;}
        }
        return FramePacing.interval(true,open,screenOn,saver,now-inputAt);
    }
    // A single retained frame leaves two slots for acquireLatestImage (depth 3).
    @Override public void onImageAvailable(ImageReader r) {
        if(disposed || r!=reader) return;
        Image image;
        try {image=r.acquireLatestImage();} catch(RuntimeException closed) {return;}
        if(image==null) return;
        if(disposed) {close(image);return;}
        Image old=pending;pending=image;close(old);
        long now=SystemClock.uptimeMillis();
        long delay=FramePacing.delay(now,last,interval(now));
        if(delay==0) run();
        else if(!queued) {
            queued=handler.postAtTime(this,now+delay);
            if(!queued) run();
        }
    }
    @Override public void run() {
        if(queued) {handler.removeCallbacks(this);queued=false;}
        Image image=pending;
        if(image==null) return;
        delivering=true;pending=null;
        try {
            if(disposed || current!=this) {close(image);return;}
            last=SystemClock.uptimeMillis();
            sink.render(reader,image); // closes in controller finally
        } finally {delivering=false;}
    }
}
