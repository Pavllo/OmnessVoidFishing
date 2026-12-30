from lib import *
CX,CZ=0,-17
BANDS=['sandstone','smooth_sandstone','sandstone','yellow_terracotta','sandstone','cut_sandstone','orange_terracotta','terracotta','smooth_sandstone','white_terracotta','yellow_terracotta','orange_terracotta','terracotta','brown_terracotta','terracotta','yellow_terracotta']
def band(x,y,z):
    k=int((G+18-y)+3.2*n2(x,z,9,7)+random.random()*.55)
    return BANDS[k%len(BANDS)]
WALL=tex(['smooth_sandstone','smooth_sandstone','sandstone','cut_sandstone'],2.5,3,.5)
def hf(x,z):
    d=1.6+2.2*math.sin((x*.55+z)*.23+1.5*n2(x,z,12,8))+2.6*n2(x,z,8,9)
    d=max(0,d)*smooth(6,16,math.hypot(x-CX,z-CZ)-6)*(1 if z<0 else .55)
    return d
def under(x,y,z,d,dn,last):
    if last and dn>.45 and random.random()<.25: return 'raw_gold_block'
    if d<=2: return 'sandstone'
    return band(x,y,z)
def surf(x,z,h,sl,q):
    if q>.95 or sl>2: return band(x,G+h,z)
    n=n2(x,z,5,42)
    return 'smooth_sandstone' if n>.83 else 'sandstone' if n>.76 else 'sand'
def build():
    t=T(D,0,1)
    terrain(t,RI,2.3,hf,surf,under,25)
    arch_rock(t)
    river(t,[(-23,-9),(-20,-5),(-16.5,-1),(-15.5,3),(-18,8),(-19,13)],1.2,'water','clay','sandstone')
    oasis(t)
    observatory(t)
    camp(t)
    inner=tex(['smooth_sandstone','cut_sandstone','smooth_sandstone','sandstone','smooth_sandstone'],2.2,17,.6)
    pave=lambda x,y,z:random.choice(['mud_bricks','mud_bricks','packed_mud']) if 1.7<min(abs(math.hypot(x,z-D)-D),abs(x) if z>0 else 99)<9 else inner(x,y,z)
    paths(t,pave,2.7,((0,9,6),))
    footbridge(t,'smooth_sandstone_slab','cut_sandstone','sandstone_wall','lantern')
    plaza(t);lamps(t);hand(t)
    for x,z,h,a,l in((-25,10,9,2.6,2.5),(-12,16,8,.4,2),(-22,20,10,2.0,3),(-14,8.0,7,-.6,1.6),(-25,16,7,3.0,2),(10,23,8,.9,2),(26,8,7,-.2,2),(-9,24,6,1.4,1.5),(15,-26,8,-.9,2),(28,-3,6,.4,1.5)): palm(t,x,round(z),h,a,l)
    scatter(t,30,30,['sand'],['short_dry_grass','short_dry_grass','tall_dry_grass','dead_bush'],5)
    rnd=random.Random(9)
    def cact(x,y,z):
        n=rnd.randint(1,3)
        if all(t.get(x+a,y+i,z+b) is None for i in range(n+1) for a,b in((1,0),(-1,0),(0,1),(0,-1))):
            for i in range(n): t.set(x,y+i,z,'cactus[age=0]')
            if rnd.random()<.6: t.set(x,y+n,z,'cactus_flower')
    scatter(t,9,29,['sand'],[cact],7,lambda x,z:abs(x)>7)
    mine(t,23,-7,-1,('cut_sandstone','stripped_jungle_log[axis=y]','stripped_jungle_log[axis=x]','lantern','sandstone_stairs','sandstone_slab'),1)
    gate(t,23,-7,'cut_sandstone','chiseled_sandstone','smooth_sandstone_slab[type=bottom]')
    seal(t,'water','sandstone')
    t.ores=ores(t,102,RI);t.underlight()
    return t
