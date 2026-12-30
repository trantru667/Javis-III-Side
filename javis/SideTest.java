package vn.javis.iii;

import android.content.Context;
import android.content.SharedPreferences;
import java.lang.reflect.Proxy;

import static vn.javis.iii.FloatSession.*;

public final class SideTest {
    static int n;
    private static void check(boolean ok) {
        n++;
        if (!ok) throw new AssertionError("side check "+n);
    }
    static class RuntimeHost implements FloatSession.Host {
        Object token;
        boolean enabled=true,manual;
        int display;
        public Object lock(){return this;}
        public Object token(){return token;}
        public int id(){return display;}
        public android.accessibilityservice.AccessibilityService inputService(){return null;}
        public long inputGeneration(){return 0;}
        public boolean enabled(){return enabled;}
        public void manual(boolean on){manual=on;}
        public void overlay(boolean show){}
        public void modeChanged(boolean pin){}
        public void close(Context ctx,Object expected){
            if (token==expected) release();
        }
        public String rootState(){return "GRANTED";}
        public boolean hookConnected(){return false;}
        public void requestRoot(Context c){throw new AssertionError();}
        public boolean running(){return false;}
        public Object createSide(Context c){display=26;return token=new Object();}
        public boolean revealSide(int id){return token!=null&&id==display;}
        public void caption(int id,String title,String packageName){}
        void release(){token=null;display=0;released();}
    }
    static SideTarget pick(String id){
        selection(id);
        sidebar();
        return SideLauncher.chosen;
    }
    static Object open(RuntimeHost h,SideTarget chat) {
        check(reserve(chat,null));
        check(!reserve(chat,null));
        check(conflict(new Object())!=null);
        Object token=h.createSide(null);
        check(attachSide(chat,token,true)==26);
        completeOpening();
        check(pinned() && parked() && resting());
        check(owns(chat,token));
        return token;
    }
    public static void main(String[] args) throws Exception {
        RuntimeHost h=new RuntimeHost();
        java.lang.reflect.Field field=FloatSession.class.getDeclaredField("host");
        field.setAccessible(true); field.set(null,h);
        prefs=(SharedPreferences)Proxy.newProxyInstance(SideTest.class.getClassLoader(),
            new Class<?>[]{SharedPreferences.class},(p,m,a)-> {
                if (m.getName().equals("getInt")) return DisplayState.AUTO;
                throw new AssertionError("Side should not write preferences: "+m.getName());
            });
        check(mode()==DisplayState.AUTO);
        SideTarget stale=pick(null), chat=pick(null);
        check(!stale.key.equals(chat.key));
        check(!reserve(stale,null));
        Object token=open(h,chat), owner=new Object(), other=new Object(), gui=new Object();
        check(begin(other,"earlier-chat",true)==0);
        check(screenContext(other,"").isEmpty());
        check(!closeIdle(new Object()));
        sentDraft("conv-new");
        check(!owns(chat,token));
        check(begin(owner,"conv-new",false)==0);
        check(screenContext(owner,"").isEmpty());
        ShizukuAgentBridge.chosen=true;
        check(begin(owner,"conv-new",true)==0);
        check(ShizukuAgentBridge.last==owner&&ShizukuAgentBridge.lastChat.equals("conv-new"));
        check(parked()&&h.token==token);
        ShizukuAgentBridge.chosen=false;
        ShizukuDisplayPanel.opened=true;
        check(begin(owner,"conv-new",true)==0);
        check(parked()&&h.token==token);
        ShizukuDisplayPanel.opened=false;
        check(begin(owner,"conv-new",true)==26);
        check(!parked() && pinned() && !resting() && !h.manual);
        SideTarget runTarget=pick("conv-new");
        check(restoreRunning(runTarget) && !h.manual && !parked());
        check(!restoreRunning(pick("another-thread")));
        check(!restoreRunning(runTarget));
        check(restoreRunning(pick("conv-new")));
        Object denied=new Object();
        check(begin(denied,"conv-new",false)==0);
        check(screenContext(denied,"").isEmpty());
        check(screenContext(owner,"").contains("observe_screen"));
        check(screenContext(owner,"existing").equals("existing"));
        check(screenContext(other,"").isEmpty());
        check(ScreenLink.before(owner,gui,26,"tap").contains("NO_OBSERVATION"));
        ScreenLink.frame();
        check(ScreenLink.before(owner,gui,26,"observe_screen")==null);
        check(ScreenLink.observed(gui,true));
        check(ScreenLink.before(owner,gui,26,"tap")==null);
        check(!closeIdle());
        check(retain() && h.manual && parked());
        SideTarget wrong=pick("unrelated");
        check(!reserve(wrong,token));
        check(!owns(wrong,token));
        SideTarget left=pick(null);
        sentDraft("conv-other");
        check(begin(other,"conv-other",true)==0);
        check(!owns(left,token));
        SideTarget same=pick("conv-new");
        check(reserve(same,token));
        check(attachSide(same,token,false)==26);
        completeOpening();
        check(begin(owner,"conv-new",true)==26);
        check(ScreenLink.before(owner,gui,26,"type_text").contains("NO_OBSERVATION"));
        check(retain());
        for (int i=0;i<30;i++) {
            Object step=new Object();
            check(begin(step,"conv-new",true)==26);
            check(screenContext(step,"").contains("observe_screen"));
            check(retain() && token==h.token && h.manual);
        }
        h.enabled=false;
        check(begin(owner,"conv-new",true)==0);
        check(!pinned() && screenContext(owner,"").isEmpty());
        h.release();
        check(mode()==DisplayState.AUTO);
        h.enabled=true;
        check(!parked() && !pinned());
        check(begin(owner,"conv-new",true)==0);
        SideTarget blank=pick(null);
        Object newToken=open(h,blank);
        check(newToken!=token && !owns(blank,token));
        pick(null);
        sentDraft("later-draft");
        check(begin(other,"later-draft",true)==0);
        h.release();
        check(mode()==DisplayState.AUTO);
        SideTarget active=pick("conv-live");
        check(reserve(active,null));
        Object lost=h.createSide(null);
        pick("switched");
        check(attachSide(active,lost,true)==0);
        completeOpening();
        h.release();
        Object regular=new Object();
        check(begin(regular,"normal",true)==0);
        h.createSide(null);
        selected(regular,26);
        check(screenContext(regular,"").isEmpty());
        check(!retain());
        System.out.println("PASS: "+n+" sidebar and handoff checks");
    }
}
