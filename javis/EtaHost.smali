.class public final Lvn/javis/iii/EtaHost;
.super Ljava/lang/Object;
.implements Lvn/javis/iii/GeminiPilot$Host;
.implements Ltz2;

# Glue for the verified upstream R8 release only. The Gradle build uses GeminiAppHost.kt instead.
.field public token:Lv77;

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

.method public service()Landroid/accessibilityservice/AccessibilityService;
    .locals 1
    sget-object v0, Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;->z:Lio/github/mangi/eta/agent/accessibility/AgentAccessibilityService;
    return-object v0
.end method

.method public open(Landroid/content/Context;)I
    .locals 4
    invoke-static {p1}, Lbz5;->a(Landroid/content/Context;)V
    sget-object v0, Lgv7;->c:Ljava/lang/Object;
    monitor-enter v0
    :try_start
    sget-object v1, Lgv7;->d:Lsr6;
    iget-object v2, v1, Lsr6;->c:Ljava/lang/Object;
    const/4 v3, -0x2
    if-nez v2, :done
    invoke-static {p1, p0}, Lgv7;->d(Landroid/content/Context;Ltz2;)Ljava/lang/Integer;
    move-result-object v2
    const/4 v3, -0x1
    if-eqz v2, :done
    iget-object v1, v1, Lsr6;->c:Ljava/lang/Object;
    check-cast v1, Lhv7;
    if-eqz v1, :done
    iget-object v1, v1, Lhv7;->a:Lv77;
    iput-object v1, p0, Lvn/javis/iii/EtaHost;->token:Lv77;
    invoke-virtual {v2}, Ljava/lang/Integer;->intValue()I
    move-result v3
    :done
    :try_end
    .catchall {:try_start .. :try_end} :failed
    monitor-exit v0
    return v3
    :failed
    move-exception v1
    monitor-exit v0
    throw v1
.end method

.method public close(Landroid/content/Context;)V
    .locals 1
    iget-object v0, p0, Lvn/javis/iii/EtaHost;->token:Lv77;
    if-eqz v0, :done
    invoke-static {p1,p0,v0}, Lgv7;->i(Landroid/content/Context;Ltz2;Lv77;)V
    :done
    return-void
.end method

.method public check(Ljava/lang/Object;)V
    .locals 0
    if-eqz p1, :done
    check-cast p1, Lgy;
    invoke-virtual {p1}, Lgy;->d()V
    :done
    return-void
.end method

.method public static local(Lbh3;)Z
    .locals 2
    iget-object v0, p0, Lbh3;->b:Leg3;
    sget-object v1, Leg3;->h:Leg3;
    if-ne v0, v1, :not_local
    iget-object v0, p0, Lbh3;->c:Ljava/lang/String;
    const-string v1, "javis-gemini-app"
    invoke-virtual {v1,v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v0
    return v0
    :not_local
    const/4 v0, 0x0
    return v0
.end method

.method public static needsKey(Lbh3;)Z
    .locals 1
    invoke-static {p0}, Lvn/javis/iii/EtaHost;->local(Lbh3;)Z
    move-result v0
    if-eqz v0, :api
    const/4 v0, 0x0
    return v0
    :api
    iget-object v0, p0, Lbh3;->e:Ljava/lang/String;
    invoke-static {v0}, Luz6;->G0(Ljava/lang/CharSequence;)Z
    move-result v0
    return v0
.end method

.method public static dispatch(Lbh3;Lyg3;Lgy;)Ljava/util/ArrayList;
    .locals 6
    invoke-static {p0}, Lvn/javis/iii/EtaHost;->local(Lbh3;)Z
    move-result v0
    if-nez v0, :app
    const/4 v0, 0x0
    return-object v0
    :app
    new-instance v0, Lvn/javis/iii/EtaHost;
    invoke-direct {v0}, Lvn/javis/iii/EtaHost;-><init>()V
    move-object v1, p2
    iget-object v2, p1, Lyg3;->a:Ljava/lang/String;
    iget-object v3, p1, Lyg3;->b:Lcg3;
    iget-object v3, v3, Lcg3;->f:Ljava/lang/String;
    iget v4, p1, Lyg3;->d:I
    iget-object v5, p1, Lyg3;->e:Ljava/util/List;
    invoke-interface {v5}, Ljava/util/List;->size()I
    move-result v5
    invoke-static/range {v0 .. v5}, Lvn/javis/iii/GeminiPilot;->run(Lvn/javis/iii/GeminiPilot$Host;Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;II)Lvn/javis/iii/GeminiPilot$Result;
    move-result-object v0
    iget-object v1, v0, Lvn/javis/iii/GeminiPilot$Result;->error:Ljava/lang/String;
    const/4 v4, 0x0
    if-eqz v1, :ok
    new-instance v2, Lkg3;
    const-string v3, "GEMINI_APP_PILOT"
    invoke-direct {v2,v4,v3,v1}, Lkg3;-><init>(Ljava/lang/Integer;Ljava/lang/String;Ljava/lang/String;)V
    throw v2
    :ok
    iget-object v2, v0, Lvn/javis/iii/GeminiPilot$Result;->data:[B
    iget-object v3, v0, Lvn/javis/iii/GeminiPilot$Result;->mime:Ljava/lang/String;
    new-instance v1, Lxg3;
    invoke-direct {v1,v2,v3,v4}, Lxg3;-><init>([BLjava/lang/String;Ljava/lang/String;)V
    new-instance v0, Ljava/util/ArrayList;
    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V
    invoke-virtual {v0,v1}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    return-object v0
.end method
