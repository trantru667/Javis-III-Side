"""Compare decoded code from both signed APKs. Use apktool d -r on each first."""
import sys
from pathlib import Path

before,after=(Path(arg) for arg in sys.argv[1:3])
def code(path):
    return {p.relative_to(path).as_posix():p for d in ('smali','smali_classes2') for p in (path/d).rglob('*.smali')}
a,b=code(before),code(after)
assert a and b
assert not (a.keys()-b.keys())
added=b.keys()-a.keys()
changed={name for name,f in a.items() if f.read_bytes()!=b[name].read_bytes()}
print('Identical original classes:',len(a)-len(changed),'of',len(a))
print('Added:',sorted(added))
print('Changed:',sorted(changed)[:30])
versions={'smali/'+name+'.smali' for name in ('im5','pj1','o05','mf4')}
screen={'smali/'+name+'.smali' for name in ('c00','e00','f00','gv7','x00','xp3','dv7','g06','o9','pv7','tn0','jp','rv0')}
ex='smali_classes2/vn/javis/iii/'
screen.update(['smali/vn/javis/iii/DisplayHost.smali',ex+'FloatSession.smali',ex+'FloatSession$Host.smali'])
expected={'smali/vn/javis/iii/StageZoom.smali'}
expected.update(ex+n+'.smali' for n in ('StageMetrics','StagePolicy','FramePacing','FrameGate','FrameGate$Sink','TouchStream','TouchStream$1','ScreenLink','ScreenLink$Read'))
for n in ('TouchStream','FrameGate'):
    expected.update(ex+n+'$$ExternalSyntheticLambda'+str(i)+'.smali' for i in range(3))
assert added==expected,sorted(added^expected)
assert changed==versions|screen, sorted(changed^(versions|screen))[:40]
for name in versions:
    assert a[name].read_bytes().replace(b'"4.2.1"',b'"4.2.6"')==b[name].read_bytes(),name
for label in ('l35','m25','tx','l51','z5','m2'):
    assert 'smali/'+label+'.smali' in a and 'smali/'+label+'.smali' not in changed
print('PASS: only display, handoff classes and version labels differ from 4.2.1')
