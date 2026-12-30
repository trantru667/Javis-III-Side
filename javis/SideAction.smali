.class public final Lvn/javis/iii/SideAction;
.super Ljava/lang/Object;
.implements Ltz2;

.method private constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public a()Ljava/lang/Object;
    .locals 1
    invoke-static {}, Lvn/javis/iii/FloatSession;->sidebar()V
    sget-object v0, Lop7;->a:Lop7;
    return-object v0
.end method

# The upstream symbol registry maps terminal_daemon to MiuixIcons.Symbol.Computer.
.method public static row()Lo85;
    .locals 4
    const-string v0, "terminal_daemon"
    invoke-static {v0}, Lkp2;->C(Ljava/lang/String;)Lhs7;
    move-result-object v0
    new-instance v1, Lvn/javis/iii/SideAction;
    invoke-direct {v1}, Lvn/javis/iii/SideAction;-><init>()V
    const-string v2, "Màn hình ảo"
    new-instance v3, Lo85;
    invoke-direct {v3,v0,v2,v1}, Lo85;-><init>(Lhs7;Ljava/lang/String;Ltz2;)V
    return-object v3
.end method
