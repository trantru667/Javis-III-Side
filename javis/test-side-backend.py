"""Preference round trip, default and unknown input."""
from pathlib import Path
import subprocess,tempfile,os
here=Path(__file__).resolve().parent
src=here.parent/'app/src/main/java/vn/javis/iii/SideBackend.java'
with tempfile.TemporaryDirectory() as t:
 p=Path(t)/'BackendTest.java'
 p.write_text('''package vn.javis.iii;
public class BackendTest{public static void main(String[] a){
 int n=0;
 for(int i=0;i<3;i++){int mode=SideBackend.fromSelection(i);if(SideBackend.selection(mode)!=i)throw new AssertionError();n++;}
 for(int mode:new int[]{SideBackend.ROOT,SideBackend.STANDARD,SideBackend.SHIZUKU}){
 if(!SideBackend.valid(mode)||SideBackend.fromPreference(SideBackend.toPreference(mode))!=mode)throw new AssertionError();n+=2;}
 if(SideBackend.fromPreference(null)!=SideBackend.ROOT||SideBackend.fromPreference("wrong")!=SideBackend.ROOT||SideBackend.valid(-1))throw new AssertionError();n+=3;
 System.out.println("PASS: "+n+" Side backend preference checks");}}
''')
 compiler=['java','-jar',os.environ['ECJ_JAR'],'-17','-proc:none'] if os.getenv('ECJ_JAR') else ['javac']
 subprocess.run(compiler+['-d',t,str(src),str(p)],check=True)
 subprocess.run(['java','-cp',t,'vn.javis.iii.BackendTest'],check=True)
