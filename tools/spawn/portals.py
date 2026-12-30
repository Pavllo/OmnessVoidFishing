"""Four portals on the four roads: blue (south), yellow (east), green (north), red (west)."""
from lib import *
import island
SP='spruce_planks'; DO='dark_oak_planks'; SDO='stripped_dark_oak_log'; AU='bamboo_planks'; GO='gold_block'
STN=mix(('stone_bricks',40),('cracked_stone_bricks',12),('tuff_bricks',18),('polished_andesite',10),('deepslate_bricks',20))
BASE=mix(('polished_deepslate',30),('deepslate_bricks',35),('stone_bricks',20),('polished_tuff',15))
#        glass on the faces, core, bright border core, sparkle
COL={'S':('blue_stained_glass','blue_concrete','sea_lantern','light_blue_concrete','light_blue_stained_glass'),'E':('yellow_stained_glass','yellow_concrete','ochre_froglight[axis=y]','ochre_froglight[axis=y]','yellow_stained_glass'),
     'N':('lime_stained_glass','lime_concrete','verdant_froglight[axis=y]','verdant_froglight[axis=y]','lime_stained_glass'),'W':('red_stained_glass','red_concrete','shroomlight','pearlescent_froglight[axis=y]','red_stained_glass')}
ROOF={3:21,4:21,5:20,6:19,7:18}
def inside(t,y):
    a=abs(t); return a<=6 and 1<=y<=[18,18,18,17,16,15,13][a]
def portal(side):
    glass,core,edge,spark,eglass=COL[side]
    with wall(side,island.PD):
        # stone threshold
        for t in range(-6,7):
            for k in(-2,2): S(t,0,k,'polished_deepslate' if t%2 else 'deepslate_tiles')
        # sheet: concrete core between two panes of glass, bright rim, sparkles
        for t in range(-6,7):
            for y in range(1,19):
                if not inside(t,y): continue
                rim=not(inside(t-1,y) and inside(t+1,y) and inside(t,y+1) and y>1)
                r=h(t,y,ord(side),77)
                S(t,y,0,edge if rim else spark if r<.07 else core)
                for k in(-1,1): S(t,y,k,eglass if rim else glass)
        # pillars
        for q in(-1,1):
            c=q*8
            for x in range(-2,3):
                for k in range(-2,3):
                    a,b=abs(x),abs(k)
                    if a==b==2:
                        S(c+x,1,k,'polished_deepslate_stairs[facing=%s]'%('north' if k>0 else 'south')); S(c+x,4,k,'polished_deepslate_stairs[facing=%s,half=top]'%('north' if k>0 else 'south')); continue
                    for y in range(1,5): S(c+x,y,k,BASE)
                    if max(a,b)==2 and min(a,b)<=1:
                        f={'x':'west' if x>0 else 'east','k':'north' if k>0 else 'south'}['x' if a==2 else 'k']
                        S(c+x,3,k,'stone_brick_stairs[facing=%s,half=top]'%f); S(c+x,2,k,'stone_brick_stairs[facing=%s,half=bottom]'%f)
            slab(2,5,AU,c,0); eaves(2,6,'bamboo_stairs',c,0,half='bottom'); slab(1,6,AU,c,0)
            for x in(-1,0,1):
                for k in(-1,0,1):
                    for y in range(6 if max(abs(x),abs(k))==0 else 7,15): S(c+x,y,k,SDO if abs(x)+abs(k)!=1 else 'dark_oak_log')
            for y in range(7,14):   # the pale seam in the middle of each face
                for x,k in((0,1),(0,-1),(1,0),(-1,0)): S(c+x,y,k,'stripped_spruce_log[axis=y]' if y%2 else SP)
            eaves(2,14,'bamboo_stairs',c,0); slab(1,14,AU,c,0); slab(2,15,AU,c,0); slab(2,16,AU,c,0); slab(2,17,AU,c,0)
            for f in 'SENW':
                pass
            for k in(-2,2):
                for x in(-1,0,1):
                    for y in(15,16,17): S(c+x,y,k,DO)
                S(c,16,k,GO)
            for x in(-2,2):
                for k in(-1,0,1):
                    for y in(15,16,17): S(c+x,y,k,DO)
                S(c+x,16,0,GO)
            for k in(-3,3):
                for x in range(-2,3): S(c+x,17,k,'bamboo_slab[type=top]')
            for x in(-3,3):
                for k in range(-2,3): 
                    if x*q>0: S(c+x,17,k,'bamboo_slab[type=top]')
            slab(2,18,DO,c,0); eaves(2,19,'dark_oak_stairs',c,0,half='bottom'); slab(1,19,DO,c,0)
            for k in(-3,3):
                for x in range(-2,3): S(c+x,18,k,'dark_oak_slab[type=bottom]')
            # copper lamp
            S(c,20,0,'waxed_copper_block'); S(c,21,0,'waxed_copper_bulb[lit=true]'); S(c,22,0,'waxed_copper_bulb[lit=true]'); S(c,23,0,'waxed_cut_copper_slab[type=bottom]')
            for x,k,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): S(c+x,20,k,'waxed_copper_trapdoor[facing=%s,open=true,half=bottom]'%f)
        # stone arch and the stepped wooden roof
        for t in range(-6,7):
            a=abs(t)
            for y in range(12,22):
                if inside(t,y): continue
                top=ROOF.get(a,21)
                if y<=top-2 or (a<=2 and y<=19):
                    for k in(-1,0,1): S(t,y,k,STN)
                    if y<=top-2 and not inside(t,y-1) and a>2:
                        pass
            if a>2:
                top=ROOF[a]
                for k in range(-2,3): S(t,top-1,k,DO); S(t,top,k,'dark_oak_stairs[facing=%s]'%('right' if t<0 else 'left') if a in(5,6) else DO)
                for k in(-2,2):
                    if not inside(t,top-2): S(t,top-2,k,STN)
                    if not inside(t,top-3): S(t,top-3,k,STN)
        for q in(-1,1):   # weathered stone lid beside the keystone
            for a in(3,4):
                for k in(-2,-1,0,1,2): S(q*a,22,k,'stone_brick_slab[type=bottom]' if h(a,k,q)<.7 else 'andesite_slab[type=bottom]')
        # keystone
        box(-2,2,19,23,-2,2,GO)
        for k in(-3,3):
            for t in range(-2,3):
                for y in range(19,24):
                    m=max(abs(t),abs(y-21)); S(t,y,k,AU if m==2 else DO if m==1 else GO)
def build():
    for s in 'SENW': portal(s)
