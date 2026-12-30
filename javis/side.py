"""Add the third entry to the existing Compose shortcut list. Only for Eta 4.0.3."""
from pilot import sm,here,shutil,replace
import re
shutil.copy(here/'SideAction.smali',sm/'vn/javis/iii/SideAction.smali')
replace(sm/'p08.smali','filled-new-array {v11, v13}, [Lo85;', '''invoke-static {}, Lvn/javis/iii/SideAction;->row()Lo85;
    move-result-object v14
    filled-new-array {v11, v13, v14}, [Lo85;''')
# Follow the UI's own conversation ID, including new and deleted chats.
# Only the UUID allocation in the send path may promote an unbound composer.
session='Lvn/javis/iii/FloatSession;'
for name,n in [('ud',1),('r8',1),('t9',1),('id',6),('jm4',1)]:
    f=sm/(name+'.smali')
    def patch(m):
        method='sentDraft' if name=='id' and m[1]=='v9' else 'selection'
        return m[0]+'\n    invoke-static {'+m[1]+'}, '+session+'->'+method+'(Ljava/lang/String;)V'
    text,total=re.subn(r'iput-object (\w+), \w+, Lid;->K:Ljava/lang/String;',patch,f.read_text())
    assert total==n,(f,total)
    if name=='id':
        assert text.count('->sentDraft(')==1
        assert 'const-string v2, "conv-"' in text.split('->sentDraft(')[0][-430:]
    f.write_text(text)
# Per-turn screen context. v14 is the local tools instance until its B field is read.
x=sm/'x00.smali'
a='iget-object v13, v3, Lq10;->j:Ljava/lang/String;'
assert 'iget-object v14, v14, Ljp;->B:Lm67;' in x.read_text().split(a)[1][:2300]
replace(x,a,a+'''
    invoke-static {v14,v13}, Lvn/javis/iii/FloatSession;->screenContext(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v13''')

# Only a sidebar worker has an active DisplayProbe. The Agent and Gemini keep their existing timeouts.
probe='Lvn/javis/iii/DisplayProbe;'
def insert_in(path,method,old,new,count=1):
    file=sm/(path+'.smali')
    s=file.read_text()
    i=s.index(method)
    j=s.index('.end method',i)
    body=s[i:j]
    assert body.count(old)==count,(method,old,body.count(old))
    file.write_text(s[:i]+body.replace(old,new)+s[j:])
d='d(Landroid/content/Context;Ltz2;)Ljava/lang/Integer;'
start='k(Landroid/content/Context;Landroid/view/Surface;IIILtz2;Lxl6;)Lwa0;'
a='const-wide/16 v14, 0x4'
insert_in('ju2',start,a,a+'\n    invoke-static {v14,v15}, '+probe+'->bridgeSeconds(J)J\n    move-result-wide v14')
a='if-nez v17, :cond_0'
insert_in('ju2',start,a,a+'\n    invoke-static {}, '+probe+'->bridgeUnavailable()V')
for cls,method,log,cnt in [('ju2',start,'v1',2),('gv7',d,'v2',1),('gv7',d,'v1',1)]:
    a='invoke-static {'+log+', v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I'
    insert_in(cls,method,a,'invoke-static {v0}, '+probe+'->note(Ljava/lang/String;)V\n    '+a,cnt)
a='invoke-virtual {v15, v1, v10}, Landroid/hardware/display/DisplayManager;->registerDisplayListener(Landroid/hardware/display/DisplayManager$DisplayListener;Landroid/os/Handler;)V'
insert_in('gv7',d,a,'invoke-static {v15,v4}, '+probe+'->awaitDisplay(Landroid/hardware/display/DisplayManager;I)V\n    '+a)
