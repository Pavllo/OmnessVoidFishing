from lib import *
from yellow import river2,ringpts,gate
LX,LZ=-9,-17
ROCK=tex(['stone','andesite','stone','cobblestone','tuff','polished_andesite'],3,3,.4)
CLIFF=tex(['stone','andesite','packed_ice','stone','tuff','blue_ice','cobblestone'],3,4,.35)
def bay(x,z): return math.hypot((x-18)/9.5,(z-17)/13)+(n2(x,z,4,61)-.5)*.3
def hf(x,z):
    p=9.6*(1-smooth(7,12.5,math.hypot((x-LX)/1.05,z-LZ)+(n2(x,z,4,12)-.5)*3))
    p2=5.4*(1-smooth(6.5,10.5,math.hypot((x-6)/1.25,z+19)+(n2(x,z,4,13)-.5)*2.5))
    d=2.4*n2(x,z,7,9)+1.2*n2(x,z,3,10)-.7
    if bay(x,z)<1.15: return 0
    return max(p,p2,max(0,d))
def under(x,y,z,d,dn,last):
    if last and dn>.35: return random.choice(['blue_ice','packed_ice','sea_lantern' if random.random()<.35 else 'ice'])
    if d<=2 and G-y>-1: return 'snow_block' if d==1 else 'packed_ice'
    return grady(['stone','andesite','stone','packed_ice','tuff','packed_ice','blue_ice'],G+6,G-34,3.5,15,.28)(x,y,z)
def surf(x,z,h,sl,q):
    if sl>2: return CLIFF(x,G+h,z)
    return 'snow_block'
def build():
    t=T(-D,0,3)
    terrain(t,RI,5.2,hf,surf,under,26)
    for (x,z),h in list(t.H.items()): # cliffs
        if h>3:
            nb=min(t.H.get((x+a,z+b),0) for a,b in((1,0),(-1,0),(0,1),(0,-1)))
            for y in range(nb+1,h): t.set(x,G+y,z,CLIFF)
    ice_bay(t)
    lighthouse(t);cottage(t);stairs(t);cave(t)
    pave=lambda x,y,z:random.choice(['snow_block','cobblestone','andesite']) if min(abs(math.hypot(x,z-D)-D),abs(x) if z>0 else 99)>2 and math.hypot(x,z-9)>6 else tex(['stone_bricks','polished_andesite','stone_bricks','cracked_stone_bricks','cobblestone'],2.2,17,.6)(x,y,z)
    paths(t,pave,2.7,((0,9,6),))
    plaza(t);lamps(t)
    ship(t);pier(t)
    for a in((22,-15,16,2.8,3,-2),(26,-12,11,2.3,4,1),(19,-20,12,2.3,-1,-3),(25,-19,9,1.9,3,-2),(17,-15,7,1.6,-1,1),(-26,-13,13,2.6,-4,-1),(-24,-19,9,2.0,-2,-3),(-28,-7,7,1.8,-3,1),(28,8,6,1.5,2,0)): spike(t,*a)
    camp(t)
    for x,z,h in((-24,9,12),(-19,11,9),(-27,15,8),(-13,25,11),(-9,20,8),(-22,21,10),(-17,27,7),(-28,3,7),(13,-28,9),(-3,-28,8),(-8,27,7),(8,20+4,7)): spruce(t,x,z,h)
    edgeice(t)
    mine(t,23,-7,-1,('polished_andesite','spruce_log[axis=y]','stripped_spruce_log[axis=x]','lantern','stone_brick_stairs','stone_brick_slab'),1)
    gate(t,23,-7,'spruce_log[axis=y]','snow_block','spruce_slab[type=bottom]')
    drift(t)
    t.ores=ores(t,104,RI);t.underlight()
    return t
