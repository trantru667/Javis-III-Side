package vn.javis.iii;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

/** Per-display handoff. Stores no conversation text, app names, touch coordinates or frames.
 * All owner checks happen after the normal runtime authorization and generation checks. */
public final class ScreenLink {
    private static final Set<String> INPUT=new HashSet<>(Arrays.asList(
        "tap","tap_area","tap_element","long_press","long_press_element","swipe","scroll",
        "scroll_element","type_text","input_text","replace_text","clear_text","paste_text","press_key"));
    private static final String DIRTY="{\"ok\":false,\"code\":\"NO_OBSERVATION\",\"canvas\":\"virtual\",\"message\":\"Màn hình đã thay đổi do thao tác tay. Chưa chạy lệnh. Dùng observe_screen trước khi thao tác tiếp.\"}";
    private static final String BUSY="{\"ok\":false,\"code\":\"USER_CONTROLLING\",\"canvas\":\"virtual\",\"message\":\"Người dùng đang thao tác. Chưa chạy lệnh. Chờ bàn giao rồi observe_screen.\"}";
    private static final class Read {
        long seen, reading=-1;
        boolean changed;
    }
    private static final WeakHashMap<Object,Boolean> owners=new WeakHashMap<>();
    private static final WeakHashMap<Object,Read> reads=new WeakHashMap<>();
    private static int display;
    private static Object session;
    private static long revision, held, serial, until, lastSeen;
    private static final Object LOCK=new Object();
    private static long now() { return System.nanoTime()/1000000L; }

    static void bind(Object tools,Object token,int id) {
        if(token==null||id<=0||tools==null) return;
        synchronized(LOCK) {
            if(session!=token || id!=display) {
                reset();
                session=token; display=id;
            }
            owners.put(tools,Boolean.TRUE);
        }
    }
    static void reset() {
        synchronized(LOCK) {
            owners.clear(); reads.clear();
            session=null;display=0;revision=held=until=lastSeen=0;
            LOCK.notifyAll();
        }
    }
    /** Invalidate coordinates even if the launcher did not deliver a finger event. */
    static void launched(int id) {
        synchronized(LOCK) {
            if (session==null || display!=id) return;
            revision=++serial;
            if (held==0) until=now()+170;
            LOCK.notifyAll();
        }
    }
    static long down(int id) {
        synchronized(LOCK) {
            if(session==null||display!=id) return 0;
            revision=held=++serial;
            until=now()+12000;
            LOCK.notifyAll();
            return held;
        }
    }
    static void end(long handle,boolean fallback) {
        synchronized(LOCK) {
            if(handle==0 || held!=handle) return;
            held=0;
            until=now()+(fallback?170:85);
            LOCK.notifyAll();
        }
    }
    public static void frame() {
        synchronized(LOCK) {
            if(held==0) until=0;
            LOCK.notifyAll();
        }
    }
    private static boolean touching() { return held!=0 && now()<until; }

    /** No network work or synthesized tool call. Wait only on a handoff, never during normal actions. */
    public static String before(Object tools,Object gui,int id,String name) {
        String refusal=StandardDisplay.guard(id,name,FloatSession.touchHost()==null?null:FloatSession.touchHost().inputService());
        if(refusal!=null) return refusal;
        if(id<=0) return null;
        boolean observe="observe_screen".equals(name);
        if(!observe && !INPUT.contains(name)) return null;
        synchronized(LOCK) {
            if(session==null || display!=id) return null;
            if(!owners.containsKey(tools)) return DIRTY;
            Read read=reads.get(gui);
            if(read==null) {read=new Read(); read.seen=lastSeen; reads.put(gui,read);}
            if(!observe) {
                if(touching()) return BUSY;
                return read.seen==revision ? null : DIRTY;
            }
            read.reading=-1;
            if(revision!=read.seen) {
                long deadline=now()+190;
                Object prior=session;
                while(now()<until) {
                    long left=Math.min(until,deadline)-now();
                    if(left<=0) break;
                    try {LOCK.wait(left);} catch(InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return BUSY;
                    }
                    if(session!=prior || !owners.containsKey(tools)) return DIRTY;
                }
                if(touching()) return BUSY;
            }
            read.reading=revision;
            read.changed=revision!=read.seen;
        }
        return null;
    }

    /** A touch during an observation never authorizes a click on that observation. */
    public static boolean observed(Object gui,boolean ok) {
        synchronized(LOCK) {
            Read r=reads.get(gui);
            if(r==null || r.reading<0) return false;
            long started=r.reading;r.reading=-1;
            if(!ok || started!=revision || touching()) return false;
            lastSeen=r.seen=started;
            return r.changed;
        }
    }
    public static String annotate(String result) {
        if(result==null || !result.startsWith("{") || result.length()<=2) return result;
        return "{\"manual_handoff\":true,"+result.substring(1);
    }
}
