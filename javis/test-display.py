"""Exercise real session policy locally and verify that packaged DEX contains each integration point."""
import os, subprocess, tempfile, sys, re
from pathlib import Path
from collections import Counter
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii'
with tempfile.TemporaryDirectory() as d:
    compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
    subprocess.run(compiler+['-d',d,src/'DisplayState.java',here/'DisplayTest.java',src/'StagePolicy.java',here/'StageTest.java'],check=True)
    subprocess.run(['java','-cp',d,'vn.javis.iii.DisplayTest'],check=True)
    subprocess.run(['java','-cp',d,'vn.javis.iii.StageTest'],check=True)
if len(sys.argv)>1:
    keys=['DisplayHost.attach','DisplayHost.start','DisplayHost.idle','DisplayHost.conflict',
          'FloatSession.selected','FloatSession.previewInterval','DisplayPin.draw','DisplayPin.update','FloatSession.released','FloatSession.toggle']
    counts=Counter()
    with subprocess.Popen([Path(os.environ['BUILD_TOOLS'])/'dexdump','-d',sys.argv[1]],stdout=subprocess.PIPE) as proc:
        for row in proc.stdout:
            if b'invoke-static' not in row or b'Lvn/javis/iii/' not in row: continue
            m=re.search(rb'Lvn/javis/iii/(DisplayHost|FloatSession|DisplayPin|StageZoom|StagePolicy|FrameGate|TouchStream|ScreenLink);\.([a-zA-Z]+):',row)
            if m: counts['.'.join(x.decode() for x in m.groups())]+=1
    assert proc.returncode==0
    for k,n in zip(keys,[1,1,2,3,2,1,1,1,1,1]): assert counts[k]==n,(k,n,counts)
    assert counts['FloatSession.pinned']>=7 and counts['FloatSession.closeIdle']>=1,counts
    for key in ('StageZoom.toggle','StageZoom.render','StageZoom.height','StagePolicy.handoffBlock'):
        assert counts[key]==1,(key,counts)
    assert counts['StagePolicy.mainLaunchBlock']==2,counts
    assert counts['FloatSession.pinned']>=10,counts
    for name in ('attach','detach','beforeCapture'):
        assert counts['FrameGate.'+name]==1,counts
    assert counts['FrameGate.expand']==4 and counts['TouchStream.begin']==1,counts
    for name in ('frame','before','observed','annotate'):
        assert counts['ScreenLink.'+name]==1,counts
    from zipfile import ZipFile
    with ZipFile(sys.argv[1]) as z:
        for dex in ['classes.dex','classes2.dex']:
            content=z.read(dex)
            for marker in (b'FloatingPreview',b'AdaptiveEffort',b'EffortBridge',b'EffortRecovery',b'adaptive_gui_effort',b'Lvn/javis/iii/GuiResult;'):
                assert marker not in content,marker
        assert b'eta-vd-fullscreen-handoff' in z.read('classes.dex')
        assert b'DISPLAY_PINNED' in z.read('classes2.dex')
    print('PASS: native Compose pin, session, release and lifecycle hooks. No separate preview.')