def footbridge(t,slab,edgeb,wall,lampb):
    R=t.tag['river']
    for (x,z),l in list(R.items()):
        p=pathdist(x,z)
        if p<=3.4:
            e=p>2.5
            t.set(x,G+l+1,z,edgeb if e else slab+'[type=bottom]')
            if e: t.set(x,G+l+2,z,wall)
    for (x,z) in list(t.H):
        if abs(pathdist(x,z)-3)<.55 and (x,z) not in R and any((x+a,z) in R for a in(-1,1,-2,2)):
            g=G+t.H[x,z]
            if t.solid(x,g,z) and g<G+3: t.set(x,g+1,z,edgeb);t.set(x,g+2,z,wall);t.set(x,g+3,z,lampb)
def gate(t,x,z,post,cap,slab):
    g=G+t.H.get((x,z),0)
    for s in(-2,2):
        for y in range(1,5): t.set(x+1,g+y,z+s,post)
        t.set(x+1,g+5,z+s,cap)
    for s in(-1,0,1): t.set(x+1,g+5,z+s,post);t.set(x+1,g+6,z+s,slab)
    t.set(x+1,g+4,z,'lantern[hanging=true]')
def arch_rock(t):
    """natural stone arch and rocks"""
    for pts,r in(([(-30,G-3,-15),(-29,G+6,-15),(-26,G+13,-14),(-21,G+14,-13),(-17.5,G+8,-12),(-17,G-1,-11.5)],[3.6,3.1,2.6,2.4,2.7,3.5]),([(-26,G-1,-20),(-25,G+7,-20.5),(-24.4,G+11,-21)],[3.4,2.5,1.2]),([(24,G-1,12),(24.4,G+3.6,12)],[2.6,1.5]),([(-13,G-1,-9.5),(-12.6,G+3,-9.6)],[1.9,1.1])):
        P=curve(pts,8);R=[lerp(r[min(int(i/8),len(r)-1)],r[min(int(i/8)+1,len(r)-1)],(i%8)/8) for i in range(len(P))]
        t.limb(P,R,band)
    for (x,z) in t.H:
        y=t.top(x,z)
        if y>G+t.H[x,z]+2 and random.random()<.2: t.set(x,y,z,'smooth_sandstone_slab[type=bottom]')
def oasis(t):
    cx,cz=-18.5,13.5
    for (x,z),h in list(t.H.items()):
        d=math.hypot((x-cx)/6.6,(z-cz)/5.2)+(n2(x,z,3,51)-.5)*.35
        if d<1.55 and pathdist(x,z)>3:
            for y in range(G+1,G+8): t.set(x,y,z,None)
            t.H[x,z]=0;t.set(x,G,z,'grass_block' if d<1.4 or random.random()<.5 else 'sand');t.set(x,G-1,z,'dirt')
            if d<1:
                dep=1 if d>.7 else 2 if d>.4 else 3
                for i in range(dep+1): t.set(x,G-i,z,'water')
                t.set(x,G-dep-1,z,'clay' if (x+z)%3 else 'sand');t.set(x,G-dep-2,z,'sandstone')
                t.tag['river'][x,z]=0
            elif random.random()<.5: t.set(x,G+1,z,random.choice(['short_grass','fern','short_grass','oxeye_daisy','orange_tulip','dandelion']))
    for (x,z),l in list(t.tag['river'].items()): # reeds and lily pads
        if t.get(x,G,z)=='water' and z>7:
            r=random.random()
            if r<.10: t.set(x,G+1,z,'lily_pad')
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            if (x+a,z+b) in t.H and t.get(x+a,G,z+b)=='grass_block' and random.random()<.13:
                for i in range(random.randint(2,4)): t.set(x+a,G+1+i,z+b,'sugar_cane')
    # spillway: waterfall into the lower islet
    x,z=-21,17
    P=[(-20,17),(-22,20),(-23.5,24)];river2(t,P,1.0)
