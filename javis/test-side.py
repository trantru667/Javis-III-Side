"""Exercise production state, screen handoff, draft promotion and session ownership.
Android UI and system service calls are test doubles. Does not need network or root.
"""
import os, subprocess, tempfile, zipfile
from pathlib import Path
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii'
jar=os.environ['ANDROID_JAR']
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
    fake('vn/javis/iii/ShizukuDisplayPanel','''class ShizukuDisplayPanel {
        static boolean opened;
        static boolean active(){return opened;}
        static void disable(){opened=false;}
        static void promote(String old,String id){}
    }''')
    fake('vn/javis/iii/ShizukuAgentBridge','''class ShizukuAgentBridge {
        static boolean chosen;
        static Object last; static String lastChat;
        static void bind(Object tools,String chat){last=tools;lastChat=chat;}
        static boolean selected(android.content.Context c){return chosen;}
    }''')
    fake('android/os/Looper','public class Looper {public static Looper getMainLooper(){return null;}}')
    fake('android/os/Handler','''public class Handler {
        public Handler(Looper looper){}
        public boolean post(Runnable r){r.run();return true;}
    }''')
    fake('vn/javis/iii/SideLauncher','''class SideLauncher {
        static SideTarget chosen;
        static void show(android.app.Activity a, SideTarget target){chosen=target;}
    }''')
    fake('vn/javis/iii/SideUi','''class SideUi {SideUi(android.app.Activity a){} static android.app.AlertDialog.Builder builder(android.app.Activity a){return null;} void style(android.app.AlertDialog d){} }''')
    fake('vn/javis/iii/FrameGate','''class FrameGate {
        static void wakePending(){}
        static long activePreview(long n){return n;}
    }''')
    with zipfile.ZipFile(jar) as sdk, zipfile.ZipFile(root/'stubs.jar','w') as stub:
        for path in sdk.namelist():
            if path.startswith('android/') and path.endswith('.class'):
                stub.writestr(path,sdk.read(path))
    jar=str(root/'stubs.jar')
    compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
    subprocess.run(compiler+['-cp',jar,'-d',tmp]+list(root.rglob('*.java'))+
                   [src/(x+'.java') for x in ('SideTarget','FloatSession','DisplayState','ScreenLink','DisplayProbe')]+[here/'SideTest.java',here/'ProbeTest.java'],check=True)
    subprocess.run(['java','-cp',tmp+os.pathsep+jar,'vn.javis.iii.SideTest'],check=True)
    subprocess.run(['java','-cp',tmp+os.pathsep+jar,'vn.javis.iii.ProbeTest'],check=True)