def ice_bay(t):
    """frozen bay that spills over the edge"""
    pal=tex(['ice','packed_ice','ice','brittle_ice[age=0]' if False else 'packed_ice','ice'],2.6,21,.3)
    t.tag['bay']=set()
    for (x,z),h in list(t.H.items()):
        d=bay(x,z)
        if d<1 and pathdist(x,z)>2.6:
            for y in range(G,G+8): t.set(x,y,z,None)
            crack=abs(n2(x,z,3.3,71)-.5)<.045
            t.set(x,G-1,z,'blue_ice' if crack else pal);t.set(x,G-2,z,'blue_ice' if (x+z)%3 else 'packed_ice');t.set(x,G-3,z,'packed_ice');t.H[x,z]=-1;t.tag['bay'].add((x,z))
            if n2(x,z,2.4,73)>.80 and d>.55: t.set(x,G,z,'snow[layers=%d]'%random.randint(1,3))
    for (x,z) in t.tag['bay']: # ice ridges along the shore
        if any((x+a,z+b) in t.H and (x+a,z+b) not in t.tag['bay'] for a,b in((1,0),(-1,0),(0,1),(0,-1))) and random.random()<.35: t.set(x,G,z,random.choice(['packed_ice','snow_block','packed_ice_brick_slab[type=bottom]' if False else 'ice']))
