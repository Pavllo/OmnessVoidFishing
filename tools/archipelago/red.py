from lib import *
VX,VZ=0,-17
ROCK=tex(['blackstone','basalt[axis=y]','smooth_basalt','deepslate','cobbled_deepslate'],3.2,11,.35)
CONE=lambda x,y,z: grady(['cobbled_deepslate','deepslate','blackstone','smooth_basalt','basalt[axis=y]','smooth_basalt','red_nether_bricks'],G,G+36,3,12,.2)(x,y,z)
def cone_h(x,z):
    dx,dz=x-VX,z-VZ;a=math.atan2(dz,dx);r=math.hypot(dx,dz)
    r*=1+.10*math.sin(6*a+1)+.06*math.sin(13*a+2)+(n2(x,z,3,21)-.5)*.22
    if r>17.5: return 0
    if r<5.4: return 25
    return 37*clamp((17.5-r)/11.6)**1.32
def hf(x,z):
    h=cone_h(x,z)
    h=max(h, 3.4*n2(x,z,9,31)*smooth(12,24,abs(x))+ (2 if z<-4 else 0)*smooth(8,14,abs(x)))
    return h
def under(x,y,z,d,dn,last):
    if last and dn>.35: return 'magma_block'
    if dn>.8: return tex(['magma_block','smooth_basalt','cinnabar','basalt[axis=y]'],2,5)(x,y,z)
    return grady(['blackstone','cobbled_deepslate','deepslate','basalt[axis=y]','smooth_basalt','cinnabar'],G,G-40,4,13,.25)(x,y,z)
def surf(x,z,h,sl,q):
    if h>1 or sl>1: return CONE(x,G+h,z)
    if q>.93: return ROCK(x,G+h,z)
    n=n2(x,z,6,41)
    if n>.66 and z>3: return 'crimson_nylium'
    return tex(['cobbled_deepslate','blackstone','basalt[axis=y]','smooth_basalt','gravel','blackstone'],4,14,.35)(x,G,z)

def build():
    t=T(0,-D,0)
    terrain(t,RI,1,hf,surf,under,26)
    # ---- crater ----
    for x in range(-8,9):
        for z in range(-8,9):
            r=math.hypot(x,z)
            if r<5.2: 
                for y in range(G+25,G+45): t.set(VX+x,y,VZ+z,None)
                t.set(VX+x,G+25,VZ+z,'lava');t.set(VX+x,G+24,VZ+z,'lava');t.set(VX+x,G+23,VZ+z,'magma_block')
    for x in range(-7,8): # the rim holds the lava
        for z in range(-7,8):
            r=math.hypot(x,z)
            if 5.2<=r<6.5:
                for y in range(G+20,G+27): 
                    if not t.solid(VX+x,y,VZ+z): t.set(VX+x,y,VZ+z,['blackstone','magma_block','smooth_basalt'])
    # ---- two lava rivers ----
    for s in(-1,1):
        river(t,[(VX+s*4.4,VZ+2.4),(VX+s*7,VZ+4.5),(VX+s*9.5,VZ+7),(VX+s*13,VZ+10),(s*15,-3),(s*16,2),(s*19,7),(s*22,11),(s*24,17),(s*24.5,23)],1.15,'lava','magma_block',ROCK)
    lavafalls(t)
    # ---- glowing cracks ----
    rnd=random.Random(3)
    for k in range(13):
        a=rnd.random()*6.283
        for i in range(70):
            r=5.6+i*.2;a+=rnd.uniform(-.06,.06)
            x,z=round(VX+r*math.cos(a)),round(VZ+r*math.sin(a))
            if (x,z) not in t.H or (x,z) in t.tag['river']: continue
            g=t.top(x,z)
            if g and t.solid(x,g,z) and g>G+2:
                t.set(x,g,z,'shroomlight' if rnd.random()<.22 else 'magma_block')
                if rnd.random()<.4: t.set(x,g-1,z,'magma_block')
    columns(t);hall(t);mask(t);workshop(t);ribs(t)
    # footbridges over the lava on the ring path
    pave=tex(['polished_blackstone_bricks','polished_blackstone_bricks','cracked_polished_blackstone_bricks','blackstone','polished_blackstone','gilded_blackstone'],2.4,17,.6)
    paths(t,pave,2.7,((0,9,6),))
    for s in(-1,1):
        for (x,z),l in list(t.tag['river'].items()):
            if x*s>0 and pathdist(x,z)<=3.4:
                e=pathdist(x,z)>2.5
                t.set(x,G+l+1,z,'polished_blackstone_brick_slab[type=bottom]' if not e else 'polished_blackstone_bricks')
                if e: t.set(x,G+l+2,z,'polished_blackstone_brick_wall')
        for (x,z) in list(t.H):
            if x*s>0 and abs(pathdist(x,z)-3)<.55 and (x,z) not in t.tag['river'] and any((x+a,z) in t.tag['river'] for a in(-1,1,-2,2)):
                g=t.top(x,z)
                if g and g<G+3 and t.solid(x,g,z): t.set(x,g+1,z,'polished_blackstone_bricks');t.set(x,g+2,z,'polished_blackstone_brick_wall');t.set(x,g+3,z,'lantern')
    plaza(t)
    lamps(t);trees(t)
    scatter(t,46,30,['crimson_nylium'],['crimson_roots','crimson_roots','crimson_fungus','red_shrub'],5)
    scatter(t,16,29,['gravel','smooth_basalt','blackstone','cobbled_deepslate'],['dead_bush'],6,lambda x,z:z>0 and abs(x)>4)
    mine(t,23,-7,-1,('cobbled_deepslate','crimson_stem[axis=y]','stripped_crimson_stem[axis=x]','lantern','polished_blackstone_brick_stairs','polished_blackstone_brick_slab'),1)
    minegate(t,23,-7)
    seal(t,'lava',ROCK)
    t.ores=ores(t,101,RI);t.underlight(6,10)
    return t
