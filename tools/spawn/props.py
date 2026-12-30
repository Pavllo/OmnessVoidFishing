"""Street lamps, copper grates, crates, machines, gears on the ground, rubble and plants."""
from lib import *
import island
SP='spruce_planks'; SW_='stripped_spruce_wood'; DO='dark_oak_planks'; AU='bamboo_planks'; AUH='bamboo_mosaic'
def lamp(x,z):
    with at(x,z):
        slab(1,1,'waxed_cut_copper_slab[type=bottom]'); S(0,1,0,CU); S(0,2,0,CB); S(0,3,0,CH)
        for a,c,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): S(a,2,c,'waxed_copper_trapdoor[facing=%s,open=true,half=bottom]'%f)
        for y in range(4,9): S(0,y,0,'lightning_rod[facing=up]')
        for i in(-1,0,1):
            for k in(-1,0,1):
                for y in(9,10,11):
                    m=abs(i)+abs(k)+abs(y-10); S(i,y,k,'waxed_copper_bulb[lit=true]' if m in(1,) else CU if m==3 else 'waxed_copper_bulb[lit=true]' if y==10 and 0 else CB)
        slab(1,12,'waxed_cut_copper_slab[type=bottom]'); S(0,12,0,CU); S(0,13,0,'waxed_cut_copper_slab[type=bottom]')
def grates():
    for side in 'SENW':
        with wall(side,0):
            for t in range(-3,4):
                for k in range(26,37):
                    if t==0 or (k-26)%4==3: S(t,0,k,CU)
                    else: S(t,0,k,'waxed_copper_grate'); S(t,-1,k,'red_nether_bricks')
    for m in(ID,MIR):
        with frame(m):
            for x in range(-46,-28):
                for z in range(28,47):
                    q,w=z-x,x+z
                    if 66<=q<=84 and abs(w)<=3:
                        if w==0 or q in(72,73,78,79): S(x,0,z,CU)
                        else: S(x,0,z,'waxed_copper_grate'); S(x,-1,z,'red_nether_bricks')
def crate(x,y,z,n,ny=None,nz=None,a=SW_,b=SP,c='barrel[facing=up]',lid=None):
    ny=ny or n; nz=nz or n
    for i in range(n):
        for j in range(ny):
            for k in range(nz):
                e=(i in(0,n-1))+(j in(0,ny-1))+(k in(0,nz-1))
                S(x+i,y+j,z+k,a if e>=2 else (lid if lid and j==ny-1 else b))
def flat_gear(x,z,r,s,y=0,n=None,**k): gear(x,y,z,r,s,n=n,flat=True,**k)
def cluster_front():
    # chest of drawers
    crate(16,1,49,7,4,3,a='dark_oak_planks',b=SP)
    for x in(17,18,19,20,21):
        for y in(2,3): S(x,y,51,'barrel[facing=south]' if x!=19 else DO)
    for x in range(16,23): S(x,5,50,'dark_oak_slab[type=bottom]')
    S(17,5,49,'lantern'); S(21,5,50,'decorated_pot[facing=south]')
    # loom / drawing frame
    for x in(17,23):
        for z in(43,47): box(x,x,1,8,z,z,'stripped_bamboo_block[axis=y]')
    for x in range(17,24):
        for z in range(43,48):
            if x in(17,23) or z in(43,47) or (x+z)%2==0: S(x,9 if z<46 else 8,z,AUH if x in(17,23) or z in(43,47) else AU)
    for k in range(5):
        for x in range(18,23): S(x,6-k if k<4 else 3,44+k if k<4 else 47,(AU if x%2 else DO))
    for x in range(18,23): S(x,2,47,AU if x%2 else DO); S(x,1,47,AU if x%2 else DO)
    # shrub
    for i in range(-1,2):
        for j in range(0,3):
            for k in range(-1,2):
                if abs(i)+abs(j-1)+abs(k)<3: S(25+i,1+j,48+k,'azalea_leaves[persistent=true]' if h(i,j,k)<.6 else 'flowering_azalea_leaves[persistent=true]')
    crate(24,1,41,4,4,4); crate(28,1,46,3,3,3,b='oak_planks'); crate(31,1,43,3); crate(31,4,43,2,2,2,a=SP,b='barrel[facing=up]')
    crate(34,1,39,3); crate(34,1,42,2,2,2,b='oak_planks'); crate(36,1,43,2,3,2); S(33,1,46,'barrel[facing=up]'); S(33,2,46,'lantern'); S(27,1,45,'barrel[facing=south]'); S(29,4,47,'lantern'); S(25,5,42,'barrel[facing=up]'); S(30,1,49,'spruce_stairs[facing=north]')
    S(36,1,40,'waxed_copper_chain[axis=y]') if 0 else None
