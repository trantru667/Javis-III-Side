"""JVM policy checks and source wiring. Real Shell permission/ROM/IME are device-only tests."""
from pathlib import Path
import subprocess,tempfile,os
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as t:
    p=Path(t)/'Test.java'
    p.write_text('''package vn.javis.iii;
public class Test {static int n; static void c(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
public static void main(String[] args){
 c(ShizukuPolicy.allowedCaller(2000,10101,10101,false));
 c(!ShizukuPolicy.allowedCaller(0,10101,10101,false));
 c(!ShizukuPolicy.allowedCaller(1000,10101,10101,false));
 c(!ShizukuPolicy.allowedCaller(2000,10101,10102,false));
 c(!ShizukuPolicy.allowedCaller(2000,10101,2000,false));
 c(ShizukuPolicy.allowedCaller(2000,10101,2000,true));
 c(!ShizukuPolicy.allowedCaller(2000,-1,2000,true));
 c(!ShizukuPolicy.allowedCaller(2000,2000,2000,false));
 c(ShizukuPolicy.validSize(720,1280,280));
 c(!ShizukuPolicy.validSize(319,1280,280));c(!ShizukuPolicy.validSize(1441,1280,280));
 c(!ShizukuPolicy.validSize(720,319,280));c(!ShizukuPolicy.validSize(720,2561,280));
 c(!ShizukuPolicy.validSize(720,1280,119));c(!ShizukuPolicy.validSize(720,1280,481));
 c((ShizukuPolicy.FLAGS & ((1<<2)|(1<<4)|(1<<5)|(1<<12)))==0);
 c((ShizukuPolicy.FLAGS & ((1<<8)|(1<<10)|(1<<14)|(1<<16)))==((1<<8)|(1<<10)|(1<<14)|(1<<16)));
 c(ShizukuPolicy.hasRequired(ShizukuPolicy.REQUIRED));
 c(!ShizukuPolicy.hasRequired(ShizukuPolicy.REQUIRED ^ (1<<7)));
 c(!ShizukuPolicy.hasRequired(ShizukuPolicy.REQUIRED ^ (1<<11)));
 c(!ShizukuPolicy.hasRequired(ShizukuPolicy.REQUIRED ^ (1<<12)));
 System.out.println("PASS: "+n+" Shizuku ADB policy checks");}}
''')
    compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
    subprocess.run(compiler+['-d',t,str(src/'ShizukuPolicy.java'),str(p)],check=True)
    subprocess.run(['java','-cp',t,'vn.javis.iii.Test'],check=True)
service=(src/'ShizukuDisplayService.java').read_text()
panel=(src/'ShizukuDisplayPanel.java').read_text()
launcher=(src/'SideLauncher.java').read_text()
for marker in ['linkToDeath','checkSelfPermission("android.permission.ADD_TRUSTED_DISPLAY")','release()','ShizukuPolicy.allowedCaller','10*60*1000L']:
    assert marker in service,marker
for bad in ['Runtime.getRuntime','ProcessBuilder','setenforce','pm grant','setDisplayImePolicy','ALWAYS_UNLOCKED']:
    assert bad not in service,bad
for marker in ['Shizuku.getUid()!=2000','Shizuku.requestPermission','Shizuku.bindUserService','Shizuku.unbindUserService',
               'isActivityStartAllowedOnDisplay(owner,id,intent)','setLaunchDisplayId(id)','setDisplayId(id)','targetVisible()',
               'StandardDisplay.setShizukuGuard(true)','StandardDisplay.setShizukuGuard(false)','testPassed']:
    assert marker in panel,marker
assert 'ShizukuDisplayPanel.show' in launcher and 'SideUi.builder' in launcher
assert 'Attempt a=attempt;attempt=null' in panel
assert 'if(current(this))fail("SERVICE_DISCONNECTED' in panel
assert 'if(fault==null)fault=msg' in panel
assert 'onActivityStopped' in panel and 'setVisible(false)' in panel
assert 'private void detachUi()' in panel and 'old.dismiss()' in panel
assert 'ShizukuDisplayPanel.reveal(a)' in launcher
assert 'preferred_backend' in launcher and ('setOnCheckedChangeListener' in launcher or 'setOnItemSelectedListener' in launcher)
frames=(src/'ShizukuFrames.java').read_text()
assert 'ImageReader.newInstance' in frames and 'acquireLatestImage' in frames and 'void visible' in frames
assert 'TextureView' not in panel
assert 'ShizukuHoldService.start(app,holdToken)' in panel and 'ShizukuHoldService.stop(app)' in panel
print('PASS: Shizuku lifecycle, detachable frame surface, explicit consent, display-target and UI routing contracts')