def lavafalls(t):
    for s in(-1,1):
        cells=[k for k in t.tag['river'] if k[0]*s>0 and k[1]>14]
        out=max(cells,key=lambda k:k[1]*1.0+abs(k[0])*.35)
        x,z=out;l=t.tag['river'][out]
        # outlet over the edge
        dz=1
        while (x,z+dz) in t.H and dz<9:
            for w in(-1,1):
                if (x+w,z+dz) in t.H and not t.solid(x+w,G+l,z+dz): t.set(x+w,G+l,z+dz,ROCK)
            clear_above(t,x,z+dz,G+l+1,G+l+6);t.set(x,G+l,z+dz,'lava');t.set(x,G+l-1,z+dz,'magma_block');t.tag['river'][x,z+dz]=l;dz+=1
        t.tag['fall%d'%s]=(x,z+dz)
        islet(t,x,z+dz+1,G-23,6,8,ROCK,tex(['blackstone','basalt[axis=y]','magma_block','smooth_basalt'],2,7),50+s,3.2,'lava')
def columns(t):
    """basalt columns in hexagonal cells"""
    regs=[(-23,-13,8.5,13),(20,-18,7,15),(-22,16,6,7),(-28,-2,4,5)]
    seeds=[]
    for i in range(-18,19):
        for j in range(-18,19):
            seeds.append((i*2.1+(j%2)*1.05+(h2(i,j,61)-.5)*.9,j*1.85+(h2(i,j,62)-.5)*.9,h2(i,j,63)))
    for (x,z),h in list(t.H.items()):
        if (x,z) in t.tag['river'] or any((x+a,z+b) in t.tag['river'] for a in(-1,0,1) for b in(-1,0,1)): continue
        for cx,cz,r,hm in regs:
            d=math.hypot(x-cx,z-cz)
            if d<r and pathdist(x,z)>4.2:
                sx,sz,v=min(seeds,key=lambda s:(s[0]-x)**2+(s[1]-z)**2)
                dd=math.hypot(sx-cx,sz-cz)/r
                hh=int(hm*max(0,1-dd**1.6)*(.45+.75*v))
                if hh<1: continue
                b=['basalt[axis=y]','polished_basalt[axis=y]','smooth_basalt'][int(v*2.99)]
                for y in range(G+h,G+h+hh): t.set(x,y,z,b)
                t.set(x,G+h+hh,z,'magma_block' if v>.93 else 'polished_basalt[axis=y]' if v>.35 else 'smooth_basalt')
