"""Route selected Shizuku GUI tools after the pinned upstream authorization gates."""
from pilot import sm,replace
p=sm/'jp.smali'
# Feed the matching display's observation into the original GUI generation comparison.
generation='iget-object v10, v10, Lka3;->c:Ljava/lang/Long;'
replace(p,generation,generation+'''
    invoke-static {v0,v13,v10}, Lvn/javis/iii/ShizukuAgentBridge;->observationGeneration(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/Long;)Ljava/lang/Long;
    move-result-object v10''')
# In the pinned executor v16..v18 are dead and p0..p2 have been copied to v0..v2.
assert '.method public final m(Ldt;Ljava/lang/Long;)Lft;\n    .locals 19' in p.read_text()
anchor=':cond_10\n    iget v8,v0,Ljp;->t:I'
replacement=''' :cond_10
    iget-object v8, v0, Ljp;->f:Landroid/content/Context;
    move-object/from16 v16, v8
    move-object/from16 v17, v0
    move-object/from16 v18, v13
    move-object/from16 v19, v11
    iget-object v8, v0, Ljp;->s:Ljava/util/concurrent/atomic/AtomicBoolean;
    move-object/from16 v20, v8
    move-object/from16 v21, v2
    invoke-static/range {v16 .. v21}, Lvn/javis/iii/ShizukuAgentBridge;->route(Landroid/content/Context;Ljava/lang/Object;Ljava/lang/String;Lorg/json/JSONObject;Ljava/util/concurrent/atomic/AtomicBoolean;Ljava/lang/Long;)Ljava/lang/String;
    move-result-object v8
    if-eqz v8, :javis_native_route
    invoke-virtual {v7}, Lrv0;->b()V
    new-instance v1,Lft;
    const/4 v2,0x6
    invoke-direct {v1,v2,v8,v15,v15}, Lft;-><init>(ILjava/lang/String;Ljava/lang/String;Ljava/util/List;)V
    goto/16 :goto_6
    :javis_native_route
    iget v8,v0,Ljp;->t:I'''.lstrip()
replace(p,anchor,replacement)
