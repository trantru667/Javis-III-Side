"""Usage: BUILD_TOOLS=/path/to/build-tools python3 verify.py base.apk fork.apk"""
import os,sys,subprocess,re
from zipfile import ZipFile
from pathlib import Path
from lxml import etree as E
bt=Path(os.environ["BUILD_TOOLS"])
base,fork=sys.argv[1:]
def dump(apk,what,*args):
    return subprocess.check_output([bt/'aapt','dump',what,apk,*args],text=True,errors='replace')
def resources(apk):
    return dict(re.findall(r'spec resource (0x\w+) [^:]+:([^:]+):',dump(apk,'resources')))
a,b=resources(base),resources(fork)
print(len(a),len(b),'resource IDs',sum(a[k]!=b.get(k) for k in a),'different')
assert a and all(b.get(k)==name for k,name in a.items()) and (set(b)-set(a))=={'0x7f0c0f7f'} and b['0x7f0c0f7f']=='string/javis_gemini_app_note',[(k,a[k],b.get(k)) for k in a if a[k]!=b.get(k)][:5]
def perms(apk):
    return sorted(s.replace('io.github.mangi.eta','vn.javis.iii.side.d') for s in dump(apk,'permissions').splitlines() if 'permission' in s)
added=set(perms(fork))-set(perms(base))
assert len(added)==1 and "moe.shizuku.manager.permission.API_V23" in next(iter(added)),added
assert set(perms(base))<=set(perms(fork))
print('Permission declarations:',len(perms(base)))
with ZipFile(base) as z,ZipFile(fork) as f:
    assert f.testzip() is None
    first=f.read("classes.dex")
    second=f.read("classes2.dex")
    for marker in [b'javis-gemini-app',b'Lvn/javis/iii/EtaHost;',b'Lvn/javis/iii/GeminiPilot;',b'GEMINI_APP_PILOT']:
        assert marker in first,marker
    for marker in [b"Lvn/javis/iii/GeminiPilot;",b"Lvn/javis/iii/GeminiPicker;",b"com.google.android.apps.bard",b"setLaunchDisplayId",b"getWindowsOnAllDisplays"]:
        assert marker in second,marker
    for marker in [b"x-goog-api-key",b"getRootInActiveWindow",b"performGlobalAction",b"getClipboard",b"HttpURLConnection",b"getPrimaryClip"]:
        assert marker not in second,marker
    def content(z):
        return {p:z.read(p) for p in z.namelist() if p.startswith(('lib/','assets/')) and not p.startswith('assets/dexopt/')}
    original,updated=content(z),content(f)
    assert updated.pop("assets/licenses/shizuku-api-MIT.txt") == (Path(__file__).resolve().parents[1]/"app/src/main/assets/licenses/shizuku-api-MIT.txt").read_bytes()
    assert original==updated
    assert f.read('res/xml/voice_interaction_service.xml')==z.read('res/N8.xml')
    print('Equal assets and native libraries:',len(content(z)))
badge=dump(fork,'badging')
from versioning import read_version
version,code=read_version()
assert f"versionName='{version}'" in badge and f"versionCode='{code}'" in badge
manifest=dump(fork,'xmltree','AndroidManifest.xml')
assert re.search(r'vn.javis.iii.GeminiPicker.*?android:exported.*?0x0',manifest,re.S)
assert re.search(r'vn.javis.iii.StandardDisplayTestActivity.*?android:exported.*?0x0',manifest,re.S)
launcher=next(a for a in manifest.split('E: activity (') if 'vn.javis.iii.ShizukuLaunchActivity' in a)
assert 'vn.javis.iii.side.d.shizuku.launch' in launcher and b'Lvn/javis/iii/ShizukuLaunchActivity;' in second
assert re.search(r'android:exported.*?0x0$',launcher,re.M) and re.search(r'android:excludeFromRecents.*?0xffffffff$',launcher,re.M)
assert 'vn.javis.iii.JavisShizukuProvider' in manifest and 'vn.javis.iii.side.d.shizuku' in manifest and 'moe.shizuku.manager.permission.API_V23' in manifest
assert 'android.permission.INTERACT_ACROSS_USERS_FULL' in manifest
assert b'Lvn/javis/iii/ShizukuDisplayService;' in second and b'Lrikka/shizuku/Shizuku;' in second
assert 'vn.javis.iii.ShizukuHoldService' in manifest and 'android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE' in manifest
assert all(x in second for x in [b'Lvn/javis/iii/ShizukuFrames;',b'Lvn/javis/iii/SideBackend;',b'Lvn/javis/iii/ShizukuHoldService;',b'Lvn/javis/iii/SideDisplayProfile;',b'Lvn/javis/iii/HyperOsLaunchPrompt;'])
for label in ["package: name='vn.javis.iii.side.d'","application-label-vi:'Javis III Side D'","name='io.github.mangi.eta.ui.MainActivity'","sdkVersion:'34'","native-code: 'arm64-v8a'"]:
    assert label in badge,label
assert '"vi"' in dump(fork,'xmltree','res/xml/locales_config.xml')
res=Path(__file__).resolve().parents[1]/'app/src/main/res'
vi=E.parse(res/'values-vi/javis_vi.xml').getroot()
labels={x.get('name') for x in vi}
assert len(labels)==len(vi)
print(len(labels),'unique translations')
for binary,opts in [('dexdump',['-c']),('zipalign',['-c','-P','16','4']),('apksigner',['verify','--verbose'])]:
    subprocess.run([bt/binary,*opts,fork],check=True)
