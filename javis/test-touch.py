"""Fake Android clocks, input and ImageReader. Compile the actual adapters and handoff policy on the JVM."""
import os,subprocess,tempfile
from pathlib import Path
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as tmp:
    root=Path(tmp)
    def fake(path,code):
        f=root/(path+'.java')
        f.parent.mkdir(parents=True,exist_ok=True)
        f.write_text('package '+path.rsplit('/',1)[0].replace('/','.')+';\n'+code)
    fake('vn/javis/iii/StandardDisplay','''class StandardDisplay {
        static void beginRequest(){} static void endRequest(){} static void clear(){}
        static boolean active(){return false;} static boolean guarded(){return false;}
        static boolean verified(int id,android.accessibilityservice.AccessibilityService s){return false;}
        static boolean manualAllowed(int id,android.accessibilityservice.AccessibilityService s){return true;}
        static String guard(int id,String name,android.accessibilityservice.AccessibilityService s){return null;}
    }''')
    fake('android/os/SystemClock','public class SystemClock {static long now=10000;public static long uptimeMillis(){return now;}}')
    fake('android/os/Looper','''public class Looper {
        static final Looper main=new Looper();
        public static Looper getMainLooper(){return main;}
        public static Looper myLooper(){return main;}
    }''')
    fake('android/os/Handler','''import java.util.*;
    public class Handler {
        public Handler(Looper l){}
        public Looper getLooper(){return Looper.myLooper();}
        static Map<Runnable,Long> tasks=new LinkedHashMap<>();
        public static int pending(){return tasks.size();}
        public boolean post(Runnable r){return postDelayed(r,0);}
        public boolean postDelayed(Runnable r,long d){return postAtTime(r,SystemClock.now+d);}
        public boolean postAtTime(Runnable r,long t){tasks.put(r,t);return true;}
        public void removeCallbacks(Runnable r){tasks.remove(r);}
        public static void tick(long ms){
            long end=SystemClock.now+ms;
            while(true){
                Runnable next=null;long due=end+1;
                for(Map.Entry<Runnable,Long> e:tasks.entrySet())if(e.getValue()<due){next=e.getKey();due=e.getValue();}
                if(next==null)break;
                SystemClock.now=due;tasks.remove(next);next.run();
            }
            SystemClock.now=end;
        }
    }''')
    fake('android/os/PowerManager','public class PowerManager {public boolean isInteractive(){return true;} public boolean isPowerSaveMode(){return false;}}')
    fake('android/content/Context','public class Context {public <T> T getSystemService(Class<T> c){return c.cast(new android.os.PowerManager());}}')
    fake('android/media/Image','''public class Image {
        public int id;
        public static int held,count,peak;
        public Image(int id){this.id=id; held++;peak=Math.max(peak,held);}
        public void close(){if(id<0)throw new AssertionError("double close");held--;count++;id=-1;}
    }''')
    fake('android/media/ImageReader','''public class ImageReader {
        public interface OnImageAvailableListener{void onImageAvailable(ImageReader r);}
        OnImageAvailableListener listener;
        Image current;
        public void setOnImageAvailableListener(OnImageAvailableListener l,android.os.Handler handler){listener=l;}
        public Image acquireLatestImage(){Image im=current;current=null;return im;}
        public void frame(int n){current=new Image(n);listener.onImageAvailable(this);}
    }''')
    fake('android/graphics/Path','''public class Path {
        public float sx,sy,x,y;
        public void moveTo(float a,float b){sx=a;sy=b;}
        public void lineTo(float a,float b){x=a;y=b;}
    }''')
    fake('android/accessibilityservice/GestureDescription','''import android.graphics.Path;
    public class GestureDescription {
        public int id;
        public StrokeDescription stroke;
        public static class StrokeDescription {
            public Path p;public long t; public boolean more;
            public StrokeDescription(Path p,long start,long duration,boolean continuing) {
                if(start!=0 || duration<1)throw new AssertionError();
                this.p=p;t=duration;more=continuing;
            }
            public StrokeDescription continueStroke(Path q,long a,long b,boolean c) {
                if(!more || q.sx!=p.x || q.sy!=p.y)throw new AssertionError("discontinuity");
                return new StrokeDescription(q,a,b,c);
            }
        }
        public static class Builder {
            GestureDescription v=new GestureDescription();
            public Builder setDisplayId(int id){v.id=id;return this;}
            public Builder addStroke(StrokeDescription s){v.stroke=s;return this;}
            public GestureDescription build(){if(v.id!=17)throw new AssertionError("wrong display");return v;}
        }
    }''')
    fake('android/accessibilityservice/AccessibilityService','''import java.util.*;
    public class AccessibilityService {
        public boolean reject,cancel;
        public int busy;
        public ArrayList<GestureDescription.StrokeDescription> sent=new ArrayList<>();
        public static class GestureResultCallback {
            public void onCompleted(GestureDescription g){}
            public void onCancelled(GestureDescription g){}
        }
        public boolean dispatchGesture(GestureDescription g,GestureResultCallback c,android.os.Handler handler){
            if(reject) return false;
            if(busy!=0) throw new AssertionError("overlapping segments");
            busy++;
            sent.add(g.stroke);
            handler.postDelayed(()->{busy--;if(cancel)c.onCancelled(g);else c.onCompleted(g);},g.stroke.t);
            return true;
        }
    }''')
    fake('vn/javis/iii/FloatSession','''import android.accessibilityservice.AccessibilityService;
    public class FloatSession {
        public static class Host {
            public Object key=new Object();public int id=17;public long gen=1;
            final AccessibilityService service=new AccessibilityService();
            public Object token(){return key;}
            public Object lock(){return this;}
            public int id(){return id;}
            public AccessibilityService inputService(){return service;}
            public long inputGeneration(){return gen;}
        }
        public static Host host=new Host();
        public static Host touchHost(){return host;}
        public static android.content.Context app=new android.content.Context();
        public static boolean idle=true;
        public static boolean resting(){return idle;}
    }''')
    compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
    subprocess.run(compiler+['-d',tmp]+[str(x) for x in root.rglob('*.java')]+[str(src/(x+'.java')) for x in ('FrameGate','FramePacing','TouchStream','ScreenLink')]+[str(here/'TouchTest.java')],check=True)
    subprocess.run(['java','-cp',tmp,'vn.javis.iii.TouchTest'],check=True)
