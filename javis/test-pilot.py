"""Run the actual node driver on synthetic Android windows. No device, API or account required."""
import os,subprocess,tempfile
from pathlib import Path
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as d:
    root=Path(d)
    def fake(path,code):
        f=root/(path+'.java')
        f.parent.mkdir(parents=True,exist_ok=True)
        f.write_text('package '+path.rsplit('/',1)[0].replace('/','.')+';\n'+code)
    fake('android/os/Bundle','''public class Bundle {
        public CharSequence value;
        public void putCharSequence(String k, CharSequence v) {value=v;}
    }''')
    fake('android/accessibilityservice/AccessibilityService','''
import java.util.*;
import android.view.accessibility.*;
public class AccessibilityService {
    public Map<Integer,List<AccessibilityWindowInfo>> all=new HashMap<>();
    public Map<Integer,List<AccessibilityWindowInfo>> getWindowsOnAllDisplays(){return all;}
}''')
    fake('android/view/accessibility/AccessibilityWindowInfo','''
public class AccessibilityWindowInfo {
    public static final int TYPE_APPLICATION=1;
    public int display=7,id=12;
    public AccessibilityNodeInfo root;
    public int getDisplayId(){return display;}
    public int getId(){return id;}
    public int getType(){return 1;}
    public AccessibilityNodeInfo getRoot(){return root;}
}''')
    fake('android/view/accessibility/AccessibilityNodeInfo','''
import java.util.*;
import android.os.Bundle;
public class AccessibilityNodeInfo {
    public static final int ACTION_CLICK=1,ACTION_LONG_CLICK=2,ACTION_SET_TEXT=3;
    public static final String ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE="key";
    public boolean editable,password,clickable,longclick,enabled=true,visible=true;
    public String text="",label="",pkg;
    public int clicks=0;
    public final List<AccessibilityNodeInfo> children=new ArrayList<>();
    public AccessibilityWindowInfo w;
    public AccessibilityNodeInfo(AccessibilityWindowInfo w, String pkg){this.w=w;this.pkg=pkg;}
    public AccessibilityNodeInfo child(String s){AccessibilityNodeInfo n=new AccessibilityNodeInfo(w,pkg);n.label=s;children.add(n);return n;}
    public boolean isEditable(){return editable;}
    public boolean isPassword(){return password;}
    public boolean isClickable(){return clickable;}
    public boolean isLongClickable(){return longclick;}
    public boolean isShowingHintText(){return false;}
    public boolean isEnabled(){return enabled;}
    public boolean isVisibleToUser(){return visible;}
    public String getPackageName(){return pkg;}
    public String getContentDescription(){return label;}
    public String getViewIdResourceName(){return "";}
    public String getHintText(){return "";}
    public String getText(){return text;}
    public int getChildCount(){return children.size();}
    public AccessibilityNodeInfo getChild(int i){return children.get(i);}
    public AccessibilityNodeInfo getParent(){return null;}
    public AccessibilityWindowInfo getWindow(){return w;}
    public int getWindowId(){return w.id;}
    public boolean refresh(){return true;}
    public boolean performAction(int action){clicks++;return true;}
    public boolean performAction(int action, Bundle b){text=b.value.toString();return true;}
}''')
    fake('vn/javis/iii/PilotTest','''
import android.view.accessibility.*;
import android.accessibilityservice.*;
import java.util.*;
public class PilotTest {
    static int n;
    static void test(boolean ok){n++;if(!ok)throw new AssertionError("check "+n);}
    public static void main(String[] args) {
        String p=GeminiRules.APP, g=GeminiRules.GOOGLE;
        AccessibilityService service=new AccessibilityService();
        AccessibilityWindowInfo window=new AccessibilityWindowInfo();
        AccessibilityNodeInfo root=window.root=new AccessibilityNodeInfo(window,p);
        service.all.put(7,List.of(window));
        test(GeminiWindow.find(service,0,null)==null);
        test(GeminiWindow.find(service,8,null)==null);
        test(!GeminiWindow.onMain(service));
        service.all.put(0,List.of(window));test(GeminiWindow.onMain(service));service.all.remove(0);
        root.pkg="other";test(GeminiWindow.find(service,7,null)==null);
        root.pkg=g;test(GeminiWindow.find(service,7,null)==null);
        root.child("Gemini");test(GeminiWindow.find(service,7,null)!=null);
        root.pkg=p;
        AccessibilityNodeInfo editor=root.child(""); editor.editable=true;
        AccessibilityNodeInfo send=root.child("Gửi");send.clickable=true;
        GeminiWindow v=GeminiWindow.find(service,7,null);
        test(v.ready());editor.password=true; test(!v.fill("unsafe"));
        test(editor.text.isEmpty()); editor.password=false;
        editor.text="draft";test(!v.fill("override"));test(editor.text.equals("draft"));
        editor.text="";String prompt=GeminiRules.prompt("Một chú mèo","3:4");
        test(prompt.contains("3:4"));test(v.fill(prompt));test(!v.ready());
        test(!v.canSend("wrong")); test(v.canSend(prompt));
        window.display=0;test(!v.canSend(prompt));test(!v.tap(send));test(send.clicks==0);
        window.display=7;test(v.canSend(prompt) && v.tap(send));test(send.clicks==1);
        AccessibilityNodeInfo duplicate=root.child("Send message");duplicate.clickable=true;
        test(!GeminiWindow.find(service,7,v).canSend(prompt));
        duplicate.visible=false;
        AccessibilityNodeInfo sensitive=root.child("Đăng nhập");
        test(!GeminiWindow.find(service,7,v).canSend(prompt));sensitive.visible=false;
        AccessibilityNodeInfo generated=root.child("Hình ảnh đã tạo");generated.longclick=true;
        AccessibilityNodeInfo share=root.child("Chia sẻ");share.clickable=true;
        AccessibilityNodeInfo save=root.child("Lưu");save.clickable=true;
        GeminiWindow result=GeminiWindow.find(service,7,v);
        test(result.openImage());test(result.download==null);test(result.menuSave==save);
        test(!GeminiRules.saveLabel("Share"));test(!GeminiRules.menuSave("Chia sẻ"));
        test(GeminiRules.saveLabel("Tải ảnh có kích thước đầy đủ xuống"));
        test(GeminiRules.sendLabel("Gửi tin nhắn")); test(!GeminiRules.sendLabel("Gửi phản hồi"));
        test(!GeminiRules.newChatLabel("Delete chat")); test(GeminiRules.newChatLabel("Cuộc trò chuyện mới"));
        String name="Gemini_Generated_Image_X.png";
        test(GeminiRules.freshFile(35,36,100,100,p,name));
        test(!GeminiRules.freshFile(35,35,100,100,p,name));
        test(!GeminiRules.freshFile(-1,36,100,100,p,name));
        test(!GeminiRules.freshFile(35,36,99,100,p,name));
        test(!GeminiRules.freshFile(35,36,100,100,"other",name));
        test(!GeminiRules.freshFile(35,36,100,100,p,"IMG_1234.jpg"));
        test(!GeminiRules.freshFile(35,36,100,100,p,null));
        test(!GeminiRules.freshFile(35,36,100,100,null,name));
        test(!GeminiRules.matches("",""));test(!GeminiRules.matches(null,prompt));
        test(GeminiRules.isGemini(7,7,g,true));test(!GeminiRules.isGemini(7,8,g,true));
        test(GeminiRules.hostedWindow(p,7,7,g,"Gemini"));
        test(GeminiRules.hostedWindow(p,7,7,g,"Google Gemini"));
        test(!GeminiRules.hostedWindow(p,7,7,g,"Google"));
        test(!GeminiRules.hostedWindow(p,7,7,g,"Gemini - Search"));
        test(!GeminiRules.hostedWindow(p,7,7,g,null));
        test(!GeminiRules.hostedWindow(p,7,7,"other","Gemini"));
        test(!GeminiRules.hostedWindow("other",7,7,g,"Gemini"));
        test(!GeminiRules.hostedWindow(p,0,0,g,"Gemini"));
        test(!GeminiRules.hostedWindow(p,7,0,g,"Gemini"));
        test(share.clicks==0);test(!GeminiRules.prompt("ABC","auto").contains("auto"));
        System.out.println("PASS: "+n+" simulated checks");
    }
}
''')
    compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
    subprocess.run(compiler+['-encoding','UTF-8','-d',d]+[str(x) for x in root.rglob('*.java')]+[str(src/f) for f in ('GeminiRules.java','GeminiWindow.java')],check=True)
    subprocess.run(['java','-cp',d,'vn.javis.iii.PilotTest'],check=True)
