"""Floating island: outline, layers, rock and the paved / wooden ground. Built from 3-block cubes like the picture."""
from lib import *
PR=[(0,62),(12,62),(17,61),(23,59),(35,51),(44,43),(50,36),(57,26),(63,15.5),(69,10),(74,5.5),(79,2.5)]
def rad(d):
    for (a,r),(b,q) in zip(PR,PR[1:]):
        if a<=d<=b: return r+(q-r)*(d-a)/(b-a)
    return 0
def rcube(i,k): return math.hypot(3*i,3*k)
RIM=61.5
def on_island(x,z): return rcube((x+1)//3,(z+1)//3)<=RIM
def at_rim(x,z):
    i,k=(x+1)//3,(z+1)//3
    return on_island(x,z) and any(rcube(i+a,k+b)>RIM for a,b in((1,0),(-1,0),(0,1),(0,-1),(1,1),(1,-1),(-1,1),(-1,-1)))
EDGE=mix(('deepslate_tiles',44),('deepslate_bricks',26),('polished_deepslate',16),('cracked_deepslate_tiles',14))
DIRT=mix(('dirt',52),('rooted_dirt',22),('coarse_dirt',18),('packed_mud',8))
FLOOR=mix(('spruce_planks',86),('coarse_dirt',9),('packed_mud',5))
def tile(x,z,opts,seed=0): return opts[int(h((x+1)//3,seed,(z+1)//3,3)*len(opts))]
LIGHTP=('stone_bricks','stone_bricks','polished_andesite','andesite','stone_bricks','polished_tuff','smooth_stone')
def pave(x,z):
    t=tile(x,z,LIGHTP); r=h(x,1,z)
    if r<.06: return 'cracked_stone_bricks'
    if r<.10: return 'andesite'
    return t
COB=mix(('cobblestone',34),('andesite',20),('stone',12),('stone_bricks',14),('mossy_cobblestone',6),('tuff_bricks',14))
DARK2=mix(('deepslate_tiles',60),('polished_deepslate',25),('deepslate_bricks',15))
PD=53   # distance of the four portals from the tower
TINT={'S':mix(('light_blue_terracotta',5),('tuff_bricks',3),('prismarine_bricks',1)),'E':mix(('mossy_stone_bricks',5),('end_stone_bricks',2),('mossy_cobblestone',2)),
      'N':mix(('mossy_stone_bricks',4),('moss_block',2),('dark_prismarine',3)),'W':mix(('polished_granite',4),('pink_terracotta',2),('stone_bricks',2))}
MOSS=[(48,10,5),(55,-15,5),(52,17,4),(-12,-50,6),(12,-54,5),(10,49,4),(-15,55,5),(-50,33,5),(-45,-22,5),(-24,-44,5),(40,-40,4),(58,4,3),(-3,59,3)]
def ground(x,z):
    a,b=abs(x),abs(z); m,n=max(a,b),min(a,b)
    side=('S' if z>0 else 'N') if b>=a else ('E' if x>0 else 'W')
    lat=n; far=m
    # stone apron under each portal
    if far>=PD-7 and lat<=12 and far<=PD+7:
        d=math.hypot(lat*.8,(far-PD)*1.1)
        if h(x,5,z)<1.05-d/9 and lat<=7: return TINT[side](x,0,z)
        if lat<=6 or h(x,6,z)<1.5-lat/12: return pave(x,z) if lat!=6 else DARK2(x,0,z)
    if at_rim(x,z):
        if -45<x-z<-18 and x+z>68: return 'spruce_planks' if h(x,8,z)<.8 else 'stripped_spruce_wood'
        return EDGE(x,0,z)
    if m<=33:
        if n<=6 and m>=21: return DARK2(x,0,z) if n==6 else pave(x,z)
        if m in(21,22,32,33): return DARK2(x,0,z) if m in(21,33) else 'polished_deepslate' if h(x,2,z)<.6 else 'deepslate_bricks'
        return pave(x,z) if m<21 else COB(x,0,z)
    if n<=6: return DARK2(x,0,z) if n==6 else pave(x,z)
    if x*z<0 and abs(x+z)<=10:
        w=abs(x+z)
        return DARK2(x,0,z) if w>=9 else pave(x,z)
    for mx,mz,r in MOSS:
        if math.hypot(x-mx,z-mz)<r+(h(x,9,z)-.5)*2.5: return 'moss_block' if h(x,4,z)<.7 else 'mossy_cobblestone'
    q=noise(x,0,z,7)
    if q<.24: return mix(('coarse_dirt',5),('rooted_dirt',2),('spruce_planks',2))(x,0,z)
    if q>.8: return mix(('dark_oak_planks',5),('spruce_planks',3))(x,0,z)
    return FLOOR(x,0,z)
def rock(i,r,k):
    """one material per 3-block cube, like the picture"""
    n=noise(i*3,-r*3,k*3,11,3); q=noise(i*3,-r*3,k*3,7,9); u=h(i,r,k,21); d=r*3
    if q>.80 and d<50: return ('copper_ore','deepslate_copper_ore','raw_copper_block')[int(u*3)] if u<.75 else 'calcite'
    if q<.17 and d<45: return 'coal_ore' if u<.5 else 'diorite'
    if 40<d<62 and n>.56: return ('granite','raw_copper_block','terracotta','granite','polished_granite','waxed_exposed_copper')[int(u*6)]
    if d<20: return ('stone','stone','andesite','cobblestone','stone','andesite','tuff')[int(u*7)]
    if d<48: return ('andesite','cobblestone','tuff','cobbled_deepslate','stone','deepslate','tuff','cobblestone')[int(u*8)]
    return ('deepslate','cobbled_deepslate','tuff','cobbled_deepslate','andesite','deepslate')[int(u*6)]
SPECK={'stone':'andesite','andesite':'stone','cobblestone':'andesite','tuff':'stone','deepslate':'cobbled_deepslate','cobbled_deepslate':'deepslate','granite':'dirt','diorite':'andesite',
       'raw_copper_block':'granite','terracotta':'granite','coal_ore':'stone','calcite':'diorite','copper_ore':'stone','deepslate_copper_ore':'tuff'}
def build():
    cells=set()
    for i in range(-22,23):
        for k in range(-22,23):
            for r in range(0,27):
                d=r*3+1
                R=rad(d) if r<4 else rad(d)+(noise(i*3,-d,k*3,9,5)-.5)*9*min(1,(d-9)/20)+(h(i,r,k,2)-.5)*3
                if rcube(i,k)<=(RIM if r<4 else R): cells.add((i,r,k))
    # keep only what hangs together with the top
    seen={(0,0,0)}; q=[(0,0,0)]
    while q:
        i,r,k=q.pop()
        for p in((i+1,r,k),(i-1,r,k),(i,r+1,k),(i,r-1,k),(i,r,k+1),(i,r,k-1)):
            if p in cells and p not in seen: seen.add(p); q.append(p)
    for i,r,k in seen:
        ex=any(p not in seen for p in((i+1,r,k),(i-1,r,k),(i,r+1,k),(i,r,k+1),(i,r,k-1)))
        rim=any(rcube(i+a,k+b)>RIM for a,b in((1,0),(-1,0),(0,1),(0,-1)))
        brown=r<=(2 if h(i,1,k)<.75 else 3)-(1 if h(i,2,k)<.12 else 0)
        m=None if not ex else rock(i,r,k)
        wood=-45<3*(i-k)<-18 and 3*(i+k)>68
        for a in(-1,0,1):
            for c in(-1,0,1):
                x,z=3*i+a,3*k+c
                for b in range(3):
                    y=-3*r-b
                    if y==0: s=ground(x,z)
                    elif r==0: s=(('dark_oak_planks' if wood else EDGE(x,y,z)) if rim else 'dirt')
                    elif not ex: s='dirt' if brown else 'stone' if r<14 else 'deepslate'
                    elif brown: s=DIRT(x,y,z)
                    else: s=SPECK.get(m,m) if h(x,y,z,4)<.13 else m
                    B[x,y,z]=s
    return seen
# ---- things that hang under the island
def solid(x,y,z): return (x,y,z) in B
def bottom(x,z):
    y=-1
    while (x,y,z) in B: y-=1
    return y
def big_lantern(x,y,z):
    """2x2 glowing lantern, top at y"""
    for a in(0,1):
        for c in(0,1):
            S(x+a,y,z+c,'waxed_cut_copper_slab[type=bottom]'); S(x+a,y-1,z+c,'ochre_froglight'); S(x+a,y-2,z+c,'ochre_froglight'); S(x+a,y-3,z+c,'waxed_cut_copper_slab[type=top]')
    for a in(0,1):
        for yy in(y-1,y-2):
            for X,Z,f in((x+a,z-1,'north'),(x+a,z+2,'south'),(x-1,z+a,'west'),(x+2,z+a,'east')):
                S(X,yy,Z,'waxed_copper_trapdoor[facing=%s,open=true,half=bottom]'%f)
def hang(x,z,n,big=True):
    y=bottom(x,z)
    for k in range(n): S(x,y-k,z,'iron_chain[axis=y]')
    if big: big_lantern(x,y-n,z)
    else: S(x,y-n,z,'lantern[hanging=true]')
def under_pipe(x,z,y1,turns):
    y=bottom(x,z); pts=[(x,y+2,z),(x,y1,z)]
    for dx,dz,n in turns:
        X,Y,Z=pts[-1]
        if n: pts.append((X+dx*n,Y,Z+dz*n))
        else:
            k=0
            while k<40 and not all((X+dx*k+a,Y+b,Z+dz*k+c) in B for a in(0,1) for b in(0,1) for c in(0,1)): k+=1
            pts.append((X+dx*k,Y,Z+dz*k))
    pipe(pts); flange(x,y1+3,z); flange(x,y-1,z)
def hanging():
    under_pipe(-35,34,-50,[(1,0,5),(0,-1,0)]); under_pipe(-18,17,-65,[(0,-1,0)]); under_pipe(21,-21,-64,[(-1,0,0)])
    under_pipe(-34,-30,-46,[(1,0,0)])
    hang(-20,36,19); hang(42,-26,13); hang(16,-5,3); hang(-40,-12,12); hang(-14,-44,16); hang(8,40,9,False); hang(30,20,7,False)
    # heavy chains slung under the rock
    chain((44,-34-2,2),(24,-46,22),8); chain((45,-34-2,2),(25,-46,22),8)
