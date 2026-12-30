"""Bind this exact version of the release to the Android implementation in app/src/main/java."""
from pathlib import Path
import re,shutil
here=Path(__file__).resolve().parent
sm=Path('bytecode/smali')
def replace(path,old,new,count=1):
    s=path.read_text()
    assert s.count(old)==count,(path,old)
    path.write_text(s.replace(old,new))
def patch():
    from versioning import read_version
    version,code=read_version()
    dest=sm/'vn/javis/iii/EtaHost.smali'
    dest.parent.mkdir(exist_ok=True,parents=True)
    shutil.copy(here/'EtaHost.smali',dest)
    activity=sm/'io/github/mangi/eta/ui/MainActivity.smali'
    a='invoke-super {p0}, Landroid/app/Activity;->onResume()V'
    replace(activity,a,a+'\n    invoke-static {p0}, Lvn/javis/iii/GeminiPilot;->attach(Landroid/app/Activity;)V')
    for name,n in [('uc',2),('yh3',1),('l00',1)]:
        p=sm/(name+'.smali')
        s,total=re.subn(r'iget-object (\w+), (\w+), Lbh3;->e:Ljava/lang/String;[\s.\dline]+invoke-static \{\1\}, Luz6;->G0\(Ljava/lang/CharSequence;\)Z',r'invoke-static {\2}, Lvn/javis/iii/EtaHost;->needsKey(Lbh3;)Z',p.read_text())
        assert total==n,(name,total)
        p.write_text(s)
    head='.method public static g(Lbh3;Lyg3;Lgy;)Ljava/util/ArrayList;\n    .locals 64'
    replace(sm/'fg3.smali',head,head+'''
    invoke-static/range {p0 .. p2}, Lvn/javis/iii/EtaHost;->dispatch(Lbh3;Lyg3;Lgy;)Ljava/util/ArrayList;
    move-result-object v0
    if-eqz v0, :regular_api
    return-object v0
    :regular_api''')
    p=sm/'wg3.smali'
    # Keep every upstream scratch register intact. In particular v10 is live across
    # provider initializers (null Integer for the last OpenAI and Doubao labels).
    publish='sput-object v0, Lwg3;->a:Ljava/util/List;'
    replace(p,publish,'''invoke-static {v0}, Lwg3;->withJavisApp(Ljava/util/List;)Ljava/util/List;
    move-result-object v0
    '''+publish)
    with p.open('a') as f:
        f.write('''
.method private static withJavisApp(Ljava/util/List;)Ljava/util/List;
    .locals 7
    new-instance v6, Ljava/util/ArrayList;
    invoke-direct {v6, p0}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V
    new-instance v0, Lvg3;
    const-string v1, "javis-gemini-app"
    const-string v2, "Gemini App · Màn hình ảo"
    const v3, 0x7f0c0f7f
    const-string v4, "Gemini App · No API key"
    const/4 v5, 0x0
    invoke-direct/range {v0 .. v5}, Lvg3;-><init>(Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;Ljava/lang/Integer;)V
    invoke-virtual {v6, v0}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    invoke-static {v6}, Ljava/util/Collections;->unmodifiableList(Ljava/util/List;)Ljava/util/List;
    move-result-object v6
    return-object v6
.end method
''')
    for name,n in [('im5',1),('pj1',1),('o05',1),('mf4',2)]:
        replace(sm/(name+'.smali'),'"4.0.3"',f'"{version}"',n)
    replace(Path('decoded/AndroidManifest.xml'),'</application>','    <activity android:name="vn.javis.iii.GeminiPicker" android:exported="false" android:theme="@android:style/Theme.Translucent.NoTitleBar" />\n    </application>')
    replace(Path('decoded/apktool.yml'),'versionName: 4.0.3',f'versionName: {version}')
    replace(Path('decoded/apktool.yml'),'versionCode: 2026122601',f'versionCode: {code}')
    replace(Path('decoded/res/values/public.xml'),'</resources>','    <public type="string" name="javis_gemini_app_note" id="0x7f0c0f7f" />\n</resources>')
    shutil.copy(here.parent/'app/src/main/res/values/javis_pilot.xml','decoded/res/values/javis_pilot.xml')
if __name__=='__main__': patch()
