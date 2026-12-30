"""Clock tower with its two side turrets, porches, gears, pipes and the hall inside."""
from lib import *
SP='spruce_planks'; SW_='stripped_spruce_wood'; DO='dark_oak_planks'; SDO='stripped_dark_oak_log'; AU='bamboo_planks'; AUH='bamboo_mosaic'; OX='waxed_oxidized_cut_copper'
STO=mix(('stone_bricks',50),('cracked_stone_bricks',10),('andesite',8),('tuff_bricks',14),('polished_andesite',7),('polished_tuff',8),('mossy_stone_bricks',3))
DEE=mix(('deepslate_bricks',42),('cracked_deepslate_bricks',9),('deepslate_tiles',14),('polished_deepslate',8),('tuff_bricks',12),('stone_bricks',8),('cobbled_deepslate',7))
def WALL(x,y,z): return (STO if h(x,y,z,31)<(y-13)/20 else DEE)(x,y,z)
BEAM=mix((SP,80),(SW_,20))
POST=mix((SDO,85),('dark_oak_log',15))
def corners():
    for a in(-1,1):
        for c in(-1,1): yield a,c
def bracket(y0,y1,e,s,lo=7,only=None):
    for a,c in corners():
        if only and (a,c) not in only: continue
        for y in range(y0,y1+1):
            for i in range(lo,e+1):
                for j in range(lo,e+1):
                    if max(i,j)>=10: S(a*i,y,c*j,s)
def bstairs(y,e,half,s='spruce_stairs',only=None,lo=7):
    """one ring of stairs round each corner bracket"""
    for a,c in corners():
        if only and (a,c) not in only: continue
        for i in range(lo,e+1):
            S(a*i,y,c*e,'%s[facing=%s,half=%s]'%(s,'north' if c>0 else 'south',half)); S(a*e,y,c*i,'%s[facing=%s,half=%s]'%(s,'west' if a>0 else 'east',half))
def shaft():
    shell(-9,9,1,52,-9,9,WALL)
    shell(-9,9,53,76,-9,9,mix((DO,70),(SP,30)))
    for a,c in corners():
        for i in range(8,11):
            for j in range(8,11):
                for y in range(1,74): S(a*i,y,c*j,'dark_oak_log' if i==j==10 else POST)
    # brackets and the boxes at the corners
    bstairs(10,11,'top'); bracket(11,12,11,SP); bracket(13,15,12,BEAM); bstairs(16,12,'bottom'); bracket(16,17,11,SP); bstairs(18,11,'bottom'); 
    bstairs(48,11,'top'); bracket(49,51,11,SP); bracket(52,56,12,SW_); bstairs(57,12,'bottom'); bracket(57,57,11,SP); bstairs(69,11,'top'); bracket(70,71,11,SP); bstairs(72,12,'top'); bracket(72,73,11,SP); bracket(73,73,12,SP)
    for side in 'SENW':
        with wall(side,12):
            for q in(-1,1):
                for i in range(-2,3):
                    for j in range(-2,3):
                        m=max(abs(i),abs(j)); S(q*10+i,54+j,0,SW_ if m==2 else DO if m==1 else 'barrel[facing=out]')
                with frame(ID): S(q*10,14,1,'spruce_trapdoor[facing=out,open=true,half=bottom]')
    # beams between the corners
    for side in 'SENW':
        with wall(side,9):
            box(-7,7,13,15,1,2,BEAM); box(-7,7,53,55,1,2,BEAM)
            for t in range(-6,7): S(t,56,1,'spruce_slab[type=bottom]'); S(t,52,2,'spruce_stairs[facing=in,half=top]')
def slits(side):
    with wall(side,9):
        for t in range(-7,8):
            p=min(abs(t+5),abs(t),abs(t-5))<=1
            for y in range(41,53):
                if p:
                    if y==41: S(t,y,1,'stone_brick_stairs[facing=in,half=top]')
                    elif y==52: S(t,y,1,'polished_andesite')
                    else: S(t,y,1,STO)
                elif 42<=y<=50 and abs(t)<7:
                    S(t,y,0,'shroomlight' if abs(t)==3 else 'brown_stained_glass'); S(t,y,1,'dark_oak_fence' if abs(t)==3 else None)
                elif y>=51: S(t,y,1,'stone_brick_stairs[facing=in,half=top]' if y==51 else 'polished_andesite')
        for t in range(-7,8): S(t,40,1,'stone_brick_slab[type=top]' if min(abs(t+5),abs(t),abs(t-5))<=1 else None)
