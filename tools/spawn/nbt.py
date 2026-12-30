import struct,gzip,re,json,zipfile,os,collections
def s(b): b=b.encode(); return struct.pack('>H',len(b))+b
def tag(t,n,p): return bytes([t])+s(n)+p
def ilist(v): return bytes([3])+struct.pack('>i',len(v))+struct.pack('>%di'%len(v),*v)
def st(x):
    m=re.match(r'([^\[]+)(?:\[(.*)\])?',x); o=tag(8,'id',s(m[1]))
    if m[2]: o+=tag(10,'properties',b''.join(tag(8,*(lambda a:(a[0],s(a[1])))(kv.split('='))) for kv in m[2].split(','))+b'\0')
    return o+b'\0'
V=json.loads(zipfile.ZipFile('/opt/mc/client.jar').read('version.json')); DV=V['world_version']
def write_tiles(B,root,ns,name='spawn'):
    """split into 48^3 structure files plus a function that places them all"""
    d=root+'data/%s/structure/'%ns; os.makedirs(d,exist_ok=True); os.makedirs(root+'data/%s/function'%ns,exist_ok=True)
    T=collections.defaultdict(dict)
    for (x,y,z),v in B.items(): T[x//48,y//48,z//48][x%48,y%48,z%48]=v
    cmds=[]
    for k,c in sorted(T.items(),key=lambda e:(e[0][1],e[0])):
        pal=sorted(set(c.values())); ix={p:i for i,p in enumerate(pal)}
        bl=b''.join(tag(3,'state',struct.pack('>i',ix[v]))+tag(9,'pos',ilist(p))+b'\0' for p,v in sorted(c.items(),key=lambda e:(e[0][1],e[0][0],e[0][2])))
        o=tag(9,'size',ilist((48,48,48)))+tag(9,'entities',bytes([10])+struct.pack('>i',0))+tag(9,'palette',bytes([10])+struct.pack('>i',len(pal))+b''.join(map(st,pal)))+tag(9,'blocks',bytes([10])+struct.pack('>i',len(c))+bl)+tag(3,'DataVersion',struct.pack('>i',DV))
        n='%s_%d_%d_%d'%((name,)+tuple(a+4 for a in k))
        open(d+n+'.nbt','wb').write(gzip.compress(tag(10,'',o+b'\0'),6,mtime=0)); cmds.append('place template %s:%s ~%d ~%d ~%d'%(ns,n,k[0]*48,k[1]*48,k[2]*48))
    open(root+'data/%s/function/%s.mcfunction'%(ns,name),'w').write('\n'.join(cmds)+'\n')
    pf=V['pack_version']; json.dump({'pack':{'description':'Omness spawn','min_format':pf['data_major'],'max_format':pf['data_major']}},open(root+'pack.mcmeta','w'))
    return len(cmds)
