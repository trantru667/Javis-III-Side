"""Apply retention hooks only to the exact controller and runtime from the pinned release."""
from pilot import sm, here, shutil, replace
host='Lvn/javis/iii/DisplayHost;'
session='Lvn/javis/iii/FloatSession;'
shutil.copy(here/'DisplayHost.smali',sm/'vn/javis/iii/DisplayHost.smali')
eta=sm/'io/github/mangi/eta'
a='invoke-static {p0}, Lvn/javis/iii/GeminiPilot;->attach(Landroid/app/Activity;)V'
replace(eta/'ui/MainActivity.smali',a,a+'\n    invoke-static {p0}, '+host+'->attach(Landroid/app/Activity;)V')
replace(eta/'agent/runtime/AgentRuntimeService.smali','Lgv7;->i(Landroid/content/Context;Ltz2;Lv77;)V',
    host+'->idle(Landroid/content/Context;Ltz2;Lv77;)V',2)
x=sm/'x00.smali'
# The parent executor is v14. v12 is the RunRequest. Child tools have no implicit access.
a='move-result-object v14\n    :try_end_2f'
assert 'Lq10;' in x.read_text().split(a)[0][-260:]
replace(x,a,'move-result-object v14\n    invoke-static {v14,v12}, '+host+'->start(Ljp;Lq10;)V\n    :try_end_2f')
a='iput p1, p0, Ljp;->t:I'
replace(sm/'gp.smali',a,a+'\n    invoke-static {p0,p1}, '+session+'->selected(Ljava/lang/Object;I)V',2)
# At all three sites the scratch register is immediately overwritten in the original.
for name,owner,tmp,call in [
    ('launch','v1','v9','{v3, v7}, Lgv7;->d('),
    ('uri','v1','v0','{v4, v11}, Lgv7;->d('),
    ('present','p0','v7','{v0, v7}, Lgv7;->f(')]:
    a='invoke-static '+call if name!='present' else 'iget-object v7, p0, Lx00;->b:Lq03;'
    replace(x,a,f'''invoke-static {{{owner}}}, {host}->conflict(Lx00;)Ljava/lang/String;
    move-result-object {tmp}
    if-eqz {tmp}, :javis_{name}
    return-object {tmp}
    :javis_{name}
    '''+a)
# An explicit main launch has its own reason even without a virtual backend.
a='.method public static b(ZZLa51;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lx41;\n    .locals 2'
replace(sm/'c51.smali',a,a+'\n    sget-object v0, La51;->i:La51;\n    if-eq p2, v0, :cond_1')
# Preserve the parsed display before v7 is reused. The JSON argument in p1 is dead.
a='iget-object v6, v5, Lx41;->a:Ly41;'
replace(x,a,'invoke-virtual {v7}, Ljava/lang/Enum;->name()Ljava/lang/String;\n    move-result-object p1\n    '+a)
# Check both physical starts after cancellation and before clearing the active display.
for label,plan,tmp,request in [
    ('1d','v5','v4','move-object/from16 v4, p1'),
    ('12','v9','v5','const-string v5, "AUTO"')]:
    start=x.read_text().index(':cond_'+label+'\n    iget-object v0, v1, Lx00;->g:Ljava/lang/Object;')
    before=x.read_text()[start:].split('iget-object v0, v1, Lx00;->f:Lq03;',1)[0]
    assert len(before)<400 and 'invoke-virtual {v0}, Lx6;->a()Ljava/lang/Object;' in before
    replace(x,before,before+f'''{request}
    iget-object v0, {plan}, Lx41;->b:Ljava/lang/String;
    invoke-static {{{tmp},v0}}, Lvn/javis/iii/StagePolicy;->mainLaunchBlock(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v0
    if-eqz v0, :javis_main_allowed
    return-object v0
    :javis_main_allowed
    ''')