def lighthouse(t):
    B=G+10
    for x in range(-8,9): # foundation
        for z in range(-8,9):
            r=math.hypot(x,z)
            if r<=8:
                X,Z=LX+x,LZ+z
                for y in range(B+1,B+50): t.set(X,y,Z,None)
                g=G+t.H.get((X,Z),-4)
                for y in range(min(g,B)-2 if (X,Z) in t.H else B-4-int(4-r*.4),B+1):
                    if y>g-1 or (X,Z) not in t.H: t.set(X,y,Z,CLIFF if y<B-1 else 'stone_bricks')
                t.set(X,B,Z,'polished_andesite' if int(r)%2 else 'stone_bricks')
                if (X,Z) not in t.H: t.H[X,Z]=0;t.E[X,Z]=1
                if r>7: 
                    t.set(X,B+1,Z,'stone_brick_wall')
    st=tex(['stone_bricks','stone_bricks','cracked_stone_bricks','polished_andesite','stone_bricks'],2,5,.5)
    H=31
    def rad(y): return 3.55+2.3*(1-y/H)**1.6
    for y in range(1,H+1):
        r=rad(y)
        for x in range(-7,8):
            for z in range(-7,8):
                d=math.hypot(x,z)
                if d>r+.3: continue
                X,Z=LX+x,LZ+z
                if d>r-1.0:
                    if y<=3: b=st(X,B+y,Z)
                    else:
                        s=(math.atan2(z,x)/(2*math.pi)*2+y/15.5)%1
                        b='blue_concrete' if s<.36 else 'light_blue_concrete' if s<.42 else random.choice(['white_concrete','white_concrete','snow_block','polished_calcite'])
                    t.set(X,B+y,Z,b)
                else: t.set(X,B+y,Z,None)
    for x,z,a in ringpts(LX,LZ,6.2,8,math.pi/8): # buttresses
        for y in range(1,5): t.set(x,B+y,z,st if y<4 else 'stone_brick_slab[type=bottom]')
    t.box(LX,B+1,LZ,LX,B+H,LZ,'stripped_spruce_log[axis=y]')
    # spiral stairs
    a=0;y=1.0
    while y<H+.6:
        for rr in(1.2,2.0,2.6):
            if rr<rad(min(H,y))-1.05: t.set(LX+rr*math.cos(a),B+int(y),LZ+rr*math.sin(a),'spruce_slab[type=%s]'%('top' if y%1>=.5 else 'bottom'))
        a+=.36;y+=.17
    # framed windows
    for y,a in((8,0),(8,math.pi/2),(14,math.pi),(14,math.pi/2+.0),(20,0),(20,math.pi/2),(26,math.pi/2),(26,math.pi)):
        r=rad(y);c,s=round(math.cos(a)),round(math.sin(a))
        for q in(r-.5,r+.2): 
            for yy in(0,1): t.set(LX+c*round(q),B+y+yy,LZ+s*round(q),'light_blue_stained_glass')
        X,Z=LX+c*(round(r)+1),LZ+s*(round(r)+1);f={(1,0):'west',(-1,0):'east',(0,1):'north',(0,-1):'south'}[(c,s)]
        if t.get(X-c,B+y-1,Z-s): t.set(X,B+y-1,Z,f'dark_prismarine_stairs[facing={f},half=top]')
    # door
    for z in range(LZ+3,LZ+8):
        for x in(-1,0,1):
            for y in(1,2,3): t.set(LX+x,B+y,z,None) if abs(x)<1 or z>LZ+5 else None
    for y in(1,2,3):
        for x in(-1,1): t.set(LX+x,B+y,LZ+6,'stripped_spruce_log[axis=y]')
    for x in(-1,0,1): t.set(LX+x,B+4,LZ+6,'stripped_spruce_log[axis=x]');t.set(LX+x,B+5,LZ+6,'dark_prismarine_slab[type=bottom]')
    t.set(LX,B+1,LZ+5,'spruce_door[facing=north,half=lower]');t.set(LX,B+2,LZ+5,'spruce_door[facing=north,half=upper]')
    for x in(-2,2): t.set(LX+x,B+3,LZ+7,None);t.set(LX+x,B+1,LZ+7,'stone_brick_wall');t.set(LX+x,B+2,LZ+7,'lantern')
    for x in(-1,0,1): t.set(LX+x,B+1,LZ+8,None);t.set(LX+x,B+1,LZ+7,None)
    t.chest(LX+2,B+1,LZ-2,'west','kit');t.chest(LX-2,B+1,LZ-2,'east','kit')
    # gallery and lamp room
    T0=B+H
    for r,y,b in((4.4,T0-1,'dark_prismarine_stairs'),(5.6,T0,'dark_prismarine'),(5.6,T0+1,'dark_prismarine')):
        if 'stairs' in b: t.disc(LX,LZ,4.6,y,'prismarine_bricks',False,3.2);continue
        t.disc(LX,LZ,r,y,b,y==T0,2.5 if y==T0 else 1.6)
    t.disc(LX,LZ,5.4,T0+1,'prismarine_bricks',False,2.6);t.disc(LX,LZ,6.2,T0+1,'dark_prismarine_slab[type=top]',True,5.4);t.disc(LX,LZ,6.2,T0+2,'iron_bars',False,5.2)
    for x,z,a in ringpts(LX,LZ,5.7,12,.2): t.set(x,T0+2,z,'polished_andesite');t.set(x,T0+3,z,'lantern' if round(a*2)%2 else 'stone_brick_slab[type=bottom]')
    for y in range(T0+2,T0+8):
        t.disc(LX,LZ,3.6,y,'glass' if y in(T0+3,T0+4,T0+5,T0+6) else 'prismarine_bricks',False,2.6)
        for x,z,a in ringpts(LX,LZ,3.4,8,math.pi/8): t.set(x,y,z,'dark_prismarine')
    t.disc(LX,LZ,2.4,T0+2,None,False,.9)
    for y in range(T0+2,T0+8): t.disc(LX,LZ,1.0,y,'sea_lantern' if T0+2<y<T0+7 else 'gold_block')
    for z in(LZ+3,LZ+4): t.set(LX,T0+2,z,None);t.set(LX,T0+3,z,None)
    # cap with a flared roof
    for i,(r,b) in enumerate(((5.2,'dark_prismarine_slab[type=top]'),(4.8,'dark_prismarine'),(4.3,'warped_planks'),(3.6,'dark_prismarine'),(2.8,'dark_prismarine'),(2.0,'warped_planks'),(1.4,'dark_prismarine'),(1.0,'dark_prismarine'),(.4,'dark_prismarine'),(.4,'gold_block'))):
        t.disc(LX,LZ,r,T0+7+i,b)
    for x,z,a in ringpts(LX,LZ,4.2,16): t.set(x,T0+9,z,'snow_block')
    t.set(LX,T0+17,LZ,'lightning_rod[facing=up]');t.set(LX,T0+18,LZ,'lightning_rod[facing=up]')
