"""Test the optimized provider catalog in a packed APK, including live DEX register types.
Usage: BUILD_TOOLS=... python3 test-presets.py base.apk Javis-III.apk [broken-4.1.0.apk]
"""
import os, re, subprocess, sys
from pathlib import Path
tool=Path(os.environ['BUILD_TOOLS'])/'dexdump'

def extract(apk):
    # Read only the catalog from dexdump. Restrict matching to this pinned R8 release.
    methods={}
    active=False
    method=None
    with subprocess.Popen([tool,'-d',apk],stdout=subprocess.PIPE) as proc:
        for line in proc.stdout:
            if not active:
                active=b'Class descriptor' in line and b"'Lwg3;'" in line
                continue
            if line.startswith(b'Class #'):
                proc.terminate()
                break
            text=line.decode('utf-8','replace').strip()
            if text.startswith('name ') and "'" in text:
                method=text.split("'")[1]
                methods[method]=[]
            if method and re.search(r'[|][0-9a-f]+: ',text):
                methods[method].append(text.split('|',1)[1].split(': ',1)[1])
    assert methods.get('<clinit>'),apk
    return methods

def replay(apk):
    methods=extract(apk)
    lists={}
    errors=[]
    def run(name,argument=None):
        reg={} if argument is None else {'v7':argument}
        result=None
        for ins in methods[name]:
            cmd=ins.split()[0]
            keys=re.findall(r'\bv\d+\b',ins.split('}',1)[0].split('"',1)[0])
            dst=keys[0] if keys else None
            if cmd=='new-instance': reg[dst]=None
            elif cmd.startswith('const-string'): reg[dst]=ins.split('"')[1]
            elif cmd=='const/4':
                assert '#int 0 ' in ins
                reg[dst]=None
            elif cmd=='const': reg[dst]=int(ins.split('// #')[1],16)
            elif cmd.startswith('invoke-direct') and 'Lvg3;.<init>:' in ins:
                assert 'Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;Ljava/lang/Integer;' in ins
                args=tuple(reg[k] for k in keys[1:])
                assert len(args)==5 and list(map(type,args[:4]))==[str,str,int,str]
                if args[4] is not None and not isinstance(args[4],int):
                    errors.append(f'{args[0]}: {keys[5]} expected Integer or null, got {args[4]!r}')
                reg[dst]=args
            elif cmd.startswith('filled-new-array'): result=[reg[k] for k in keys]
            elif cmd=='move-result-object': reg[dst]=result
            elif cmd=='sput-object':
                field=re.search(r'Lwg3;\.([a-f]):',ins)[1]
                lists[field]=reg[dst]
            elif 'Ljava/lang/Integer;.valueOf:' in ins: result=reg[dst]
            elif 'Lm90;.k0:' in ins: result=list(reg[dst])
            elif 'Lm90;.j0:' in ins: result=[reg[dst]]
            elif 'Lwg3;.withJavisApp:' in ins: result=run('withJavisApp',reg[dst])
            elif 'Ljava/util/ArrayList;.<init>:' in ins: reg[dst]=list(reg[keys[1]])
            elif 'Ljava/util/ArrayList;.add:' in ins: reg[dst].append(reg[keys[1]])
            elif 'Ljava/util/Collections;.unmodifiableList:' in ins: result=list(reg[dst])
            elif cmd=='return-object': return reg[dst]
            elif cmd=='return-void': return
            else: raise AssertionError(ins)
        raise AssertionError('Missing return')
    run('<clinit>')
    assert set(lists)==set('abcdef')
    return lists,errors

base,current=sys.argv[1:3]
if len(sys.argv)>3:
    _,errors=replay(sys.argv[3])
    assert any('gpt-image-1.5: v10' in msg for msg in errors), errors
    print('4.1.0 reproduced:',*errors,sep='\n')
original,errors=replay(base)
assert not errors,errors
actual,errors=replay(current)
assert not errors,errors
for k in original:
    assert original[k]==(actual[k][:-1] if k=='a' else actual[k]),k
assert actual['a'][-1][:3]==('javis-gemini-app','Gemini App · Màn hình ảo',0x7f0c0f7f)
print('PASS: all 6 catalogs,',sum(map(len,original.values())),'unchanged presets and Gemini App')