def hall(t):
    """forge inside the volcano"""
    cx,cz=0,-17
    pol=tex(['polished_blackstone_bricks','polished_blackstone_bricks','cracked_polished_blackstone_bricks','polished_blackstone'],2,71,.6)
    for x in range(-11,12):
        for z in range(-11,12):
            r=math.hypot(x,z)
            if r>10.4: continue
            top=int(10*math.sqrt(max(0,1-(r/9.4)**2.4))) if r<9.4 else 0
            for y in range(1,top+1): t.set(cx+x,G+y,cz+z,None)
            if r<9.4:
                t.set(cx+x,G+top+1,cz+z,pol);
                ring=int(r)%4==3
                t.set(cx+x,G,cz+z,'red_nether_bricks' if ring else 'polished_deepslate' if (x+z)%2 else 'polished_blackstone')
            else:
                for y in range(0,4): t.set(cx+x,G+y,cz+z,pol)
    for x in range(-11,12): # wall shell
        for z in range(-11,12):
            for y in range(1,12):
                r=math.hypot(x,z)
                if r<11 and t.get(cx+x,G+y,cz+z) and any(t.get(cx+x+a,G+y+b,cz+z+c) is None for a,b,c in((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,-1,0))): t.set(cx+x,G+y,cz+z,pol)
    for k in range(8): # pillars
        a=k*math.pi/4+math.pi/8;x,z=round(cx+7.4*math.cos(a)),round(cz+7.4*math.sin(a))
        for y in range(1,8): t.set(x,G+y,z,'chiseled_polished_blackstone' if y in(1,6) else 'polished_basalt[axis=y]',keep=False)
        t.set(x,G+5,z,'shroomlight')
    # column of lava from the ceiling into the basin
    for x in range(-2,3):
        for z in range(-2,3):
            m=max(abs(x),abs(z))
            if m==2: t.set(x,G+1,cz+z,'polished_blackstone_brick_wall' if (abs(x)==2 and abs(z)==2) else 'red_nether_brick_slab[type=bottom]'); t.set(x,G,cz+z,'red_nether_bricks')
            else: t.set(x,G,cz+z,'lava');t.set(x,G-1,cz+z,'magma_block')
    for y in range(1,14):
        if t.get(0,G+y,cz): 
            t.set(0,G+y,cz,'lava');t.set(0,G+y+1,cz,'magma_block')
            for a,b in((1,0),(-1,0),(0,1),(0,-1)): t.set(a,G+y,cz+b,'chiseled_polished_blackstone')
            break
    for s in(-1,1):
        for i,z in enumerate((-20,-18,-16,-14)):
            t.set(s*8,G+1,z,f'blast_furnace[facing={"west" if s>0 else "east"},lit={"true" if i%2 else "false"}]');t.set(s*8,G+2,z,'polished_blackstone_brick_slab[type=bottom]' if i%2 else 'iron_trapdoor[half=bottom,open=false]')
    t.set(-4,G+1,-22,'anvil[facing=east]');t.set(4,G+1,-22,'smithing_table');t.set(-2,G+1,-24,'crafting_table');t.set(2,G+1,-24,'grindstone[face=floor,facing=south]')
    t.set(5,G+1,-21,'barrel[facing=up]');t.set(5,G+2,-21,'barrel[facing=south]');t.set(6,G+1,-21,'barrel[facing=west]');t.set(-5,G+1,-21,'lava_cauldron')
    t.chest(0,G+1,-25,'south','kit');t.chest(1,G+1,-24,'south','kit')
    for x,z in((-4,-13),(4,-13),(-4,-21),(4,-21),(0,-12),(0,-22)):
        y=G+11
        while y>G+4 and t.get(x,y,z) is not None: y-=1
        if y>G+4: hang(t,x,y,z,2)
