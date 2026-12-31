"""Verify selected-mode routing, per-chat ownership, explicit consent, target-bounded Agent tools."""
from pathlib import Path
import os,subprocess,tempfile
root=Path(__file__).resolve().parent.parent
src=root/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as t:
 p=Path(t)/'V14Test.java'
 p.write_text('''package vn.javis.iii;
import android.graphics.Rect;
import org.json.JSONObject;
public class V14Test {
 static int n; static void c(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args) throws Exception {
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
 n=0;
 Object owner=new Object();
 ShizukuAgentSnapshot.Snapshot s=new ShizukuAgentSnapshot.Snapshot();
 ShizukuAgentSnapshot.Node button=new ShizukuAgentSnapshot.Node(0,12,new Rect(1279,719,1280,720),"App","Button",true,"pkg");
 s.nodes.add(button);
 JSONObject info=s.publish(new JSONObject(),owner,21L);
 String id=info.optString("observation_id","");
 c(!id.isEmpty()&&info.opt("ui_nodes")!=null&&"screen".equals(info.opt("coordinate_space")));
 c(s.generationFor(owner)==21L);c(s.generationFor(new Object())==null);c(!s.owns(null));
 JSONObject action=new JSONObject().put("index",0);
 c(s.select("tap_element",action,1280,720)==null);
 c(s.select("tap_element",action.put("observation_id",id),1280,720)==button);
 s.publish(new JSONObject(),owner,22L);
 c(s.select("tap_element",action,1280,720)==null);c(s.generationFor(owner)!=21L);
 JSONObject point=new JSONObject().put("x",1279).put("y",719);
 c(s.select("tap",point,1280,720)==null);
 c(s.select("tap",point.put("coordinate_space","screen"),1280,720)==button);
 c(s.select("tap",point.put("coordinate_space","screenshot"),1280,720)==null);
 point.put("coordinate_space","normalized").put("x",999).put("y",999);
 c(s.select("tap",point,1280,720)==button);c(s.select("tap",point.put("x",1000),1280,720)==null);
 c(!s.same(new ShizukuAgentSnapshot.Node(0,13,button.bounds,"App","Button",true,"pkg")));
 c(!s.same(new ShizukuAgentSnapshot.Node(0,12,button.bounds,"Changed","Button",true,"pkg")));
 c(!s.same(new ShizukuAgentSnapshot.Node(0,12,button.bounds,"App","Button",true,"other")));
 System.out.println("PASS: "+n+" Shizuku generation, observation ID, window and coordinate checks");
 }}
 ''')
 (Path(t)/'Rect.java').write_text('''package android.graphics;
 public class Rect {
  public int left,top,right,bottom;
  public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}
  public Rect(){} public Rect(Rect r){} public boolean intersect(Rect r){return false;}
  public int centerX(){return (left+right)/2;} public int centerY(){return (top+bottom)/2;}
  public int width(){return right-left;} public int height(){return bottom-top;}
  public boolean contains(int x,int y){return left<=x&&top<=y&&x<right&&y<bottom;}
 }''')
 (Path(t)/'JSONObject.java').write_text('''package org.json;
 public class JSONObject {
  java.util.Map<String,Object> m=new java.util.HashMap<>();
  public JSONObject put(String k,Object v) throws JSONException {m.put(k,v);return this;}
  public Object opt(String k){return m.get(k);}
  public int optInt(String k,int d){return m.containsKey(k)?(int)m.get(k):d;}
  public String optString(String k,String d){return (String)m.getOrDefault(k,d);}
 }''')
 (Path(t)/'JSONArray.java').write_text('package org.json; public class JSONArray {public JSONArray put(Object v){return this;}}')
 sdk=os.environ['ANDROID_JAR']
 compiler=(['java','-jar',os.environ['ECJ_JAR'],'-1.8','-proc:none','-bootclasspath',
            sdk+os.pathsep+os.environ['BUILD_TOOLS']+'/core-lambda-stubs.jar']
           if os.getenv('ECJ_JAR') else ['javac','-cp',sdk])
 subprocess.run(compiler+['-encoding','UTF-8','-d',t,*Path(t).glob('*.java'),src/'ShizukuAgentPolicy.java',src/'ShizukuAgentSnapshot.java',src/'GeminiRules.java'],check=True)
 subprocess.run(['java','-cp',t+os.pathsep+sdk,'vn.javis.iii.V14Test'],check=True)