def brazier(x,z):
    with at(x,z):
        for i in range(-3,4):
            for k in range(-3,4):
                a,b=abs(i),abs(k); m=max(a,b)
                if m==3 and min(a,b)==3: S(i,1,k,'polished_blackstone_brick_wall'); S(i,2,k,'polished_blackstone_brick_slab[type=bottom]')
                elif m==3 and min(a,b)<=1: S(i,1,k,'polished_blackstone_brick_slab[type=bottom]')
                elif m==2: S(i,1,k,'polished_blackstone_brick_stairs[facing=%s]'%(('west' if i>0 else 'east') if a==2 else ('north' if k>0 else 'south')))
                elif m<=1: S(i,0,k,'magma_block'); S(i,1,k,'magma_block' if m else 'red_nether_bricks')
        S(0,2,0,'campfire[lit=true,signal_fire=false]')
def ground_gears():
    gear(43,1,21,7.6,mix((AU,9),('stripped_bamboo_block[axis=y]',2)),n=16,flat=True,hub=AUH,thick=2,rim=2.4,axle='waxed_chiseled_copper')
    gear(36,0,31,3.2,DO,n=8,flat=True); gear(51,0,31-1,2.6,DO,n=7,flat=True) if 0 else None
    gear(-49,1,19,5.2,'mangrove_planks',n=11,flat=True,hub=DO,axle='dark_oak_log[axis=y]'); gear(-45,0,26,3.2,DO,n=8,flat=True)
    gear(19,1,-55+3,4.2,CU,n=10,flat=True,hub=CB); gear(-40,1,-33,5.2,SP,n=11,flat=True,hub=SW_); gear(-30,1,-43,3.4,'polished_andesite',n=8,flat=True)
def east_goods():
    with at(47,-27):
        crate(0,1,0,4,5,4,a=AU,b='oak_planks'); crate(5,1,0,3,4,6,a=SP,b='stripped_oak_wood')
        for z in range(1,5):
            for y in(2,3): S(7,y,z,DO if (z+y)%2 else 'stripped_oak_wood')
        crate(0,1,5,3); crate(-4,1,1,3); crate(-3,1,5,2,2,2,b='barrel[facing=up]'); S(1,6,1,'lantern'); S(4,1,-1,'barrel[facing=south]'); S(3,1,-1,'barrel[facing=up]'); S(3,2,-1,'barrel[facing=up]')
def north_east_machines():
    with at(21,-49):
        crate(0,1,0,3,5,3,a=CU,b=CB,lid='waxed_copper_grate'); crate(4,1,1,3,6,3,a='smooth_red_sandstone',b='cut_red_sandstone',lid=CH); crate(-3,1,2,2,3,2,a='waxed_exposed_cut_copper',b='waxed_exposed_copper'); crate(1,1,4,4,3,4)
        S(1,6,1,'waxed_copper_bulb[lit=true]'); 
        for i in(-1,0,1):    # grindstone wheel
            for j in(0,1,2):
                S(9,1+j,2+i,'smooth_stone' if abs(i)+abs(j-1) else 'polished_blackstone')
        S(8,1,2,SW_); S(8,2,2,'spruce_fence'); S(10,1,2,SW_); S(10,2,2,'spruce_fence'); S(8,1,5,'smooth_quartz'); S(3,4,6,'lantern')
        pipe([(2,1,-1),(2,8,-1),(5,8,-1),(5,6,-1)],w=1)
