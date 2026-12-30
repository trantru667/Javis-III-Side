"""Compare 4.2.6 and the selected Side build after apktool d -r. Run on signed outputs."""
import sys,re,json
from versioning import read_version
version = read_version()[0]
from pathlib import Path
def read(root):
    return {p.relative_to(root).as_posix():p for d in ('smali','smali_classes2') for p in (root/d).rglob('*.smali')}
a,b=map(lambda arg: read(Path(arg)),sys.argv[1:3])
assert a and b and not (a.keys()-b.keys())
more=set(b)-set(a)
assert 'smali/vn/javis/iii/SideAction.smali' in more
for p in more:
    assert p=='smali/vn/javis/iii/SideAction.smali' or p.startswith(('smali_classes2/vn/javis/iii/Side','smali_classes2/vn/javis/iii/DisplayProbe','smali_classes2/vn/javis/iii/FloatSession$$ExternalSyntheticLambda')),p
changed=set()
for name,old in a.items():
    x,y=old.read_bytes(),b[name].read_bytes()
    if x==y: continue
    if x.replace(b'vn.javis.iii',b'vn.javis.iii.side').replace(b'"4.2.6"',f'"{version}"'.encode())==y: continue
    changed.add(name)
allowed={'smali/'+name+'.smali' for name in ('gv7','ju2','r8','p08','x00','ud','t9','id','jm4','vn/javis/iii/DisplayHost','vn/javis/iii/EtaHost')}
assert {p for p in changed if p.startswith('smali/')}==allowed,changed
for p in changed-allowed:
    assert p.startswith(('smali_classes2/vn/javis/iii/DisplayState','smali_classes2/vn/javis/iii/FloatSession','smali_classes2/vn/javis/iii/ScreenLink')),p
def sm(name):return b['smali/'+name+'.smali'].read_text()
assert sm('p08').count('SideAction;->row()Lo85;')==1
assert sm('p08').count('filled-new-array {v11, v13, v14}, [Lo85;')==1
assert json.dumps("Màn hình ảo") in sm('vn/javis/iii/SideAction')
assert sm('x00').count('FloatSession;->screenContext(')==1
assert sm('x00').count('DisplayHost;->start(')==1
assert sm('id').count('FloatSession;->sentDraft(')==1
for name in ('ud','r8','t9','id','jm4'):
    code=sm(name)
    edits=re.findall(r'iput-object (\w+), \w+, Lid;->K:Ljava/lang/String;',code)
    calls=re.findall(r'invoke-static \{(\w+)\}, Lvn/javis/iii/FloatSession;->(?:selection|sentDraft)\(',code)
    assert edits and edits==calls,name
side=b['smali_classes2/vn/javis/iii/SideLauncher.smali'].read_text()
probe=b['smali_classes2/vn/javis/iii/DisplayProbe.smali'].read_text()
assert sm('ju2').count('DisplayProbe;->bridgeSeconds(')==1
assert sm('ju2').count('DisplayProbe;->note(')==2
assert sm('gv7').count('DisplayProbe;->note(')==2
assert sm('gv7').count('DisplayProbe;->awaitDisplay(')==1
assert '->createSide(' in probe and '->requestRoot(' in probe
assert 'DisplayProbe;->run()' in side
for item in ('setLaunchDisplayId', '->revealSide(', '->restoreRunning(', '->startService(', 'android.intent.category.LAUNCHER'):
    assert item in side,item
for item in ('AgentModelClient','->getRootInActiveWindow','->exec(', '->getPrimaryClip','->getClipboard','HttpURLConnection'):
    assert item not in side,item
print('PASS: sidebar in original Compose row, draft and session bindings, virtual launch and context. No classes removed among',len(a),'originals.')
