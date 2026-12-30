.class public final Lvn/javis/iii/DisplayPin;
.super Ljava/lang/Object;
.implements Ltz2;

.field private static final selected:Ld95;
.field private static final click:Lvn/javis/iii/DisplayPin;

.method static constructor <clinit>()V
    .locals 1
    invoke-static {}, Lvn/javis/iii/FloatSession;->preferred()Z
    move-result v0
    invoke-static {v0}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;
    move-result-object v0
    invoke-static {v0}, Lwq2;->A(Ljava/lang/Object;)Ld95;
    move-result-object v0
    sput-object v0, Lvn/javis/iii/DisplayPin;->selected:Ld95;
    new-instance v0, Lvn/javis/iii/DisplayPin;
    invoke-direct {v0}, Lvn/javis/iii/DisplayPin;-><init>()V
    sput-object v0, Lvn/javis/iii/DisplayPin;->click:Lvn/javis/iii/DisplayPin;
    return-void
.end method

.method private constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public a()Ljava/lang/Object;
    .locals 1
    invoke-static {}, Lvn/javis/iii/FloatSession;->toggle()V
    sget-object v0, Lop7;->a:Lop7;
    return-object v0
.end method

.method public static update(Z)V
    .locals 1
    sget-object v0, Lvn/javis/iii/DisplayPin;->selected:Ld95;
    invoke-static {p0}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;
    move-result-object p0
    invoke-virtual {v0,p0}, Ld95;->setValue(Ljava/lang/Object;)V
    return-void
.end method

# Same StagePillButton and Compose row as the original controls.
.method public static draw(JLf13;)V
    .locals 7
    const/4 v0, 0x0
    move-wide v1,p0
    sget-object v3, Lvn/javis/iii/DisplayPin;->click:Lvn/javis/iii/DisplayPin;
    move-object v4,p2
    sget-object v6, Lvn/javis/iii/DisplayPin;->selected:Ld95;
    invoke-virtual {v6}, Ld95;->getValue()Ljava/lang/Object;
    move-result-object v6
    check-cast v6, Ljava/lang/Boolean;
    invoke-virtual {v6}, Ljava/lang/Boolean;->booleanValue()Z
    move-result v6
    const-string v5, "Ghim"
    if-eqz v6, :draw
    const-string v5, "Bỏ ghim"
    :draw
    invoke-static/range {v0 .. v6}, Lxp3;->j(IJLtz2;Lf13;Ljava/lang/String;Z)V
    return-void
.end method