def mask(t):
    """horned red mask: the forge is entered through the jaw"""
    red=tex(['polished_cinnabar','cinnabar_bricks','cinnabar_bricks','polished_cinnabar','red_nether_bricks'],2.6,81,.25)
    def face(x,y,z):
        if z<-8 or y>G+20: return ROCK(x,y,z)
        ax=abs(x)
        if abs(ax-8.5)<.6 and G+3<y<G+9 or (abs(ax-10.5)<.6 and y<G+8): return 'polished_blackstone_bricks'
        return red(x,y,z)
    dark=tex(['blackstone','polished_blackstone_bricks','polished_blackstone'],2,82)
    def head(x,y,z):
        if math.hypot(x,z+17)<10.3 and y<G+12: return 9      # do not fill the forge
        a=math.sqrt((x/11.5)**2+((y-G-10)/12)**2+((z+9)/6.6)**2)-1
        jaw=math.sqrt((x/9.5)**2+((y-G-2)/7)**2+((z+8)/6.6)**2)-1
        cheek=math.dist((abs(x),y,z),(8,G+7,-5.4))-3.2
        return min(a,jaw,cheek)
    t.sculpt((-14,G,-15),(14,G+23,1),head,face)
    for s in(-1,1):
        # eyebrows with a gold edge
        t.limb([(s*1.5,G+11.6,-1.6),(s*5,G+13.6,-1.2),(s*10.4,G+18,-4)],[1.3,1.9,1.2],dark)
        t.line((s*2,G+13,-1),(s*5.5,G+15.5,-1.6),'gold_block');t.line((s*5.5,G+15.5,-2),(s*10,G+19.4,-4.6),'gold_block')
        # eyes
        for x in range(2,9):
            lo=8.6+(x-2)*.36;up=10.2+(x-2)*.52
            for y in range(7,15):
                if lo-.3<=y<=up+.3 and not(x in(2,8) and y!=round((lo+up)/2)):
                    for z in range(1,-4,-1): t.set(s*x,G+y,z,None)
                    pupil=x==5 and abs(y-(lo+up)/2)<1.2
                    t.set(s*x,G+y,-3,'red_stained_glass' if pupil else 'yellow_stained_glass' if x<5 else 'orange_stained_glass');t.set(s*x,G+y,-4,'shroomlight')
        # lower tusks
        t.limb(curve([(s*6.2,G+.6,-.6),(s*7.6,G+3,1.2),(s*8,G+6,1.7),(s*7.1,G+8.6,1.2)],8),[1.35]*8+[1.05]*8+[.7]*9,lambda x,y,z:'bone_block[axis=y]' if y<G+6 else 'quartz_block')
        # large horns
        ctrl=[(s*8,G+18,-8),(s*13,G+20.5,-8.5),(s*18,G+25,-7.5),(s*20,G+32,-5),(s*17.4,G+38.5,-2.6),(s*13,G+42,-1.2)]
        P=curve(ctrl,14);N=len(P);R=[lerp(3.3,.6,(i/(N-1))**.85) for i in range(N)]
        hornpal=grady(['blackstone','polished_basalt[axis=y]','polished_basalt[axis=y]','dripstone_block','packed_mud','bone_block[axis=y]','bone_block[axis=y]','quartz_block'],G+19,G+41,2,83,.05,.05)
        t.limb(P,R,hornpal)
        for i in(10,24,38):
            t.limb([P[i],P[i+1]],[R[i]+.5]*2,lambda x,y,z:'gold_block' if (x+y+z)%4==0 else 'polished_blackstone_bricks')
    # nose
    t.limb([(0,G+13,-2),(0,G+10,-.8),(0,G+8.2,.6)],[1.2,1.5,2.0],red)
    for s in(-1,1): t.set(s,G+7,2,'magma_block');t.limb([(s*2,G+8,.4),(s*2,G+8,.4)],[1.1,1.1],red)
    # forehead: glowing stone set in gold
    for x in range(-2,3):
        for y in range(15,20):
            d=abs(x)+abs(y-17)
            z=next((z for z in range(2,-9,-1) if t.get(x,G+y,z)),-4)
            if d<=2: t.set(x,G+y,z+(1 if d<2 else 0),'gold_block' if d==2 else 'shroomlight' if d==0 else 'magma_block')
    # crown of spikes
    for i,x in enumerate(range(-8,9,2)):
        y=t.top(x,-9) or G+20
        h=2+int(3*(1-abs(x)/9))+(i%2)
        for k in range(h): t.set(x,y+1+k,-9,'polished_basalt[axis=y]' if k<h-1 else 'polished_blackstone_brick_wall')
    # mouth = passage
    arch=lambda x:1+5.3*math.sqrt(max(0,1-(x/4.6)**2))
    for z in range(-12,4):
        for x in range(-4,5):
            for y in range(1,int(arch(x))+1): t.set(x,G+y,z,None)
            t.set(x,G,z,'red_nether_bricks' if abs(x)<=1 else 'polished_blackstone_bricks')
    for z in range(-12,-3):
        for x in range(-6,7):
            for y in range(1,8):
                if t.get(x,G+y,z) and any(t.get(x+a,G+y+b,z) is None for a,b in((1,0),(-1,0),(0,-1))): t.set(x,G+y,z,'red_nether_bricks' if z%3==0 else 'polished_blackstone_bricks')
    for x in range(-4,5): # lip and teeth
        y=int(arch(x))+1
        z=next((z for z in range(3,-9,-1) if t.get(x,G+y,z)),-2)
        t.set(x,G+y,z,'polished_blackstone_bricks')
        if abs(x)==3: t.set(x,G+y-1,z,'bone_block[axis=y]');t.set(x,G+y-2,z,'bone_block[axis=y]');tip(t,x,G+y-3,z,1)
        elif abs(x)==1: t.set(x,G+y-1,z,'bone_block[axis=y]');tip(t,x,G+y-2,z,1)
    for z in(-5,-9): hang(t,0,G+6,z,1)
    for s in(-1,1): # pillars at the entrance
        for y in range(1,6): t.set(s*11,G+y,1,'polished_blackstone_brick_wall' if y>1 else 'chiseled_polished_blackstone')
        t.set(s*11,G+6,1,'shroomlight');t.set(s*11,G+7,1,'polished_blackstone_brick_slab[type=bottom]')
        for a,b,f in((1,0,'east'),(-1,0,'west'),(0,1,'south')): t.set(s*11+a,G+6,1+b,f'crimson_trapdoor[facing={f},open=true]')
        banner(t,s*11,G+5,2,'red',facing='south',pat=(('gradient_up','black'),('rhombus','orange'),('border','black')))
