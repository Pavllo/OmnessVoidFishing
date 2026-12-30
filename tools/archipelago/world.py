"""reads Anvil regions"""
import struct,zlib,gzip,os,sys,glob,math
def rd(b):
    i=0
    def s():
        nonlocal i
        n=struct.unpack_from('>H',b,i)[0];v=b[i+2:i+2+n].decode('utf8','replace');i+=2+n;return v
    def p(t):
        nonlocal i
        if t==1: v=b[i];i+=1;return v
        if t==2: v=struct.unpack_from('>h',b,i)[0];i+=2;return v
        if t==3: v=struct.unpack_from('>i',b,i)[0];i+=4;return v
        if t==4: v=struct.unpack_from('>q',b,i)[0];i+=8;return v
        if t==5: i+=4;return struct.unpack_from('>f',b,i-4)[0]
        if t==6: i+=8;return struct.unpack_from('>d',b,i-8)[0]
        if t==7: n=struct.unpack_from('>i',b,i)[0];v=b[i+4:i+4+n];i+=4+n;return v
        if t==8: return s()
        if t==9:
            k=b[i];n=struct.unpack_from('>i',b,i+1)[0];i+=5;return [p(k) for _ in range(n)]
        if t==10:
            o={}
            while True:
                k=b[i];i+=1
                if k==0: return o
                nm=s();o[nm]=p(k)
        if t==11: n=struct.unpack_from('>i',b,i)[0];v=struct.unpack_from('>%di'%n,b,i+4);i+=4+4*n;return v
        if t==12: n=struct.unpack_from('>i',b,i)[0];v=struct.unpack_from('>%dQ'%n,b,i+4);i+=4+8*n;return v
    t=b[i];i+=1;s();return p(t)
import json
from paths import REPORT
REP={k[10:]:next((s.get('properties',{}) for s in v['states'] if s.get('default')),{}) for k,v in json.load(open(REPORT)).items()}
def ent(q):
    n,p=ent0(q);return n,{**REP.get(n,{}),**p}       # the save omits default properties
def ent0(q):
    if isinstance(q,dict) and '' in q: q=q['']      # mixed lists are wrapped
    if isinstance(q,str): return q[10:],{}
    n=q.get('Name') or q.get('name') or q.get('id')
    if n is None: raise ValueError(repr(q)[:300])
    return n[10:],q.get('Properties') or q.get('properties') or {}
def load(reg):
    W={};BE=[]
    for f in glob.glob(reg+'/*.mca'):
        d=open(f,'rb').read()
        for k in range(1024):
            o=struct.unpack_from('>I',d,k*4)[0];off=(o>>8)*4096
            if not o: continue
            n,c=struct.unpack_from('>IB',d,off);raw=d[off+5:off+4+n]
            C=rd(zlib.decompress(raw) if c==2 else gzip.decompress(raw) if c==1 else raw)
            cx,cz=C['xPos']*16,C['zPos']*16;BE+=C.get('block_entities',[])
            for sec in C.get('sections',[]):
                bs=sec.get('block_states')
                if not bs: continue
                pal=[ent(q) for q in bs['palette']];y0=(sec['Y'] if sec['Y']<128 else sec['Y']-256)*16
                nm=[a+('['+','.join(f'{k}={v}' for k,v in sorted(pr.items()))+']' if pr else '') for a,pr in pal]
                if len(pal)==1:
                    if nm[0]=='air': continue
                    for j in range(4096): W[cx+(j&15),y0+(j>>8),cz+(j>>4&15)]=nm[0]
                    continue
                bits=max(4,(len(pal)-1).bit_length());per=64//bits;m=(1<<bits)-1;L=bs['data']
                air={i for i,a in enumerate(nm) if a in('air','void_air','cave_air')}
                for j in range(4096):
                    v=(L[j//per]>>((j%per)*bits))&m
                    if v not in air: W[cx+(j&15),y0+(j>>8),cz+(j>>4&15)]=nm[v]
    return W,BE
def par(s):
    n,_,p=s.partition('[');return n,dict(k.split('=') for k in p.rstrip(']').split(',')) if p else {}
