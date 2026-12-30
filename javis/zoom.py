"""Keep the stock Compose stage in the original window, with no task migration."""
from pilot import sm,here,shutil,replace
zoom='Lvn/javis/iii/StageZoom;'
shutil.copy(here/'StageZoom.smali',sm/'vn/javis/iii/StageZoom.smali')
p=sm/'e00.smali'
s=p.read_text()
i=s.rindex('    iput-boolean v2, p0, Lf00;->w:Z',0,s.index('"eta-vd-fullscreen-handoff"'))
j=s.index('    sget-object p0, Lop7;->a:Lop7;',i)
assert 'Lkt2;->V(' in s[i:j] and ':pswitch' not in s[i:j]
# v0 is scratch before the native click path. An already enlarged stage can
# always shrink, including after tapping Unpin while enlarged.
p.write_text(s[:i]+"""    invoke-static {}, Lvn/javis/iii/StageZoom;->active()Z
    move-result v0
    if-nez v0, :javis_local_zoom
    invoke-static {}, Lvn/javis/iii/FloatSession;->pinned()Z
    move-result v0
    if-eqz v0, :javis_stock_fullscreen
    :javis_local_zoom
    invoke-static {}, Lvn/javis/iii/StageZoom;->toggle()V
    goto :javis_stage_done
    :javis_stock_fullscreen
"""+s[i:j]+"    :javis_stage_done\n"+s[j:])
replace(sm/'c00.smali','invoke-static/range {v8 .. v29}, Llv;->a(Lvw;Ltw;', 'invoke-static/range {v8 .. v29}, '+zoom+'->render(Lvw;Ltw;')
def within(f,method,a,b):
 p=sm/(f+'.smali')
 s=p.read_text()
 i=s.index(method)
 j=s.index('.end method',i)
 assert s[i:j].count(a)==1,(f,a)
 p.write_text(s[:i]+s[i:j].replace(a,b)+s[j:])
# Back collapses zoom before collapsing the original capsule.
a='.method public final c()V\n    .locals 2'
replace(sm/'f00.smali',a,a+f'''
    invoke-static {{}}, {zoom}->reset()Z
    move-result v0
    if-eqz v0, :normal_collapse
    return-void
    :normal_collapse''')
a='.method public final l()V\n    .locals 3'
replace(sm/'f00.smali',a,a+'\n    invoke-static {}, '+zoom+'->reset()Z')
a='invoke-static {}, Lvn/javis/iii/FloatSession;->released()V'
replace(sm/'gv7.smali',a,a+'\n    invoke-static {}, '+zoom+'->reset()Z')
stage='.method public static final v(Liv7;'
a='sget-object v6, Lm2;->z:Lqu0;'
within('xp3',stage,a,f'''invoke-static {{}}, {zoom}->active()Z
    move-result v6
    if-eqz v6, :regular_matte
    move-object/from16 v6,p9
    if-eqz v6, :regular_matte
    move-object v4,v6
    :regular_matte
    {a}''')
a='iput-object v11, v5, Lnv7;->n:Lxq4;'
within('xp3',stage,a,'move-object/from16 v11,p9\n    '+a)
within('xp3',stage,'const/high16 v4, 0x43a80000    # 336.0f',f'invoke-static {{}}, {zoom}->height()F\n    move-result v4')
a='const v2, 0x7f0c058d'
p=sm/'xp3.smali'
s=p.read_text()
i=s.index(a)
j=s.index('move-result-object v6',i)+len('move-result-object v6')
s=s[:i]+f'''invoke-static {{}}, {zoom}->active()Z
    move-result v2
    if-eqz v2, :regular_label
    const-string v6, "Thu nhỏ"
    goto :zoom_label
    :regular_label
    '''+s[i:j]+'\n    :zoom_label'+s[j:]
p.write_text(s)

# The ordinary 4.2.1 display-owner check still runs before this check.
a=':javis_present\n    iget-object v7, p0, Lx00;->b:Lq03;'
replace(sm/'x00.smali',a,''':javis_present
    invoke-static {}, Lvn/javis/iii/FloatSession;->pinned()Z
    move-result v7
    invoke-static {v7}, Lvn/javis/iii/StagePolicy;->handoffBlock(Z)Ljava/lang/String;
    move-result-object v7
    if-eqz v7, :stock_present
    return-object v7
    :stock_present
    iget-object v7, p0, Lx00;->b:Lq03;''')
# Also protect already queued UI handoffs while holding the controller lock.
# cond_10 exits the monitor and returns false without releasing the display.
a='if-nez v3, :cond_10\n\n    .line '
method='.method public static f(Landroid/content/Context;Ltz2;)Z'
s=(sm/'gv7.smali').read_text().split(method)[1].split('.end method')[0]
assert ':cond_10\n    monitor-exit v2' in s
assert 'iget-boolean v3, v4, Liv7;->h:Z' in s[:s.index(a)]
within('gv7',method,a,'''if-nez v3, :cond_10
    invoke-static {}, Lvn/javis/iii/FloatSession;->pinned()Z
    move-result v3
    '''+a)
