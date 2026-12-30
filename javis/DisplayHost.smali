.class public final Lvn/javis/iii/DisplayHost;
.super Ljava/lang/Object;
.implements Lvn/javis/iii/FloatSession$Host;
.implements Ltz2;

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public a()Ljava/lang/Object;
    .locals 1
    invoke-static {}, Lbz5;->b()Z
    move-result v0
    invoke-static {v0}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;
    move-result-object v0
    return-object v0
.end method

.method public enabled()Z
    .locals 1
    const-string v0, "agent_virtual_display_enabled"
    invoke-static {v0}, Lsh5;->g(Ljava/lang/String;)Z
    move-result v0
    return v0
.end method

.method public lock()Ljava/lang/Object;
    .locals 1
    sget-object v0, Lgv7;->b:Ljava/lang/Object;
    return-object v0
.end method

.method public token()Ljava/lang/Object;
    .locals 1
    sget-object v0, Lgv7;->d:Lsr6;
    iget-object v0, v0, Lsr6;->c:Ljava/lang/Object;
    check-cast v0, Lhv7;
    if-eqz v0, :done
    iget-object v0, v0, Lhv7;->a:Lv77;
    :done
    return-object v0
.end method

.method public id()I
    .locals 2
    const/4 v1, 0x0
    sget-object v0, Lgv7;->d:Lsr6;
    iget-object v0, v0, Lsr6;->c:Ljava/lang/Object;
    check-cast v0, Lhv7;
    if-eqz v0, :done
    iget v1, v0, Lhv7;->b:I
    :done
    return v1
.end method

.method public close(Landroid/content/Context;Ljava/lang/Object;)V
    .locals 0
    check-cast p2, Lv77;
    invoke-static {p1,p0,p2}, Lgv7;->i(Landroid/content/Context;Ltz2;Lv77;)V
    return-void
.end method

.method public manual(Z)V
    .locals 0
    invoke-static {p1}, Lgv7;->l(Z)V
    return-void
.end method

.method public modeChanged(Z)V
    .locals 0
    invoke-static {p1}, Lvn/javis/iii/DisplayPin;->update(Z)V
    return-void
.end method

.method public overlay(Z)V
    .locals 2
    sget-object v0, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->u:Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;
    if-eqz v0, :end
    iget-object v1, v0, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->k:Ltt3;
    invoke-virtual {v1}, Ltt3;->E()Ljava/util/List;
    move-result-object v1
    invoke-interface {v1}, Ljava/util/List;->isEmpty()Z
    move-result v1
    if-eqz v1, :end
    if-eqz p1, :dismiss
    invoke-virtual {v0}, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->i()V
    goto :end
    :dismiss
    invoke-virtual {v0}, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->e()V
    :end
    return-void
.end method

.method public static attach(Landroid/app/Activity;)V
    .locals 1
    new-instance v0, Lvn/javis/iii/DisplayHost;
    invoke-direct {v0}, Lvn/javis/iii/DisplayHost;-><init>()V
    invoke-static {p0,v0}, Lvn/javis/iii/FloatSession;->attach(Landroid/app/Activity;Lvn/javis/iii/FloatSession$Host;)V
    return-void
.end method

