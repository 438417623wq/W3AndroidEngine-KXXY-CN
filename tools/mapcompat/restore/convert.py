import sys,pathlib
p=pathlib.Path(__file__).resolve().parent
sys.path.insert(0,str(p/'map-doctor-reference'))
from doctor.mpq import kk_mpqpack,mpqread,mpqreplace
from doctor.script import kkwe,kkwe_decompile,j2b,j2b_calls
root=pathlib.Path('F:/KKKKKKKK/Warcraft III：Frozen Throne/Maps/dz/rpg')
m=sys.argv[1]
source=next(root.glob({'west':'53C5','zombie':'129C','legion':'897E'}[m]+'*.w3x'))
if m=='zombie':
 temp=p/'zbase.w3x'
 if not temp.exists():
  info=kk_mpqpack.pack_to_map(str(source),str(temp),index=False,every=True,progress=print)
  print('checked',len(info['errors']))
  assert not info['errors']
 source=temp
a=mpqread.Archive(str(source));shell=a.read('war3map.j')
ref=p/'map-doctor-reference/doctor/ref/1.24'
c,b=[(ref/f).read_text(encoding='utf-8-sig',errors='surrogateescape') for f in ['common.j','blizzard.j']]
script=p/(m+'.j')
if not script.exists():
 if m=='legion':
  bc=j2b.bytecode(a.read('war3map?.bin'),reference=j2b_calls.reference_texts(c,b,shell),log=print)
 else:bc=kkwe.bytecode(a.read('kkmap.jc'))
 print('instructions',bc.n,flush=True)
 body,report=kkwe_decompile.recover(bc,c,b,None,shell.decode('utf8') if m=='legion' else '',no_clash=True,proof=False)
 print('converted',len(body),list(report.keys()))
 assert 'function main takes' in body and 'function config takes' in body
 script.write_bytes(body.encode('utf8','surrogateescape'))
bi=a.find('war3map.j')[1]
out=p/(m+'.w3x')
mpqreplace.swap_many(str(source),[(bi,script.read_bytes(),mpqread.key_from_name('war3map.j',*a.blocks[bi][:1],*a.blocks[bi][2:]))],str(out))
assert mpqread.Archive(str(out)).read('war3map.j')==script.read_bytes()
print('verified',out)
