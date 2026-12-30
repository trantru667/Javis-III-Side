"""4.2.6. Preserve original checks, coordinate transforms, stage and tool authorization."""
from pilot import sm,replace
gate='Lvn/javis/iii/FrameGate;'
p=sm/'pv7.smali'
a='.field public h:Lsf5;'
replace(p,a,a+'\n.field private touch:Lvn/javis/iii/TouchStream;')
a='invoke-static/range {p1 .. p1}, Lwq2;->Q(Ljava/lang/Object;)V'
replace(p,a,''':touch_check
    '''+a+'''
    :touch_checked
    .catchall {:touch_check .. :touch_checked} :touch_cancel
    goto :touch_resume
    :touch_cancel
    move-exception v3
    iget-object v4,v0,Lpv7;->touch:Lvn/javis/iii/TouchStream;
    if-eqz v4, :touch_throw
    invoke-virtual {v4}, Lvn/javis/iii/TouchStream;->cancel()V
    :touch_throw
    throw v3
    :touch_resume''')
a='iget-wide v8, v3, Lsf5;->c:J'
replace(p,a,a+'''
    invoke-static {v0,v1,v8,v9}, Lpv7;->touchStart(Lpv7;Lm37;J)V''')
a=':cond_8\n    invoke-virtual/range {v21 .. v21}, Lsf5;->a()V'
replace(p,a,''':cond_8
    if-eqz v3, :touch_consume
    move-object/from16 v4, v21
    iget-boolean v5,v4,Lsf5;->d:Z
    if-eqz v5, :touch_consume
    iget-object v5,v0,Lpv7;->touch:Lvn/javis/iii/TouchStream;
    if-eqz v5, :touch_consume
    iget-wide v8,v4,Lsf5;->c:J
    invoke-virtual {v5,v8,v9}, Lvn/javis/iii/TouchStream;->move(J)V
    :touch_consume
    invoke-virtual/range {v21 .. v21}, Lsf5;->a()V''')
a=':cond_c\n    iget-object v1, v1, Lm37;->k:Ln37;'
replace(p,a,''':cond_c
    iget-object v4,v0,Lpv7;->touch:Lvn/javis/iii/TouchStream;
    if-eqz v4, :touch_fallback
    invoke-virtual {v4,v8,v9,v3}, Lvn/javis/iii/TouchStream;->finish(JZ)Z
    move-result v4
    if-eqz v4, :touch_fallback
    sget-object v0,Lop7;->a:Lop7;
    return-object v0
    :touch_fallback
    iget-object v1, v1, Lm37;->k:Ln37;''')
with p.open('a') as f: f.write("""
.method private static touchStart(Lpv7;Lm37;J)V
    .locals 9
    iget-object v8,p0,Lpv7;->p:Liv7;
    iget v0,v8,Liv7;->b:I
    iget v1,v8,Liv7;->c:I
    iget v2,v8,Liv7;->d:I
    iget-object v3,p1,Lm37;->k:Ln37;
    iget-wide v3,v3,Ln37;->D:J
    move-wide v5,p2
    iget-boolean v7,v8,Liv7;->g:Z
    if-nez v7, :manual
    iget-boolean v7,p0,Lpv7;->q:Z
    :manual
    invoke-static/range {v0 .. v7}, Lvn/javis/iii/TouchStream;->begin(IIIJJZ)Lvn/javis/iii/TouchStream;
    move-result-object v0
    iput-object v0,p0,Lpv7;->touch:Lvn/javis/iii/TouchStream;
    return-void
.end method
""")
# Only decode frames selected by the worker. Retain original identity checks
# and the finally path that closes every delivered Image.
p=sm/'dv7.smali'
s=p.read_text()
assert s.count('->acquireLatestImage()')==1
s=s.replace('.implements Landroid/media/ImageReader$OnImageAvailableListener;', '.implements Lvn/javis/iii/FrameGate$Sink;')
s=s.replace('onImageAvailable(Landroid/media/ImageReader;)V','render(Landroid/media/ImageReader;Landroid/media/Image;)V')
i=s.index('    :try_start_0')
j=s.index('    :try_start_1',i)
assert '->acquireLatestImage()' in s[i:j]
p.write_text(s[:i]+'    move-object/from16 v1, p2\n'+s[j:])
a='sput-object v7, Lgv7;->k:Landroid/graphics/Bitmap;'
replace(p,a,a+'\n    invoke-static {}, Lvn/javis/iii/ScreenLink;->frame()V')
replace(sm/'gv7.smali','invoke-virtual {v6, v12, v10}, Landroid/media/ImageReader;->setOnImageAvailableListener(Landroid/media/ImageReader$OnImageAvailableListener;Landroid/os/Handler;)V',
    'invoke-static {v6, v12, v10}, '+gate+'->attach(Landroid/media/ImageReader;Lvn/javis/iii/FrameGate$Sink;Landroid/os/Handler;)V')
a='invoke-virtual {v1}, Landroid/media/ImageReader;->close()V'
replace(sm/'tn0.smali',a,'invoke-static {v1}, '+gate+'->detach(Landroid/media/ImageReader;)V\n    '+a)
a=':goto_1d\n    sget-object v11, Lgv7;->b:Ljava/lang/Object;'
replace(sm/'g06.smali',a,'invoke-static {}, '+gate+'->beforeCapture()V\n    '+a)
for f,reg,count in [('f00','v0',1),('e00','v2',2),('o9','v8',1)]:
    a=f'sput-boolean {reg}, Lgv7;->i:Z'
    replace(sm/(f+'.smali'),a,a+'\n    invoke-static {'+reg+'}, '+gate+'->expand(Z)V',count)

# Execution is already authorized by the original foreground/owner rules.
# v0=executor, v7=GUI, v13=effective tool name, v15=null. v8 is scratch.
a=':cond_10\n    const-string v8, "get_current_context"'
replace(sm/'jp.smali',a,''':cond_10
    iget v8,v0,Ljp;->t:I
    if-lez v8, :javis_run_tool
    invoke-static {v0,v7,v8,v13}, Lvn/javis/iii/ScreenLink;->before(Ljava/lang/Object;Ljava/lang/Object;ILjava/lang/String;)Ljava/lang/String;
    move-result-object v8
    if-eqz v8, :javis_run_tool
    invoke-virtual {v7}, Lrv0;->b()V
    new-instance v1,Lft;
    const/4 v2,0x6
    invoke-direct {v1,v2,v8,v15,v15}, Lft;-><init>(ILjava/lang/String;Ljava/lang/String;Ljava/util/List;)V
    goto/16 :goto_6
    :javis_run_tool
    const-string v8, "get_current_context"''')
# Only acknowledge an authorized observe_screen that produced valid content.
p=sm/'rv0.smali'
s=p.read_text()
i=s.index('.method public final o(Lorg/json/JSONObject;Ljava/lang/Long;)Lft;')
j=s.index('.end method',i)
a='    if-nez v2, :cond_0'
assert s[i:j].count(a)==1
b='''    invoke-static {p0,v2}, Lvn/javis/iii/ScreenLink;->observed(Ljava/lang/Object;Z)Z
    move-result v5
    if-eqz v5, :javis_ready
    invoke-static {v3}, Lvn/javis/iii/ScreenLink;->annotate(Ljava/lang/String;)Ljava/lang/String;
    move-result-object v3
    :javis_ready
'''
p.write_text(s[:i]+s[i:j].replace(a,b+a)+s[j:])
