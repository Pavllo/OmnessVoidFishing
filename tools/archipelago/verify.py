"""compares the world with the plan and walks it: islands must be separate without bridges and connected with them"""
import sys,pickle,collections
from paths import P,WORLD,REGION
from world import *;from lib import G,D,rotp
import time;t0=time.time()
W,BE=load(WORLD+REGION);pickle.dump((W,BE),open(P+'parts/world.pkl','wb'))
plan={};CH={};br={}
for w in('sky','red','yellow','green','blue','center','bridges'):
    a,b,c,d=pickle.load(open(P+f'parts/{w}.pkl','rb'));plan.update(a);CH.update({k:(w,v) for k,v in c.items()});br.update(d)
print(len(W),'blocks in the world,',len(plan),'in the plan',round(time.time()-t0,1),'s')
bad=collections.Counter();ex={}
for p,b in plan.items():
    n,q=par(b);m,r=par(W.get(p,'air'))
    if n!=m: bad[n,m]+=1;ex[n,m]=p
print('differences:',sum(bad.values()),[(k,v,ex[k]) for k,v in bad.most_common(25)])
extra=collections.Counter();pos={}
for p,b in W.items():
    if p not in plan: k=par(b)[0];extra[k]+=1;pos.setdefault(k,[]).append(p)
print('extra:',extra.most_common(12));
for k in('lava','water'): # fluid outside the plan: falls
    c=collections.Counter((x//8*8,z//8*8) for x,y,z in pos.get(k,[]));print(k,'columns',c.most_common(12),'lowest y',min([p[1] for p in pos.get(k,[])] or [0]))
# ---- walking ----
PASS=('short_','tall_','fern','vine','torch','carpet','dandelion','poppy','daisy','bluet','tulip','cornflower','allium','lily_of','banner','bush','roots','sprouts','petals','wildflowers','litter','cluster','_bud','button','fungus','shrub','cane','_door','wheat','carrots','beetroots','cave_vines','weeping','icicle','sapling','lichen','ice_crystal')
def col(p,W=W):
    b=W.get(p)
    if b is None: return None
    n,q=par(b)
    if n in('light','air'): return None
    if n in('water',): return 'w'
    if n=='lava': return 'l'
    if n=='snow': return int(q.get('layers',1))/8-.125 or None
    if 'trapdoor' in n: return None if q.get('open')=='true' else .19
    if n.endswith('leaves') or n in('glass',): return 1
    if n.endswith('stairs'): return .99
    if any(n.startswith(w) or n.endswith(w) or w in n for w in PASS) and 'glass' not in n and 'block' not in n: return None
    if n.endswith('stairs'): return .99
    if n.endswith('_slab'): return {'bottom':.5,'top':1.01,'double':1}[q['type']]
    if n.endswith('_fence') or n.endswith('_wall') or n=='iron_bars' or 'pane' in n: return 1.5
    if n.endswith('stairs'): return .99
    if n=='dirt_path' or n=='farmland': return .94
    if n in('chest','enchanting_table','soul_lantern','lantern','campfire','candle'): return .8
    return 1
def bfs(st,W=W,no=()):
    seen={};q=collections.deque()
    def stand(x,y,z): # height of the feet in cell y if a player can stand there
        a=col((x,y,z),W) if (x,y,z) not in no else None
        if a in('l',): return None
        if a=='w': return y+0.
        if a is not None:
            if a<1 and a!=.99: 
                return y+a if col((x,y+1,z),W) is None and (a<=.2 or col((x,y+2,z),W) is None) else None
            return None
        if col((x,y+1,z),W) is not None: return None
        b=col((x,y-1,z),W) if (x,y-1,z) not in no else None
        if b is None or b=='l': return None
        if b=='w' : return float(y)
        return y-1+b if b>=.9 else None
    x,y,z=st;q.append((x,y,z,float(y)));seen[x,y,z]=1
    while q:
        x,y,z,h=q.popleft()
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            for yy in range(y+1,y-4,-1):
                k=(x+a,yy,z+b);f=stand(*k)
                if f is None: 
                    c=col(k,W)
                    if c is not None and c!='w' : 
                        if yy<=y: break
                    continue
                if k in seen: break
                if f-h<=1.26 and (f-h<=.6 or col((x,y+2,z),W) is None): seen[k]=1;q.append((*k,f))
                break
    return seen
NAMES={'red':(0,-D,0),'yellow':(D,0,1),'green':(0,D,2),'blue':(-D,0,3)}
def start(w):
    cx,cz,r=NAMES[w];x,z=rotp(0,9,r);return (x+cx,G+1,z+cz)
near=lambda R,c:any((c[0]+a,c[1]+y,c[2]+b) in R for a in range(-2,3) for b in range(-2,3) for y in(-2,-1,0,1))
brs=set(br);print('--- without bridges ---');Wn={p:b for p,b in W.items() if p not in brs}
reach={};fails=[]
for w in NAMES:
    R=bfs(start(w),Wn);reach[w]=R;cs=[c for c,(o,v) in CH.items() if o==w]
    chests=[(v[1],c,near(R,c)) for c,v in CH.items() if v[0]==w];others=[o for o in NAMES if o!=w and start(o) in R];centre=any(abs(x)<20 and abs(z)<20 for x,y,z in R)
    print(w,'reachable cells',len(R),'chests',chests,'touches others:',others,'centre',centre)
    if others or centre or not all(q[2] for q in chests): fails.append(w)
print('--- with bridges ---')
R=bfs(start('red'));joined=[start(o) in R for o in NAMES];middle=[near(R,c) for c,(o,v) in CH.items() if v=='middle']
print('spawns connected:',joined,'centre chests:',middle)
if not all(joined+middle): fails.append('bridges')
for c in CH:
    if W.get((c[0],c[1]+1,c[2])) and col((c[0],c[1]+1,c[2]))==1: fails.append(('blocked chest',c,W[(c[0],c[1]+1,c[2])]))
print(round(time.time()-t0,1),'s')
if sum(bad.values())>300: fails.append('too many differences')
print('MAP FAILED' if fails else 'MAP OK',fails);sys.exit(bool(fails))
