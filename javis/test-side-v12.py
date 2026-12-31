"""Landscape/portrait coordinate and narrow manual launch-dialog policy checks."""
from pathlib import Path
import subprocess,tempfile,os
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as t:
 p=Path(t)/'V12Test.java'
 p.write_text('''package vn.javis.iii;
public class V12Test{
 static int n;static void c(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 static void coord(float[] point,float x,float y){c(point!=null);c(Math.abs(point[0]-x)<0.1f);c(Math.abs(point[1]-y)<0.1f);}
 public static void main(String[] args){
 SideDisplayProfile d=SideDisplayProfile.PORTRAIT,l=SideDisplayProfile.LANDSCAPE;
 c(SideDisplayProfile.choose(null,0)==l);c(SideDisplayProfile.choose(null,6)==l);
 c(SideDisplayProfile.choose(null,8)==l);c(SideDisplayProfile.choose(null,11)==l);
 c(SideDisplayProfile.choose(null,-1)==d);c(SideDisplayProfile.choose("portrait",0)==d);c(SideDisplayProfile.choose("landscape",1)==l);
 c(d.matchesLogical(720,1280,0));c(l.matchesLogical(1280,720,0));c(!l.matchesLogical(720,1280,1));c(!l.matchesLogical(1280,720,2));
 coord(d.map(180,320,360,640),360,640);
 coord(l.map(320,180,640,360),640,360);
 coord(l.map(320,320,640,640),640,360);
 c(l.map(320,20,640,640)==null);c(l.map(320,630,640,640)==null);
 c(d.map(1,320,640,640)==null);c(d.map(Float.NaN,1,640,640)==null);
 c(d.map(1,1,0,640)==null);c(l.map(640,360,640,360)==null);
 String text="Đã kích hoạt khởi chạy Cho phép Javis III Side D mở SAHHT SL? Cho phép một lần Luôn cho phép Từ chối";
 c(LaunchPromptPolicy.launchQuestion(text,"Javis III Side D","SAHHT SL"));
 c(!LaunchPromptPolicy.launchQuestion(text,"Javis III Side D","Unrelated"));
 c(!LaunchPromptPolicy.launchQuestion("Cho phép Javis III Side D mở SAHHT SL?","Javis III Side D","SAHHT SL"));
 c(!LaunchPromptPolicy.launchQuestion(text,"Other App","SAHHT SL"));
 c(!LaunchPromptPolicy.launchQuestion(text,"Javis III Side D",""));
 c(LaunchPromptPolicy.launchQuestion("Chain start Allow Javis III Side D to open Example? Always allow Deny","Javis III Side D","Example"));
 c(LaunchPromptPolicy.action("Cho phép một lần")==1);c(LaunchPromptPolicy.action("Luôn cho phép")==2);c(LaunchPromptPolicy.action("Từ chối")==3);
 c(LaunchPromptPolicy.action("Allow")==0);c(LaunchPromptPolicy.action("OK")==0);
 c(LaunchPromptPolicy.knownSystemPackage("com.miui.securitycenter"));c(!LaunchPromptPolicy.knownSystemPackage("com.example.fake"));
 LaunchPromptPolicy.Permit permit=new LaunchPromptPolicy.Permit(24,4,"com.miui.securitycenter",1000);
 c(permit.matches(24,4,"com.miui.securitycenter",1000));c(!permit.matches(0,4,"com.miui.securitycenter",1000));c(!permit.matches(24,5,"com.miui.securitycenter",1000));
 c(!permit.matches(24,4,"com.android.systemui",1000));c(!permit.matches(24,4,"com.miui.securitycenter",21000));
 System.out.println("PASS: "+n+" orientation, mapped-touch and launch-dialog policy checks");
 }}
''')
 compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
 subprocess.run(compiler+['-encoding','UTF-8','-d',t,str(src/'SideDisplayProfile.java'),str(src/'LaunchPromptPolicy.java'),str(p)],check=True)
 subprocess.run(['java','-cp',t,'vn.javis.iii.V12Test'],check=True)
panel=(src/'ShizukuDisplayPanel.java').read_text()
prompt=(src/'HyperOsLaunchPrompt.java').read_text()
for marker in ['profilePrefs.edit().putString','a.geometry.width,a.geometry.height','profile.map(x,y','geometryMatches()',
               'promptPermit=null','p.hits(svc,point[0],point[1])','ACTION_APPLICATION_DETAILS_SETTINGS','ACTION_MANAGE_APPLICATIONS_SETTINGS',
               'targetAt(svc,point[0],point[1],null)','setLaunchDisplayId(id)']:
 assert marker in panel,marker
assert 'FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP' in prompt
assert 'getWindowsOnAllDisplays().get(display)' in prompt
assert 'getLayer()>layer' in prompt
for bad in ['performAction(', 'Runtime.getRuntime','ProcessBuilder','appops set','pm grant']:
 assert bad not in prompt+panel,bad
assert panel[panel.index('private void tap('):panel.index('String agentChat()')].count('svc.dispatchGesture(')==1
assert 'action==MotionEvent.ACTION_UP' in panel and 'ACTION_DOWN' in panel and 'getScaledTouchSlop' in panel
assert 'node.isPassword()||node.isEditable()' in prompt
print('PASS: manual-only launch prompt and official settings handoff contracts')