panel=(src/'ShizukuDisplayPanel.java').read_text()
bridge=(src/'ShizukuAgentBridge.java').read_text()
snap=(src/'ShizukuAgentSnapshot.java').read_text()
fl=(src/'FloatSession.java').read_text()
patch=(root/'javis/shizuku-agent.py').read_text()
assert 'ShizukuAgentBridge.bind(tools,chat)' in fl
assert 'if(ShizukuAgentBridge.selected(app)||ShizukuDisplayPanel.active())return 0' in fl
assert 'ShizukuAgentPolicy.intercept(selected(context),ShizukuDisplayPanel.active(),tool)' in bridge
assert 'if(!ShizukuAgentPolicy.acceptsDisplay' in bridge and 'ShizukuDisplayPanel.checked()' in bridge
assert 'ShizukuDisplayPanel.showAgent' in bridge and 'h.token()!=null' in bridge
assert 'who.equals(FloatSession.currentChat())' in bridge and 'who.equals(p.agentChat())' in bridge
assert 'if(agentRequested&&agentSwitch!=null)agentSwitch.setChecked(true)' in panel
assert 'agentConsent=selected;invalidateAgent()' in panel and '!agentConsent||closed' in panel
assert 'Shizuku.getUid()==2000&&Shizuku.checkSelfPermission()' in panel
assert '!holdReady||!rendered' in panel and '!geometryMatches()||!targetVisible()' in panel
assert '!previous.owns(tools)' in panel and 'SystemClock.uptimeMillis()-snapshotAt>20000' in panel
assert 'previous.generationFor(tools),generation' in panel and 'reading==this' in panel
assert 'read.scan()' in bridge and 'onMain(cancelled,()->read.tap(' in bridge
assert 'pendingTap!=outcome' in panel and 'SystemClock.uptimeMillis()>=deadline' in panel
assert 'fresh.same(selected)' in panel and 'targetAt(svc,selected.x(),selected.y(),selected)' in panel
assert 'manualTouch=true;invalidateAgent()' in panel and 'top.getId()!=selected.window' in panel
assert 'selected.host.contentEquals(root.getPackageName())' in panel
assert panel.count('ShizukuAgentSnapshot.matchesTarget(')==2 and 'if(!matchesTarget(target,id,top,root))' in snap
assert 'setDisplayId(clicked)' in panel and 'setDisplayId(Display.DEFAULT_DISPLAY)' not in panel
assert 'n.isPassword()||n.isEditable()' in snap and 'getWindowsOnAllDisplays().get(id)' in snap
assert 'id<=0' in snap and 'target.contentEquals(root.getPackageName())' in snap
assert 'cancelled.get()' in bridge and 'cancelled.get()' in panel
assert 'SHIZUKU_TOOL_UNSUPPORTED' in bridge and 'SHIZUKU_MAIN_DISABLED' in bridge
assert 'route(Landroid/content/Context;Ljava/lang/Object;Ljava/lang/String;Lorg/json/JSONObject;Ljava/util/concurrent/atomic/AtomicBoolean;Ljava/lang/Long;)' in patch
assert 'invoke-static/range {v16 .. v21}' in patch and '->observationGeneration(' in patch
assert 'Ljp;->f:Landroid/content/Context;' in patch
for i,reg in enumerate([8,0,13,11,8,2],16):assert f'move-object/from16 v{i}, v{reg}' in patch
release=bridge[bridge.index('if("release_gui"'):bridge.index('if(!ShizukuAgentPolicy.intercept')]
assert 'p.releaseAgent(tools)' in release and 'return null;' in release
kt=root/'app/src/main/kotlin/io/github/mangi/eta/agent/tool/AgentLocalTools.kt'
k=kt.read_text()
assert k.index('ShizukuAgentBridge.observationGeneration')<k.index('beforeToolExecution(effectiveName)')<k.index('ShizukuAgentBridge.route(context,')<k.index('guiControl?.release()')
assert 'goto/16 :goto_6' in patch and ':javis_native_route' in patch
for bad in ['Runtime.getRuntime','ProcessBuilder','appops set','pm grant','performAction(']:
 assert bad not in bridge+snap+panel
print('PASS: authorization-gated routing, session ownership, manual consent, fresh target node/tap, cancellation and no main fallback contracts')
