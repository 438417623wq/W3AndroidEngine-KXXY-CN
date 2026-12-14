import sys, pathlib, json
sys.path.insert(0,str(pathlib.Path(__file__).parent/'map-doctor-reference'))
from doctor.mpq.mpqread import Archive
from doctor.mpq import kk_mpqpack
from doctor.script import kkwe
root=pathlib.Path('F:/KKKKKKKK/Warcraft III：Frozen Throne/Maps/dz/rpg')
for path in root.glob('*.w3x'):
    if path.name[:4] not in ['129C','53C5','897E']: continue
    print(path.name,flush=True)
    a=Archive(str(path))
    for name in ['kkmap.jc','kkmap.jc1','war3map?.bin','war3map.bin','war3map.j']:
        try:
            if a.find(name) is None: continue
            b=a.read(name)
            print(name,len(b),b[:28],flush=True)
            pathlib.Path(__file__).with_name(path.stem+'-'+name.replace('?','_')).write_bytes(b)
            if name.startswith('kkmap.'):
                bc=kkwe.bytecode(b)
                print('bytecode',bc.n,'loader',kkwe.is_loader(bc),flush=True)
        except Exception as e: print(type(e).__name__,str(e),flush=True)
    if path.name.startswith('129C'):
        d=path.read_bytes()
        lay=kk_mpqpack.probe_map(d,index=False)
        print('pack',lay,flush=True)
        if lay:
            files=kk_mpqpack.unpack(d,index=False,layout=lay)
            out=pathlib.Path(__file__).with_name('zombie-unpacked');out.mkdir(exist_ok=True)
            for name,b in files.items():
                if name.startswith('war3map') or name.startswith('kkmap'): print(name,len(b),b[:12],flush=True)
                p=out/name.replace(chr(92),'/');p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