def river2(t,P,w,bank='sandstone',bed='clay',rock=None,isl=None,seed=60,top='sand',depth=24):
    pts=curve(P,14);dx,dz=pts[-1][0]-pts[-4][0],pts[-1][1]-pts[-4][1];L=math.hypot(dx,dz);x,z=pts[-1]
    while (round(x),round(z)) in t.H: x+=dx/L*.5;z+=dz/L*.5;pts.append((x,z))
    cells=set();n=len(pts)
    for i,(x,z) in enumerate(pts):
        ww=w if i<n*.6 else .5
        for a in(-1,0,1):
            for b in(-1,0,1):
                k=(round(x)+a,round(z)+b)
                if k in t.H and (math.hypot(k[0]-x,k[1]-z)<=ww or (a==b==0)): cells.add(k)
    last=max(cells,key=lambda c:(c[0]*dx+c[1]*dz))
    main=((1 if dx>0 else -1),0) if abs(dx)>abs(dz) else (0,(1 if dz>0 else -1))
    while (last[0]+main[0],last[1]+main[1]) in t.H: last=(last[0]+main[0],last[1]+main[1]);cells.add(last)
    for x,z in cells:
        for y in range(G,G+9): t.set(x,y,z,None)
        t.set(x,G,z,'water');t.set(x,G-1,z,bed);t.set(x,G-2,z,bank,True);t.tag['river'][x,z]=0
    for x,z in cells:
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            k=(x+a,z+b)
            if k not in t.H:
                if (a,b)!=main or (x,z)!=last: t.set(k[0],G,k[1],bank);t.set(k[0],G-1,k[1],bank)
            elif k not in t.tag['river']:
                if not t.solid(k[0],G,k[1]): t.set(k[0],G,k[1],bank);t.set(k[0],G-1,k[1],bank,True)
    ex,ez=last
    # the outlet follows the main axis
    islet(t,ex+main[0]*2,ez+main[1]*2,G-depth,6.4,8,top,rock or band,seed,3.6,'water')
    t.tag['basin']=(ex+main[0]*2,ez+main[1]*2,G-depth)
