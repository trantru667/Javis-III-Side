"""Read class_data_items of both DEX files and match adapter member descriptors."""
import re,struct,sys,zipfile
from pathlib import Path
fields=set()
methods=set()
public_methods=set()
classes=set()
def scan(blob):
    def unpack(kind,offset): return struct.unpack_from('<'+kind,blob,offset)
    def u(offset): return unpack('I',offset)[0]
    def leb(offset):
        num=bits=0
        while True:
            b=blob[offset]
            num|=(b&127)<<bits
            offset+=1
            if b<128: return num,offset
            bits+=7
    def refs(slot,n):return range(u(slot+4),u(slot+4)+u(slot)*n,n)
    def string(offset):
        _,pos=leb(offset)
        return blob[pos:blob.index(b'\0',pos)].decode('utf8','replace')
    strings=[string(u(i)) for i in refs(56,4)]
    types=[strings[u(i)] for i in refs(64,4)]
    def proto(offset):
        params=u(offset+8)
        args=''.join(types[unpack('H',j)[0]] for j in range(params+4,params+4+2*u(params),2)) if params else ''
        return '('+args+')'+types[u(offset+4)]
    protos=[proto(i) for i in refs(72,12)]
    def member(offset,isMethod):
        c,t,s=unpack('HHI',offset)
        return types[c]+'->'+strings[s]+(protos[t] if isMethod else ':'+types[t])
    fs=[member(i,False) for i in refs(80,8)]
    ms=[member(i,True) for i in refs(88,8)]
    for item in refs(96,32):
        cls=types[u(item)]
        assert cls not in classes
        classes.add(cls)
        pos=u(item+24)
        if not pos:continue
        nums=[]
        for _ in range(4):
            x,pos=leb(pos);nums.append(x)
        for kind,n in enumerate(nums):
            idx=0
            for _ in range(n):
                delta,pos=leb(pos);idx+=delta
                access,pos=leb(pos)
                if kind<2: fields.add(fs[idx])
                else:
                    _,pos=leb(pos)
                    methods.add(ms[idx])
                    if access&1 and u(item+4)&1: public_methods.add(ms[idx])
with zipfile.ZipFile(sys.argv[1]) as z:
    for name in ['classes.dex','classes2.dex']: scan(z.read(name))
src=Path(__file__).with_name('EtaHost.smali').read_text()
src+='\n'+Path(__file__).with_name('DisplayHost.smali').read_text()
src+='\n'+Path(__file__).with_name('DisplayPin.smali').read_text()
src+='\n'+Path(__file__).with_name('StageZoom.smali').read_text()
src+='\nLvn/javis/iii/StagePolicy;->handoffBlock(Z)Ljava/lang/String;'
src+='\nLvn/javis/iii/StagePolicy;->mainLaunchBlock(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;'
src+='\n'+Path(__file__).with_name('SideAction.smali').read_text()
src+='\nLvn/javis/iii/FloatSession;->screenContext(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;'
src+='\nLvn/javis/iii/FloatSession;->selection(Ljava/lang/String;)V'
src+='\nLvn/javis/iii/FloatSession;->sentDraft(Ljava/lang/String;)V'
src+='\nLvn/javis/iii/DisplayProbe;->awaitDisplay(Landroid/hardware/display/DisplayManager;I)V'
src+='\nLvn/javis/iii/DisplayProbe;->bridgeUnavailable()V'
src+='\nLvn/javis/iii/DisplayProbe;->note(Ljava/lang/String;)V'
src+='\nLvn/javis/iii/DisplayProbe;->bridgeSeconds(J)J'
refs=set(re.findall(r'L[^\s;]+;->[^\s]+',src))
refs.update(['Lvn/javis/iii/GeminiPilot;->attach(Landroid/app/Activity;)V','Lvn/javis/iii/EtaHost;->dispatch(Lbh3;Lyg3;Lgy;)Ljava/util/ArrayList;','Lvn/javis/iii/EtaHost;->needsKey(Lbh3;)Z'])
refs.update([
    'Lvn/javis/iii/TouchStream;->begin(IIIJJZ)Lvn/javis/iii/TouchStream;',
    'Lvn/javis/iii/TouchStream;->move(J)V','Lvn/javis/iii/TouchStream;->finish(JZ)Z',
    'Lvn/javis/iii/TouchStream;->cancel()V',
    'Lvn/javis/iii/FrameGate;->attach(Landroid/media/ImageReader;Lvn/javis/iii/FrameGate$Sink;Landroid/os/Handler;)V',
    'Lvn/javis/iii/FrameGate;->detach(Landroid/media/ImageReader;)V',
    'Lvn/javis/iii/FrameGate;->expand(Z)V','Lvn/javis/iii/FrameGate;->beforeCapture()V',
    'Ldv7;->render(Landroid/media/ImageReader;Landroid/media/Image;)V',
    'Lvn/javis/iii/FrameGate$Sink;->render(Landroid/media/ImageReader;Landroid/media/Image;)V',
    'Lpv7;->touchStart(Lpv7;Lm37;J)V','Lpv7;->touch:Lvn/javis/iii/TouchStream;',
    'Lvn/javis/iii/ScreenLink;->frame()V',
    'Lvn/javis/iii/ScreenLink;->before(Ljava/lang/Object;Ljava/lang/Object;ILjava/lang/String;)Ljava/lang/String;',
    'Lvn/javis/iii/ScreenLink;->observed(Ljava/lang/Object;Z)Z',
    'Lvn/javis/iii/ScreenLink;->annotate(Ljava/lang/String;)Ljava/lang/String;'
])
refs.update([
    'Lvn/javis/iii/StandardDisplay;->allowRoot(Z)Z',
    'Lvn/javis/iii/StandardDisplay;->requested()Z',
    'Lvn/javis/iii/StandardDisplay;->create(Landroid/content/Context;Landroid/view/Surface;III)Landroid/hardware/display/VirtualDisplay;',
    'Lvn/javis/iii/StandardDisplay;->owns(Landroid/hardware/display/DisplayManager;I)Z',
    'Lvn/javis/iii/StandardDisplay;->guarded()Z',
])
bridge=set(re.findall(r'Lvn/javis/iii/ShizukuAgentBridge;->\S+',Path(__file__).with_name('shizuku-agent.py').read_text()))
assert len(bridge)==2
refs.update(bridge)
refs={s for s in refs if not s.startswith(('Ljava/','Landroid/'))}
assert refs <= methods|fields, sorted(refs-(methods|fields))
# Eta calls the Javis hooks from another package. Adapter constructors are local.
hooks={s for s in refs&methods if s.startswith('Lvn/javis/iii/') and '-><init>' not in s}
assert hooks <= public_methods, sorted(hooks-public_methods)
print('PASS:',len(refs),'adapter references resolved across',len(classes),'DEX classes')
