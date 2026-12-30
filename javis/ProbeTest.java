package vn.javis.iii;

import android.content.Context;

public class ProbeTest {
    static int n;
    static void ok(boolean assertion){
        n++;
        if(!assertion)throw new AssertionError("probe test "+n);
    }
    static final class Host extends SideTest.RuntimeHost {
        int requested,attempts,checks;
        String state="DENIED", detail;
        boolean hook,success;
        long timeout;
        public String rootState(){return checks-->0?"CHECKING":state;}
        public void requestRoot(Context c) { requested++; }
        public boolean hookConnected(){return hook;}
        public Object createSide(Context app){
            attempts++;
            timeout=DisplayProbe.bridgeSeconds(4);
            if(detail!=null)DisplayProbe.note(detail);
            if(success)return token=new Object();
            return null;
        }
    }
    static DisplayProbe run(Host host,boolean explicit) {
        DisplayProbe p=new DisplayProbe(host,null,explicit);
        p.run();
        ok(DisplayProbe.bridgeSeconds(4)==4);
        return p;
    }
    public static void main(String[] args) throws Exception {
        Host h=new Host();
        DisplayProbe initial=run(h,false);
        ok(h.requested==0 && initial.canAsk() && initial.code().equals("ROOT_DENIED"));
        ok(h.attempts==1 && h.timeout==8);
        h.state="GRANTED";h.success=true;h.checks=2;
        DisplayProbe retry=run(h,true);
        ok(h.requested==1 && h.attempts==2 && retry.token==h.token && retry.token!=null);
        ok(h.checks<0 && !retry.canAsk());
        ok(run(h,true).code().equals("SESSION_BUSY") && h.requested==1);
        h=new Host();h.state="NOT_GRANTED";h.hook=true;
        ok(run(h,false).code().equals("LS_DISPLAY_FAILED"));
        h.success=true;
        ok(run(h,false).token!=null && h.requested==0);
        for(String status:new String[]{"UNAVAILABLE","NOT_GRANTED","DENIED","TIMED_OUT"}){
            h=new Host();h.state=status;
            ok(run(h,false).code().equals("ROOT_"+status));
        }
        for(String key:new String[]{"SURFACE_UNAVAILABLE","ROOT_REQUIRED","INVALID_DISPLAY_ID",
                "CREATE_DISPLAY_FAILED","PROCESS_START_FAILED","BRIDGE_ERROR"}){
            h=new Host();h.state="GRANTED";h.detail="rejected: code="+key+" token=PRIVATE";
            DisplayProbe p=run(h,false);
            ok(p.code().equals(key) && !p.message().contains("PRIVATE"));
        }
        ok(DisplayProbe.classify("code=DISPLAY_ISOLATION_UNAVAILABLE flags=0x12").equals("DISPLAY_FLAGS"));
        ok(DisplayProbe.classify("code=DISPLAY_ISOLATION_UNAVAILABLE reason=IME").equals("IME_ISOLATION"));
        ok(DisplayProbe.classify("awaited=false disconnected=true").equals("BRIDGE_TIMEOUT"));
        ok(DisplayProbe.classify("awaited=true disconnected=true").equals("BRIDGE_EXIT"));
        ok(DisplayProbe.classify("reason=DISPLAY_NOT_USABLE present=false").equals("DISPLAY_NOT_VISIBLE"));
        ok(DisplayProbe.classify("reason=DISPLAY_NOT_USABLE present=true").equals("DISPLAY_NOT_USABLE"));
        ok(DisplayProbe.classify("Virtual display creation failed").equals("CONTROLLER_ERROR"));
        Host slow=new Host();slow.checks=1000;
        DisplayProbe p=new DisplayProbe(slow,null,false);
        Thread pending=new Thread(p::run); pending.start();
        Thread.sleep(50);
        ok(DisplayProbe.bridgeSeconds(4)==4);
        p.cancel();pending.join(1000);
        ok(!pending.isAlive() && p.cancelled() && slow.attempts==0);
        System.out.println("PASS: "+n+" display creation checks");
    }
}
