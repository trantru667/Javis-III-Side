"""JVM tests of the actual ordinary-display adapter; Android policy is mocked, not device-tested."""
from pathlib import Path
import os, subprocess, tempfile
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii/StandardDisplay.java'
with tempfile.TemporaryDirectory() as tmp:
    root=Path(tmp)
    files=[]
    def fake(path,code):
        f=root/(path+'.java'); f.parent.mkdir(parents=True,exist_ok=True)
        f.write_text('package '+path.rsplit('/',1)[0].replace('/','.')+';\n'+code); files.append(f)
    fake('android/content/Context','''public class Context {public android.hardware.display.DisplayManager dm=new android.hardware.display.DisplayManager();public android.app.ActivityManager am=new android.app.ActivityManager();public <T>T getSystemService(Class<T> c){return c.cast(c==android.app.ActivityManager.class?am:dm);}}''')
    fake('android/content/Intent','''public class Intent {public Object component=new Object();public Object getComponent(){return component;}}''')
    fake('android/app/ActivityManager','''public class ActivityManager {public boolean allowed=false;public int last;public boolean isActivityStartAllowedOnDisplay(android.content.Context c,int id,android.content.Intent i){last=id;return allowed;}}''')
    fake('android/view/Surface','''public class Surface {public boolean valid=true;public boolean isValid(){return valid;}}''')
    fake('android/view/Display','''public class Display {public boolean valid=true;public final int id;public Display(int id){this.id=id;} public int getDisplayId(){return id;}public boolean isValid(){return valid;} }''')
    fake('android/hardware/display/VirtualDisplay','''public class VirtualDisplay {public android.view.Display d;public VirtualDisplay(int id){d=new android.view.Display(id);}public android.view.Display getDisplay(){return d;} public void release(){d.valid=false;}}''')
    fake('android/hardware/display/DisplayManager','''public class DisplayManager {public static final int VIRTUAL_DISPLAY_FLAG_PUBLIC=1,VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY=8;public int flags,calls,next=9;public boolean denied;public VirtualDisplay v;public VirtualDisplay createVirtualDisplay(String n,int w,int h,int dpi,android.view.Surface s,int f){calls++;flags=f;if(denied)throw new SecurityException();return v=new VirtualDisplay(next);}public android.view.Display getDisplay(int id){return v!=null && v.d.id==id && v.d.valid?new android.view.Display(id):null;}}''')
    fake('android/accessibilityservice/AccessibilityService','''import java.util.*;import android.view.accessibility.*;public class AccessibilityService {public Map<Integer,List<AccessibilityWindowInfo>> windows=new HashMap<>();public Map<Integer,List<AccessibilityWindowInfo>> getWindowsOnAllDisplays(){return windows;}}''')
    fake('android/view/accessibility/AccessibilityNodeInfo','''public class AccessibilityNodeInfo {public String pkg;public boolean visible=true;public AccessibilityNodeInfo(String p){pkg=p;}public CharSequence getPackageName(){return pkg;}public boolean isVisibleToUser(){return visible;}}''')
    fake('android/view/accessibility/AccessibilityWindowInfo','''public class AccessibilityWindowInfo {public static final int TYPE_APPLICATION=1;public int id,type=1;public AccessibilityNodeInfo root;public AccessibilityWindowInfo(int id,String p){this.id=id;root=new AccessibilityNodeInfo(p);}public int getDisplayId(){return id;}public int getType(){return type;}public AccessibilityNodeInfo getRoot(){return root;}}''')
    fake('vn/javis/iii/TestStandard','''import android.content.*;import android.view.*;import android.view.accessibility.*;import android.accessibilityservice.*;import java.util.*;
public class TestStandard {static int n;static void check(boolean b){n++;if(!b)throw new AssertionError("check "+n);} public static void main(String[] z){
Context c=new Context();Surface s=new Surface(); Intent i=new Intent();AccessibilityService svc=new AccessibilityService();
check(StandardDisplay.allowRoot(true));check(StandardDisplay.create(c,s,100,200,160)==null);check(c.dm.calls==0);
StandardDisplay.beginRequest();check(!StandardDisplay.allowRoot(true));s.valid=false;check(StandardDisplay.create(c,s,100,200,160)==null);s.valid=true;c.dm.denied=true;check(StandardDisplay.create(c,s,100,200,160)==null);c.dm.denied=false;
check(StandardDisplay.create(c,s,100,200,160)!=null);check(c.dm.flags==9);StandardDisplay.endRequest();check(StandardDisplay.allowRoot(true));
check(StandardDisplay.owns(c.dm,9));check(!StandardDisplay.owns(c.dm,0));check(!StandardDisplay.owns(c.dm,10));check(!StandardDisplay.allowLaunch(c,0,i));check(!StandardDisplay.allowLaunch(c,9,i));c.am.allowed=true;check(StandardDisplay.allowLaunch(c,9,i));check(c.am.last==9);
StandardDisplay.expect(9,"target");check(!StandardDisplay.verified(9,svc));svc.windows.put(0,List.of(new AccessibilityWindowInfo(0,"target")));check(!StandardDisplay.verified(9,svc));svc.windows.put(9,List.of(new AccessibilityWindowInfo(9,"wrong")));check(!StandardDisplay.verified(9,svc));svc.windows.put(9,List.of(new AccessibilityWindowInfo(0,"target")));check(!StandardDisplay.verified(9,svc));
AccessibilityWindowInfo w=new AccessibilityWindowInfo(9,"target");svc.windows.put(9,List.of(new AccessibilityWindowInfo(9,"wrong"),w));check(!StandardDisplay.verified(9,svc));svc.windows.put(9,List.of(w));check(StandardDisplay.verified(9,svc));check(StandardDisplay.manualAllowed(9,svc));check(!StandardDisplay.manualAllowed(0,svc));check(StandardDisplay.guard(9,"observe_screen",svc)==null);check(StandardDisplay.guard(0,"observe_screen",svc)!=null);check(StandardDisplay.guard(9,"tap",svc)!=null);check(StandardDisplay.guard(9,"launch_app",svc)!=null);w.root.visible=false;check(!StandardDisplay.manualAllowed(9,svc));check(StandardDisplay.guard(9,"observe_screen",svc)!=null);c.dm.v.release();check(!StandardDisplay.owns(c.dm,9));StandardDisplay.clear();check(StandardDisplay.guard(0,"tap",svc)!=null);check(!StandardDisplay.manualAllowed(0,svc));StandardDisplay.exitExperiment();check(StandardDisplay.guard(0,"tap",svc)==null);System.out.println("PASS: "+n+" ordinary-display simulation checks");}}''')
    compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
    subprocess.run(compiler+['-encoding','UTF-8','-d',tmp,*map(str,files),str(src)],check=True)
    subprocess.run(['java','-cp',tmp,'vn.javis.iii.TestStandard'],check=True)