def ringpts(cx,cz,r,n,off=0): return [(cx+r*math.cos(off+k*2*math.pi/n),cz+r*math.sin(off+k*2*math.pi/n),off+k*2*math.pi/n) for k in range(n)]
def observatory(t):
    # terrace
    for x in range(-14,15):
        for z in range(-14,15):
            r=math.hypot(x,z)
            if r>13.3: continue
            X,Z=CX+x,CZ+z
            for y in range(G+1,G+45): t.set(X,y,Z,None)
            g=t.H.get((X,Z))
            lo=G-6 if g is None else G
            for y in range(lo,G+5):
                rr=13.3-(y-G)*.22
                if r<=rr: t.set(X,y,Z,'cut_sandstone' if y in(G+1,G+4) else WALL)
            if r<=12.6: t.set(X,G+4,Z,'smooth_sandstone' if (int(r)%3) else 'polished_calcite')
            if g is None: t.H[X,Z]=0;t.E[X,Z]=1
            if 11.7<r<=12.6: t.set(X,G+5,Z,'sandstone_wall')
    for x,z,a in ringpts(CX,CZ,12.2,16,math.pi/16):
        t.set(x,G+5,z,'chiseled_sandstone');t.set(x,G+6,z,'smooth_sandstone_slab[type=bottom]')
    for x,z,a in ringpts(CX,CZ,13,16,0): # niches
        if abs(x)<5 and z>CZ: continue
        for y in(1,2,3): t.set(x,G+y,z,'chiseled_sandstone' if y==3 else 'yellow_terracotta')
        t.set(CX+(x-CX)*1.08,G+2,CZ+(z-CZ)*1.08,'lantern',True) if False else None
    # staircase with railing
    for i in range(1,5):
        z=CZ+16-i+1-1
        for x in range(-3,4):
            for y in range(1,i): t.set(x,G+y,z,'smooth_sandstone')
            for y in range(i+1,i+6): t.set(x,G+y,z,None)
            t.set(x,G+i,z,'smooth_sandstone_stairs[facing=north]')
        for s in(-4,4):
            for y in range(1,i+1): t.set(s,G+y,z,'cut_sandstone')
            t.set(s,G+i+1,z,'smooth_sandstone_slab[type=bottom]' if i<4 else 'chiseled_sandstone')
    for x in range(-3,4):
        for z in(CZ+11,CZ+12,CZ+13):
            for y in range(G+5,G+10): t.set(x,y,z,None)
            t.set(x,G+4,z,'smooth_sandstone')
            for y in range(G,G+4): t.set(x,y,z,'smooth_sandstone',True)
    for s in(-4,4): t.set(s,G+6,CZ+12,'lantern');t.set(s,G+5,CZ+12,'chiseled_sandstone')
    # drum, columns and portico
    for y in range(G+5,G+16):
        for x in range(-9,10):
            for z in range(-9,10):
                r=math.hypot(x,z)
                if 7.6<r<=8.6: t.set(CX+x,y,CZ+z,'cut_sandstone' if y in(G+5,G+15) else WALL)
    for x,z,a in ringpts(CX,CZ,8.4,12,math.pi/12): # windows
        for y in range(G+7,G+13):
            for w in(-.35,.35):
                X=CX+(8.2)*math.cos(a+w*.16);Z=CZ+8.2*math.sin(a+w*.16)
        nx,nz=math.cos(a),math.sin(a);tx,tz=-nz,nx
        for y in range(6,10):
            for w in(-.5,.5):
                if y==9 and False: continue
                for rr in(7.7,8.2): 
                    X,Z=round(CX+rr*nx+w*tx),round(CZ+rr*nz+w*tz)
                    if t.get(X,G+y,Z): t.set(X,G+y,Z,'yellow_stained_glass' if y<9 else 'orange_stained_glass')
    for x,z,a in ringpts(CX,CZ,8.9,12,0): # pilasters above the portico
        for y in range(12,16): t.set(x,G+y,z,'chiseled_sandstone' if y==14 else 'cut_sandstone')
    for x,z,a in ringpts(CX,CZ,8.2,12,0):
        t.set(x,G+13,z,'gold_block')
    for x,z,a in ringpts(CX,CZ,8.2,24,math.pi/24):
        if t.get(x,G+13,z): t.set(x,G+13,z,'orange_stained_glass')
    for x,z,a in ringpts(CX,CZ,11,14,math.pi/14+math.pi/2):
        for y in range(5,10): t.set(x,G+y,z,'cut_sandstone' if y in(5,9) else 'quartz_pillar[axis=y]')
    for x in range(-13,14):
        for z in range(-13,14):
            r=math.hypot(x,z)
            if 10.0<=r<=12.3: t.set(CX+x,G+10,CZ+z,'chiseled_sandstone' if r>11.4 else 'smooth_sandstone')
            if 11.6<=r<=13: t.set(CX+x,G+11,CZ+z,'smooth_sandstone_slab[type=bottom]')
            elif 8.6<r<11.6: t.set(CX+x,G+11,CZ+z,'waxed_cut_copper' if r<10 else 'waxed_cut_copper_slab[type=top]' if r<10.8 else 'waxed_cut_copper_slab[type=bottom]')
            if 9.2<r<=10: t.set(CX+x,G+10,CZ+z,'smooth_sandstone')
    # entrance with a pediment
    for x in range(-2,3):
        for y in range(5,11):
            for z in range(CZ+6,CZ+13):
                if abs(x)<=1 and y<9: t.set(x,G+y,z,None)
                elif abs(x)==2 and z in(CZ+7,CZ+8) and y<10: t.set(x,G+y,z,'cut_sandstone')
    for x in range(-1,2): t.set(x,G+9,CZ+8,'chiseled_sandstone');t.set(x,G+9,CZ+7,'chiseled_sandstone')
    for i in range(5):
        for x in range(-5+i,6-i):
            for z in(CZ+11,CZ+12): t.set(x,G+11+i,z,'smooth_sandstone')
        if i<5:
            for z in(CZ+11,CZ+12,CZ+13): t.set(-6+i,G+11+i,z,'smooth_sandstone_stairs[facing=east]');t.set(6-i,G+11+i,z,'smooth_sandstone_stairs[facing=west]')
    for z in(CZ+11,CZ+12,CZ+13): t.set(0,G+16,z,'smooth_sandstone_slab[type=bottom]');t.set(-1,G+15,z,'smooth_sandstone_stairs[facing=east]');t.set(1,G+15,z,'smooth_sandstone_stairs[facing=west]');t.set(0,G+15,z,'smooth_sandstone')
    t.set(0,G+13,CZ+13,'gold_block');t.set(0,G+12,CZ+13,'gold_block');t.set(-1,G+12,CZ+13,'ochre_froglight[axis=y]');t.set(1,G+12,CZ+13,'ochre_froglight[axis=y]')
    # dome with a slit
    for x in range(-11,12):
        for z in range(-11,12):
            r=math.hypot(x,z)
            if 8.2<r<=10.2: t.set(CX+x,G+16,CZ+z,'gold_block' if (r>9.2 and round(math.degrees(math.atan2(z,x)))%30<8) else 'smooth_sandstone_slab[type=bottom]' if r>9.2 else 'smooth_sandstone')
            for y in range(0,12):
                d=math.sqrt(x*x+z*z+(y*1.0)**2)
                if 8.3<d<=9.4:
                    slit=abs(x)<=2 and (z>-1 and y>2)
                    a=math.degrees(math.atan2(z,x))%30
                    rib=min(a,30-a)*math.pi/180*r<.55 and r>2
                    if slit: v=None
                    elif abs(x)==3 and z>-1 and y>2: v='waxed_oxidized_cut_copper'
                    else: v='gold_block' if rib else tex(['waxed_copper_block','waxed_cut_copper','waxed_cut_copper','waxed_exposed_cut_copper'],3,5,.4)(x,y,z)
                    t.set(CX+x,G+17+y,CZ+z,v)
                elif d<=8.3: t.set(CX+x,G+17+y,CZ+z,None)
    t.set(CX,G+27,CZ-1,'gold_block');t.set(CX,G+28,CZ-1,'lightning_rod[facing=up]')
    # telescope
    v=(0,.72,.69);p0=(0,G+11.5,CZ-4.5)
    at=lambda s:(p0[0],p0[1]+v[1]*s,p0[2]+v[2]*s)
    t.limb([at(0),at(5)],[.8,1.1],'waxed_oxidized_copper');t.limb([at(5),at(12)],[1.5,1.5],'waxed_cut_copper');t.limb([at(12),at(24)],[2.0,2.5],['waxed_copper_block','waxed_cut_copper'])
    for s,r in((5,2.2),(7.5,2.0),(12,2.9),(17.5,2.9),(24.2,3.3)): t.ring3(at(s),v,r,'gold_block')
    for s in(14.5,20.5): t.ring3(at(s),v,2.6,'waxed_oxidized_copper')
    t.limb([at(24.3),at(25)],[2.1,2.1],'sea_lantern');t.limb([at(25.6),at(26)],[2.2,2.2],'light_blue_stained_glass')
    for s in(-2,2): t.limb([(s*1.6,G+5,CZ),(s*.9,G+14.6,CZ-.5)],[.6,.6],'waxed_oxidized_cut_copper')
    # interior
    for x in range(-8,9):
        for z in range(-8,9):
            r=math.hypot(x,z)
            if r<=7.6:
                a=math.atan2(z,x);st=abs(math.sin(4*a))
                t.set(CX+x,G+4,CZ+z,'waxed_cut_copper' if 6<r<7 else 'gold_block' if r<1 else 'yellow_terracotta' if st<.35 and r<6 else 'polished_calcite' if r<6 else 'smooth_sandstone')
    for x,z,a in ringpts(CX,CZ,7,12,math.pi/12):
        if z>CZ+5: continue
        f='north' if math.sin(a)>.7 else 'south' if math.sin(a)<-.7 else 'west' if math.cos(a)>0 else 'east'
        for y in(5,6,7): t.set(x,G+y,z,'bookshelf')
        t.set(x,G+8,z,'smooth_sandstone_slab[type=bottom]')
    t.set(-5,G+5,CZ+3,'cartography_table');t.set(-5,G+5,CZ+2,'lectern[facing=east]');t.set(5,G+5,CZ+3,'crafting_table');t.set(5,G+5,CZ+2,'enchanting_table') if False else t.set(5,G+5,CZ+2,'loom[facing=west]')
    t.chest(3,G+5,CZ-6,'south','kit');t.chest(-3,G+5,CZ-6,'south','kit');t.chest(-6,G+5,CZ-1,'east','kit')
    for x,z in((-4,-3),(4,-3),(-4,4),(4,4)): hang(t,CX+x,G+15,CZ+z,5,'lantern[hanging=true]','waxed_copper_chain[axis=y]')
    # obelisks
    for s in(-1,1):
        x,z=s*11,-4
        g=G+max(0,t.H.get((x,z),0))
        for a in(-1,0,1):
            for b in(-1,0,1): t.set(x+a,g+1,z+b,'cut_sandstone');t.set(x+a,g+2,z+b,'smooth_sandstone_slab[type=bottom]')
        for y in range(2,13): t.set(x,g+y,z,'chiseled_sandstone' if y%4==0 else 'smooth_sandstone')
        for a,b,f in((1,0,'west'),(-1,0,'east'),(0,1,'north'),(0,-1,'south')):
            for y in range(2,6): t.set(x+a,g+y,z+b,'sandstone_wall' if y<5 else f'smooth_sandstone_stairs[facing={f}]')
        t.set(x,g+13,z,'gold_block');t.set(x,g+14,z,'end_rod[facing=up]')
