const fs=require('fs'),root='F:/KKKKKKKK/Warcraft III：Frozen Throne/Maps/dz/rpg/';
const {R}=require('./reader.cjs');
for(const f of fs.readdirSync(root).filter(s=>/^(129C|53C|897E)/.test(s))){
 const r=new R(root+f), b=r.blob; console.log(f,b.length,r.base,r.blocksize);
 let pos=-1;while((pos=b.indexOf(Buffer.from([77,80,81,26]),pos+1))>=0)console.log('mpq',pos,b.readUInt32LE(pos+8),b.readUInt32LE(pos+24));
 console.log(b.subarray(r.base,r.base+32).toString('hex'),r.hashpos,r.blockpos); if(!r.ht.length)continue; for(const name of ['(listfile)','war3map.w3i','war3map.w3e','war3map.j','war3map.lua','war3map.bin','war3map?.bin','war3map.jai','war3map.jass','war3map.jc','war3map.luac','war3map.jx','callback','callback.ai','main.lua','main?.lua','scripts/war3map.j','scripts/war3map.lua','scripts/common.j','common.j','blizzard.j','scripts/blizzard.j','luaserver/legiontd5-mainjapi?.lua'].map(x=>x.replace('/',String.fromCharCode(92)))){const i=r.find(name);if(i===null)continue;try{const buf=r.read(i,name); console.log(name,buf.length,buf.subarray(0,24).toString('hex'),buf.subarray(0,45).toString().replace(/[^ -~]/g,'.'));}catch(e){console.log(name,e.message)}}
 if(f.startsWith('129C'))console.log(b.subarray(512,576).toString('hex'),b.subarray(r.base+r.asize,r.base+r.asize+64).toString('hex'),b.subarray(-64).toString('hex'));
}

