package vn.javis.iii;

import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

/** The display owns this ImageReader surface, not any Activity or preview widget. */
final class ShizukuFrames implements AutoCloseable {
    interface Sink { void frame(Bitmap bitmap); void failed(); }
    final int width,height;
    private final HandlerThread worker=new HandlerThread("javis-side-frame");
    private final Handler main;
    private final ImageReader reader;
    private final Sink sink;
    private final AtomicBoolean pending=new AtomicBoolean(), closed=new AtomicBoolean();
    private final ByteBuffer packed;
    private long last;
    private int readErrors;
    private volatile boolean visible=true;
    ShizukuFrames(int w,int h,Handler main,Sink sink){
        width=w;height=h;this.main=main;this.sink=sink;
        packed=ByteBuffer.allocateDirect(w*h*4);
        reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,3);
        worker.start();
        reader.setOnImageAvailableListener(this::available,new Handler(worker.getLooper()));
    }
    Surface surface(){return reader.getSurface();}
    void visible(boolean v){visible=v;}
    private void available(ImageReader source){
        if(closed.get())return;
        try(Image image=source.acquireLatestImage()){
            if(image==null||closed.get())return;
            // Always drain. Hidden preview keeps the most recent sampled image, but no UI writes.
            long now=SystemClock.uptimeMillis();
            if(now-last<(visible?100:1000)||!pending.compareAndSet(false,true))return;
            last=now;
            Bitmap scaled=null;Bitmap full=null;
            try {
                Image.Plane plane=image.getPlanes()[0];ByteBuffer bytes=plane.getBuffer();
                if(plane.getPixelStride()!=4)throw new IllegalStateException("RGBA stride");
                int stride=plane.getRowStride();packed.clear();
                ByteBuffer row=bytes.duplicate();
                for(int y=0;y<height;y++){
                    int start=y*stride,end=start+width*4;
                    if(end>bytes.limit())throw new IllegalStateException("short plane");
                    row.clear();row.limit(end);row.position(start);packed.put(row);
                }
                packed.flip();full=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                full.copyPixelsFromBuffer(packed);
                scaled=Bitmap.createScaledBitmap(full,width*3/4,height*3/4,true);
                if(scaled!=full){full.recycle();full=null;}
                Bitmap out=scaled;readErrors=0;
                main.post(()->{try{if(!closed.get())sink.frame(out);else out.recycle();}finally{pending.set(false);}});
            }catch(RuntimeException failed){
                if(scaled!=null&&scaled!=full)scaled.recycle();if(full!=null)full.recycle();
                pending.set(false);if(++readErrors>=3)main.post(()->{if(!closed.get())sink.failed();});
            }
        }catch(RuntimeException unavailable){if(!closed.get()&&++readErrors>=3)main.post(()->{if(!closed.get())sink.failed();});}
    }
    public void close(){
        if(!closed.compareAndSet(false,true))return;
        try{reader.setOnImageAvailableListener(null,null);}catch(RuntimeException ignored){}
        try{reader.close();}catch(RuntimeException ignored){}
        worker.quitSafely();
    }
}
