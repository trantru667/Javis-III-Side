package vn.javis.iii;

import java.util.WeakHashMap;
import java.lang.ref.WeakReference;

/** Process-local only. Android can recycle a display number, so require controller token identity too. */
final class DisplayState {
    static final int AUTO=0, KEEP=1, PIN=2;
    private final WeakHashMap<Object,String> chats = new WeakHashMap<>();
    private String chat;
    private Object token;
    private int display;
    private boolean idle;
    private boolean finishing;
    private boolean fromPane;
    private WeakReference<Object> currentTools;

    boolean canReveal(String key,Object live) {
        return key!=null && valid(live) && !finishing && key.equals(chat);
    }

    boolean canOpen(String key, Object live) {
        return key != null && !key.trim().isEmpty() && parked(live) && key.equals(chat);
    }
    boolean attachPane(String key, Object live, int id, boolean fresh) {
        if (live == null || id <= 0 || key == null || key.trim().isEmpty()) return false;
        if (fresh) {
            if (valid(live)) return false;
            chat=key;
            display=id;
            token=live;
            idle=true;
        } else if (!canOpen(key,live) || display!=id) return false;
        fromPane=true;
        return true;
    }
    void promoteDraft(String draftKey, String created) {
        if (fromPane && !finishing && idle && chat.equals(draftKey)) chat=created;
    }
    boolean linked(Object tools,Object live) {
        return valid(live) && fromPane && !idle && !finishing && currentTools!=null && currentTools.get()==tools;
    }

    boolean valid(Object live) {
        if (token != null && token != live) clear();
        return token != null;
    }
    int begin(Object tools, String conversation, Object live, boolean allowed) {
        if (conversation == null || conversation.trim().isEmpty()) return 0;
        chats.put(tools, conversation);
        if (!valid(live) || !allowed || finishing || !conversation.equals(chat)) return 0;
        idle=false;
        currentTools=new WeakReference<>(tools);
        return display;
    }
    boolean busy(Object tools, Object live) {
        return valid(live) && (finishing || !chat.equals(chats.get(tools)));
    }
    void selected(Object tools, int id, Object live) {
        if (busy(tools,live) || id<=0 || live==null || !chats.containsKey(tools)) return;
        chat=chats.get(tools);
        token=live;
        display=id;
        idle=false;
    }
    boolean pinned(int mode,Object live) {
        return mode==PIN && valid(live) && !finishing;
    }
    void retry(Object old) { if (token==old) finishing=false; }
    boolean park(int mode, boolean enabled, Object live) {
        if (!valid(live)) return false;
        if (finishing) return true;
        if (!enabled || mode==AUTO) { clear(); return false; }
        idle=true;
        return true;
    }
    boolean parked(Object live) { return valid(live) && idle && !finishing; }
    boolean finish(Object live) {
        if (!parked(live)) return false;
        finishing=true;
        return true;
    }
    void clear() { currentTools=null; fromPane=false; chat=null; token=null; display=0; idle=false; finishing=false; }
}
