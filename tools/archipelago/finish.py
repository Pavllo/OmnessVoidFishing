"""writes the datapack functions (bridges, bridges_off, refill_chests, load) and parts/points.json"""
import os,pickle,math,json
import export
from lib import G,D,rotp
from paths import P,PACK
ISLANDS=('red','yellow','green','blue')
parts={w:pickle.load(open(P+f'parts/{w}.pkl','rb')) for w in('sky',*ISLANDS,'center','bridges')}
fd=PACK+'data/archipelago/function/';tags=PACK+'data/minecraft/tags/function/'
for d in(fd+'bridge',tags): os.makedirs(d,exist_ok=True)
def write(name,*lines): open(f'{fd}{name}.mcfunction','w').write('\n'.join(lines)+'\n')

# bridges grow from both ends, one step every 3 ticks
BR=parts['bridges'][3];N=int(max(o for b,o in BR.values())/1.5)+1
for i in range(N):
    step={p:b for p,(b,o) in BR.items() if int(o/1.5)==i};l=export.cmds(step)
    sparks=sorted(step,key=lambda p:p[1])[::max(1,len(step)//8)][:8]
    l+=[f'particle minecraft:end_rod {x} {y+1} {z} 1.5 1 1.5 0.03 8 force' for x,y,z in sparks]
    l+=[f'playsound minecraft:block.amethyst_block.place master @a 0 {G+5} 0 14 {0.6+i/N:.2f}']
    if i==0: l+=[f'playsound minecraft:entity.lightning_bolt.thunder master @a 0 {G+20} 0 20 0.8']
    if i<N-1: l+=[f'schedule function archipelago:bridge/{i+1} 3t']
    write(f'bridge/{i}',*l)
write('bridges','# grows the bridges (animated)','function archipelago:bridge/0')

# without bridges every bridge cell gets back what the islands have there
arena={}
for w in('sky',*ISLANDS,'center'): arena.update(parts[w][0])
write('bridges_off','# removes the bridges (preparation phase)',*[f'schedule clear archipelago:bridge/{i}' for i in range(1,N)],
      *export.cmds({p:arena.get(p,'air') for p in BR}),'kill @e[type=item,x=-120,y=40,z=-120,dx=240,dy=120,dz=240]')
write('load','# the map stays loaded, so bridges also grow where no player is near','forceload add -112 -112 112 112')
open(tags+'load.json','w').write('{"values":["archipelago:load"]}\n')

LOOT={'kit':[('stone_pickaxe',1),('stone_axe',1),('bread',8),('oak_planks',16),('torch',8)],
      'mine':[('iron_pickaxe',1),('torch',16),('coal',8),('ladder',16)],
      'middle':[('iron_sword',1),('golden_apple',1),('bow',1),('arrow',12),('diamond',1),('iron_ingot',6)],
      'islet':[('diamond',2),('golden_apple',1),('ender_pearl',1),('lapis_lazuli',6)],'empty':[]}
points={}
for w,(cx,cz,r) in {'red':(0,-D,0),'yellow':(D,0,1),'green':(0,D,2),'blue':(-D,0,3)}.items():
    x,z=rotp(0,9,r);spawn=(cx+x,G+1,cz+z);left={'kit':3,'mine':1};chests=[]
    for p,kind in sorted(parts[w][2].items(),key=lambda kv:math.dist(kv[0],spawn)):
        # fair start: the three nearest kits and the chest in the mine; every other chest is empty storage
        if kind=='mine' and p[1]>=G-1 or not left[kind]: kind='empty'
        else: left[kind]-=1
        chests.append((p,kind))
    assert not any(left.values()),(w,left)
    points[w]=dict(spawn=spawn,yaw=90*r,chests=chests)
points['center']=dict(chests=list(parts['center'][2].items()))
fill=[]
for v in points.values():
    for (x,y,z),kind in v['chests']:
        l=LOOT[kind];items=','.join('{Slot:%db,id:"minecraft:%s",count:%d}'%(2*i+(4 if len(l)>4 else 9),a,c) for i,(a,c) in enumerate(l))
        fill.append(f'data merge block {x} {y} {z} {{Items:[{items}]}}')
write('refill_chests','# fills the chests again',*fill)
json.dump(points,open(P+'parts/points.json','w'))
print(N,'steps,',len(BR),'bridge blocks,',{w:[k for _,k in v['chests']] for w,v in points.items()})