def cottage(t):
    """keeper's cottage"""
    B=G+6;x0,x1,z0,z1=2,11,-23,-16
    for x in range(x0-2,x1+3):
        for z in range(z0-2,z1+4):
            if (x,z) in t.H:
                g=G+t.H[x,z]
                for y in range(min(g,B),B+1): t.set(x,y,z,CLIFF if y<B else 'snow_block')
                clear_above(t,x,z,B+1,B+14);t.H[x,z]=6
            elif x0<=x<=x1 and z0<=z<=z1:
                for y in range(B-4,B+1): t.set(x,y,z,CLIFF)
    W=tex(['spruce_planks','spruce_planks','stripped_spruce_wood[axis=y]'],2,6,.5)
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            w=x in(x0,x1) or z in(z0,z1);c=x in(x0,x1) and z in(z0,z1)
            t.set(x,B,z,'spruce_planks' if not w else 'stone_bricks')
            for y in range(1,5): t.set(x,B+y,z,'spruce_log[axis=y]' if c else (random.choice(['stone_bricks','cobblestone','andesite']) if y==1 else W) if w else None)
    for x in(x0,x1): 
        for z in(-20,-19): t.set(x,B+2,z,'light_blue_stained_glass_pane');t.set(x,B+3,z,'light_blue_stained_glass_pane')
    gable(t,x0,x1,z0,z1,B+5,'x',('dark_oak_stairs','dark_oak_slab','dark_oak_planks'),W)
    for x in range(x0-2,x1+3): # snow on the roof
        for z in range(z0-2,z1+3):
            y=t.top(x,z)
            if y and y>B+4 and 'stairs' in (t.get(x,y,z) or '') and n2(x,z,2.5,8)>.36: t.set(x,y+1,z,'snow[layers=%d]'%random.randint(2,5))
    X=6 # door and porch
    for y in(1,2): t.set(X,B+y,z1,None)
    t.set(X,B+1,z1,'spruce_door[facing=north,half=lower]');t.set(X,B+2,z1,'spruce_door[facing=north,half=upper]')
    for w in(3,4,9,10): t.set(w,B+2,z1,'light_blue_stained_glass_pane');t.set(w,B+3,z1,'light_blue_stained_glass_pane') 
    for w in(2.0,5,8,11): t.set(w,B+1,z1+1,'spruce_trapdoor[facing=south,open=true]')
    for w in(4,8): 
        for y in(1,2,3): t.set(w,B+y,z1+2,'spruce_fence')
    for w in range(3,10): t.set(w,B+4,z1+2,'dark_oak_slab[type=bottom]');t.set(w,B+4,z1+1,'dark_oak_slab[type=top]')
    t.set(X,B+3,z1+1,'lantern[hanging=true]')
    for y in range(1,14): t.set(x1+1,B+y,-21,random.choice(['cobblestone','stone_bricks','andesite']));
    for y in range(1,7): t.set(x1+1,B+y,-20,random.choice(['cobblestone','stone_bricks']));t.set(x1+1,B+y,-22,random.choice(['cobblestone','andesite']))
    t.set(x1+1,B+14,-21,'campfire');t.set(x1,B+1,-21,'campfire')
    t.set(3,B+1,-22,'crafting_table');t.set(4,B+1,-22,'furnace[facing=south]');t.set(3,B+1,-18,'barrel[facing=up]');t.set(3,B+2,-18,'lantern');t.set(9,B+1,-22,'blue_bed[facing=west,part=head]');t.set(10,B+1,-22,'blue_bed[facing=west,part=foot]')
    t.chest(7,B+1,-22,'south','kit');t.set(6,B+4,-19,'lantern[hanging=true]');t.set(8,B+1,-18,'spruce_fence');t.set(8,B+2,-18,'blue_carpet')
def stairs(t):
    """carved stairs to the lighthouse and the cottage"""
    path=[(-1,-5,1),(-1,-6,2),(-1,-7,3),(-1,-8,4),(-1,-9,5),(-1,-10,6)]
    for x,z,h in path:
        for w in(-1,0,1):
            for y in range(G,G+h): t.set(x+w,y,z,'stone_bricks')
            clear_above(t,x+w,z,G+h+1,G+h+5);t.set(x+w,G+h,z,'stone_brick_stairs[facing=north]')
    for x in range(-3,8):
        for z in range(-13,-10):
            if x>=-2 or z<-10:
                for y in range(G,G+7): t.set(x,y,z,CLIFF if y<G+6 else 'polished_andesite' if (x+z)%3 else 'stone_bricks')
                clear_above(t,x,z,G+7,G+11);t.H[x,z]=6
    for i,x in enumerate((-3,-4,-5,-6)): # towards the lighthouse
        h=7+i
        for z in(-13,-12,-11):
            for y in range(G,G+h): t.set(x,y,z,'stone_bricks' if y>G+h-2 else CLIFF)
            clear_above(t,x,z,G+h+1,G+h+5);t.set(x,G+h,z,'stone_brick_stairs[facing=west]')
    for x in range(-11,-6):
        for z in range(-13,-9):
            for y in range(G,G+11): t.set(x,y,z,CLIFF if y<G+10 else 'polished_andesite',y<G+10)
            clear_above(t,x,z,G+11,G+14)
            if z==-10 or x==-11 and z>-12: t.set(x,G+11,z,'stone_brick_wall')
    for x in range(5,8):
        for z in range(-15,-12): 
            t.set(x,G+6,z,'polished_andesite');clear_above(t,x,z,G+7,G+9)
    for x in(-3,1):
        for i in range(0,6): t.set(x,G+i+1,-5-i,'stone_brick_wall' if i%2 else 'stone_bricks')
        t.set(x,G+2,-5,'lantern')
    for x in range(2,9): t.set(x,G+7,-10,'stone_brick_wall') if t.solid(x,G+6,-10) else None