def west_machine():
    with at(-54,25):      # tall iron stack and a heap of tanks
        slab(2,1,'polished_deepslate',cut=1); slab(1,2,'polished_deepslate'); box(0,0,3,7,0,0,'polished_deepslate'); 
        for y in range(3,8):
            for a,c,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): S(a,y,c,'iron_trapdoor[facing=%s,open=true]'%f)
        for y in range(8,14): S(0,y,0,'diorite' if y%2 else 'polished_deepslate'); 
        for a,c in((1,0),(-1,0),(0,1),(0,-1)): S(a,11,c,'iron_bars'); S(a,13,c,'iron_bars'); 
        S(0,13,0,'hay_block[axis=y]'); S(0,14,0,'campfire[lit=true,signal_fire=true]')
        def tank(x,z,r,hh,s,t):
            for i in range(-r,r+1):
                for k in range(-r,r+1):
                    if abs(i)==abs(k)==r and r>0: continue
                    for y in range(1,hh+1): S(x+i,y,z+k,s if y not in(2,hh-1) else t)
        tank(4,2,1,5,AU,'stripped_bamboo_block[axis=y]'); tank(3,6,1,4,'bamboo_mosaic',SW_); tank(7,4,1,4,AU,SW_); S(4,6,2,'diorite'); S(4,7,2,'diorite'); S(3,5,6,'lantern'); S(7,5,4,'waxed_chiseled_copper')
        crate(6,1,-1,4,4,4); crate(9,1,4,4,3,4); S(8,5,1,'barrel[facing=up]'); S(10,4,6,'barrel[facing=east]'); pipe([(2,2,0),(2,5,0),(4,5,0)],w=1) if 0 else None
def south_west_boiler():
    with at(-29,48):
        for i in range(-2,3):
            for k in range(-2,3):
                if abs(i)==abs(k)==2: continue
                for y in range(1,9):
                    s='dark_prismarine' if y<5 else AU if y in(5,6) else ('diorite' if (i+k)%2 else 'polished_deepslate')
                    if y==8 and max(abs(i),abs(k))<=1: s='campfire[lit=true,signal_fire=true]' if i==k==0 else 'polished_deepslate'
                    S(i,y,k,s)
        for a,c in((2,2),(2,-2),(-2,2),(-2,-2)): 
            for y in range(1,5): S(a,y,c,'bamboo_fence')
        S(0,7,0,'hay_block[axis=y]'); S(0,3,2,'waxed_copper_bulb[lit=true]'); S(0,3,3,'iron_trapdoor[facing=south,open=true]') if 0 else None
        pipe([(3,1,3),(3,6,3),(3,6,0),(2,6,0)],w=1,s='polished_deepslate',j='deepslate_tiles'); slab(1,1,'polished_deepslate_slab[type=bottom]',3,4)
        crate(4,1,-1,4,6,4,a=CU,b=CB,lid=CU); S(5,7,0,'waxed_copper_trapdoor[facing=south,open=false]'); 
        S(6,1,5,'barrel[facing=up]'); S(7,1,5,'composter'); S(7,2,5,'red_wool'); S(8,1,5,'white_wool'); S(6,1,6,'white_wool'); S(7,1,6,'red_wool'); S(6,2,5,'lantern'); S(9,1,3,'spruce_stairs[facing=east]'); S(10,1,2,'barrel[facing=west]')