a='sget-wide v6, Lgv7;->l:J'
replace(sm/'dv7.smali',a,'invoke-static {v4,v5}, '+session+'->previewInterval(J)J\n    move-result-wide v4\n    '+a)
pin='Lvn/javis/iii/DisplayPin;'
service='Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;'
rs=eta/'agent/runtime/AgentRuntimeService.smali'
shutil.copy(here/'DisplayPin.smali', sm/'vn/javis/iii/DisplayPin.smali')
# In the original stage after the first spacer. v2/v3 used to hold the accent but
# the spacer has since overwritten v2, so read p1/p2 again.
a='const v2, 0x7f0c058d'
replace(sm/'xp3.smali',a,f'''move-wide/from16 v2, p1
    invoke-static {{v2,v3,v5}}, {pin}->draw(JLf13;)V
    const/high16 v2, 0x40c00000
    invoke-static {{v11,v2}}, Lxm6;->n(Lxq4;F)Lxq4;
    move-result-object v2
    invoke-static {{v5,v2}}, Lrs2;->f(Lf13;Lxq4;)V
    {a}''')
def within(method,old,new):
    s=rs.read_text()
    i=s.index('.method public final '+method+'\n')
    j=s.index('.end method',i)
    body=s[i:j]
    assert body.count(old)==1,(method,old)
    rs.write_text(s[:i]+body.replace(old,new)+s[j:])
# Preserve both the Compose stage and its invisible gesture proxy during rebind.
a=':cond_0'
within('c(Ld36;)V',a+'\n    iget-object v0, p0, '+service+'->h:Landroid/os/Handler;',f'''{a}
    invoke-static {{}}, {session}->pinned()Z
    move-result v0
    if-eqz v0, :normal_bind
    iget-object v0, p0, {service}->p:Ld36;
    if-eqz v0, :set_run
    const/4 v1, 0x0
    iput-object v1, v0, Ld36;->k:Lc36;
    :set_run
    iput-object p1, p0, {service}->p:Ld36;
    return-void
    :normal_bind
    iget-object v0, p0, {service}->h:Landroid/os/Handler;''')
# GUI release often happens before the run is finalized.
a='invoke-virtual {p1}, Lf00;->l()V'
replace(sm/'f10.smali',a,f'''invoke-static {{}}, {session}->pinned()Z
    move-result p1
    if-nez p1, :goto_4
    invoke-virtual {{p0}}, {service}->o()Lf00;
    move-result-object p1
    {a}''')
# Skip the separate half-screen terminal card only in pin mode.
a='invoke-virtual {v0, p1}, Lf00;->q(Lvw;)V'
within('j(Lvw;)V',a,a+f'''
    invoke-static {{}}, {session}->pinned()Z
    move-result v0
    if-eqz v0, :normal_card
    invoke-virtual {{p0}}, {service}->e()V
    return-void
    :normal_card''')
# Clear the old run and let the stock registry perform pause / external-owner
# checks. Keep all native WM references together and never skip onDestroy.
a='iput-object v1, p0, '+service+'->p:Ld36;'
within('e()V',a,a+f'''
    invoke-static {{}}, {session}->pinned()Z
    move-result v0
    if-nez v0, :after_windows''')
a='iput-object v1, v0, Lf00;->m:Landroid/view/WindowManager;'
within('e()V',a,a+'\n    :after_windows')
a='invoke-virtual {p0}, Landroid/app/Service;->stopSelf()V'
within('e()V',a,f'''invoke-static {{}}, {session}->pinned()Z
    move-result v0
    if-eqz v0, :stop_service
    return-void
    :stop_service
    {a}''')
replace(sm/'c10.smali',a,f'''invoke-static {{}}, {session}->pinned()Z
    move-result v0
    if-eqz v0, :stop_service
    invoke-static {{}}, {session}->retain()Z
    goto :cond_6
    :stop_service
    {a}''')
a='invoke-virtual {p0, p3}, Landroid/app/Service;->stopSelf(I)V'
within('onStartCommand(Landroid/content/Intent;II)I',a,f'''invoke-static {{}}, {session}->pinned()Z
    move-result p1
    if-nez p1, :cond_2
    {a}''')
# The native Stop control still cancels a live run. At rest it closes its own session.
a='iget-object v0, v0, Lf00;->i:Lj;'
replace(sm/'vz.smali',a,f'''invoke-static {{}}, {session}->closeIdle()Z
    move-result v2
    if-eqz v2, :stop_run
    return-object v1
    :stop_run
    {a}''')
a='sput-object p1, Lgv7;->k:Landroid/graphics/Bitmap;'
replace(sm/'gv7.smali',a,a+'\n    invoke-static {}, '+session+'->released()V')