def cave(t):
    """ice cave in the cliff below the lighthouse"""
    cx,cz=-11,-14
    wall=tex(['packed_ice','blue_ice','ice','packed_ice'],2,9,.4)
    for x in range(-7,8):
        for y in range(0,7):
            for z in range(-6,7):
                d=math.sqrt((x/5.6)**2+((y-1)/4.6)**2+(z/5)**2)+(n3(x,y,z,2.5,8)-.5)*.35
                X,Y,Z=cx+x,G+1+y,cz+z
                if d<.86 and Y<G+8: t.set(X,Y,Z,None)
                elif d<1.12 and t.get(X,Y,Z): t.set(X,Y,Z,'sea_lantern' if random.random()<.06 else wall)
    for x in range(-6,7):
        for z in range(-6,7):
            if math.hypot(x,z)<5.4 and t.get(cx+x,G+1,cz+z) is None: t.set(cx+x,G,cz+z,wall)
    for z in range(cz+3,cz+12): # entrance
        for x in range(-2,3):
            for y in range(1,5):
                if (x/2.6)**2+((y-1)/3.6)**2<1:
                    b=t.get(cx+x,G+y,z)
                    if b: t.set(cx+x,G+y,z,None)
            if (cx+x,z) in t.H and t.get(cx+x,G+1,z) is None: t.set(cx+x,G,z,'packed_ice' if (x+z)%3 else 'snow_block')
    for x in range(-6,7):
        for z in range(-6,12):
            for y in range(G+7,G+1,-1):
                if t.get(cx+x,y,cz+z) is None and t.get(cx+x,y+1,cz+z) in('packed_ice','blue_ice','ice') and random.random()<.3:
                    n=random.randint(1,2)
                    if y-n>G+1: tip(t,cx+x,y,cz+z,n,'icicle')
                    break
    t.chest(cx,G+1,cz-3,'south','mine')
    for x,z in((-3,-2),(3,-2),(-3,2),(2,3)): 
        if t.solid(cx+x,G,cz+z) and t.get(cx+x,G+1,cz+z) is None: t.set(cx+x,G+1,cz+z,'ice_crystal[facing=up]')
