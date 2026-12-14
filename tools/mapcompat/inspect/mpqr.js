/* 健壮 MPQ 读取器：处理加密块的 4 字节对齐，支持 FIX_KEY */
const fs=require('fs'),zlib=require('zlib');
const cryptTable=new Uint32Array(0x500);
(function(){let seed=0x00100001;for(let i=0;i<0x100;i++){let idx=i;for(let j=0;j<5;j++){seed=(seed*125+3)%0x2AAAAB;const t1=(seed&0xFFFF)<<16;seed=(seed*125+3)%0x2AAAAB;cryptTable[idx]=((t1|(seed&0xFFFF))>>>0);idx+=0x100;}}})();
function hashString(s,t){let s1=0x7FED7FED>>>0,s2=0xEEEEEEEE>>>0;for(const c of s.toUpperCase()){const ch=c.charCodeAt(0);const n1=(cryptTable[(t<<8)+ch]^((s1+s2)>>>0))>>>0;s2=(ch+n1+s2+((s2<<5)>>>0)+3)>>>0;s1=n1;}return s1;}
function decrypt(data,key){
  const padded_len=Math.ceil(data.length/4)*4;
  const src=Buffer.alloc(padded_len);data.copy(src);
  let s1=key>>>0,s2=0xEEEEEEEE>>>0;const out=Buffer.alloc(padded_len);
  for(let i=0;i<padded_len;i+=4){
    s2=(s2+cryptTable[0x400+(s1&0xFF)])>>>0;
    const v=(src.readUInt32LE(i)^((s1+s2)>>>0))>>>0;
    out.writeUInt32LE(v,i);
    s1=((((~s1)<<21)>>>0)+0x11111111|(s1>>>11))>>>0;
    s2=(v+s2+((s2<<5)>>>0)+3)>>>0;
  }
  return out.slice(0,data.length);
}
/* StormLib 规则：MPQ 加密只覆盖 floor(len/4)*4 字节，尾部不足 4 字节的部分保持明文 */
function decSector(data,key){
  const out=Buffer.from(data);
  const n=data.length&~3;
  if(n>0)decrypt(data.slice(0,n),key).copy(out,0);
  return out;
}
function encrypt(data,key){
  const padded_len=Math.ceil(data.length/4)*4;
  const src=Buffer.alloc(padded_len);data.copy(src);
  let s1=key>>>0,s2=0xEEEEEEEE>>>0;const out=Buffer.alloc(padded_len);
  for(let i=0;i<padded_len;i+=4){
    s2=(s2+cryptTable[0x400+(s1&0xFF)])>>>0;
    const p=src.readUInt32LE(i);
    const v=(p^((s1+s2)>>>0))>>>0;
    out.writeUInt32LE(v,i);
    s1=((((~s1)<<21)>>>0)+0x11111111|(s1>>>11))>>>0;
    s2=(p+s2+((s2<<5)>>>0)+3)>>>0;
  }
  return out.slice(0,data.length);
}
const F_ENCRYPTED=0x00010000,F_COMPRESS=0x00000200,F_FIXKEY=0x00020000,F_SINGLE=0x01000000,F_EXISTS=0x80000000;
class R{
  constructor(path){
    this.blob=fs.readFileSync(path);
    this.base=this.blob.slice(0,4).toString('latin1')==='HM3W'?512:0;
    this.asize=this.blob.readUInt32LE(this.base+8);
    this.shift=this.blob.readUInt16LE(this.base+14);
    this.hashpos=this.blob.readUInt32LE(this.base+16);
    this.blockpos=this.blob.readUInt32LE(this.base+20);
    this.hashsize=this.blob.readUInt32LE(this.base+24);
    this.blocksize=this.blob.readUInt32LE(this.base+28);
    this.sector=512<<this.shift;
    this.ht=decrypt(this.blob.slice(this.base+this.hashpos,this.base+this.hashpos+this.hashsize*16),hashString('(hash table)',3));
    this.bt=decrypt(this.blob.slice(this.base+this.blockpos,this.base+this.blockpos+this.blocksize*16),hashString('(block table)',3));
  }
  find(name){
    const w1=hashString(name,1),w2=hashString(name,2);
    const start=hashString(name,0)%this.hashsize;
    for(let k=0;k<this.hashsize;k++){
      const e=(start+k)%this.hashsize;
      const o=e*16;
      if(this.ht.readUInt32LE(o+12)===0xFFFFFFFF)continue;
      if(this.ht.readUInt32LE(o)===w1&&this.ht.readUInt32LE(o+4)===w2)return this.ht.readUInt32LE(o+12);
    }
    return null;
  }
  block(i){
    const o=i*16;
    return{off:this.bt.readUInt32LE(o),csize:this.bt.readUInt32LE(o+4),fsize:this.bt.readUInt32LE(o+8),flags:this.bt.readUInt32LE(o+12)};
  }
  read(i,name){
    const b=this.block(i);
    let key=hashString(name,3);
    if(b.flags&F_FIXKEY)key=((key+b.off)^b.fsize)>>>0;
    const raw=this.blob.slice(this.base+b.off,this.base+b.off+Math.ceil(b.csize/4)*4);
    if(!(b.flags&F_COMPRESS))return Buffer.from(raw).slice(0,b.fsize);
    const nsect=Math.ceil(b.fsize/this.sector);
    let tb=raw.slice(0,(nsect+1)*4);
    if(b.flags&F_ENCRYPTED)tb=decSector(tb,(key-1)>>>0);
    const offs=[];for(let k=0;k<=nsect;k++)offs.push(tb.readUInt32LE(k*4));
    const parts=[];
    for(let s=0;s<nsect;s++){
      const exp=Math.min(this.sector,b.fsize-s*this.sector);
      let c=raw.slice(offs[s],offs[s]+(offs[s+1]-offs[s]));
      if(b.flags&F_ENCRYPTED)c=decSector(c,(key+s)>>>0);
      const m=c[0];
      if(m&0x02)c=zlib.inflateSync(c.slice(1));
      else if(m===0)c=c.slice(0,exp);
      else throw Error('compression 0x'+m.toString(16)+' sector '+s+' in '+name);
      parts.push(c.slice(0,exp));
    }
    return Buffer.concat(parts).slice(0,b.fsize);
  }
}
module.exports={R,hashString,decrypt,encrypt,decSector};
