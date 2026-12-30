"""Verify selected-mode routing, per-chat ownership, explicit consent, target-bounded Agent tools."""
from pathlib import Path
import os,subprocess,tempfile
root=Path(__file__).resolve().parent.parent
src=root/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as t:
 p=Path(t)/'V14Test.java'
 p.write_text('''package vn.javis.iii;
public class V14Test {
 static int n; static void c(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args){
 c(ShizukuAgentPolicy.intercept(true,false,"launch_app"));c(ShizukuAgentPolicy.intercept(false,true,"launch_app"));
 c(!ShizukuAgentPolicy.intercept(false,false,"launch_app"));c(!ShizukuAgentPolicy.intercept(true,false,"search_apps"));
 for(String s:new String[]{"observe_screen","get_current_context","tap","tap_element","open_uri","present_to_user","get_clipboard","input_text","swipe","release_gui","browser_use","app_functions"})
 c(ShizukuAgentPolicy.intercept(true,false,s));
 c(!ShizukuAgentPolicy.intercept(false,false,"tap"));c(!ShizukuAgentPolicy.intercept(true,true,"web_search"));
 c(ShizukuAgentPolicy.validOwner("a","a","a"));c(ShizukuAgentPolicy.validOwner("a","a",null));
 c(!ShizukuAgentPolicy.validOwner("a","a","b"));c(!ShizukuAgentPolicy.validOwner("a","b","a"));
 c(!ShizukuAgentPolicy.validOwner(null,"a","a"));c(!ShizukuAgentPolicy.validOwner("a",null,"a"));
 c(ShizukuAgentPolicy.acceptsDisplay("virtual"));c(ShizukuAgentPolicy.acceptsDisplay("auto"));c(!ShizukuAgentPolicy.acceptsDisplay("main"));
 c(!ShizukuAgentPolicy.acceptsDisplay("0"));c(!ShizukuAgentPolicy.acceptsDisplay(null));
 System.out.println("PASS: "+n+" selected-backend and chat ownership policy checks");
 }}
 ''')
 compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
 subprocess.run(compiler+['-encoding','UTF-8','-d',t,str(src/'ShizukuAgentPolicy.java'),str(p)],check=True)
 subprocess.run(['java','-cp',t,'vn.javis.iii.V14Test'],check=True)
panel=(src/'ShizukuDisplayPanel.java').read_text()
bridge=(src/'ShizukuAgentBridge.java').read_text()
snap=(src/'ShizukuAgentSnapshot.java').read_text()
fl=(src/'FloatSession.java').read_text()
patch=(root/'javis/shizuku-agent.py').read_text()
assert 'ShizukuAgentBridge.bind(tools,chat)' in fl
assert 'if(ShizukuAgentBridge.selected(app)||ShizukuDisplayPanel.active())return 0' in fl
assert 'ShizukuAgentPolicy.intercept(selected(FloatSession.app),ShizukuDisplayPanel.active(),tool)' in bridge
assert 'if(!ShizukuAgentPolicy.acceptsDisplay' in bridge and 'ShizukuDisplayPanel.checked()' in bridge
assert 'ShizukuDisplayPanel.showAgent' in bridge and 'h.token()!=null' in bridge
assert 'who.equals(FloatSession.currentChat())' in bridge and 'who.equals(p.agentChat())' in bridge
assert 'if(agentRequested&&agentSwitch!=null)agentSwitch.setChecked(true)' in panel
assert 'agentConsent=selected;invalidateAgent()' in panel and '!agentConsent||closed' in panel
assert 'Shizuku.getUid()==2000&&Shizuku.checkSelfPermission()' in panel
assert '!holdReady||!rendered' in panel and '!geometryMatches()||!targetVisible()' in panel
assert 'snapshotOwner!=tools' in panel and 'SystemClock.uptimeMillis()-snapshotAt>20000' in panel
assert 'fresh.same(selected)' in panel and 'targetAt(svc,selected.x(),selected.y())' in panel
assert 'setDisplayId(clicked)' in panel and 'setDisplayId(Display.DEFAULT_DISPLAY)' not in panel
assert 'n.isPassword()||n.isEditable()' in snap and 'getWindowsOnAllDisplays().get(id)' in snap
assert 'id<=0' in snap and 'target.contentEquals(root.getPackageName())' in snap
assert 'cancelled.get()' in bridge and 'cancelled.get()' in panel
assert 'SHIZUKU_TOOL_UNSUPPORTED' in bridge and 'SHIZUKU_MAIN_DISABLED' in bridge
assert 'route(Ljava/lang/Object;Ljava/lang/String;Lorg/json/JSONObject;Ljava/util/concurrent/atomic/AtomicBoolean;)' in patch
assert 'goto/16 :goto_6' in patch and ':javis_native_route' in patch
for bad in ['Runtime.getRuntime','ProcessBuilder','appops set','pm grant','performAction(']:
 assert bad not in bridge+snap+panel
print('PASS: authorization-gated routing, session ownership, manual consent, fresh target node/tap, cancellation and no main fallback contracts')