def hand(t):
    """giant stone hand rising from the sand, holding a small sun"""
    cx,cz=18,15
    st=tex(['sandstone','smooth_sandstone','smooth_sandstone','cut_sandstone'],2.4,33,.45)
    for x in range(-9,10): # sand drifted around the wrist
        for z in range(-7,8):
            r=math.hypot(x,z*1.15)/8+(n2(x,z,3,2)-.5)*.3
            if r<1 and (cx+x,cz+z) in t.H and pathdist(cx+x,cz+z)>3:
                g=G+t.H[cx+x,cz+z];hh=int(3.4*(1-r)**.8)
                for y in range(1,hh+1): t.set(cx+x,g+y,cz+z,'sand')
    t.limb([(cx,G-1,cz),(cx,G+7,cz)],[3.3,2.9],st)
    for y in(4,5): t.ring3((cx,G+y,cz),(0,1,0),3.6,lambda x,y,z:'lapis_block' if (x+z)%3==0 and y==G+5 else 'gold_block',.5,2.4)
    # palm: slightly hollow
    for x in range(-5,6):
        for y in range(7,17):
            w=5.4-max(0,(11-y))*.75
            if abs(x)>w: continue
            for z in(-1,0,1):
                if z==1 and abs(x)<=3 and 9<=y<=14: continue
                if z==-1 and (abs(x)>w-1 or y>15): continue
                t.set(cx+x,G+y,cz+z,st)
    # four spread fingers, bent towards the sun
    for x0,L,dx in((-5,7,-1),(-2,10,0),(1,9.0,0),(4,7,1)):
        for i in range(int(L)):
            u=i/L;off=round(3.4*max(0,u-.35)**1.4*1.5);sp=round(dx*u*1.6)
            for a in(0,1):
                for b in(0,1): t.set(cx+x0+a+sp,G+17+i,cz+b+off,'chiseled_sandstone' if i in(int(L*.45),) else st)
            if i==int(L)-1:
                for a in(0,1): t.set(cx+x0+a+sp,G+17+i,cz+1+off,'smooth_quartz')
    for i in(1,2): 
        for a in(0,1,): 
            for b in(0,1): t.set(cx+1+a,G+17+i,cz+b,'gold_block')
    P=curve([(cx+4.6,G+9,cz),(cx+7.6,G+11,cz+.8),(cx+9.4,G+14,cz+2),(cx+9.2,G+17.4,cz+3.4)],6)
    t.limb(P,[1.6]*7+[1.3]*6+[1.05]*6,st)
    sx,sy,sz=cx,G+19,cz+9 # sun with rings
    t.ball(sx,round(sy),round(sz),1.8,['ochre_froglight[axis=y]','ochre_froglight[axis=x]','shroomlight'])
    for k in range(80):
        a=k*math.pi/40
        t.set(sx+3.6*math.cos(a),sy+3.6*math.sin(a)*.5,round(sz)+3.6*math.sin(a)*.87,'gold_block')
        t.set(sx+4.6*math.cos(a)*.78,sy+4.6*math.sin(a),round(sz)+4.6*math.cos(a)*.62,'waxed_copper_block' if k%10 else 'waxed_oxidized_copper',True)