def by_the_tower():
    crate(-24,1,17,4,4,4); S(-22,5,18,'iron_block'); S(-22,5,19,'grindstone[face=floor,facing=south]'); S(-23,5,19,'iron_trapdoor[facing=south,open=false,half=bottom]'); S(-21,5,20,'lantern'); S(-19,1,19,'barrel[facing=up]')
    S(14,1,-17,'cauldron'); S(15,1,-20,'anvil[facing=east]'); S(16,1,-13,'barrel[facing=east]'); crate(16,1,-14,2,2,2,a='waxed_exposed_cut_copper',b='waxed_exposed_copper'); S(17,3,-13,'lantern'); S(14,1,-21,'blast_furnace[facing=east,lit=true]'); S(14,2,-21,'smoker[facing=east,lit=true]'); S(14,1,-22,'polished_andesite')
    for x,y,z in((19,1,-23),(20,1,-23),(19,2,-23),(19,1,-24),(20,1,-24)): S(x,y,z,'azalea_leaves[persistent=true]')
    S(14,1,14,'potted_azalea_bush') if 0 else None
def rubble(cx,cz,r,hh,seed):
    for x in range(cx-r-1,cx+r+2):
        for z in range(cz-r-1,cz+r+2):
            if (x,0,z) not in B: continue
            t=hh*(1-math.hypot(x-cx,z-cz)/(r+.6))+(h(x,seed,z)-.5)*1.4
            for y in range(1,int(t)+1): P(x,y,z,('cobblestone','andesite','stone_bricks','cobbled_deepslate','mossy_cobblestone')[int(h(x,y,z,seed)*5)])
def edges():
    rubble(-20,-54,3,4,1); rubble(-14,-57,2,3,2); rubble(-54,-19,3,4,3); rubble(-56,-13,2,3,4); rubble(13,-57,2,3,5); rubble(-41,-41,3,3,6); rubble(56,-9,2,2,7); rubble(-9,57,2,2,8)
    # an old iron fence along the back rim
    for x in range(-60,61):
        for z in range(-60,61):
            if not island.at_rim(x,z) or x+z>-52 and x*z>0 or x+z>-40: continue
            if (abs(x)<13 or abs(z)<13): continue
            if island.at_rim(x-1,z) and island.at_rim(x,z-1) and island.at_rim(x+1,z) and island.at_rim(x,z+1): continue
            out=not island.on_island(x-1,z) or not island.on_island(x,z-1) or not island.on_island(x-1,z-1)
            if out and G(x,1,z) is None and h((x-z)//9,3)<.7: S(x,1,z,'stone_brick_wall' if (x-z)%6==0 else 'iron_bars'); 
            if out and (x-z)%6==0 and G(x,1,z) is not None and h(x,z,2)<.5: P(x,2,z,'stone_brick_wall')
def plants():
    for x in range(-60,61):
        for z in range(-60,61):
            if (x,0,z) in B and (x,1,z) not in B:
                g=B[x,0,z]; r=h(x,z,12)
                if g=='moss_block': 
                    if r<.22: S(x,1,z,'short_grass')
                    elif r<.34: S(x,1,z,'moss_carpet')
                    elif r<.37: S(x,1,z,'azalea')
                    elif r<.40: S(x,1,z,'fern')
                elif g in('spruce_planks','coarse_dirt','packed_mud','dark_oak_planks') and max(abs(x),abs(z))>34:
                    if r<.004: S(x,1,z,'spruce_slab[type=bottom]')
                    elif r<.007: S(x,1,z,'barrel[facing=up]')
                    elif r<.0085: S(x,1,z,'iron_trapdoor[facing=north,open=false,half=bottom]')
def build():
    grates()
    for p in((20,20),(-30,19),(19,-30),(-30,-19),(-19,-30)): lamp(*p)
    ground_gears(); cluster_front(); brazier(39,37); east_goods(); north_east_machines(); west_machine(); south_west_boiler(); by_the_tower(); edges(); plants()
