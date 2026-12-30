"""Two level docks (along the edges) and two diagonal docks, each with a crane; left side drawn, right side mirrored."""
from lib import *
import island
SP='spruce_planks'; SW_='stripped_spruce_wood'; SL='stripped_spruce_log'; SDO='stripped_dark_oak_log'; DO='dark_oak_planks'
DECK=mix((SP,82),(SW_,10),('oak_planks',8))
POST=mix((SDO,80),('dark_oak_log',20))
def post(x,z,y0,y1,w=2):
    for a in range(w):
        for c in range(w):
            box(x+a,x+a,y0,y1-1,z+c,z+c,POST); S(x+a,y1,z+c,SW_)
def lattice(x0,x1,z0,z1,y0,y1,step):
    """open timber tower: corner posts, rungs, arched infill"""
    for y in range(y0,y1+1):
        k=(y-y0)%step
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                ex,ez=x in(x0,x1),z in(z0,z1)
                if ex and ez: S(x,y,z,SL+'[axis=y]'); continue
                if not(ex or ez): continue
                t,w=(x-x0,x1-x0) if ez else (z-z0,z1-z0)
                f=('north' if z==z1 else 'south') if ez else ('west' if x==x1 else 'east')
                lo,hi=('east','west') if ez else ('south','north')
                if k==0 or y==y1: S(x,y,z,SP)
                elif t in(1,w-1) and w>2 and k in(1,step-1): S(x,y,z,'spruce_stairs[facing=%s,half=%s]'%((lo if t!=1 else hi) if 0 else (hi if t==1 else lo) if 0 else (NAME[(-1,0)] if t==1 else NAME[(1,0)]) if ez else ('north' if t==1 else 'south'),'bottom' if k==1 else 'top'))
                elif step>2 and k==step//2 and w>2 and t==w//2: S(x,y,z,'spruce_fence')
def counterweight(x,y,z,r,hh):
    M1=mix(('polished_andesite',3),('stone_bricks',2),('smooth_stone',2))
    for b in range(hh):
        for i in range(-r,r+1):
            for j in range(-r,r+1):
                s=M1
                if b==hh-2: s='terracotta' if (i+j)%2 else 'brown_terracotta'
                if b==hh-1: s='smooth_quartz' if max(abs(i),abs(j))==r else 'smooth_stone'
                S(x+i,y+b,z+j,s)
    S(x,y+hh-1,z,'polished_blackstone'); 
    for a,c in((1,1),(1,-1),(-1,1),(-1,-1)): S(x+a*r,y+hh,z+c*r,'iron_chain[axis=y]') if 0 else None
