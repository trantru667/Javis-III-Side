package vn.javis.iii;

import android.accessibilityservice.AccessibilityService;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayDeque;
import java.util.List;

/** Narrow adapter for a verified Gemini window. Never reads the main screen's text. */
final class GeminiWindow {
    final int display, window;
    final String pkg;
    AccessibilityNodeInfo editor, send, download, generated, newChat, menuSave;
    boolean branded, blocked, duplicateEdit, duplicateSend, duplicateSave, duplicateImage;
    boolean hasResponse, generating, duplicateMenu;
    private GeminiWindow(int d, AccessibilityWindowInfo w, String p) {
        display=d; window=w.getId(); pkg=p;
    }
    static String str(CharSequence t) { return t==null ? "" : t.toString(); }
    static boolean onMain(AccessibilityService svc) {
        List<AccessibilityWindowInfo> windows = svc.getWindowsOnAllDisplays().get(0);
        if (windows==null) return false;
        for (AccessibilityWindowInfo w : windows) {
            if (w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo n = w.getRoot();
            if (n!=null && GeminiRules.supported(str(n.getPackageName()))) return true;
        }
        return false;
    }
    static GeminiWindow find(AccessibilityService svc, int id, GeminiWindow pinned) {
        if (id <= 0 || svc==null) return null;
        List<AccessibilityWindowInfo> list=svc.getWindowsOnAllDisplays().get(id);
        if (list==null) return null;
        for (AccessibilityWindowInfo w:list) {
            if (w.getDisplayId()!=id || w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo root=w.getRoot();
            if (root==null) return null;
            String p=str(root.getPackageName());
            if (!GeminiRules.supported(p)) return null;
            GeminiWindow view=new GeminiWindow(id,w,p);
            if (pinned!=null && !p.equals(pinned.pkg)) return null;
            view.scan(root);
            if (!GeminiRules.isGemini(id,w.getDisplayId(),p,view.branded ||
                    (pinned!=null && view.window==pinned.window))) return null;
            return view;
        }
        return null;
    }
    private static AccessibilityNodeInfo clickable(AccessibilityNodeInfo n) {
        for (int i=0; i<4 && n!=null; i++,n=n.getParent()) {
            if (n.isClickable() && n.isEnabled() && n.isVisibleToUser()) return n;
        }
        return null;
    }
    private void scan(AccessibilityNodeInfo root) {
        ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();
        queue.add(root);
        int left=550;
        while (!queue.isEmpty() && left-->0) {
            AccessibilityNodeInfo n=queue.remove();
            if (!pkg.equals(str(n.getPackageName()))) continue;
            if (n.isVisibleToUser()) {
                if (n.isPassword()) { blocked=true; return; }
                if (n.isEditable() && n.isEnabled()) {
                    if (editor!=null) duplicateEdit=true;
                    editor=n;
                    if (GeminiRules.clean(str(n.getHintText())).contains("gemini")) branded=true;
                }
                String desc=str(n.getContentDescription());
                String text=(!n.isEditable() || n.isShowingHintText()) ? str(n.getText()) : "";
                String label=GeminiRules.clean(desc.isEmpty() ? text : desc);
                String res=str(n.getViewIdResourceName());
                if (label.matches("(google )?gemini( advanced| live)?|ask gemini.*|hoi gemini.*|tro chuyen voi gemini.*") ||
                        res.contains(":id/gemini_")) branded=true;
                if (label.matches("sign in|dang nhap|verify it.?s you|xac minh ban la ai|chon tai khoan|choose an account|allow|cho phep")) blocked=true;
                if (label.matches("stop response|stop generating|dung phan hoi|dung tao|stop|dung")) generating=true;
                if (label.matches("copy response|good response|bad response|sao chep cau tra loi|cau tra loi tot|cau tra loi khong hay")) hasResponse=true;
                if (GeminiRules.newChatLabel(label)) newChat=clickable(n);
                if (GeminiRules.sendLabel(label) || res.endsWith("/send_button") || res.endsWith("/send_message_button")) {
                    AccessibilityNodeInfo b=clickable(n);
                    if (b!=null) {
                        if (send!=null && !send.equals(b)) duplicateSend=true;
                        send=b;
                    }
                }
                if (GeminiRules.menuSave(label)) {
                    AccessibilityNodeInfo b=clickable(n);
                    if (b!=null) {
                        if (menuSave!=null && !menuSave.equals(b)) duplicateMenu=true;
                        menuSave=b;
                    }
                }
                if (GeminiRules.saveLabel(label)) {
                    AccessibilityNodeInfo b=clickable(n);
                    if (b!=null) {
                        if (download!=null && !download.equals(b)) duplicateSave=true;
                        download=b;
                    }
                }
                if (GeminiRules.imageLabel(label) && n.isLongClickable()) {
                    if (generated!=null) duplicateImage=true;
                    generated=n;
                }
            }
            for (int i=0; i<n.getChildCount() && queue.size()<550; i++) {
                AccessibilityNodeInfo child=n.getChild(i);
                if (child!=null) queue.add(child);
            }
        }
        if (!queue.isEmpty()) blocked=true;
    }
    boolean ready() {
        return editor!=null && !blocked && !duplicateEdit && !generating && !hasResponse && download==null &&
            generated==null && (editor.isShowingHintText() || str(editor.getText()).trim().isEmpty());
    }
    boolean same(AccessibilityNodeInfo n) {
        if (n==null || !n.refresh() || !n.isVisibleToUser() || !n.isEnabled() || n.isPassword() ||
                n.getWindowId()!=window || !pkg.equals(str(n.getPackageName()))) return false;
        AccessibilityWindowInfo w=n.getWindow();
        return w!=null && w.getDisplayId()==display && display>0;
    }
    boolean fill(String prompt) {
        if (!same(editor) || !ready()) return false;
        Bundle args=new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,prompt);
        return editor.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args);
    }
    boolean canSend(String prompt) {
        return !blocked && !duplicateEdit && !duplicateSend && !generating && same(send) && same(editor)
            && GeminiRules.matches(str(editor.getText()),prompt);
    }
    boolean tap(AccessibilityNodeInfo button) {
        return !blocked && same(button) && button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }
    boolean openImage() {
        return !blocked && !duplicateImage && same(generated) &&
                generated.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK);
    }
}
