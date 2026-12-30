.class public final Lvn/javis/iii/StageZoom;
.super Ljava/lang/Object;

.field private static final zoom:Ld95;
.field private static size:[F

.method static constructor <clinit>()V
    .locals 1
    sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
    invoke-static {v0}, Lwq2;->A(Ljava/lang/Object;)Ld95;
    move-result-object v0
    sput-object v0, Lvn/javis/iii/StageZoom;->zoom:Ld95;
    return-void
.end method

.method public static active()Z
    .locals 1
    sget-object v0, Lvn/javis/iii/StageZoom;->zoom:Ld95;
    invoke-virtual {v0}, Ld95;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, Ljava/lang/Boolean;
    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z
    move-result v0
    return v0
.end method

.method public static reset()Z
    .locals 3
    invoke-static {}, Lvn/javis/iii/StageZoom;->active()Z
    move-result v0
    if-eqz v0, :end
    sget-object v1, Lvn/javis/iii/StageZoom;->zoom:Ld95;
    sget-object v2, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
    invoke-virtual {v1,v2}, Ld95;->setValue(Ljava/lang/Object;)V
    :end
    return v0
.end method

.method public static toggle()V
    .locals 2
    invoke-static {}, Lvn/javis/iii/StageZoom;->reset()Z
    move-result v0
    if-nez v0, :end
    sget-object v0, Lvn/javis/iii/StageZoom;->zoom:Ld95;
    sget-object v1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
    invoke-virtual {v0,v1}, Ld95;->setValue(Ljava/lang/Object;)V
    :end
    return-void
.end method

# Replace only the capsule content in its original full-screen Compose host.
.method public static render(Lvw;Ltw;ZZLtz2;Ltz2;Ltz2;Ltz2;Ltz2;Ltz2;Ltz2;Ltz2;Le03;Le03;Liv7;Ltz2;Ltz2;Ltz2;Lj03;Ll03;Lf13;I)V
    .locals 12
    invoke-static {}, Lvn/javis/iii/StageZoom;->active()Z
    move-result v0
    if-eqz v0, :normal
    if-eqz p2, :normal
    if-nez p3, :normal
    move-object/from16 v0, p14
    iget-boolean v1, v0, Liv7;->a:Z
    if-eqz v1, :normal
    move-object/from16 v10,p20
    sget-object v1, Lzh1;->a:Lby6;
    invoke-virtual {v10,v1}, Lf13;->j(Lsl5;)Ljava/lang/Object;
    move-result-object v1
    check-cast v1, Lyh1;
    invoke-virtual {v1}, Lyh1;->t()J
    move-result-wide v1
    sget-object v3, Lxm6;->c:Los2;
    sget-object v4, Lfz6;->c:Lqc3;
    invoke-static {v3,v1,v2,v4}, Lvq5;->o(Lxq4;JLdk6;)Lxq4;
    move-result-object v3
    sget-object v4, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->u:Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;
    if-eqz v4, :normal
    invoke-virtual {v4}, Lio/github/mangi/eta/agent/runtime/AgentRuntimeService;->o()Lf00;
    move-result-object v4
    iget-object v4,v4,Lf00;->n:Lyl1;
    iget v5,v0,Liv7;->c:I
    iget v6,v0,Liv7;->d:I
    invoke-static {v4,v5,v6}, Lvn/javis/iii/StageMetrics;->measure(Landroid/view/View;II)[F
    move-result-object v8
    sput-object v8,Lvn/javis/iii/StageZoom;->size:[F
    const/4 v9,0x0
    aget v4,v8,v9
    const/4 v9,0x1
    aget v5,v8,v9
    const/4 v9,0x2
    aget v6,v8,v9
    const/4 v9,0x3
    aget v7,v8,v9
    invoke-static {v3,v4,v5,v6,v7}, Lpv6;->Q(Lxq4;FFFF)Lxq4;
    move-result-object v9
    const-wide v1, -0xff784e00000000L
    iget-object v3,p0,Lvw;->a:Lsw;
    sget-object v4,Lsw;->g:Lsw;
    if-eq v3,v4,:paused
    const/4 v3,0x0
    goto :ready
    :paused
    const/4 v3,0x1
    :ready
    move-object/from16 v4,p15
    move-object/from16 v5,p16
    move-object/from16 v6,p17
    move-object/from16 v7,p18
    move-object/from16 v8,p19
    const/4 v11,0x0
    invoke-static/range {v0 .. v11}, Lxp3;->v(Liv7;JZLtz2;Ltz2;Ltz2;Lj03;Ll03;Lxq4;Lf13;I)V
    return-void
    :normal
    invoke-static/range {p0 .. p21}, Llv;->a(Lvw;Ltw;ZZLtz2;Ltz2;Ltz2;Ltz2;Ltz2;Ltz2;Ltz2;Ltz2;Le03;Le03;Liv7;Ltz2;Ltz2;Ltz2;Lj03;Ll03;Lf13;I)V
    return-void
.end method

.method public static height()F
    .locals 2
    invoke-static {}, Lvn/javis/iii/StageZoom;->active()Z
    move-result v0
    if-eqz v0, :small
    sget-object v0, Lvn/javis/iii/StageZoom;->size:[F
    if-eqz v0, :small
    const/4 v1,0x4
    aget v0,v0,v1
    return v0
    :small
    const/high16 v0,0x43a80000
    return v0
.end method