def camp(t):
    """caravan camp"""
    for cx,cz,w,cols in((19,-15,3,('yellow_wool','white_wool')),(25,-13,2,('orange_wool','white_wool')),(20,-23,3,('white_wool','yellow_wool'))):
        g=G+max([t.H.get((cx+a,cz+b),0) for a in range(-w,w+1) for b in range(-w,w+1)]+[0])
        for a in range(-w-1,w+2):
            for b in range(-w-1,w+2):
                if (cx+a,cz+b) not in t.H: continue
                for y in range(G+t.H[cx+a,cz+b],g+1): t.set(cx+a,y,cz+b,'sand' if max(abs(a),abs(b))>w else 'smooth_sandstone')
                clear_above(t,cx+a,cz+b,g+1,g+9)
                if max(abs(a),abs(b))<w: t.set(cx+a,g+1,cz+b,['yellow_carpet','orange_carpet','white_carpet'][(abs(a)+abs(b))%3])
        for a in range(-w-1,w+2):
            for b in range(-w-1,w+2):
                m=max(abs(a),abs(b));c=cols[(abs(a) if abs(a)>=abs(b) else abs(b))%2] if False else cols[(a+b)%2 if m>w else (a if abs(b)>=abs(a) else b)%2]
                y=g+4+(w+1-m)*(1.0 if m<w else .6)
                if m==w+1: t.set(cx+a,g+4,cz+b,'%s_slab[type=top]'%'smooth_sandstone' if False else c) if (a+b)%2==0 else t.set(cx+a,g+4,cz+b,c)
                else: t.set(cx+a,int(y),cz+b,c)
                if m==w and not(b==w and abs(a)<w) : 
                    for yy in(1,2,3): t.set(cx+a,g+yy,cz+b,c)
                if abs(a)==w+1 and abs(b)==w+1:
                    for yy in(1,2,3): t.set(cx+a,g+yy,cz+b,'birch_fence')
        for y in range(1,4+w+2): t.set(cx,g+y,cz,'stripped_jungle_log[axis=y]' if y<4+w else 'birch_fence')
        banner(t,cx,g+6+w,cz,'yellow',rot=0,pat=(('gradient_up','orange'),('circle','white')))
        t.set(cx+w-1,g+1,cz-w+1,'barrel[facing=up]');t.set(cx-w+1,g+1,cz-w+1,'decorated_pot[facing=south]');t.set(cx-1,g+3,cz,'lantern') if False else t.set(cx+1,g+1,cz,'lantern')
    t.chest(18,t.top(18,-17)+1 if False else G+1+max([t.H.get((19+a,-15+b),0) for a in range(-3,4) for b in range(-3,4)]),-17,'south','kit')
    x,z=22,-18;y=t.top(x,z)
    if y: 
        t.set(x,y+1,z,'campfire')
        for a,b in((2,0),(-2,0),(0,2)): 
            yy=t.top(x+a,z+b)
            if yy: t.set(x+a,yy+1,z+b,'stripped_jungle_log[axis=x]' if b else 'stripped_jungle_log[axis=z]')