def ship(t):
    """frozen longship, the bow hangs over the edge"""
    cx=18;z0,z1=7,34
    plank=lambda y:['dark_oak_planks','spruce_planks','dark_oak_planks','spruce_planks','stripped_dark_oak_wood[axis=z]'][y%5]
    prof={}
    for z in range(z0,z1+1):
        u=(z-(z0+z1)/2)/((z1-z0)/2);w=3.7*(1-abs(u)**2.6)**.7 if abs(u)<1 else 0
        sheer=2+int(4.6*abs(u)**3.2)
        keel=-1 if abs(u)<.75 else -1+int(4*(abs(u)-.75)/.25)
        W=round(w);prof[z]=(W,sheer,keel)
        for y in range(keel,sheer+2):
            ww=w*min(1,.62+.2*(y-keel)) if y-keel<2 else w
            q=round(ww)
            for x in range(-q,q+1):
                e=abs(x)==q or y==keel
                if e: t.set(cx+x,G+y,z,plank(y) if y<=sheer else None if abs(x)!=q else 'dark_oak_slab[type=bottom]')
                else: t.set(cx+x,G+y,z,None)
        if W>=1:
            for x in range(-W+1,W): t.set(cx+x,G+0,z,'spruce_planks' if z%5 else 'stripped_spruce_wood[axis=x]') if keel<=0 else None
    for s,z,dz in((1,z1,1),(-1,z0,-1)): # curled bow and stern
        c=curve([(cx,G+4,z-dz*1),(cx,G+7,z+dz*1.4),(cx,G+10.5,z+dz*1.6),(cx,G+12.6,z-dz*.2),(cx,G+11.4,z-dz*1.6),(cx,G+10.4,z-dz*.8)],7)
        t.limb(c,[1.0]*14+[.6]*(len(c)-14),'dark_oak_wood[axis=y]')
        t.set(cx,G+11,z-dz*1,'gold_block')
        t.limb([(cx,G+1,z-dz*2),(cx,G+5,z)],[.9,.9],'dark_oak_wood[axis=y]')
    for z in range(z0+4,z1-3,2): # shields and oars
        W,sh,k=prof[z]
        for s in(-1,1):
            col=['blue_concrete','white_concrete','light_blue_concrete'][(z//2)%3]
            t.set(cx+s*(W+1),G+sh,z,col);t.set(cx+s*(W+1),G+sh-1,z,col) if False else None
            if (z//2)%2==0: t.line((cx+s*(W+1),G+sh+1,z),(cx+s*(W+4),G+sh-1,z+1),'spruce_fence',True)
    mz=20;t.box(cx,G+0,mz,cx,G+19,mz,'stripped_spruce_log[axis=y]');t.set(cx,G+20,mz,'gold_block')
    for x in range(-7,8): t.set(cx+x,G+16,mz,'stripped_spruce_log[axis=x]')
    for y in range(5,16): # billowing sail
        v=(y-5)/10
        for x in range(-7,8):
            u=x/7.5;b=2.9*math.sin(math.pi*clamp(v*.92+.06))*(1-u*u*.55)
            z=mz+1+round(b)
            tear=(y<7 and n2(x,y,2,5)>.66)
            if not tear:
                c='blue_wool' if (x+8)//3%2 else 'white_wool'
                if math.hypot(x,y-10.5)<2.6: c='light_blue_wool' if math.hypot(x,y-10.5)>1.5 else 'yellow_wool'
                t.set(cx+x,G+y,z,c)
                z2=mz+1+round(2.9*math.sin(math.pi*clamp((y+1-5)/10*.92+.06))*(1-u*u*.55))
                for zz in range(min(z,z2)+1,max(z,z2)): t.set(cx+x,G+y,zz,c)
    for s in(-1,1):
        for z,h in((z0+3,5),(z1-3,5)): 
            W=prof[z][0]
        t.line((cx+s*7,G+15,mz),(cx+s*3,G+4,mz-4),'iron_chain[axis=y]',True)
    banner(t,cx,G+19,mz-1,'blue',facing='north',pat=(('gradient_up','light_blue'),('snowflake','white') if False else ('flower','white')))
    t.chest(cx-1,G+1,z0+5,'north','kit');t.set(cx+1,G+1,z0+5,'barrel[facing=up]');t.set(cx+2,G+1,z0+6,'barrel[facing=up]');t.set(cx,G+1,z0+3,'lantern');t.set(cx,G+1,z1-6,'lantern');t.set(cx-2,G+1,mz+3,'barrel[facing=south]')
    # ice and snow along the hull
    for (x,z) in list(t.tag['bay']):
        if z in prof:
            d=abs(x-cx)-prof[z][0]
            if 1<=d<=2 and t.get(x,G,z) is None: t.set(x,G,z,random.choice(['packed_ice','snow_block','ice','snow[layers=4]']))
            if d==1 and random.random()<.4 and t.get(x,G+1,z) is None and t.solid(x,G,z): t.set(x,G+1,z,'snow[layers=%d]'%random.randint(2,6))
    for z in range(z0,z1):
        W,sh,k=prof[z]
        for x in(-W,W):
            if random.random()<.45 and t.get(cx+x,G+sh+1,z) and 'slab' in t.get(cx+x,G+sh+1,z): t.set(cx+x,G+sh+1,z,'snow[layers=%d]'%random.randint(2,4))
def pier(t):
    for z in range(5,20):
        for x in(9,10,11):
            t.set(x,G+1,z,'spruce_planks' if z%4 else 'stripped_spruce_wood[axis=x]') if False else t.set(x,G,z,'spruce_planks' if z%4 else 'stripped_spruce_wood[axis=x]')
            clear_above(t,x,z,G+1,G+4)
        if z%4==0:
            for x in(8,12): t.box(x,G-2,z,x,G+1,z,'spruce_log[axis=y]');t.set(x,G+2,z,'lantern' if z%8==0 else 'spruce_fence')
    for x in(12,13): t.set(x,G+0,13,'spruce_planks');t.set(x,G+1,13,'spruce_slab[type=bottom]')
    for z in(9,17): # fish drying rack
        pass
    t.set(9,G+1,18,'barrel[facing=up]');t.set(9,G+1,17,'barrel[facing=up]');t.set(9,G+2,18,'barrel[facing=south]');t.set(10,G+1,18,'lantern')
def spike(t,x,z,h,r,dx,dz):
    if (x,z) not in t.H: return
    y0=G+t.H[x,z]-3
    pal=lambda X,Y,Z:'light_blue_stained_glass' if Y>y0+h*.93+2 else tex(['packed_ice','packed_ice','blue_ice','ice'],2,int(x+z),.3)(X,Y,Z)
    t.limb([(x,y0,z),(x+dx*.5,y0+3+h*.5,z+dz*.5),(x+dx,y0+3+h,z+dz)],[r*1.1,r*.72,.5],pal)
    for k in range(3):
        a=k*2.1+x;t.limb([(x+r*math.cos(a),y0,z+r*math.sin(a)),(x+r*2*math.cos(a),y0+3+h*.38,z+r*2*math.sin(a))],[r*.6,.45],pal)
def spruce(t,x,z,h):
    if (x,z) not in t.H or (x,z) in t.tag['bay'] or pathdist(x,z)<3.6: return
    y0=G+t.H[x,z]
    if not t.solid(x,y0,z) or t.get(x,y0+1,z): return
    t.box(x,y0+1,z,x,y0+h-1,z,'spruce_log[axis=y]')
    for i in range(2,h+2):
        k=h+1-i;r=min(k*.40,4.2)*(1.0 if i%3==2 else .72 if i%3==0 else .5)+.35
        if k==0: t.set(x,y0+i,z,'spruce_leaves[persistent=true]');continue
        for a in range(-5,6):
            for b in range(-5,6):
                d=math.hypot(a,b)+(h2(x+a,z+b,i)-.5)*.7
                if d<=r: t.set(x+a,y0+i-(1 if d>r-.8 and r>1.8 else 0),z+b,'spruce_leaves[persistent=true]',True)
    for a in range(-5,6): # snow on the branches
        for b in range(-5,6):
            y=t.top(x+a,z+b)
            if y and y>y0+1 and 'spruce_leaves' in t.get(x+a,y,z+b) and h2(x+a,z+b,9)<.8: t.set(x+a,y+1,z+b,'snow[layers=%d]'%(1+int(h2(x+a,z+b,3)*3)))
def camp(t):
    """igloo and campfire in the woods"""
    cx,cz=-18,17
    g=G+max(0,t.H.get((cx,cz),0))
    for a in range(-5,9):
        for b in range(-5,6):
            if math.hypot(a,b)<5.4 or (0<a<9 and abs(b)<3):
                if (cx+a,cz+b) in t.H and pathdist(cx+a,cz+b)>3:
                    for y in range(min(g,G+t.H[cx+a,cz+b]),g+1): t.set(cx+a,y,cz+b,'snow_block')
                    clear_above(t,cx+a,cz+b,g+1,g+7);t.H[cx+a,cz+b]=g-G
    for x in range(-4,5):
        for z in range(-4,5):
            for y in range(0,5):
                d=math.sqrt(x*x+z*z+(y*1.1)**2)
                if 3.2<d<=4.3: t.set(cx+x,g+1+y,cz+z,'snow_bricks' if (x+y+z)%4 else 'packed_ice')
                elif d<=3.2: t.set(cx+x,g+1+y,cz+z,None)
    for x in(3,4,5):
        for z in(-1,0,1):
            for y in(1,2,3):
                if z==0 and y<3: t.set(cx+x,g+y,cz+z,None)
                elif x<6: t.set(cx+x,g+y,cz+z,'snow_bricks')
    t.disc(cx,cz,3,g,'light_blue_wool');t.set(cx-2,g+1,cz,'lantern');t.set(cx,g+1,cz-2,'crafting_table');t.chest(cx,g+1,cz+2,'north','kit');t.set(cx-2,g+1,cz+1,'white_carpet')
    fx=cx+9;y=t.top(fx,cz) or G
    if pathdist(fx,cz)>4:
        t.set(fx,y+1,cz,'campfire')
        for a,b,ax in((2,0,'z'),(0,2,'x'),(0,-2,'x')):
            yy=t.top(fx+a,cz+b)
            if yy and yy<G+5 and pathdist(fx+a,cz+b)>3: t.set(fx+a,yy+1,cz+b,f'spruce_log[axis={ax}]')
def edgeice(t):
    rnd=random.Random(8)
    for (x,z),q in list(t.E.items()):
        if q>.88 and q<=1:
            y=G+t.H[x,z]
            while t.get(x,y,z): y-=1
            inbay=(x,z) in t.tag['bay']
            if inbay and q>.9:
                n=int(5+13*n2(x,z,2.2,91))
                for i in range(n):
                    if t.get(x,y-i,z): break
                    t.set(x,y-i,z,'blue_ice' if n2(x,y-i,2,5)>.6 else 'packed_ice' if i<n-3 else 'ice' if i<n-1 else 'light_blue_stained_glass')
            elif rnd.random()<.35:
                n=rnd.randint(1,4)
                if all(t.get(x,y-i,z) is None for i in range(n+1)): tip(t,x,y,z,n,'icicle')
def drift(t):
    """snow drifts for soft transitions"""
    for (x,z),h in t.H.items():
        y=t.top(x,z)
        if y is None or (x,z) in t.tag.get('path',()) : continue
        if t.get(x,y,z)=='snow_block' and t.get(x,y+1,z) is None:
            up=any(t.get(x+a,y+1,z+b) in('snow_block','stone','andesite','packed_ice') for a,b in((1,0),(-1,0),(0,1),(0,-1)))
            v=n2(x,z,3,99)
            if up: t.set(x,y+1,z,'snow[layers=%d]'%(3+int(v*4)))
            elif v>.55: t.set(x,y+1,z,'snow[layers=%d]'%(1+int((v-.55)*7)))
def plaza(t):
    for x in range(-5,6):
        for z in range(4,15):
            r=math.hypot(x,z-9)
            if r<=5.3:
                X,Z=abs(x),abs(z-9);fl=(X==0 or Z==0 or X==Z or (X,Z) in((3,1),(1,3)))
                b='polished_andesite' if r>4.2 else 'sea_lantern' if r==0 else 'light_blue_concrete' if fl else 'blue_concrete'
                t.set(x,G,z,b);clear_above(t,x,z,G+1,G+4)
def lamp(t,x,z):
    y=t.top(x,z)
    if y is None or not t.solid(x,y,z): return
    t.set(x,y+1,z,'stone_bricks');t.set(x,y+2,z,'spruce_fence');t.set(x,y+3,z,'spruce_fence');t.set(x,y+4,z,'sea_lantern');t.set(x,y+5,z,'dark_prismarine_slab[type=bottom]')
    for a,b,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): t.set(x+a,y+4,z+b,f'spruce_trapdoor[facing={f},open=true]',True)
def lamps(t):
    for x,z in((-4,16),(4,16),(-4,23),(4,23),(-10,4),(8,-4),(-24,0),(22,-1),(-28,7),(28,5)): lamp(t,x,z)
    for s in(-1,1):
        x,z=s*4,28;y=t.top(x,z)
        if y is None: y=G
        for i in range(1,7): t.set(x,y+i,z,'stone_brick_wall')
        t.set(x,y+7,z,'sea_lantern')
        for dz,f in((1,'south'),(-1,'north')): banner(t,x,y+6,z+dz,'blue',facing=f,pat=(('gradient_up','light_blue'),('flower','white'),('border','white')))