TICK=[(0,5),(0,6),(3,5),(5,3),(5,0),(6,0),(5,-3),(3,-5),(0,-5),(0,-6),(-3,-5),(-5,-3),(-5,0),(-6,0),(-5,3),(-3,5)]
def clock(side):
    with wall(side,9):
        for i in range(-8,9):
            for j in range(-8,9):
                a,b=abs(i),abs(j)
                if a<=6 and b<=6 and a+b<=9: S(i,65+j,0,'white_concrete' if h(i,j,0,5)<.85 else 'smooth_quartz')
                elif a+b<=12:
                    edge=a==8 or b==8 or a+b==12
                    S(i,65+j,1,AU); S(i,65+j,2,'stripped_bamboo_block[axis=y]' if not edge and h(i,j)<.35 else AU)
        for i,j in TICK: S(i,65+j,0,DO)
        for i,j in((0,-6),(1,-5),(1,-6)): S(i,65+j,0,DO)
        # shadow behind the hands, then the hands: three o'clock
        for i,j in((1,1),(1,2),(1,3),(1,4),(-1,0),(-1,-1),(0,-1),(1,-1),(2,-1),(3,-1),(-1,1),(2,1),(-1,2),(0,0)): S(i,65+j,0,DO)
        for j in range(-1,6): S(0,65+j,1,AU)
        for i in range(-1,5): S(i,65,1,AU)
        S(0,65,2,'waxed_chiseled_copper')
def cornice():
    eaves(11,74,'spruce_stairs'); slab(10,74,SP,hole=8); eaves(12,75,'spruce_stairs'); slab(11,75,SP,hole=8)
    slab(13,76,SP); slab(13,77,SP); ring(13,76,'stripped_spruce_wood'); ring(13,77,mix((SP,3),(SW_,1)))
    for i in range(-13,14):   # little dentils under the edge
        if i%2: 
            for x,z,f in((i,13,'north'),(i,-13,'south'),(13,i,'west'),(-13,i,'east')): S(x,75,z,'spruce_trapdoor[facing=%s,open=false,half=top]'%f)