def gearbox(x,y,z,r=1,hh=4):
    for b in range(hh):
        for i in range(-r,r+1):
            for j in range(-r,r+1):
                e=max(abs(i),abs(j))==r and (b in(0,hh-1) or abs(i)==abs(j)==r)
                S(x+i,y+b,z+j,'iron_block' if e and h(i,b,j)<.45 else 'polished_deepslate' if e else 'raw_gold_block')
    for f in 'SENW':
        with at(x,z):
            with wall(f,r+1):
                for t in range(-r,r+1):
                    for b in range(hh):
                        if t in(-r,r) or b in(0,hh-1): pass
                S(0,y+hh//2,0,'grindstone[face=wall,facing=out]') if 0 else S(0,y+hh//2,0,'iron_trapdoor[facing=out,open=true]')
def beam_x(x0,x1,y,z):
    """jib along x: two rails with a dark slot, 3 wide"""
    for x in range(min(x0,x1),max(x0,x1)+1):
        for q in(-1,0,1):
            S(x,y,z+q,SP if x%4 else SW_); S(x,y+1,z+q,(SL+'[axis=x]') if q else ('spruce_slab[type=bottom]' if x%3 else SP))
        if x%4==0: S(x,y-1,z,'spruce_stairs[facing=west,half=top]') if 0 else None
def level_dock(short=False):
    z0,z1,x0,x1=9,21,(-88 if short else -106),-58; xs=(-88,-79,-70) if short else (-106,-97,-88,-79,-70)
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            if (x,0,z) in island.B and island.on_island(*W(x,z)): continue
            S(x,0,z,DECK if x%9 else SW_)
            if z in(z0,z1): S(x,-1,z,SL+'[axis=x]')
            elif (z-z0)%4==0: S(x,-1,z,'dark_oak_log[axis=x]')
    for x in range(x0,-62):
        for z in(z0,z1): S(x,1,z,'spruce_fence'); 
        if x%3==0:
            for z in(z0,z1): S(x,2,z,'spruce_slab[type=bottom]')
        else:
            for z in(z0,z1): S(x,2,z,'spruce_slab[type=bottom]')
    for z in range(z0,z1+1): S(x0,1,z,'spruce_fence'); S(x0,2,z,'spruce_slab[type=bottom]'); S(x0,-1,z,SL+'[axis=z]')
    for x in xs:
        post(x,z0-1,-19,4); post(x,z1,-19,4)
        for y in(-2,-9,-15): box(x,x+1,y,y,z0+1,z1-1,SP if y>-15 else DO)
        n=z1-z0-3
        for i in range(n+1):    # cross braces between the two rows
            for y in(round(-3-5*i/n),round(-8+5*i/n)): S(x,y,z0+1+i,SP)
    for a,b in zip(xs,xs[1:]):
        for z in(z0,z1):
            box(a+2,b-1,-2,-2,z,z,SP); box(a+2,b-1,-9,-9,z,z,SP); box(a+2,b-1,-15,-15,z,z,DO)
            n=b-a-3
            for i in range(n+1):
                for y in(-3-round(5*i/n),-8+round(5*i/n)): S(a+2+i,y,z,SP)
            for q,f in((a+2,'west'),(b-1,'east')): S(q,-3,z,'spruce_stairs[facing=%s,half=top]'%f); S(q,-10,z,'spruce_stairs[facing=%s,half=top]'%f)
    # crane
    cx,cz=-82,15
    box(cx-4,cx+4,1,1,cz-4,cz+4,'spruce_slab[type=bottom]'); lattice(cx-3,cx+3,cz-3,cz+3,1,8,7); lattice(cx-2,cx+2,cz-2,cz+2,8,19,5); eaves(3,8,'spruce_stairs',cx,cz,half='bottom')
    eaves(3,19,'spruce_stairs',cx,cz); slab(2,19,SP,cx,cz); box(cx-1,cx+1,20,28,cz-1,cz+1,SP)
    for y in range(20,29):
        for a in(-1,1):
            for c in(-1,1): S(cx+a,y,cz+c,SL+'[axis=y]')
    eaves(1,29,'spruce_stairs',cx,cz,half='bottom'); S(cx,29,cz,SP)
    beam_x(-98,-74,23,cz); box(cx-1,cx+1,20,28,cz,cz,SP)
    for q,f in((-2,'east'),(2,'west')): S(cx+q,22,cz,'spruce_stairs[facing=%s,half=top]'%f); 
    for i in(-3,-4): S(cx+i,22,cz,'spruce_stairs[facing=east,half=top]')
    box(-101,-99,22,25,cz-1,cz+1,SP); 
    for a in(-101,-99):
        for c in(cz-1,cz+1): box(a,a,22,25,c,c,SW_)
    S(-100,26,cz,'spruce_trapdoor[facing=east,open=false,half=bottom]'); counterweight(-72,20,cz,2,6); gearbox(cx-4,18,cz,1,5)
    chain((cx-2,28,cz),(-98,26,cz),1); chain((cx+2,28,cz),(-73,26,cz),1)
    if not short:
        box(-100,-100,12,21,cz,cz,'iron_chain[axis=y]'); box(-101,-99,9,11,cz-1,cz+1,SP); S(-100,10,cz+2,'spruce_trapdoor[facing=south,open=true]') ; eaves(1,8,'spruce_stairs',-100,cz); S(-100,8,cz,SW_)
        for a in(-1,1):   # sling and cargo
            for c in(-1,1): chain((-100+a*2,7,cz+c*2),(-100+a*3,3,cz+c*3))
        box(-103,-97,2,2,cz-3,cz+3,'spruce_slab[type=top]'); box(-102,-98,3,3,cz-2,cz+2,mix(('white_wool',3),('light_gray_wool',2),('barrel[facing=up]',2)));  box(-101,-100,4,4,cz-1,cz+1,'white_wool'); S(-99,4,cz+1,'pink_wool'); S(-99,4,cz,'orange_wool'); S(-99,4,cz-1,'barrel[facing=up]')
    # goods on the deck
    for x,y,z,s in((-104,1,11,'barrel[facing=up]'),(-104,1,12,'barrel[facing=south]'),(-104,2,11,'barrel[facing=up]'),(-92,1,10,'barrel[facing=up]'),(-91,1,10,'oak_planks'),(-91,2,10,'lantern'),(-74,1,19,'barrel[facing=up]'),(-73,1,19,'barrel[facing=up]'),(-73,2,19,'barrel[facing=up]'),(-72,1,19,'stripped_spruce_wood'),(-66,1,11,'barrel[facing=up]'),(-66,2,11,'lantern'),(-90,1,19,'composter'),(-89,1,19,'hay_block[axis=x]'),(-89,2,19,'hay_block[axis=z]')):
        if x>x0+1: S(x,y,z,s)
    for x in(-97,-79) if not short else (-79,): S(x,5,z0-1,'lantern'); S(x+1,5,z1+1,'lantern')
def dg(q,w,d=-1):
    """cell of the diagonal dock: q runs outwards, w across (towards the viewer)"""
    if (q+w)%2: w+=d
    return (w-q)//2,(w+q)//2
def diagonal_dock(far):
    Q0,Q1=84,130
    def put(q,y,w,s,d=-1):
        x,z=dg(q,w,d)
        if not island.on_island(*W(x,z)): S(x,y,z,s)
    for q in range(Q0,Q1+1):
        for w in range(-9,10):
            if (q+w)%2: continue
            x,z=(w-q)//2,(w+q)//2
            if island.on_island(*W(x,z)): continue
            S(x,0,z,DECK if q%11 else SW_)
            if abs(w)>=8 or q>=Q1-1: S(x,-1,z,SP); S(x,1,z,'spruce_fence'); S(x,2,z,'spruce_slab[type=bottom]')
            elif q%6==0 or w==0: S(x,-1,z,'dark_oak_log[axis=x]')
    Q=(91,103,116,128)
    for q in Q:
        for w in(-9,9):
            x,z=dg(q,w); post(x,z-1 if w>0 else z-1,-20,3)
    for a,b in zip(Q,Q[1:]):
        for w,d in((9,-1),(-9,1)):
            for q in range(a+2,b-1):
                for y in(-2,-3): put(q,y,w,SP if y==-2 else SW_,d)
                put(q,-12,w,SP,d); put(q,-13,w,DO,d)
                if (a,b)!=(103,116) or w<0:
                    n=b-a-4; t=(q-a-2)/n
                    for y in(-4-round(7*t),-11+round(7*t)): put(q,y,w,SP,d); 
                else:
                    if q in(a+2,b-2): put(q,-4,w,'spruce_stairs[facing=south,half=top]',d)
            for q in(a+2,b-2): put(q,-14,w,'spruce_slab[type=top]',d); put(q,-4,w,SP,d); put(q,-11,w,SP,d)
    # winch in the middle bay
    x,z=dg(110,5)
    for a in range(-2,3):
        for c in range(-2,3):
            for y in range(-11,-3):
                e=max(abs(a),abs(c))==2
                S(x+a,y,z+c,('polished_deepslate' if (y in(-11,-4) or abs(a)==abs(c)==2) else 'deepslate_tiles') if e else 'iron_block')
    for y in(-9,-8,-7,-6): S(x,y,z+2,'iron_block' if y in(-9,-6) else 'polished_blackstone'); S(x+2,y,z,'iron_block' if y in(-9,-6) else 'polished_blackstone')
    # cross timbers under the deck
    for q in Q:
        for w in range(-8,9):
            for d in(0,):
                X,Z=dg(q,w); 
                if not island.on_island(*W(X,Z)): S(X,-3,Z,SP); S(X,-12,Z,DO)
    # crane
    cx,cz=-57,57
    box(cx-3,cx+3,1,1,cz-3,cz+3,'spruce_slab[type=bottom]'); lattice(cx-2,cx+2,cz-2,cz+2,1,6,5); eaves(2,7,'spruce_stairs',cx,cz,half='bottom'); lattice(cx-1,cx+1,cz-1,cz+1,6,18,2); box(cx,cx,7,18,cz,cz,'dark_oak_fence')
    for y in range(7,18):
        for a in(-1,1):
            if (y-6)%2: S(cx+a,y,cz,'spruce_trapdoor[facing=%s,open=true]'%('east' if a>0 else 'west')); S(cx,y,cz+a,'spruce_trapdoor[facing=%s,open=true]'%('south' if a>0 else 'north'))
    gearbox(cx,18,cz,2,4) if 0 else gearbox(cx,18,cz,1,4); 
    for a in range(-1,2):
        for y in(18,21):
            for x,z in((cx+a,cz+2),(cx+a,cz-2),(cx+2,cz+a),(cx-2,cz+a)): S(x,y,z,'polished_deepslate_slab[type=%s]'%('bottom' if y==21 else 'top'))
    box(cx-1,cx,22,29,cz,cz+1,SL+'[axis=y]'); 
    for q in range(103,140):
        for w in(-1,0,1):
            x,z=dg(q,w,1 if w<=0 else -1); S(x,22,z,SP); S(x,23,z,SP); S(x,24,z,SL+'[axis=x]' if h(x,z)<.6 else SP)
    box(cx-1,cx+1,22,29,cz-1,cz+1,SP)
    for a in(-1,1):
        for c in(-1,1): box(cx+a,cx+a,22,29,cz+c,cz+c,SL+'[axis=y]')
    slab(1,30,SW_,cx,cz); 
    x,z=dg(140,0); box(x-1,x+1,21,25,z-1,z+1,SP)
    for a in(-1,1):
        for c in(-1,1): box(x+a,x+a,21,25,z+c,z+c,SW_)
    S(x,26,z,'spruce_trapdoor[facing=east,open=false,half=bottom]'); jib=(x,z)
    chain((cx-2,29,cz+1),(x+1,26,z-1),1.5)
    X,Z=dg(103,0); counterweight(X+1,18,Z-1,1,8); 
    if far:
        box(x,x,13,20,z,z,'iron_chain[axis=y]'); box(x-1,x+1,10,12,z-1,z+1,SP); 
        for a in(-1,1):
            for c in(-1,1): box(x+a,x+a,10,12,z+c,z+c,SW_)
        S(x,9,z,'iron_chain[axis=y]')
    for q,w,s in((95,6,'barrel[facing=up]'),(97,6,'barrel[facing=up]'),(96,5,'barrel[facing=up]'),(125,-6,'barrel[facing=up]'),(123,-6,'oak_planks'),(94,-6,'stripped_oak_wood'),(121,6,'barrel[facing=up]')): X,Z=dg(q,w); S(X,1,Z,s)
    X,Z=dg(97,6); S(X,2,Z,'lantern'); X,Z=dg(125,-6); S(X,2,Z,'lantern')
    return jib
JIB=[]
def build():
    JIB.clear(); level_dock(); JIB.append(diagonal_dock(False))
    with frame(MIR): level_dock(True); diagonal_dock(True)
    # great chains from the winches to the rock
    for m in(ID,MIR):
        with frame(m):
            x,z=dg(110,5)
            y=-22; X,Z=-36,34
            chain((x,-12,z),(X,-26,Z),12)