def workshop(t):
    """weapon workshop, front left"""
    x0,x1,z0,z1=-18,-9,11,18
    fl=tex(['polished_blackstone_bricks','polished_deepslate','deepslate_tiles'],2,91,.5)
    for x in range(x0-1,x1+2):
        for z in range(z0-1,z1+2):
            if (x,z) in t.H:
                for y in range(1,12): t.set(x,G+y,z,None)
                t.set(x,G,z,fl)
    for x in(x0,x1):
        for z in(z0,(z0+z1)//2+1,z1):
            for y in range(1,5): t.set(x,G+y,z,'crimson_stem[axis=y]')
            t.set(x,G+1,z,'polished_blackstone_bricks')
    for z in range(z0,z1+1): 
        for x in(x0,x1): t.set(x,G+5,z,'stripped_crimson_stem[axis=z]')
    for x in range(x0,x1+1):
        for z in(z0,z1): t.set(x,G+5,z,'stripped_crimson_stem[axis=x]')
    # curved roof: steeper towards the ridge
    prof=[(0,0),(1,0),(2,1),(3,2),(4,4),(5,6)]
    for x in range(x0-2,x1+3):
        for z in range(z0-2,z1+3):
            d=min(x-(x0-2),(x1+2)-x,z-(z0-2),(z1+2)-z)
            y=[5,5,6,7,9,10][min(d,5)]
            corner=min(x-(x0-2),(x1+2)-x)+min(z-(z0-2),(z1+2)-z)
            if d==0:
                f='east' if x==x0-2 else 'west' if x==x1+2 else 'south' if z==z0-2 else 'north'
                t.set(x,G+y+(1 if corner<=1 else 0),z,'red_nether_brick_slab[type=%s]'%('bottom' if corner<=1 else 'top'))
            elif d<=5:
                dx0,dx1,dz0,dz1=x-(x0-2),(x1+2)-x,z-(z0-2),(z1+2)-z
                f='east' if d==dx0 else 'west' if d==dx1 else 'south' if d==dz0 else 'north'
                t.set(x,G+y,z,f'red_nether_brick_stairs[facing={f}]')
                if y>6: t.set(x,G+y-1,z,'red_nether_bricks')
    for x in range(x0+3,x1-2): t.set(x,G+11,(z0+z1)//2,'polished_blackstone_brick_slab[type=bottom]');t.set(x,G+11,(z0+z1)//2+1,'polished_blackstone_brick_slab[type=bottom]')
    mz=(z0+z1)//2
    for x in(x0+2,x1-2): hang(t,x,G+8,mz,2)
    t.set(x0+1,G+1,z0+1,'smithing_table');t.set(x0+2,G+1,z0+1,'anvil[facing=north]');t.set(x0+3,G+1,z0+1,'grindstone[face=floor,facing=south]')
    t.set(x0+1,G+1,mz,'lava_cauldron');t.set(x0+1,G+1,mz+1,'blast_furnace[facing=east,lit=true]');t.set(x0+1,G+2,mz+1,'blast_furnace[facing=east]')
    for y in range(3,11): t.set(x0+1,G+y,mz+1,'polished_blackstone_brick_wall')
    t.set(x0+1,G+11,mz+1,'polished_blackstone_bricks');t.set(x0+1,G+12,mz+1,'campfire[signal_fire=false]')
    t.set(x1-1,G+1,z0+1,'barrel[facing=up]');t.set(x1-1,G+2,z0+1,'barrel[facing=south]');t.set(x1-2,G+1,z0+1,'barrel[facing=south]');t.chest(x1-1,G+1,mz,'west','kit')
    t.set(x1-4,G+1,mz,'raw_iron_block');t.set(x1-4,G+1,mz+1,'coal_block');t.set(x1-5,G+1,mz+1,'raw_iron_block');t.set(x1-4,G+2,mz+1,'raw_iron_block')
    for x,z in((x0-1,z0+2),(x0-1,z1-1)): t.set(x,G+1,z,'crimson_fence');t.set(x,G+2,z,'crimson_fence');t.set(x,G+3,z,'lantern')
def ribs(t):
    """ancient skeleton, front right; players can walk through the ribs"""
    cx=12
    sp=curve([(cx,G+5.5,9),(cx,G+8.4,13),(cx,G+8.6,18),(cx+.6,G+6.5,23),(cx+2.6,G+2.6,27),(cx+4,G,29)],10)
    t.limb(sp,[1.0]*30+[.75]*(len(sp)-30),'bone_block[axis=z]')
    for z,w,h in((11,4.6,7),(14,5.6,8.4),(17,5.8,8.7),(20,5.2,7.9),(23,4.2,6.4)):
        t.set(cx,G+h+1.6,z,'quartz_slab[type=bottom]');t.set(cx,G+h+1,z,'bone_block[axis=y]')
        for s in(-1,1):
            c=curve([(cx,G+h,z),(cx+s*w*.7,G+h-.6,z),(cx+s*w,G+h*.5,z),(cx+s*w*.8,G+1,z),(cx+s*w*.62,G,z)],8)
            for u,v in zip(c,c[1:]):
                x,y=round(u[0]),round(u[1])
                if (x,z) in t.tag['river']: continue
                t.line((u[0],u[1],z),(v[0],v[1],z),'bone_block[axis=y]' if y<G+h-1 else 'bone_block[axis=x]')
    # skull facing the path
    def sk(x,y,z):
        X=x-cx
        return min(math.sqrt((X/3.4)**2+((y-G-3.6)/3)**2+((z-8.2)/3)**2)-1,math.sqrt((X/2.2)**2+((y-G-1.8)/1.9)**2+((z-5.6)/2.6)**2)-1)
    t.sculpt((8,G+1,3),(16,G+7,12),sk,['bone_block[axis=x]','bone_block[axis=y]','bone_block[axis=z]'])
    for s in(-1,1):
        for x in(1,2):
            for y in(4,5): t.set(cx+s*x,G+y,5,None);t.set(cx+s*x,G+y,6,'black_concrete' if y==4 or x==2 else 'magma_block')
        t.limb(curve([(cx+s*3,G+5,8.5),(cx+s*5.2,G+6,8.5),(cx+s*6,G+8.6,7.2)],6),[1.0]*6+[.7]*7,lambda x,y,z:'bone_block[axis=y]' if y<G+7 else 'quartz_block')
    t.set(cx-1,G+2,3,'black_concrete');t.set(cx+1,G+2,3,'black_concrete')
    for x in range(-2,3): t.set(cx+x,G+1,3,'quartz_slab[type=bottom]',True)
def crimson(t,x,z,h,r,seed):
    """winding tree with several flat crowns"""
    y0=G+t.H.get((x,z),0);rnd=random.Random(seed)
    bx,bz=rnd.uniform(-2.2,2.2),rnd.uniform(-2.2,2.2)
    P=curve([(x,y0,z),(x-bx*.35,y0+h*.35,z-bz*.35),(x+bx*.6,y0+h*.7,z+bz*.6),(x+bx,y0+h,z+bz)],7)
    bark=['crimson_hyphae[axis=y]']*4+['stripped_crimson_hyphae[axis=y]']
    t.limb(P,[1.35]*3+[1.0]*5+[.72]*(len(P)-8),bark)
    for a in range(5):
        an=a*1.257+seed;t.set(x+1.7*math.cos(an),y0+1,z+1.7*math.sin(an),bark,True)
    pal=tex(['nether_wart_block','nether_wart_block','nether_wart_block','red_wool','red_nether_bricks'],2.2,seed,.25)
    pads=[(bx,h,bz,r)]
    for k in range(3):
        an=seed*1.3+k*2.1;L=r*.85;yy=h*(.55+.13*k)
        q=(x+bx*.5+L*math.cos(an),y0+yy+1,z+bz*.5+L*math.sin(an));t.limb([P[int(len(P)*(.5+.12*k))],q],[.72,.6],bark)
        pads.append((q[0]-x,q[1]-y0,q[2]-z,r*(.62-.07*k)))
    for ox,oy,oz,rr in pads:
        R=math.ceil(rr)+1
        for a in range(-R,R+1):
            for b in range(-R,R+1):
                q=math.hypot(a,b)/rr*(1+(n2(a+x+ox,b+z+oz,1.8,seed)-.5)*.55)
                if q<=1:
                    X,Y,Z=x+ox+a,y0+oy,z+oz+b
                    for y in range(0,(3 if q<.45 else 2 if q<.8 else 1)): t.set(X,Y+y,Z,pal,y==0)
                    if q>.7 and rnd.random()<.3:
                        n=rnd.randint(1,4)
                        for i in range(n): t.set(X,Y-1-i,Z,'weeping_vines[age=25]' if i==n-1 else 'weeping_vines_plant',True)
                    elif q<.7 and rnd.random()<.1: t.set(X,Y-1,Z,'shroomlight',True)
def trees(t):
    for i,(x,z,h,r) in enumerate(((-23,8,11,4.8),(-7,21,9,3.8),(-15,24,12,4.8),(6,20,8,3.2),(27,9,9,3.8),(-25,-3,8,3.4))):
        if (x,z) in t.H: crimson(t,x,z,h,r,i+3)
def plaza(t):
    for x in range(-5,6):
        for z in range(5,14):
            r=math.hypot(x,z-9)
            if r<=5.3:
                b='polished_blackstone_bricks'
                if 4.2<r: b='red_nether_bricks'
                elif 2.7<r<=3.7: b='red_concrete'
                elif r<=1.1: b='shroomlight' if r==0 else 'chiseled_polished_blackstone'
                elif abs(x)==abs(z-9): b='gilded_blackstone'
                t.set(x,G,z,b)
                clear_above(t,x,z,G+1,G+4)
def lamp(t,x,z):
    y=t.top(x,z)
    if y is None or not t.solid(x,y,z): return
    t.set(x,y+1,z,'polished_blackstone_bricks');t.set(x,y+2,z,'polished_blackstone_brick_wall');t.set(x,y+3,z,'polished_blackstone_brick_wall')
    t.set(x,y+4,z,'shroomlight');t.set(x,y+5,z,'polished_blackstone_brick_slab[type=bottom]')
    for a,b,f in((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')): t.set(x+a,y+4,z+b,f'crimson_trapdoor[facing={f},open=true]',True)
def lamps(t):
    for x,z in((-4,16),(4,16),(-4,23),(4,23),(-10,4),(10,4),(-22,-1),(22,-1),(-28,7),(28,7)): lamp(t,x,z)
    for s in(-1,1): flag(t,s*4,28,'red')
def flag(t,x,z,col):
    y=t.top(x,z)
    if y is None: y=G
    for i in range(1,7): t.set(x,y+i,z,'polished_blackstone_brick_wall')
    t.set(x,y+7,z,'gold_block')
    banner(t,x,y+6,z+1,col,facing='south',pat=(('gradient_up','black'),('rhombus','orange'),('border','black')))
    banner(t,x,y+6,z-1,col,facing='north',pat=(('gradient_up','black'),('rhombus','orange'),('border','black')))
def minegate(t,x,z):
    for s in(-2,2):
        for y in range(1,5): 
            g=G+t.H.get((x,z),0);t.set(x+1,g+y,z+s,'crimson_stem[axis=y]')
    for s in range(-2,3): t.set(x+1,g+5,z+s,'stripped_crimson_stem[axis=z]')
    t.set(x+1,g+4,z,'lantern[hanging=true]')