def palm(t,x,z,h,ang,lean):
    if (x,z) not in t.H or (x,z) in t.tag['river']: return
    y0=G+t.H[x,z]
    if not t.solid(x,y0,z): return
    dx,dz=math.cos(ang)*lean,math.sin(ang)*lean
    P=curve([(x,y0,z),(x+dx*.15,y0+h*.4,z+dz*.15),(x+dx*.55,y0+h*.75,z+dz*.55),(x+dx,y0+h,z+dz)],8)
    for u,v in zip(P,P[1:]): t.line(u,v,'jungle_wood[axis=y]' if (round(u[1])%3) else 'stripped_jungle_wood[axis=y]')
    for a,b in((1,0),(-1,0),(0,1),(0,-1)): t.set(x+a,y0+1,z+b,'jungle_slab[type=bottom]',True)
    X,Y,Z=round(x+dx),round(y0+h),round(z+dz);L='jungle_leaves[persistent=true]'
    n=9;s=h2(x,z)*6
    for k in range(n):
        a=s+k*2*math.pi/n;ln=5 if k%2 else 4.4
        prev=(X,Y+1,Z)
        for i in range(1,11):
            u=i/10;r=ln*u;y=Y+1+1.5*math.sin(u*2.0)*1.0-3.4*u**2.4
            c=(X+r*math.cos(a),y+.4,Z+r*math.sin(a));t.line(prev,c,L,True);prev=c
            if u<.62: t.set(X+r*math.cos(a)-.7*math.sin(a),y+.4,Z+r*math.sin(a)+.7*math.cos(a),L,True)
    t.set(X,Y+1,Z,L);t.set(X,Y+2,Z,L)
    for a,b,f in((1,0,'west'),(-1,0,'east'),(0,1,'north'),(0,-1,'south')):
        if t.get(X,Y-1,Z) and 'jungle_wood' in t.get(X,Y-1,Z): t.set(X+a,Y-1,Z+b,'brown_terracotta' if (a+b+k)%2 else L,True)
