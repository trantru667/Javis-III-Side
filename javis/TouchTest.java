package vn.javis.iii;

import android.os.*;
import android.media.*;
import android.accessibilityservice.*;
import java.util.*;

public final class TouchTest {
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("case "+(checks+1));checks++;}
    static long point(float x,float y){return ((long)Float.floatToRawIntBits(x)<<32)|(Float.floatToRawIntBits(y)&0xffffffffL);}
    static long size=100L<<32|200L;
    static TouchStream down(){return TouchStream.begin(17,1001,2001,size,point(20,60),true);}
    static Object tools=new Object(),gui=new Object();
    static String before(String name){return ScreenLink.before(tools,gui,17,name);}
    static void sync() throws Exception {
        Object token=FloatSession.host.key;
        ScreenLink.bind(tools,token,17);
        check(before("tap")==null);
        check(ScreenLink.down(0)==0);
        TouchStream t=down();
        check(before("tap").contains("USER_CONTROLLING"));
        check(ScreenLink.before(tools,gui,0,"tap")==null);
        check(before("read_file")==null);
        check(before("release_gui")==null);
        t.move(point(60,90));t.finish(point(65,94),true);
        check(before("tap_element").contains("USER_CONTROLLING"));
        Handler.tick(100);ScreenLink.frame();
        for(String name:new String[]{"tap","tap_element","swipe","scroll","type_text","press_key","paste_text"})
            check(before(name).contains("NO_OBSERVATION"));
        check(before("observe_screen")==null);
        check(!ScreenLink.observed(gui,false));
        check(before("tap")!=null);
        check(before("observe_screen")==null);
        long seq=ScreenLink.down(17);
        check(!ScreenLink.observed(gui,true));
        ScreenLink.end(seq,false);ScreenLink.frame();
        check(before("tap")!=null);
        check(before("observe_screen")==null && ScreenLink.observed(gui,true));
        check(before("tap")==null);
        check(ScreenLink.annotate("{\"ok\":true}").equals("{\"manual_handoff\":true,\"ok\":true}"));
        check(before("observe_screen")==null && !ScreenLink.observed(gui,true));
        Object next=new Object();
        ScreenLink.bind(next,token,17);
        check(ScreenLink.before(next,new Object(),17,"tap")==null);
        long a=ScreenLink.down(17),b=ScreenLink.down(17);
        ScreenLink.end(a,false);
        check(before("scroll").contains("USER_CONTROLLING"));
        ScreenLink.end(b,false);
        Thread signal=new Thread(()->{try {Thread.sleep(12);} catch(Exception e){} ScreenLink.frame();});
        signal.start();
        check(before("observe_screen")==null);
        signal.join();
        check(ScreenLink.observed(gui,true));
        ScreenLink.bind(next,new Object(),17);
        check(before("tap")!=null);
        check(ScreenLink.before(next,new Object(),17,"tap")==null);
        ScreenLink.reset();FloatSession.host.service.sent.clear();
    }
    static void gestures(){
        AccessibilityService service=FloatSession.host.service;
        List<GestureDescription.StrokeDescription> sent=service.sent;
        check(TouchStream.begin(0,1001,2001,size,0,true)==null);
        TouchStream fallback=TouchStream.begin(17,1001,2001,size,0,false);
        check(!fallback.finish(0,false) && sent.isEmpty());
        check(TouchStream.begin(17,1001,2001,0,0,true)==null);
        TouchStream t=down();Handler.tick(32);
        check(t.finish(point(20,60),false));
        check(sent.size()==1 && sent.get(0).p.x==200 && sent.get(0).p.y==600);
        check(sent.get(0).t==24 && !sent.get(0).more);
        Handler.tick(100);sent.clear();
        t=down();Handler.tick(10);
        t.move(point(50,60));
        check(sent.size()==1 && sent.get(0).more);
        check(sent.get(0).p.sx==200 && sent.get(0).p.x==500);
        for(int i=0;i<100;i++)t.move(point(22+i*.5f,60));
        check(sent.size()==1);
        Handler.tick(16);
        check(sent.size()==2 && sent.get(1).p.x==715);
        check(t.finish(point(130,-10),true));
        Handler.tick(100);
        check(sent.size()==3 && !sent.get(2).more);
        check(sent.get(2).p.x==1000 && sent.get(2).p.y==0);
        check(Handler.pending()==0);
        sent.clear();
        t=down();Handler.tick(750);
        check(sent.size()==1 && sent.get(0).more);
        check(t.finish(point(20,60),false));
        Handler.tick(22);
        check(sent.size()==2 && !sent.get(1).more);
        sent.clear();
        t=down();t.cancel();Handler.tick(200);check(sent.isEmpty());
        t=down();t.move(point(60,90));t.cancel();Handler.tick(65);
        check(sent.size()==2 && !sent.get(1).more);
        sent.clear();service.reject=true;
        t=down();t.move(point(12,54));check(!t.finish(point(16,55),true));
        check(sent.isEmpty());
        service.reject=false;service.cancel=true;
        t=down();t.move(point(54,19));Handler.tick(50);
        check(t.finish(point(57,30),true) && sent.size()==1);
        service.cancel=false;sent.clear();
        t=down();FloatSession.host.key=new Object();
        check(t.finish(point(30,90),true) && sent.isEmpty());
        t=down();FloatSession.host.gen++;
        check(t.finish(point(30,90),true) && sent.isEmpty());
        t=down();t.move(point(40,80));Handler.tick(15000);
        check(sent.size()==2 && !sent.get(1).more && Handler.pending()==0);
    }
    static void frames(){
        check(FramePacing.interval(true,true,true,false,20)==16);
        check(FramePacing.interval(true,true,true,true,20)==32);
        check(FramePacing.interval(true,true,false,false,20)==1200);
        check(FramePacing.interval(true,true,true,false,3000)==150);
        check(FramePacing.interval(true,false,true,false,20)==800);
        check(FramePacing.interval(false,false,false,false,20)==0);
        ImageReader r=new ImageReader();
        List<Integer> rendered=new ArrayList<>();
        FrameGate.attach(r,(reader,im)->{
            if(reader!=r)throw new AssertionError("stale");
            rendered.add(im.id);im.close();
        },new Handler(Looper.myLooper()));
        FrameGate.expand(true);
        for(int i=0;i<120;i++){r.frame(i);Handler.tick(5);}
        Handler.tick(100);
        int active=rendered.size();
        check(active>=36 && active<=40 && rendered.get(active-1)==119);
        Handler.tick(3000);rendered.clear();
        for(int i=0;i<600;i++){r.frame(i);Handler.tick(10);}
        Handler.tick(200);
        int idle=rendered.size();
        check(idle==41 && rendered.get(idle-1)==599);
        check(Handler.pending()==0 && Image.held==0);
        FrameGate.expand(false);rendered.clear();Handler.tick(1000);
        for(int i=0;i<600;i++){r.frame(i);Handler.tick(10);}
        Handler.tick(1000);
        int collapsed=rendered.size();
        check(collapsed==9 && rendered.get(collapsed-1)==599);
        check(Image.peak<=2 && Image.held==0);
        r.frame(900);r.frame(901);FrameGate.beforeCapture();
        check(rendered.get(rendered.size()-1)==901);
        FloatSession.idle=false;rendered.clear();
        for(int i=0;i<100;i++)r.frame(i);
        check(rendered.size()==100);
        FloatSession.idle=true;
        r.frame(101);check(Image.held==1);
        FrameGate.detach(r);Handler.tick(1500);
        check(Image.held==0 && rendered.size()==100 && Handler.pending()==0);
        check(Image.count==1423);
        System.out.println("SIMULATION: "+active+"/120 delivered during touch (600 ms), "+idle+"/600 idle, "+collapsed+"/600 collapsed (6 s including trailing frame). All images closed.");
    }
    public static void main(String[] args) throws Exception {
        sync();gestures();frames();System.out.println("PASS: "+checks+" handoff, gesture and frame checks");
    }
}
