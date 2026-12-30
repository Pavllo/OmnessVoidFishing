"""Two airships: one hovering over the end of the left dock, one hanging on the right crane."""
from lib import *
SP='spruce_planks'; SW_='stripped_spruce_wood'; DO='dark_oak_planks'; AU='bamboo_planks'; SL='stripped_spruce_log[axis=k]'
def cloth(a,j,s,seed):
    idx=int(((math.atan2(j,a)/math.pi+1)*7)+.5)%14
    if noise(idx*5,s,seed,3.2,seed)>.70: return 'light_gray_wool'
    return ('white_wool','bone_block[axis=k]','smooth_quartz','white_wool','calcite')[(idx*2+seed)%5]
def airship(R=5.3,L=9,G=6,seed=1,bow=False):
    """origin = middle of the balloon, +k = bow with the propeller"""
    def rs(s): 
        e=abs(s)/(L+1.4); return R*(1-e**2.6)**.55 if e<1 else 0
    for s in range(-L,L+1):
        band=s in(-5,-4,4,5); r=rs(s)
        for i in range(-7,8):
            for j in range(-7,8):
                d=math.hypot(i,j); lim=r+(.95 if band else .25)
                if d>lim: continue
                inner=min(rs(s-1),rs(s+1),r)
                if d<inner-1.6 and abs(s)<L: continue
                if band and d>r-.6: S(i,j,s,SP if (i+j)%3 else SW_)
                else: S(i,j,s,cloth(i,j,s,seed))
    T=int(R+.25)
    for s in range(-3,4):   # straps between the bands
        for i in(-1,0,1): S(i,T+(0 if abs(i)<1 else 0),s,SL if i else SP)
        for q in(-1,1):
            for j in(-2,-1): S(q*T,j,s,SL if j==-2 else SP)
    for s in(-1,0,1): 
        for i in(-1,0,1): S(i,T+1,s,'iron_block' if i==s==0 else 'polished_deepslate_slab[type=bottom]')
    # propeller on the bow
    S(0,0,L+1,'polished_deepslate'); S(0,0,L+2,'iron_block'); S(0,0,L+3,'polished_andesite')
    for q in range(1,6):
        w=(0,1) if q<5 else (0,)
        for e in w: S(q,e,L+2,SP); S(-q,-e,L+2,SP); S(-e,q,L+2,SP); S(e,-q,L+2,SP)
    for x,y in((1,1),(-1,-1),(-1,1),(1,-1)): S(x,y,L+2,'polished_deepslate')
    # rudder fins on the stern
    for q in range(2,7):
        for s in range(-L-2,-L+2):
            if q-2<=(-s-L+4): 
                for i,j in((0,q),(0,-q),(q,0),(-q,0)): P(i,j,s,SP if q<6 else 'red_wool')
    # gondola: two open cars joined by a bridge
    y=-T-G+1   # floor
    for s in range(-9,9):
        front=2<=s<=8; rear=-8<=s<=-1
        for i in range(-3,4):
            a=abs(i)
            if front or rear:
                e=a==3 or s in(2,8,-1,-8)
                if a==3 and s in(2,8,-1,-8):
                    for q in(0,1,2,3): S(i,y+q,s,AU if front or q>1 else 'stripped_bamboo_block[axis=y]')
                    continue
                S(i,y,s,DO if not e else SP)
                if a<=2: S(i,y-1,s,'spruce_slab[type=top]')
                if e:
                    S(i,y+1,s,'spruce_planks' if h(i,s,3)<.8 else SW_); S(i,y+2,s,AU if (s+i)%3==0 else 'stripped_oak_wood' if front else SP); S(i,y+3,s,'spruce_slab[type=bottom]')
            elif a<=1 and s in(0,1): S(i,y,s,SP); 
        if s in(0,1): 
            for i in(-2,2): S(i,y+1,s,'spruce_fence'); S(i,y,s,SP)
    for s in(-1,2):
        for q in(1,2,3): S(0,y+q,s,'air')
    for i in(-3,3):     # little windows
        for s in(4,6,-3,-6): S(i,y+2,s,'yellow_stained_glass')
    # suspension
    for i in(-3,3):
        for s in(-8,-1,2,8):
            q=y+4
            while q<3 and G_(i,q,s) is None: S(i,q,s,'iron_chain[axis=y]'); q+=1
    # inside: seats, chest, wheel, cargo
    for i in(-2,2): S(i,y+1,6,'spruce_stairs[facing=%s]'%('west' if i<0 else 'east')); S(i,y+1,4,'barrel[facing=up]')
    S(0,y+1,7,'dark_oak_fence'); S(0,y+2,7,'dark_oak_trapdoor[facing=in,open=true]'); S(-1,y+1,-3,'barrel[facing=up]'); S(-2,y+1,-3,'hay_block[axis=x]'); S(2,y+1,-2,'chest[facing=west]'); S(1,y+1,-6,'red_wool'); S(2,y+1,-6,'orange_wool')
    # red awning over the stern
    for i in range(-3,4):
        for s,q in((-8,6),(-7,6),(-6,5),(-5,5)): 
            if G_(i,y+q,s) is None: S(i,y+q,s,'red_wool' if (i%2==0) else 'orange_wool')
    for i in(-3,3): 
        for q in(4,5): S(i,y+q,-8,'stripped_acacia_log[axis=y]')
    S(0,y+1,-9,'spruce_trapdoor[facing=in,open=true]')
    # head lamp under the bow
    for i in(-1,0):
        for q in(-1,-2): S(i,y+q,9,'sea_lantern' if q==-2 or 1 else None)
        S(i,y,9,SP); S(i,y-3,9,'spruce_slab[type=top]')
        for q in(-1,-2): S(i,y+q,10,'iron_trapdoor[facing=out,open=true]')
    for q in(-1,-2): S(-2,y+q,9,'spruce_trapdoor[facing=west,open=true]'); S(1,y+q,9,'spruce_trapdoor[facing=east,open=true]')
    if bow:
        for s in range(9,17): S(0,y+3,s,'stripped_bamboo_block[axis=k]'); 
        S(0,y+3,17,'red_wool'); S(0,y+4,10,'white_wool'); S(0,y+4,11,'white_wool')
    return y
def G_(x,y,z): return G(x,y,z)
CL,CR=(-66,14,66),(17,5,-99)
def build():
    # left: clear the rail and the deck goods where the cars hover
    x0,y0,z0=CL
    for x in range(x0-4,x0+5):
        for z in range(z0-10,z0+12):
            for y in range(1,8): S(x,y,z,'air')
    with at(x0,z0,y0): f=airship(seed=1)
    fl=y0+f
    S(x0+3,fl+1,z0-5,'air'); S(x0+3,fl+2,z0-5,'air'); S(x0+3,fl+3,z0-5,'air'); S(x0+4,1,z0-5,'spruce_stairs[facing=west]') 
    chain((-70,20,70),(-70,y0+6,70))
    x0,y0,z0=CR
    with at(x0,z0,y0):
        with frame(ROT['E']): airship(seed=2,bow=True)
    box(15,15,y0+7,22,-100,-100,'iron_chain[axis=y]')