def plaza(t):
    for x in range(-5,6):
        for z in range(4,15):
            r=math.hypot(x,z-9)
            if r<=5.3:
                a=math.atan2(z-9,x);ray=abs(math.sin(4*a))<.38
                b='cut_sandstone'
                if 4.2<r: b='chiseled_sandstone'
                elif r>1.5: b='yellow_concrete' if ray else 'smooth_sandstone'
                elif r>0: b='gold_block'
                else: b='ochre_froglight[axis=y]'
                t.set(x,G,z,b);clear_above(t,x,z,G+1,G+4)
def lamp(t,x,z):
    y=t.top(x,z)
    if y is None or not t.solid(x,y,z): return
    t.set(x,y+1,z,'cut_sandstone');t.set(x,y+2,z,'sandstone_wall');t.set(x,y+3,z,'sandstone_wall');t.set(x,y+4,z,'ochre_froglight[axis=y]');t.set(x,y+5,z,'smooth_sandstone_slab[type=bottom]')
    for a,b,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): t.set(x+a,y+4,z+b,f'birch_trapdoor[facing={f},open=true]',True)
def lamps(t):
    for x,z in((-4,16),(4,16),(-4,23),(4,23),(-10,4),(10,4),(-24,0),(22,-1),(-28,7),(28,7)): lamp(t,x,z)
    for s in(-1,1):
        x,z=s*4,28;y=t.top(x,z)
        if y is None: y=G
        for i in range(1,7): t.set(x,y+i,z,'sandstone_wall')
        t.set(x,y+7,z,'gold_block')
        for dz,f in((1,'south'),(-1,'north')): banner(t,x,y+6,z+dz,'yellow',facing=f,pat=(('gradient_up','orange'),('circle','white'),('border','orange')))