.method public static start(Ljp;Lq10;)V
    .locals 3
    iget-object v0, p1, Lq10;->f:Lm10;
    if-eqz v0, :done
    iget-object v1, v0, Lm10;->b:Ljava/lang/String;
    const-string v2, "agent_ui"
    invoke-virtual {v2,v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v1
    if-eqz v1, :done
    iget-object v0, v0, Lm10;->c:Ljava/lang/String;
    invoke-static {v0}, Lm90;->d0(Ljava/lang/String;)Lb50;
    move-result-object v0
    iget-object v0, v0, Lb50;->a:Ljava/lang/String;
    if-eqz v0, :done
    iget-object v1, p0, Ljp;->f:Landroid/content/Context;
    new-instance v2, Lvn/javis/iii/DisplayHost;
    invoke-direct {v2}, Lvn/javis/iii/DisplayHost;-><init>()V
    invoke-static {v1,v2}, Lvn/javis/iii/FloatSession;->init(Landroid/content/Context;Lvn/javis/iii/FloatSession$Host;)V
    iget-object v1, p0, Ljp;->E:Lx00;
    iget-object v1, v1, Lx00;->c:Ljava/lang/Object;
    check-cast v1, Ltz2;
    invoke-interface {v1}, Ltz2;->a()Ljava/lang/Object;
    move-result-object v1
    check-cast v1, Ljava/lang/Boolean;
    invoke-virtual {v1}, Ljava/lang/Boolean;->booleanValue()Z
    move-result v1
    invoke-static {p0,v0,v1}, Lvn/javis/iii/FloatSession;->begin(Ljava/lang/Object;Ljava/lang/String;Z)I
    move-result v0
    iput v0, p0, Ljp;->t:I
    :done
    return-void
.end method

.method public static conflict(Lx00;)Ljava/lang/String;
    .locals 1
    iget-object v0, p0, Lx00;->f:Lq03;
    check-cast v0, Lgp;
    iget-object v0, v0, Lgp;->g:Ljp;
    invoke-static {v0}, Lvn/javis/iii/FloatSession;->conflict(Ljava/lang/Object;)Ljava/lang/String;
    move-result-object v0
    return-object v0
.end method

.method public static idle(Landroid/content/Context;Ltz2;Lv77;)V
    .locals 1
    if-nez p2, :release
    invoke-static {}, Lvn/javis/iii/FloatSession;->retain()Z
    move-result v0
    if-nez v0, :keep
    :release
    invoke-static {p0,p1,p2}, Lgv7;->i(Landroid/content/Context;Ltz2;Lv77;)V
    :keep
    return-void
.end method

.method public inputService()Landroid/accessibilityservice/AccessibilityService;
    .locals 1
    sget-object v0, Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;->z:Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;
    return-object v0
.end method

.method public inputGeneration()J
    .locals 2
    sget-object v0, Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;->z:Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;
    if-eqz v0, :absent
    iget-wide v0,v0,Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;->t:J
    return-wide v0
    :absent
    const-wide/16 v0,0x0
    return-wide v0
.end method

.method public createSide(Landroid/content/Context;)Ljava/lang/Object;
    .locals 1
    new-instance v0, Lvn/javis/iii/EtaHost;
    invoke-direct {v0}, Lvn/javis/iii/EtaHost;-><init>()V
    invoke-virtual {v0,p1}, Lvn/javis/iii/EtaHost;->open(Landroid/content/Context;)I
    iget-object v0,v0,Lvn/javis/iii/EtaHost;->token:Lv77;
    return-object v0
.end method

.method public running()Z
    .locals 1
    sget-object v0, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->u:Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;
    if-eqz v0, :off
    iget-object v0, v0, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->k:Ltt3;
    invoke-virtual {v0}, Ltt3;->E()Ljava/util/List;
    move-result-object v0
    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z
    move-result v0
    xor-int/lit8 v0,v0,0x1
    return v0
    :off
    const/4 v0,0
    return v0
.end method

.method public revealSide(I)Z
    .locals 3
    sget-object v0, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->u:Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;
    if-eqz v0, :wait
    invoke-virtual {v0}, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->o()Lf00;
    move-result-object v1
    iget-object v2,v1,Lf00;->z:Ld95;
    invoke-virtual {v2}, Ld95;->getValue()Ljava/lang/Object;
    move-result-object v2
    check-cast v2,Liv7;
    iget v2,v2,Liv7;->b:I
    if-ne v2,p1,:wait
    invoke-virtual {v0}, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->i()V
    iget-object v2,v1,Lf00;->n:Lyl1;
    if-eqz v2,:wait
    invoke-virtual {v1}, Lf00;->f()V
    const/4 v0,1
    return v0
    :wait
    const/4 v0,0
    return v0
.end method

# Copy only appName and packageName. Preserve manual mode and all frame metadata.
.method public caption(ILjava/lang/String;Ljava/lang/String;)V
    .locals 12
    sget-object v11,Lgv7;->b:Ljava/lang/Object;
    monitor-enter v11
    :try_start
    sget-object v10,Lgv7;->e:Lpx6;
    invoke-virtual {v10}, Lpx6;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0,Liv7;
    iget v1,v0,Liv7;->b:I
    if-ne v1,p1,:done
    move-object v1,p2
    move-object v2,p3
    const/4 v3,0
    const/4 v4,0
    const/4 v5,0
    const-wide/16 v6,0
    const/4 v8,0
    const/16 v9,0x7cf
    invoke-static/range {v0 .. v9}, Liv7;->a(Liv7;Ljava/lang/String;Ljava/lang/String;ZZLoa0;JLcw7;I)Liv7;
    move-result-object v0
    const/4 v1,0
    invoke-virtual {v10,v1,v0}, Lpx6;->j(Ljava/lang/Object;Ljava/lang/Object;)Z
    :done
    :try_end
    .catchall {:try_start .. :try_end} :failed
    monitor-exit v11
    return-void
    :failed
    move-exception v0
    monitor-exit v11
    throw v0
.end method

# Read the app's existing state. Only the explicit retry button can request a new probe.
.method public rootState()Ljava/lang/String;
    .locals 2
    sget-object v0, Lbz5;->c:Lpx6;
    invoke-virtual {v0}, Lpx6;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, Lcz5;
    iget-boolean v1,v0,Lcz5;->c:Z
    if-eqz v1, :complete
    const-string v0, "CHECKING"
    return-object v0
    :complete
    iget-object v0,v0,Lcz5;->a:Ldz5;
    invoke-virtual {v0}, Ljava/lang/Enum;->name()Ljava/lang/String;
    move-result-object v0
    return-object v0
.end method

.method public requestRoot(Landroid/content/Context;)V
    .locals 2
    sget-object v0, Lbz5;->a:Lbz5;
    const/4 v1, 0x1
    invoke-virtual {v0,p1,v1}, Lbz5;->d(Landroid/content/Context;Z)Lup3;
    return-void
.end method

.method public hookConnected()Z
    .locals 1
    sget-object v0, Lio/github/mangi/eta/EtaApp;->f:Ll18;
    if-eqz v0, :off
    const/4 v0, 0x1
    return v0
    :off
    const/4 v0, 0x0
    return v0
.end method
