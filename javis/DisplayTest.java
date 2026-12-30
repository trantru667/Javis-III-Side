package vn.javis.iii;

import static vn.javis.iii.DisplayState.*;

public final class DisplayTest {
    static int checks;
    static void check(boolean ok) {
        if (!ok) throw new AssertionError("display check "+(checks+1));
        checks++;
    }
    public static void main(String[] args) {
        for (int mode : new int[]{PIN,KEEP}) {
            DisplayState state=new DisplayState();
            Object t1=new Object(), t2=new Object(), b=new Object(), session=new Object();
            check(!state.park(mode,true,session)); // unowned, e.g. Gemini
            check(state.begin(t1,"chat-a",null,true)==0);
            state.selected(t1,7,session);
            check(!state.parked(session));
            check(state.pinned(PIN,session));
            check(!state.pinned(KEEP,session));
            check(!state.pinned(AUTO,session));
            check(!state.finish(session));
            check(state.park(mode,true,session));
            check(state.park(mode,true,session)); // dismiss followed by onDestroy
            check(state.parked(session));
            check(state.begin(b,"chat-b",session,true)==0);
            check(state.busy(b,session));
            state.selected(b,7,session);
            check(state.parked(session));
            check(state.begin(t2,"chat-a",session,false)==0);
            check(state.parked(session));
            check(state.begin(t2,new String("chat-a"),session,true)==7);
            check(!state.parked(session));
            check(!state.busy(t2,session));
            check(state.park(mode,true,session));
            check(state.finish(session));
            check(!state.finish(session));
            check(!state.pinned(PIN,session));
            state.retry(new Object());
            check(!state.parked(session));
            state.retry(session);
            check(state.parked(session));
            check(state.pinned(PIN,session));
            check(state.finish(session));
            check(state.busy(t2,session));
            check(state.begin(t1,"chat-a",session,true)==0);
            check(!state.parked(null));
            check(!state.park(mode,true,session));
            state.selected(t1,7,session);
            check(state.park(mode,true,session));
            Object recycled=new Object();
            check(state.begin(t2,"chat-a",recycled,true)==0);
            check(!state.park(mode,true,recycled));
            state.selected(t2,7,recycled);
            check(!state.park(mode,false,recycled));
            check(state.begin(t2,"chat-a",recycled,true)==0);
            state.selected(t2,7,recycled);
            check(!state.park(AUTO,true,recycled));
            check(!state.parked(recycled));
            Object unknown=new Object();
            check(state.begin(unknown,"  ",recycled,true)==0);
            state.selected(unknown,7,recycled);
            check(!state.park(mode,true,recycled));
        }
        // Repeated idle transitions must preserve the actual display, scope
        // and the option to hand it off after Unpin. No app launch on resume.
        DisplayState pinned=new DisplayState();
        Object live=new Object(), tools=new Object();
        check(pinned.begin(tools,"main",null,true)==0);
        pinned.selected(tools,17,live);
        for(int step=0;step<30;step++) {
            check(pinned.park(PIN,true,live));
            check(pinned.parked(live));
            check(StagePolicy.handoffBlock(pinned.pinned(PIN,live)).contains("DISPLAY_PINNED"));
            check(pinned.begin(new Object(),"other",live,true)==0);
            check(pinned.begin(new Object(),"main",live,true)==17);
            check(!pinned.parked(live));
            check(StagePolicy.handoffBlock(pinned.pinned(PIN,live))!=null);
        }
        check(StagePolicy.handoffBlock(pinned.pinned(KEEP,live))==null);
        check(StagePolicy.handoffBlock(pinned.pinned(AUTO,live))==null);
        check(pinned.park(PIN,true,live));
        check(pinned.finish(live));
        check(!pinned.pinned(PIN,live));
        check(!pinned.parked(null));
        check(pinned.begin(new Object(),"main",new Object(),true)==0);
        System.out.println("PASS: "+checks+" local display lifecycle checks");
    }
}
