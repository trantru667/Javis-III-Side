from pathlib import Path as P
import shutil,re,subprocess as sp
root=P('decoded')
orig='io.github.mangi.eta'
app='vn.javis.iii.side.d'
def edit(path,transform):
 s=path.read_text()
 t=transform(s)
 if t!=s:path.write_text(t)
def manifest(m):
 for key in ['package','android:authorities']:
  m=m.replace(key+'="'+orig,key+'="'+app)
 for name in ['.permission.','.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION']:
  m=m.replace(orig+name,app+name)
 return m
edit(root/'AndroidManifest.xml',manifest)
edit(root/'res/xml/voice_interaction_service.xml',lambda s: re.sub(' android:usesAssist[A-Za-z]*="true"','',s))
files=sp.check_output(['rg','-l','-F','io.github.mangi.eta','bytecode/smali'],text=True).splitlines()
def patch(s):
 for suffix in ['"','.permission.','.accessibility.health','/io.github.mangi.eta','/cache']:
  s=s.replace(orig+suffix,app+suffix)
 return s
for f in files:edit(P(f),patch)
print('checked',len(files))
