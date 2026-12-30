"""turns blocks into fill/setblock commands and checks block states"""
from lib import *
from paths import REPORT
import json
LATE=('lantern','campfire','vine','lily','carrots','wheat','grass','fern','daisy','bluet','cornflower','dandelion','rod','snow[','lava','water','chain','iron_bars','bars','wall','fence','banner','roots','fungus','dead_bush','shrub','trapdoor','dripstone[','icicle','torch','carpet','ladder','candle','cluster','bud','petals','litter','bush','cane','dripleaf','sapling','orchid','allium','tulip','poppy','sprouts','door','button','rail','pane','cactus','coral','bell','spike','skull','bamboo','mushroom[','pickle','lichen','sign')
def runs(B,nb=()):
    todo=dict(B); out=[]
    for p in sorted(B):
        if p not in todo: continue
        b=todo[p]; x,y,z=p; e=[x,y,z]
        if p in nb or stage(b)==3: del todo[p]; out.append((p,p,b+(nb[p] if p in nb else ''))); continue
        def lay(ax,v,lo,hi):
            r=[range(lo[i],hi[i]+1) for i in range(3)]; r[ax]=range(v,v+1)
            return [(a,c,d) for a in r[0] for c in r[1] for d in r[2]]
        for ax in(1,2,0):
            while e[ax]-p[ax]<30:
                L=lay(ax,e[ax]+1,p,e)
                if all(todo.get(q)==b and q not in nb for q in L): e[ax]+=1
                else: break
        for a in range(x,e[0]+1):
            for c in range(y,e[1]+1):
                for d in range(z,e[2]+1): del todo[(a,c,d)]
        out.append((p,tuple(e),b))
    return out
def stage(b):
    if b.startswith('lily_pad') or b.startswith('sugar_cane'): return 4
    if 'vines' in b or 'icicle' in b or 'direction=down' in b or 'hanging=true' in b or b=='hanging_roots' or 'weeping' in b: return 3
    if any(w in b for w in('lava','water')) and 'cauldron' not in b: return 2
    n=b.split('[')[0]
    return 1 if any(w.rstrip('[') in n for w in LATE) or n in('snow',) else 0
def cmds(B,nb=()):
    r=runs(B,nb); r.sort(key=lambda t:(stage(t[2]),-t[0][1] if stage(t[2])==3 else t[0][1] if stage(t[2]) else 0))
    return [f"setblock {p[0]} {p[1]} {p[2]} {b}" if p==e else f"fill {p[0]} {p[1]} {p[2]} {e[0]} {e[1]} {e[2]} {b}" for p,e,b in r]
def check(B):
    rep=json.load(open(REPORT));bad={}
    for p,b in B.items():
        n,_,s=b.partition('[');d=rep.get('minecraft:'+n)
        if not d: bad[b]=p;continue
        for kv in filter(None,s.rstrip(']').split(',')):
            k,v=kv.split('=')
            if v not in d.get('properties',{}).get(k,[]): bad[b]=p
    return bad