H={(0,0):11,(1,0):11,(1,1):10,(2,0):11,(2,1):9,(2,2):8,(3,0):7,(3,1):6,(3,2):5,(3,3):3}
RIB={4:12,5:11,6:10,7:9,8:8,9:7,10:6,11:4,12:2}
def Hc(x,z):
    a,b=abs((x+1)//3),abs((z+1)//3); return H.get((max(a,b),min(a,b)),0) if max(abs(x),abs(z))<=10 else 0
def dome():
    for x in range(-10,11):
        for z in range(-10,11):
            t=Hc(x,z); lo=min(Hc(x+1,z),Hc(x-1,z),Hc(x,z+1),Hc(x,z-1))
            m='waxed_oxidized_copper' if h((x+1)//3,t,(z+1)//3,3)<.22 else 'waxed_weathered_cut_copper' if h((x+1)//3,t,(z+1)//3,8)<.08 else OX
            for y in range(max(1,min(lo,t-1)),t+1): S(x,77+y,z,m)
    for side in 'SENW':
        with wall(side,0):
            for k,t in RIB.items():
                for i in(-1,0,1):
                    S(i,77+t,k,'spruce_stairs[facing=in]')
                    for y in range(max(1,(t-2 if k<11 else 1)),t): S(i,77+y,k,SP)
            for i in(-2,2): S(i,78,12,'spruce_slab[type=bottom]'); S(i,78,11,SP)
    box(-3,3,88,89,-3,3,CB); slab(3,90,CU); 
    for a,c in corners(): S(3*a,89,3*c,CH); S(2*a,88,3*c,CB)
    for i in range(-3,4):
        for x,z,f in((i,4,'south'),(i,-4,'north'),(4,i,'east'),(-4,i,'west')): S(x,90,z,'waxed_copper_trapdoor[facing=%s,open=false,half=top]'%f)
    for a,c in corners():
        for y in range(91,95): S(2*a,y,2*c,'stripped_dark_oak_log')
    for y in range(91,95):
        for x,z in((2,0),(-2,0),(0,2),(0,-2)): S(x,y,z,'spruce_fence')
    box(-1,1,91,91,-1,1,'waxed_copper_grate'); S(0,91,0,CH); S(0,92,0,'waxed_copper_bulb[lit=true]'); S(0,93,0,'waxed_copper_bulb[lit=true]'); S(0,94,0,'iron_chain[axis=y]')
    slab(3,95,'deepslate_tiles'); eaves(3,95,'deepslate_tile_stairs'); slab(2,95,'deepslate_tiles'); ring(3,96,'deepslate_tile_slab[type=bottom]'); slab(2,96,mix(('deepslate_tiles',2),('stone_bricks',1))); eaves(2,97,'stone_brick_stairs',half='bottom'); slab(1,97,'stone_bricks')
    eaves(1,98,'stone_brick_stairs',half='bottom'); S(0,98,0,'stone_bricks'); box(0,0,99,101,0,0,'stone_brick_wall'); box(0,0,102,104,0,0,'brick_wall'); S(0,105,0,'torch')
    for a,c in corners():
        with at(11*a,11*c):
            box(-1,1,78,79,-1,1,'stone_bricks'); eaves(1,80,'stone_brick_stairs',half='bottom'); S(0,80,0,'stone_bricks'); box(0,0,81,81,0,0,'stone_brick_wall'); box(0,0,82,83,0,0,'brick_wall'); S(0,84,0,'torch')
    # railing of the walk round the dome
    for side in 'SENW':
        with wall(side,13):
            for t in range(-9,10):
                if abs(t)>2: S(t,78,0,'dark_oak_fence')
def smoke_top(x0,x1,y,z0,z1):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1): S(x,y-1,z,'hay_block[axis=y]'); S(x,y,z,'campfire[lit=true,signal_fire=true]')
def brick_chimney():
    with at(5,-11):
        for y in range(78,85):
            for x,z in((0,0),(1,0),(-1,0),(0,1),(0,-1)): S(x,y,z,'bricks')
            if y in(78,): slab(1,y,'bricks')
        slab(1,85,'bricks'); slab(1,86,CU); slab(1,87,'bricks'); slab(1,88,CU); smoke_top(0,0,88,0,0)
        for a in(-1,0,1):
            for x,z,f in((a,2,'south'),(a,-2,'north'),(2,a,'east'),(-2,a,'west')): S(x,87,z,'waxed_copper_trapdoor[facing=%s,open=true,half=top]'%f)
# ---------- west wing + turret (the right one is the mirror image)
def wing(right):
    shell(-25,-10,1,15,1,9,DEE)
    for x,z in((-25,9),(-25,1)):
        for i in(-1,0,1):
            for j in(-1,0,1): box(x+i,x+i,1,15,z+j,z+j,'dark_oak_log' if abs(i)==abs(j)==1 else SDO)
        box(x-2,x+2,11,12,z-2,z+2,lambda a,y,c:None); slab(2,12,SP,x,z,hole=1); eaves(2,11,'spruce_stairs',x,z)
    box(-26,-8,13,15,10,11,BEAM); box(-27,-26,13,15,-1,11,BEAM); box(-26,-10,13,15,-1,0,BEAM)
    box(-26,-10,16,16,0,10,SP)
    for x in range(-26,-9): S(x,16,11,'spruce_stairs[facing=north,half=bottom]'); S(x,16,-1,'spruce_stairs[facing=south,half=bottom]')
    for z in range(-1,12): S(-27,16,z,'spruce_stairs[facing=east,half=bottom]')
    box(-24,-10,2,2,2,8,mix((SP,3),(SW_,1))); box(-24,-10,1,1,2,8,'stone_bricks'); box(-24,-10,3,14,2,8,'air'); box(-24,-10,15,15,2,8,SP)
    for x in range(-23,-10,4): box(x,x,14,14,2,8,'stripped_spruce_log[axis=z]')
    # windows of the wing
    for x0,z0,side in((-20,9,'S'),(-20,1,'N'),(-25,5,'W')):
        with at(x0,z0):
            with wall(side,0):
                for t in(-1,0,1):
                    for y in range(5,10):
                        S(t,y,0,'yellow_stained_glass' if (t or y!=7) else 'yellow_stained_glass'); 
                    S(t,10,1,'spruce_stairs[facing=in,half=top]'); S(t,4,1,'spruce_slab[type=top]')
                for y in range(4,11): S(-2,y,1,'spruce_trapdoor[facing=out,open=true]'); S(2,y,1,'spruce_trapdoor[facing=out,open=true]')
    # roof terrace between turret and tower
    for x in range(-16,-10):
        S(x,17,10,'spruce_fence'); S(x,17,0,'spruce_fence')
    S(-12,17,7,'barrel[facing=up]'); S(-13,17,7,'barrel[facing=up]'); S(-12,18,7,'lantern'); S(-12,17,3,'barrel[facing=south]')
    # opening into the tower
    box(-10,-9,3,9,3,7,'air')
    for z in(3,7): S(-10,9,z,'spruce_stairs[facing=%s,half=top]'%('north' if z==3 else 'south'))
def window(cx,cz,side,y0,p=4):
    with at(cx,cz):
        with wall(side,p):
            for y in range(y0+1,y0+7): S(0,y,0,'ochre_froglight[axis=y]'); S(0,y,1,'yellow_stained_glass_pane' if y!=y0+4 else 'spruce_fence')
            for y in range(y0+1,y0+7):
                for t in(-1,1): S(t,y,1,SW_)
            for t,f in((-1,'right'),(1,'left')): S(t,y0+7,1,'spruce_stairs[facing=%s,half=bottom]'%f)
            S(0,y0+7,1,SP); S(0,y0+8,1,'spruce_slab[type=bottom]')
            for t in(-2,-1,0,1,2): S(t,y0,1,'spruce_stairs[facing=in,half=top]')
            for t in(-2,2): S(t,y0+6,1,'spruce_stairs[facing=%s,half=top]'%('right' if t<0 else 'left')); S(t,y0+1,1,'spruce_slab[type=bottom]')
def turret(right):
    cx,cz=-22,6; yl,ye=(33,46) if right else (24,40)
    for y in range(17,ye):
        for i in range(-4,5):
            for j in range(-4,5):
                a,b=abs(i),abs(j); cut=8 if y<yl else 7
                if a+b>=cut: continue
                if max(a,b)==4 or a+b==cut-1: S(cx+i,y,cz+j,(DEE if y<yl-3 or (y<yl+2 and h(cx+i,y,cz+j,6)<.5) else STO)(cx+i,y,cz+j))
                elif y in(17,yl+2): S(cx+i,y,cz+j,SP)
    with at(cx,cz):
        if right:
            eaves(5,33,'stone_brick_stairs'); slab(6,34,mix(('polished_andesite',2),('stone_bricks',2),('andesite',1)),hole=3); eaves(6,35,'stone_brick_stairs',half='bottom'); slab(5,35,'stone_bricks',hole=3)
            for a,c in corners(): S(5*a,32,5*c,'stripped_spruce_wood'); S(6*a,33,6*c,'spruce_trapdoor[facing=%s,open=true]'%('east' if a>0 else 'west'))
            # pilasters on the sides that face the tower
            for side in 'EN':
                with wall(side,4):
                    for t in(-3,0,3):
                        for y in range(37,46): S(t,y,1,STO)
                        S(t,36,1,'stone_brick_stairs[facing=in,half=bottom]')
                    for t in(-2,-1,1,2):
                        for y in range(37,45): S(t,y,0,DEE)
        else:
            for a in range(-5,6,2):
                for x,z,f in((a,5,'north'),(a,-5,'south'),(5,a,'west'),(-5,a,'east')): S(x,23,z,'spruce_stairs[facing=%s,half=top]'%f)
            eaves(6,24,'spruce_stairs'); slab(5,24,SP,hole=3); slab(7,25,SP,hole=3); ring(7,25,SW_); slab(7,26,'spruce_slab[type=bottom]',hole=4); ring(7,26,'spruce_slab[type=bottom]')
            ring(7,26,SP); ring(7,27,'dark_oak_fence'); ring(7,28,'spruce_slab[type=bottom]')
            for a,c in corners(): box(7*a,7*a,26,28,7*c,7*c,SDO); S(7*a,29,7*c,'lantern'); S(6*a,23,6*c,SW_); S(6*a,24,6*c,SW_)
        # eaves and roof
        eaves(5,ye,'waxed_cut_copper_stairs'); slab(4,ye,CU); slab(6,ye+1,CU,cut=1); slab(6,ye+2,mix((CU,3),(CB,1)),cut=2)
        for i in range(-5,6):
            for x,z,f in((i,7,'south'),(i,-7,'north'),(7,i,'east'),(-7,i,'west')): S(x,ye+1,z,'waxed_copper_trapdoor[facing=%s,open=false,half=top]'%f)
        y=ye+3
        if right:
            for r in range(6):
                c=5-r+(1 if r==0 else 0) if r else 5
                c=[5,5,4,3,3,2][r]
                for q in range(2 if r<5 else 1):
                    slab(c,y,CU if h(r,q,1)<.7 else CB,hole=c-2 if c>2 else -1,cut=1 if q else 0)
                    for a,cc in corners():
                        pass
                    y+=1
                eaves(c,y-1,'waxed_cut_copper_stairs',half='bottom') if r%2 else None
            # little dormer holes in the roof on the two visible sides
            for side,lay in(('E',0),('S',0),('W',0),('N',0)):
                with wall(side,0):
                    for r,(c,yy) in enumerate(((5,ye+3),(5,ye+5),(4,ye+7),(3,ye+9))):
                        for t in range(-c+1+(r%2)*2,c-1,4):
                            for d in(0,1):
                                S(t+d,yy+1,c,'air'); S(t+d,yy+1,c-1,'waxed_exposed_cut_copper')
        else:
            def T(i,j):
                i,j=2*round(abs(i)/2+.01),2*round(abs(j)/2+.01); r=(i**3+j**3)**(1/3); return 0 if r>6.4 else round(9.6*math.sqrt(max(0,1-(r/6.5)**2)))
            for i in range(-6,7):
                for j in range(-6,7):
                    if max(abs(i),abs(j))>5: continue
                    t=min(T(i,j),9); lo=min([T(i+1,j),T(i-1,j),T(i,j+1),T(i,j-1)]) if max(abs(i),abs(j))<5 else 0
                    for q in range(max(0,min(lo,t-1)-1),max(t,2)): S(i,y+q,j,'waxed_oxidized_copper' if h((i+1)//2,q//2,(j+1)//2,4)<.2 else OX)
            y+=9
        # cap and the crooked chimney
        slab(3,y-1,CU,cut=1); eaves(3,y-1,'waxed_cut_copper_stairs',half='bottom'); slab(2,y-1,CU); slab(2,y,CB,cut=1); slab(1,y+1,CU)
    X,Z=cx,cz-1; top=y+(5 if right else 5)
    j=-3 
    pipe([(X,y,Z),(X,top,Z),(X+j,top,Z),(X+j,top+3,Z)]); flange(X,y+2,Z)
    X+=j
    for a in range(-1,3):
        for c in range(-1,3):
            f='east' if a==-1 else 'west' if a==2 else 'south' if c==-1 else 'north'
            S(X+a,top+5,Z+c,'waxed_cut_copper_stairs[facing=%s,half=top]'%f if a in(-1,2) or c in(-1,2) else CU); S(X+a,top+6,Z+c,CU)
    smoke_top(X,X+1,top+7,Z,Z+1)
    for a in range(-1,3):
        for c in range(-1,3):
            if a in(-1,2) or c in(-1,2): S(X+a,top+7,Z+c,'waxed_cut_copper_slab[type=bottom]')
    for side in 'SWN' if not right else 'SWN': window(cx,cz,side,37 if right else 31)
    # a small lit window low on the front
    with at(cx+2,cz):
        with wall('S',4):
            for yy in(20,21): S(0,yy,0,'shroomlight'); S(0,yy,1,'brown_stained_glass_pane')
            S(0,22,1,'spruce_stairs[facing=in,half=top]'); S(0,19,1,'spruce_slab[type=top]')
# ---------- porches
ARC=[8,8,8,7,7,6,5,4,3,1]
def porch(side,c):
    with wall(side,9):
        with at(c,0):
            for q in(-1,1):
                for i in(7,8,9):
                    for k in(1,2,3): box(q*i,q*i,1,11,k,k,'dark_oak_log' if i!=8 and k==3 else SDO)
                # capital with a square eye
                box(q*6,q*10,12,15,1,4,SP); 
                for i in range(6,11):
                    for y in range(12,16): S(q*i,y,4,SW_ if i in(6,10) or y in(12,15) else DO)
                S(q*8,13,4,'barrel[facing=out]'); S(q*8,14,4,'barrel[facing=out]')
                for i in range(6,11): S(q*i,11,4,'spruce_stairs[facing=in,half=top]')
            box(-5,5,13,15,2,3,BEAM); box(-5,5,12,12,3,3,'spruce_stairs[facing=in,half=top]')
            # copper arch
            for dt in range(-9,10):
                f=ARC[abs(dt)]; top=15+f
                for k in range(1,6):
                    for y in range(max(16,top-2),top+1): S(dt,y,k,CB if y<top else CU)
                    nx=ARC[min(9,abs(dt)+1)] if abs(dt)<9 else 0
                    if nx<f and dt: S(dt,top,k,'waxed_cut_copper_stairs[facing=%s]'%('right' if dt<0 else 'left'))
                for y in range(16,top-2): S(dt,y,1,DEE)
                if h(dt,3)<.5: S(dt,top-1,5,CU)
            for i in range(-7,8):  # soffit in the shade
                y=15+ARC[abs(i)]-3
                if y>16: S(i,y,4,'waxed_cut_copper_stairs[facing=in,half=top]')
            gear(-3,17,2,2.4,SP,n=6,axle=SW_); gear(2,17,2,2.4,SW_,n=6,axle=SP,phase=.5)
            # wooden arch and the doorway
            OUT=[11,11,11,10,10,9,7]; IN=[9,9,8,7]
            for dt in range(-6,7):
                a=abs(dt)
                for y in range(3,13):
                    if y<=OUT[a]:
                        if a<=3 and y<=IN[a]:
                            for k in(-1,0,1,2,3,4): S(dt,y,k,'air')
                        else:
                            for k in(1,2,3): S(dt,y,k,mix((SP,3),(SW_,1),('oak_planks',1)))
                    
                S(dt,OUT[a]+1 if a<6 else 8,3,'spruce_stairs[facing=%s]'%('right' if dt<0 else 'left') if a in(3,5,6) else 'spruce_slab[type=bottom]')
            for q,f in((-1,'left'),(1,'right')):
                S(q*3,7,3,'spruce_stairs[facing=%s,half=top]'%f); S(q*2,8,3,'spruce_stairs[facing=%s,half=top]'%f)
                for y in range(3,7): S(q*3,y,2,'stripped_spruce_log[axis=y]')
            S(0,9,2,'lantern[hanging=true]')
            # floor and steps
            box(-3,3,1,2,-1,0,'polished_andesite'); box(-6,6,1,2,1,5,mix(('stone_bricks',4),('polished_andesite',2),('andesite',1)))
            box(-6,6,2,2,6,6,'stone_brick_stairs[facing=in]'); box(-6,6,1,1,6,7,'stone_bricks'); box(-6,6,1,1,8,8,'stone_brick_stairs[facing=in]')
            # pedestals with barrels and lanterns
            for q in(-1,1):
                with at(q*8,7):
                    box(-1,1,1,2,-1,1,DEE); eaves(1,3,'polished_deepslate_stairs',half='bottom'); S(0,3,0,'polished_deepslate')
                    for x,z in((0,0),(1,0),(-1,0),(0,1),(0,-1)): S(x,4,z,SW_ if x or z else 'barrel[facing=up]'); S(x,5,z,'barrel[facing=up]' if x==z==0 else 'spruce_planks')
                    S(0,6,0,'barrel[facing=up]'); S(0,7,0,'lantern')
                    for x,z,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): S(x,6,z,'spruce_trapdoor[facing=%s,open=false,half=bottom]'%f)
def plinth():
    for a,c in((1,1),(-1,-1)):
        for i in range(8,13):
            for j in range(8,13):
                if max(i,j)>10: box(a*i,a*i,1,2,c*j,c*j,DEE)
        for i in range(8,13):
            S(a*i,3,c*12,'polished_deepslate_stairs[facing=%s]'%('north' if c>0 else 'south')); S(a*12,3,c*i,'polished_deepslate_stairs[facing=%s]'%('west' if a>0 else 'east'))
            S(a*i,3,c*11,'polished_deepslate_slab[type=bottom]'); S(a*11,3,c*i,'polished_deepslate_slab[type=bottom]')
# ---------- machinery on the two visible faces
def south_face():
    with wall('S',9):
        gear(-5,31,1,4.6,'polished_andesite',n=11,hub='iron_block',axle='iron_block',thick=1); gear(3,38,2,6.2,mix((SP,4),(SW_,1)),n=12,hub=SW_,thick=2,axle='dark_oak_log[axis=k]'); gear(1,27,3,6.2,AU,n=12,hub=AUH,thick=2,axle='waxed_chiseled_copper',phase=.26)
        box(3,3,38,38,1,1,DO); box(1,1,27,27,1,2,DO); 
        pipe([(-8,38,1),(-8,38,4),(-5,38,4),(-5,44,4),(-5,44,1)]); pipe([(-14,38,-3),(-14,38,4),(-8,38,4)]); 
        # boiler left of the corner
        box(4,6,1,1,3,5,DEE); box(4,6,2,6,3,5,CB); box(4,6,4,4,3,5,CU); 
        for i,j in((4,3),(6,3),(4,5),(6,5)): box(i,i,2,6,j,j,None)
        S(5,7,4,CH); pipe([(5,7,4),(5,8,4),(5,8,1)],w=1); S(5,3,6,'waxed_copper_trapdoor[facing=out,open=true]'); S(5,5,6,'waxed_copper_trapdoor[facing=out,open=true]')
        for t in(4,6): S(t,7,4,'waxed_cut_copper_slab[type=bottom]')
        # tall pipe in front of the wing, and one beside the turret
        pipe([(-17,1,6),(-17,9,6),(-17,9,1)]); flange(-17,1,6); flange(-17,6,6)
        pipe([(-28,17,1),(-28,24,1),(-28,24,-3)]); flange(-28,17,1); flange(-28,21,1)
def east_face():
    with wall('E',9):
        gear(0,39,2,8.2,AU,n=16,spokes=6,hub=AUH,thick=2,axle='waxed_chiseled_copper',rim=2.6); box(0,0,39,39,1,1,DO)
        gear(-6,30,1,3.1,CU,n=8,hub=CB,axle=CB,thick=2); gear(-1,27,1,3.1,CB,n=8,hub=CU,axle=CU,thick=2,phase=.4); gear(-5,23,1,2.6,CU,n=7,hub=CB,axle=CB,thick=2)
        pipe([(8,42,1),(8,42,4),(8,27,4),(8,27,1)]); flange(8,40,4); flange(8,29,4)
        pipe([(8,31,4),(19,31,4)]) ; pipe([(18,33,-3),(18,33,4),(18,17,4)]); flange(18,17,4); flange(18,24,4); flange(12,31,4) if 0 else None
        # tall pipe on the ground, boiler box at the corner
        pipe([(20,1,8),(20,12,8),(20,12,1)]); box(19,22,1,2,7,10,CU); flange(20,3,8); flange(20,9,8)
        box(-8,-4,1,1,4,7,DEE); box(-8,-4,2,4,4,7,CB); 
        for t in(-7,-5): S(t,3,8,'waxed_copper_grate'); S(t,2,8,'waxed_copper_trapdoor[facing=out,open=true]')
        box(-8,-4,5,5,4,7,'waxed_cut_copper_slab[type=bottom]'); pipe([(-6,5,5),(-6,11,5),(-6,11,1)]); flange(-6,8,5)
        S(-8,3,8,CH); S(-4,3,8,CH); S(-6,3,8,'waxed_copper_bulb[lit=true]'); box(-8,-4,4,4,8,8,None)
def back_faces():
    with wall('W',9):
        gear(-2,37,2,7.2,AU,n=14,spokes=5,hub=AUH,thick=2,axle='waxed_chiseled_copper'); gear(-4,26,3,4.6,SP,n=10,hub=SW_,thick=2,axle=SW_); gear(3,28,1,4.2,'polished_andesite',n=10,hub='iron_block',axle='iron_block')
        pipe([(-8,3,2),(-8,34,2),(-8,34,1)]); flange(-8,3,2); flange(-8,12,2); flange(-8,22,2)
    with wall('N',9):
        gear(3,38,2,6.2,CU,n=12,hub=CB,thick=2,axle='waxed_chiseled_copper'); gear(-2,28,2,5.2,AU,n=11,hub=AUH,thick=2,axle='waxed_chiseled_copper',phase=.3); gear(5,24,1,3.1,SP,n=8,axle=SW_,thick=2)
        pipe([(8,3,2),(8,43,2),(8,43,1)]); flange(8,3,2); flange(8,16,2); flange(8,30,2)
    for side,c in(('W',-4),('N',4)):
        with wall(side,9):
            with at(c,0):
                box(-3,3,1,2,1,3,'stone_bricks'); box(-3,3,2,2,4,4,'stone_brick_stairs[facing=in]'); box(-3,3,1,1,4,5,'stone_bricks'); box(-3,3,1,1,6,6,'stone_brick_stairs[facing=in]'); box(-1,1,1,2,-1,0,'polished_andesite')
                for t in(-3,-2,2,3): box(t,t,3,8 if abs(t)==2 else 7,1,2,SP if abs(t)==2 else SDO)
                for t in(-2,-1,0,1,2): S(t,8+(abs(t)<2),1,SP); S(t,8+(abs(t)<2),2,SP); S(t,9+(abs(t)<2),2,'spruce_slab[type=bottom]')
                box(-1,1,3,8 if 0 else 7,-1,2,'air'); S(0,8,2,'lantern[hanging=true]'); S(0,8,0,'air'); S(0,8,1,SP)
                for t in(-3,3): S(t,8,2,'lantern')
def inside():
    box(-8,8,3,52,-8,8,'air')
    for x in range(-8,9):
        for z in range(-8,9):
            d=max(abs(x),abs(z)); S(x,1,z,'stone_bricks')
            r=math.hypot(x,z)
            S(x,2,z,CU if 5.6<r<6.7 else 'polished_deepslate' if r<=1.5 else 'waxed_copper_grate' if 1.5<r<2.6 else 'polished_andesite' if d<8 and (x+z)%2==0 else 'stone_bricks' if d<8 else DO)
            if 1.5<r<2.6: S(x,1,z,'shroomlight')
    # winding stair along the walls, one turn from the hall to the clock room
    path=[]; x,z=1,8
    for dx,dz,n in((1,0,6),(0,-1,14),(-1,0,14),(0,1,14),(1,0,7)):
        for _ in range(n): path.append((x,z,dx,dz)); x+=dx; z+=dz
    y=3; NM={(1,0):'east',(-1,0):'west',(0,1):'south',(0,-1):'north'}
    for i,(x,z,dx,dz) in enumerate(path):
        if y>54: break
        corner=abs(x)>=7 and abs(z)>=7
        inn=(-dz*-1 if 0 else (dz,-dx))
        ix,iz=(0,-1) if z==8 and dz==0 and dx>0 else (-1,0) if dz<0 else (0,1) if dx<0 else (1,0) if dz>0 else (0,-1)
        for w in(0,1):
            X,Z=x+ix*w,z+iz*w
            if abs(X)>8 or abs(Z)>8: continue
            S(X,y,Z,'spruce_stairs[facing=%s]'%NM[dx,dz]); P(X,y-1,Z,'spruce_stairs[facing=%s,half=top]'%NM[-dx,-dz])
        X,Z=x+ix*2,z+iz*2
        if i%1==0: P(X,y,Z,SP) if 0 else None; P(X,y+1,Z,'dark_oak_fence') if G(X,y+1,Z) is None and G(X,y,Z) is not None else (P(X,y,Z,'dark_oak_fence'),P(X,y+1,Z,'dark_oak_fence'))
        if i%9==5: S(x,y+4 if 0 else y+5,z,'wall_torch[facing=%s]'%NM[(ix,iz)]) if G(x,y+5,z) is None else None
        y+=1
    # floor of the clock room with a round opening for the pendulum
    for x in range(-8,9):
        for z in range(-8,9):
            if math.hypot(x,z)>3.6 and G(x,54,z) is None: S(x,55 if 0 else 54,z,mix((SP,3),(SW_,1)))
    box(-8,-1,53,54,7,8,'air') if 0 else None
    for y in range(18,62): S(0,y,0,'iron_chain[axis=y]')
    for i in range(-2,3):
        for j in range(-2,3):
            if math.hypot(i,j)<=2.3: S(i,16+j,0,AU if math.hypot(i,j)>1.2 else 'gold_block'); 
    S(0,16,1,'waxed_copper_bulb[lit=true]'); S(0,16,-1,'waxed_copper_bulb[lit=true]')
    # works behind the four dials
    for side in 'SENW':
        with wall(side,0):
            gear(0,65,6,4.2,AU if side in 'SN' else CU,n=10,axle='waxed_chiseled_copper'); S(0,65,7,'lightning_rod[facing=out]'); S(0,65,8,'lightning_rod[facing=out]')
            for t in(-7,7): S(t,60,7,'lantern[hanging=true]'); S(t,61,7,'dark_oak_fence')
    gear(0,62,0,5.2,SP,n=12,flat=True,hub=SW_,axle='waxed_chiseled_copper'); box(0,0,63,75,0,0,'dark_oak_log[axis=y]')
    # ladder to the dome and a hatch on to the walk
    for y in range(55,78): S(-7,y,-8,'ladder[facing=south]')
    S(-7,77,-8,'ladder[facing=south]'); S(-7,78,-8,'air')
    for y in(78,79): 
        for x in range(-13,-6): S(x,y,-5,'air')
    for z in(-5,): S(-13,78,z,'air')
def build():
    wing(False)
    with frame(MIR): wing(True)
    shaft(); cornice(); dome(); brick_chimney()
    for s in 'SENW': slits(s); clock(s)
    turret(False)
    with frame(MIR): turret(True)
    inside(); plinth(); porch('S',-5); porch('E',5); south_face(); east_face(); back_faces()
    box(-10,-9,3,9,3,7,'air'); box(3,7,3,9,-10,-9,'air')
