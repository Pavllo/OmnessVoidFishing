"""writes the Sponge schematics for WorldEdit; run it after bridges_off and verify.py"""
import os,pickle,struct,gzip
from paths import P,WORLD,REGION,OUT
from world import *
W,BE=load(WORLD+REGION);os.makedirs(OUT,exist_ok=True)
BR=pickle.load(open(P+'parts/bridges.pkl','rb'))[3];wb=pickle.load(open(P+'parts/world.pkl','rb'))[0]
bridge={p:wb[p] for p in BR if p in wb} # real bridge states, read from the world while the bridges were up
left=[p for p in BR if W.get(p,'light').split('[')[0]!='light'];print('world:',len(W),'blocks, bridge blocks left',len(left),'bridges',len(bridge),'/',len(BR))
def S(s): b=s.encode();return struct.pack('>H',len(b))+b
def T(t,n,v): return bytes([t])+S(n)+v
I=lambda n,v:T(3,n,struct.pack('>i',v));H=lambda n,v:T(2,n,struct.pack('>h',v))
def val(v):
    if isinstance(v,bool): return 1,bytes([v])
    if isinstance(v,int): return 3,struct.pack('>i',v)
    if isinstance(v,str): return 8,S(v)
    if isinstance(v,dict): return 10,b''.join((lambda q:T(q[0],k,q[1]))((1,bytes([x&255])) if k=='Slot' else val(x)) for k,x in v.items())+b'\0'
    if isinstance(v,(list,tuple)):
        q=[val(x) for x in v];return 9,bytes([q[0][0] if q else 0])+struct.pack('>i',len(q))+b''.join(a[1] for a in q)
    raise TypeError(type(v))
def schem(B,ents,fn):
    lo=[min(p[i] for p in B) for i in range(3)];hi=[max(p[i] for p in B) for i in range(3)];w,h,l=[hi[i]-lo[i]+1 for i in range(3)]
    pal={'minecraft:air':0};d=bytearray()
    for y in range(h):
        for z in range(l):
            for x in range(w):
                b=B.get((x+lo[0],y+lo[1],z+lo[2]));k=pal.setdefault('minecraft:'+b if b else 'minecraft:air',len(pal))
                while k>127: d.append(k&127|128);k>>=7
                d.append(k)
    e=[]
    for q in ents:
        p=(q['x'],q['y'],q['z'])
        if p in B:
            c={k:v for k,v in q.items() if k not in('x','y','z','id','keepPacked','components','PublicBukkitValues') and isinstance(v,(int,str,list,dict))}
            e.append(T(8,'Id',S(q['id']))+T(11,'Pos',struct.pack('>4i',3,*[p[i]-lo[i] for i in range(3)]))+b''.join(T(*((lambda a:(a[0],k,a[1]))(val(v)))) for k,v in c.items())+b'\0')
    off=(lo[0],lo[1]-100,lo[2])
    body=I('Version',2)+I('DataVersion',5141)+H('Width',w)+H('Height',h)+H('Length',l)+T(11,'Offset',struct.pack('>4i',3,*lo))
    body+=T(10,'Metadata',I('WEOffsetX',off[0])+I('WEOffsetY',off[1])+I('WEOffsetZ',off[2])+T(8,'Name',S('Olujni arhipelag'))+b'\0')
    body+=I('PaletteMax',len(pal))+T(10,'Palette',b''.join(I(k,v) for k,v in pal.items())+b'\0')+T(7,'BlockData',struct.pack('>i',len(d))+bytes(d))+T(9,'BlockEntities',bytes([10 if e else 0])+struct.pack('>i',len(e))+b''.join(e))+b'\0'
    open(fn,'wb').write(gzip.compress(T(10,'Schematic',body)));print(fn.split('/')[-1],(w,h,l),len(B),'blocks',len(e),'with data')
schem(W,BE,OUT+'OlujniArhipelag-islands.schem');schem(bridge,[],OUT+'OlujniArhipelag-bridges.schem')
