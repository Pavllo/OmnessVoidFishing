from lib import *
from yellow import river2,ringpts,gate,footbridge
TX,TZ=0,-17
STONE=tex(['stone','andesite','mossy_cobblestone','stone','tuff','cobblestone'],3,3,.4)
def bark(x,y,z):
    a=math.atan2(z-TZ,x-TX);v=math.sin(a*9+y*.10+2*n2(x,z,3,4))+(n3(x,y,z,3,5)-.5)*1.4
    if y<G+9 and n3(x,y,z,2.5,6)>.70: return 'moss_block'
    return 'dark_oak_wood[axis=y]' if v>.45 else 'oak_wood[axis=y]' if v>-.55 else 'spruce_wood[axis=y]' if v>-.9 else 'stripped_dark_oak_wood[axis=y]'
WOOD=tex(['oak_wood[axis=y]','dark_oak_wood[axis=y]','oak_wood[axis=y]','spruce_wood[axis=y]'],2,8,.5)
def hf(x,z):
    m=5.2*(1-smooth(4,15,math.hypot(x-TX,z-TZ)))
    w=2.8*n2(x,z,8,9)+1.4*n2(x,z,3.5,10)-.8
    return max(m,0)+max(0,w)*(1 if z<0 else .75)
def under(x,y,z,d,dn,last):
    if d<=2+n2(x,z,3,5)*1.5: return 'dirt' if random.random()<.75 else 'rooted_dirt'
    if last and dn>.4 and random.random()<.3: return 'verdant_froglight[axis=y]'
    if last: return random.choice(['moss_block','mossy_cobblestone','stone'])
    return grady(['mossy_cobblestone','stone','andesite','tuff','stone','deepslate','tuff'],G,G-34,3.5,15,.25)(x,y,z)
def surf(x,z,h,sl,q):
    if sl>2: return STONE(x,G+h,z)
    n=n2(x,z,5,44)
    return 'moss_block' if n>.72 else 'podzol' if n<.16 else 'grass_block'
def build():
    t=T(0,D,2)
    terrain(t,RI,4,hf,surf,under,27)
    river(t,[(-8,-14),(-11,-9),(-15,-5),(-16.5,-1),(-15.5,3),(-17,8),(-18,12)],1.25,'water','clay','grass_block')
    pond(t)
    tree(t)
    pave=lambda x,y,z:random.choice(['coarse_dirt','moss_block','podzol']) if min(abs(math.hypot(x,z-D)-D),abs(x) if z>0 else 99)>2 and math.hypot(x,z-9)>6 else tex(['dirt_path','dirt_path','packed_mud','dirt_path','coarse_dirt'],2,17,.5)(x,y,z)
    paths(t,pave,2.7,((0,9,6),))
    footbridge(t,'spruce_slab','stripped_oak_log[axis=x]','oak_fence','lantern')
    plaza(t);lamps(t)
    shroom(t,16,15,6,6.2,0);shroom(t,-8,22,4,4.0,1);shroom(t,25,10,3,3.2,2);shroom(t,9.0,24,3,3.0,3)
    stones(t);garden(t)
    for x,z,h,r,s in((22,-17,10,4.6,1),(-23,-15,11,5,2),(-26,3+1,6,3.2,3),(27,2+2,6,3.2,4),(-13,-27,8,4,5)): smalltree(t,x,z,h,r,s)
    ropebridges(t)
    fallenlog(t)
    mine(t,23,-7,-1,('mossy_cobblestone','oak_log[axis=y]','stripped_oak_log[axis=x]','lantern','mossy_cobblestone_stairs','mossy_cobblestone_slab'),1)
    gate(t,23,-7,'oak_log[axis=y]','moss_block','oak_slab[type=bottom]')
    scatter(t,150,31,['grass_block','moss_block','podzol'],['short_grass','short_grass','short_grass','fern','fern','tall','2:large_fern'],5)
    scatter(t,70,31,['grass_block','moss_block'],['oxeye_daisy','azure_bluet','cornflower','dandelion','poppy','allium','lily_of_the_valley','white_tulip','wildflowers[flower_amount=4]','wildflowers[flower_amount=3]','firefly_bush'],6)
    scatter(t,14,30,['grass_block','moss_block','podzol'],['azalea','flowering_azalea','bush','sweet_berry_bush[age=3]'],7,lambda x,z:abs(x)>6)
    vines(t)
    seal(t,'water','mossy_cobblestone')
    t.ores=ores(t,103,RI);t.underlight()
    return t
def pond(t):
    cx,cz=-18,14
    for (x,z),h in list(t.H.items()):
        d=math.hypot((x-cx)/6.4,(z-cz)/5)+(n2(x,z,3,52)-.5)*.35
        if d<1.5 and pathdist(x,z)>3:
            for y in range(G+1,G+8): t.set(x,y,z,None)
            t.H[x,z]=0;t.set(x,G,z,'moss_block' if random.random()<.4 else 'grass_block');t.set(x,G-1,z,'dirt')
            if d<1:
                dep=1 if d>.7 else 2 if d>.4 else 3
                for i in range(dep+1): t.set(x,G-i,z,'water')
                t.set(x,G-dep-1,z,'clay' if (x+z)%3 else 'moss_block');t.set(x,G-dep-2,z,'stone');t.tag['river'][x,z]=0
                if random.random()<.12: t.set(x,G+1,z,'lily_pad')
            elif d<1.15 and random.random()<.25: t.set(x,G+1,z,random.choice(['mossy_cobblestone_slab[type=bottom]','big_dripleaf[facing=east]','mossy_cobblestone','firefly_bush']))
    river2(t,[(-20,17),(-22,20),(-23.5,24)],1.0,'mossy_cobblestone','clay',STONE,None,71,'grass_block')
    bx,bz,by=t.tag['basin']
    smalltree(t,bx+4,bz-1,4,2.6,9,by)
def leafblob(t,cx,cy,cz,r,ry,seed,pal=None,dens=.55):
    R=math.ceil(r+2);Y=math.ceil(ry+2)
    for x in range(-R,R+1):
        for z in range(-R,R+1):
            for y in range(-Y,Y+1):
                d=math.sqrt((x/r)**2+(z/r)**2+((y/ry) if y>0 else (y/(ry*.62)))**2)+(n3(cx+x,cy+y,cz+z,2.1,seed)-.5)*dens*1.5
                if d<1:
                    v=y/ry+(n3(cx+x,cy+y,cz+z,2.6,seed+4)-.5)*1.5
                    b=(pal or LEAF)(v); t.set(cx+x,cy+y,cz+z,b,True)
def LEAF(v): 
    if v>.62: return 'flowering_azalea_leaves[persistent=true]' if random.random()<.3 else 'azalea_leaves[persistent=true]'
    if v>.1: return 'oak_leaves[persistent=true]' if random.random()<.7 else 'azalea_leaves[persistent=true]'
    return 'dark_oak_leaves[persistent=true]' if v<-.35 else 'oak_leaves[persistent=true]'
def tree(t):
    """the Whispering Oak"""
    B=G+4
    P=curve([(0,G-2,TZ),(.4,B+8,TZ+.5),(-.8,B+17,TZ-.4),(.6,B+26,TZ+.3),(0,B+33,TZ)],8);n=len(P)
    R=[2.2+3.1*math.exp(-max(0,p[1]-G-2)/5.0)+2.1*(1-i/n) for i,p in enumerate(P)]
    t.limb(P,R,bark)
    for k in range(9): # roots
        a=k*2*math.pi/9+.2
        if abs(math.sin(a)-1)<.12: a+=.35
        L=9+4*h2(k,1,3);y1=lambda r:(t.H.get((round(TX+r*math.cos(a)),round(TZ+r*math.sin(a))),0))
        c=curve([(3.2*math.cos(a),B+4.5,TZ+3.2*math.sin(a)),(5.6*math.cos(a+.1),B+1.2,TZ+5.6*math.sin(a+.1)),(L*.75*math.cos(a+.2),G+y1(L*.75)+.6,TZ+L*.75*math.sin(a+.2)),(L*math.cos(a+.1),G+y1(L)-1.5,TZ+L*math.sin(a+.1))],7)
        m=len(c);c=[(x+TX,y,z) for x,y,z in c]
        if min(pathdist(x,z) for x,y,z in c)<3: c=c[:int(m*.6)]
        t.limb(c,[lerp(1.9,.75,i/m) for i in range(len(c))],bark)
    ends=[]
    rnd=random.Random(12)
    for k in range(11): # branches
        a=k*2.399+.4;h=B+17+k*1.45;L=rnd.uniform(11,15)*(1-.028*k)
        q=(L*math.cos(a),h+rnd.uniform(4.5,7.5),TZ+L*math.sin(a))
        c=curve([(0,h,TZ),(L*.45*math.cos(a+.15),h+1.2,TZ+L*.45*math.sin(a+.15)),q],9);m=len(c)
        t.limb(c,[lerp(1.7,.75,i/m) for i in range(m)],WOOD);ends.append((q,rnd.uniform(5.2,6.8)))
        for s in(-1,1): # twigs
            i=int(m*.55);b=a+s*.75;l2=L*.55
            q2=(c[i][0]+l2*math.cos(b),c[i][1]+rnd.uniform(1.5,4),c[i][2]+l2*math.sin(b))
            t.limb(curve([c[i],((c[i][0]+q2[0])/2,(c[i][1]+q2[1])/2+.8,(c[i][2]+q2[2])/2),q2],5),[.9]*5+[.7]*6,WOOD);ends.append((q2,rnd.uniform(4,5.2)))
    ends+= [((0,B+36,TZ),6.5),((3,B+33,TZ+3),5.5),((-4,B+33,TZ-2),5.5)]
    for i,(q,r) in enumerate(ends): leafblob(t,round(q[0]),round(q[1])+1,round(q[2]),r,r*.6,100+i)
    # hanging vines and lights
    for q,r in ends:
        for _ in range(int(r*1.7)):
            a=rnd.random()*6.28;d=rnd.random()*r*.85;x,z=round(q[0]+d*math.cos(a)),round(q[2]+d*math.sin(a))
            y=round(q[1])+4
            while y>q[1]-8 and not(t.get(x,y,z) and 'leaves' in t.get(x,y,z) and t.get(x,y-1,z) is None): y-=1
            if y<=q[1]-8: continue
            n=rnd.randint(2,7)
            if rnd.random()<.2:
                if all(t.get(x,y-i,z) is None for i in range(1,5)): hang(t,x,y-1,z,rnd.randint(1,3))
                continue
            t.set(x,y,z,'moss_block')
            for i in range(1,n+1):
                if t.get(x,y-i,z): break
                last=i==n or t.get(x,y-i-1,z) is not None
                t.set(x,y-i,z,f'cave_vines[age=25,berries={"true" if rnd.random()<.6 else "false"}]' if last else f'cave_vines_plant[berries={"true" if rnd.random()<.45 else "false"}]')
    # room in the trunk
    for x in range(-4,5):
        for z in range(-4,5):
            r=math.hypot(x,z)
            if r<3.6:
                t.set(x,B,TZ+z,'spruce_planks' if (x+z)%2 else 'stripped_spruce_wood[axis=y]')
                for y in range(1,6 if r<2.6 else 5): t.set(x,B+y,TZ+z,None)
                t.set(x,B+6,TZ+z,'stripped_oak_wood[axis=y]') if r<2.6 else None
    for z in range(TZ+3,TZ+11):
        for x in(-1,0,1):
            for y in range(1,4 if x else 5): t.set(x,B+y,z,None)
            g=G+t.H.get((x,z),0)
            if z<TZ+7: t.set(x,B,z,'spruce_planks')
    for i,z in enumerate(range(TZ+7,TZ+13)):
        y=B-i
        if y<=G: break
        for x in(-1,0,1): 
            for yy in range(y+1,y+5): t.set(x,yy,z,None)
            t.set(x,y,z,'spruce_stairs[facing=north]');t.set(x,y-1,z,'mossy_cobblestone')
    for s in(-2,2):
        for y in(1,2,3): t.set(s,B+y,TZ+6,'stripped_dark_oak_log[axis=y]')
        t.set(s,B+4,TZ+6,'lantern')
    for x in(-1,0,1): t.set(x,B+4 if x else B+5,TZ+6,'stripped_dark_oak_log[axis=x]')
    t.chest(0,B+1,TZ-3,'south','kit');t.chest(-1,B+1,TZ-3,'south','kit');t.set(2,B+1,TZ-2,'crafting_table');t.set(3,B+1,TZ-1,'bookshelf');t.set(3,B+1,TZ,'bookshelf');t.set(3,B+2,TZ,'potted_azalea_bush');t.set(-3,B+1,TZ,'barrel[facing=up]');t.set(-3,B+1,TZ+1,'composter');t.set(0,B+5,TZ,'lantern[hanging=true]')
    # platforms
    for yy,r0,seed in((B+11,8.6,1),(B+20,6.4,2)):
        for x in range(-11,12):
            for z in range(-11,12):
                r=math.hypot(x,z);rr=r0*(1+.07*math.sin(3*math.atan2(z,x)+seed))
                if r<=rr and (t.get(x,yy,TZ+z) is None or 'leaves' in t.get(x,yy,TZ+z)):
                    edge_=r>rr-1
                    t.set(x,yy,TZ+z,'stripped_dark_oak_wood[axis=y]' if edge_ else 'spruce_planks' if (x//2)%2 else 'oak_planks')
                    for y in(1,2,3):
                        b=t.get(x,yy+y,TZ+z)
                        if b and ('leaves' in b or 'vine' in b or 'lantern' in b): t.set(x,yy+y,TZ+z,None)
                    if edge_: t.set(x,yy+1,TZ+z,'oak_fence')
        for k in range(8):
            a=k*math.pi/4+.2;x,z=r0*.93*math.cos(a),TZ+r0*.93*math.sin(a)
            if t.get(x,yy+1,z)=='oak_fence': t.set(x,yy+2,z,'lantern')
            t.limb([(2.6*math.cos(a),yy-4,TZ+2.6*math.sin(a)),(r0*.8*math.cos(a),yy-1,TZ+r0*.8*math.sin(a))],[.6,.6],'dark_oak_wood[axis=y]',True)
    # spiral stairs
    a=1.95;y=B+0.0;last=None
    r0=5.4
    while y<B+20.4:
        r0=5.6 if y<B+3 else 4.9
        for rr in(r0-1.1,r0-.3,r0+.5,r0+1.2):
            x,z=round(rr*math.cos(a)),round(TZ+rr*math.sin(a));yy=int(y);half=y-yy>=.5
            if (B+10.2<y<B+11.2) or y>B+19.8: pass
            for k in range(0 if half else 1,4):
                b=t.get(x,yy+k,z)
                if b and not('wood' in b and rr<r0-.9) and 'stairs' not in b: t.set(x,yy+k,z,None)
            b=t.get(x,yy,z)
            if b is None or 'slab' in b or 'leaves' in b or 'fence' in b: t.set(x,yy,z,'spruce_slab[type=%s]'%('top' if half else 'bottom'))
        x,z=round((r0+2)*math.cos(a)),round(TZ+(r0+2)*math.sin(a))
        if t.get(x,int(y),z) is None and not(B+9<y<B+12.5): t.set(x,int(y),z,'spruce_planks' if False else 'oak_fence');t.set(x,int(y)+1,z,'oak_fence')
        a+=.105;y+=.125 if False else .1375
    # huts on the platforms
    pod(t,-4.8,B+12,TZ+3.6,2.4,'lime_wool');pod(t,3.6,B+21,TZ-3.2,2.0,'green_wool')
    for s,c in((-3,'lime'),(3,'green'),(0,'lime')): 
        z=TZ+9
        for x in(s,):
            yy=B+11
            if t.get(x,yy,z-1): 
                for i in range(1,5): t.set(x,yy-i,z-1,f'{c}_wool' if i<4 else f'{c}_carpet' if False else None)
def pod(t,cx,cy,cz,r,col):
    cx,cz=round(cx),round(cz);R=math.ceil(r)
    for x in range(-R,R+1):
        for z in range(-R,R+1):
            d=math.hypot(x,z)
            if d<=r+.3:
                for y in range(0,4):
                    w=d>r-.75
                    t.set(cx+x,cy+y,cz+z,('stripped_oak_wood[axis=y]' if (x+z)%2 else 'oak_planks') if w and y<3 else 'dark_oak_planks' if w else None)
    for i in range(0,5):
        rr=r+1.4-i*.9
        if rr<.3: rr=.3
        t.disc(cx,cz,rr,cy+3+i,'hay_block[axis=y]' if i%2==0 else 'moss_block')
    t.set(cx,cy+8,cz,'oak_fence')
    f=1 if cx<0 else -1
    for y in(0,1): t.set(cx+f*round(r),cy+y,cz,None);t.set(cx+f*(round(r)),cy+y,cz+1,None)
    t.set(cx,cy+1,cz-round(r),'yellow_stained_glass_pane');t.set(cx,cy+1,cz+round(r),'yellow_stained_glass_pane');t.set(cx,cy+2,cz,'lantern[hanging=true]')
def smalltree(t,x,z,h,r,seed,yb=None):
    if yb is None:
        if (x,z) not in t.H or (x,z) in t.tag['river']: return
        y0=G+t.H[x,z]
    else: y0=yb
    rnd=random.Random(seed);bx,bz=rnd.uniform(-1.5,1.5),rnd.uniform(-1.5,1.5)
    P=curve([(x,y0,z),(x-bx*.3,y0+h*.4,z-bz*.3),(x+bx,y0+h,z+bz)],7)
    t.limb(P,[1.6 if h>7 else 1.1]*3+[1.1 if h>7 else .72]*(len(P)-3),WOOD)
    for k in range(5): t.limb([(x,y0+1.4,z),(x+2.4*math.cos(k*1.257+seed),y0+.2,z+2.4*math.sin(k*1.257+seed))],[.7,.6],WOOD,True) if h>7 else None
    pts=[(x+bx,y0+h,z+bz,r)]
    for k in range(4 if h>7 else 2):
        a=seed+k*1.6;L=r*.8;q=(x+bx+L*math.cos(a),y0+h*.72+k*.6,z+bz+L*math.sin(a))
        t.limb([P[int(len(P)*.6)],q],[.75,.6],WOOD);pts.append((*q,r*.68))
    for i,(a,b,c,rr) in enumerate(pts): leafblob(t,round(a),round(b)+1,round(c),rr,rr*.62,seed*9+i)
def ropebridges(t):
    """rope bridges from the main platform to the neighbouring trees"""
    B=G+4
    for (x1,z1,h1),s in(((22,-17,8),1),((-23,-15,9),-1)):
        y1=G+t.H.get((x1,z1),0)+h1
        for a in range(-4,5):
            for b in range(-4,5):
                d=math.hypot(a,b)
                if d<=3.7:
                    k=t.get(x1+a,y1,z1+b)
                    if k is None or 'leaves' in k: t.set(x1+a,y1,z1+b,'stripped_dark_oak_wood[axis=y]' if d>2.8 else 'spruce_planks')
                    for y in(1,2,3):
                        k=t.get(x1+a,y1+y,z1+b)
                        if k and ('leaves' in k or 'vine' in k): t.set(x1+a,y1+y,z1+b,None)
                    if d>2.8: t.set(x1+a,y1+1,z1+b,'oak_fence',True)
        p0=(s*8.2,B+11,TZ+(1 if s>0 else 2));p1=(x1-s*3,y1,z1);L=math.dist((p0[0],p0[2]),(p1[0],p1[2]));n=int(L*2)
        for i in range(n+1):
            u=i/n;x=lerp(p0[0],p1[0],u);z=lerp(p0[2],p1[2],u);y=lerp(p0[1],p1[1],u)+.5-2.2*math.sin(math.pi*u)
            half=(y%1)>=.5
            for w in(-1,0,1):
                X,Z=round(x),round(z+w);Y=math.floor(y)
                for k in range(1,4):
                    b=t.get(X,Y+k,Z)
                    if b and any(q in b for q in('leaves','vine','fence','lantern','chain')): t.set(X,Y+k,Z,None)
                b=t.get(X,Y,Z)
                if b is None or 'leaves' in b or 'vine' in b: t.set(X,Y,Z,'spruce_slab[type=%s]'%('top' if half else 'bottom'))
            for w in(-2,2):
                X,Z=round(x),round(z+w);Y=math.floor(y)
                b=t.get(X,Y+1,Z)
                if b is None or 'leaves' in b or 'vine' in b or 'slab' in b: t.set(X,Y,Z,'dark_oak_slab[type=top]' if half else 'dark_oak_slab[type=bottom]') if t.get(X,Y,Z) is None else None;t.set(X,Y+1,Z,'oak_fence')
def shroom(t,x,z,h,r,k):
    """mushroom house"""
    x,z=round(x),round(z)
    if (x,z) not in t.H: return
    y0=G+t.H[x,z]
    cap=[('lime_terracotta','lime_wool','moss_block'),('green_terracotta','green_wool','moss_block'),('yellow_terracotta','lime_wool','lime_terracotta'),('green_wool','lime_concrete','lime_wool')][k%4]
    capf=tex(cap,2.2,k+60,.3);sr=max(1.6,r*.5)
    R=math.ceil(sr)+1
    for a in range(-R,R+1): # flat ground
        for b in range(-R,R+1):
            if math.hypot(a,b)<=sr+1 and (x+a,z+b) in t.H:
                g=G+t.H[x+a,z+b]
                for y in range(min(g,y0),y0+1): t.set(x+a,y,z+b,'grass_block' if y==y0 else 'dirt')
                clear_above(t,x+a,z+b,y0+1,y0+h+2)
    stem=tex(['mushroom_stem','calcite','mushroom_stem','white_terracotta'],2,k+5,.4)
    for y in range(1,h+2):
        rr=sr+.7*math.exp(-(y-1)/1.2)+.25*max(0,y-h+1)
        t.disc(x,z,rr,y0+y,stem,False,rr-1.05)
        if sr>2: t.disc(x,z,rr-1.05,y0+y,None)
    t.disc(x,z,sr,y0,'spruce_planks')
    # cap
    RR=math.ceil(r)+1;ry=r*.72
    for a in range(-RR,RR+1):
        for b in range(-RR,RR+1):
            d=math.hypot(a,b)/r
            if d>1.02: continue
            H=ry*math.sqrt(max(0,1-d**2.2));drop=int(1.7*d**3)
            for y in range(-drop,int(H)+1):
                inner=math.sqrt((a/(r-1.2))**2+(b/(r-1.2))**2+(y/max(.5,ry-1.1))**2)<1 if y>=0 else d<.78
                if inner and sr>2: t.set(x+a,y0+h+1+y,z+b,None if y>0 or d>.62 else None);continue
                t.set(x+a,y0+h+1+y,z+b,capf)
            if d<.88 and d>sr/r+.05: t.set(x+a,y0+h+1,z+b,'birch_slab[type=top]' if (round(math.degrees(math.atan2(b,a)))//14)%2 else 'mushroom_stem')
    for i in range(int(3+r*.9)): # spots
        a=i*2.399;d=r*(.25+.62*math.sqrt((i+.5)/(3+r*.9)));X,Z=round(x+d*math.cos(a)),round(z+d*math.sin(a));Y=t.top(X,Z)
        if Y and Y>y0+h: 
            t.set(X,Y,Z,'white_wool' if i%3 else 'verdant_froglight[axis=y]')
            if r>5: t.set(X+1,t.top(X+1,Z) or Y,Z,'white_wool')
    # door towards the path, windows
    dx=-1 if x>0 else 1
    dr=round(sr)
    for q in range(dr-1,dr+3):
        for y in(1,2): t.set(x+dx*q,y0+y,z,None)
        if (x+dx*q,z) in t.H: 
            for y in range(G+t.H[x+dx*q,z],y0+1): t.set(x+dx*q,y,z,'dirt_path' if y==y0 else 'dirt')
    f='west' if dx>0 else 'east'
    t.set(x+dx*dr,y0+1,z,f'spruce_door[facing={f},half=lower]');t.set(x+dx*dr,y0+2,z,f'spruce_door[facing={f},half=upper]')
    t.set(x+dx*(dr+1),y0+3,z,f'spruce_stairs[facing={f},half=top]' if False else 'lantern[hanging=true]') if t.get(x+dx*(dr+1),y0+4,z) else None
    for b in(-1,1): t.set(x,y0+2,z+b*dr,'yellow_stained_glass')
    if sr>2:
        t.set(x,y0+h+1,z,'spruce_fence');t.set(x,y0+h+2,z,'spruce_fence');t.set(x,y0+h,z,'lantern[hanging=true]');t.set(x-dx,y0+1,z-1,'crafting_table');t.set(x-dx*2,y0+1,z,'barrel[facing=up]');t.set(x-dx,y0+1,z+2,'red_bed[facing=east,part=foot]') if False else None
        t.set(x-dx,y0+1,z+1,'furnace[facing=%s]'%('east' if dx>0 else 'west'))
        cx,cz=x-dx*2,z-2;Y=t.top(cx,cz) or y0+h
        for y in range(1,4): t.set(cx,Y+y,cz,'cobblestone_wall' if y>1 else 'cobblestone')
        t.set(cx,Y+4,cz,'campfire')
        for q in(1,2,3): # fence and flowers
            for s in(-1,1):
                X,Z=x+dx*(dr+q),z+s*2
                if (X,Z) in t.H and (X,Z) not in t.tag.get('path',()): Y=t.top(X,Z);t.set(X,Y+1,Z,'oak_fence' if q!=2 else 'flowering_azalea') if Y and t.solid(X,Y,Z) else None
    if k==0: t.chest(x-dx*2,y0+1,z+1,'west' if dx<0 else 'east','kit')
def stones(t):
    """circle of rune stones"""
    cx,cz=20,-27
    for i,(x,z) in enumerate(((13,-25),(17,-22.5),(17.5,-27),(12,-29.5),(8,-28))):
        x,z=round(x),round(z)
        if (x,z) not in t.H: continue
        g=G+t.H[x,z];h=3+i%3
        for y in range(1,h+1): t.set(x,g+y,z,STONE);t.set(x+1,g+y,z,STONE,True) if y<h else None
        t.set(x,g+h//2+1,z,'verdant_froglight[axis=y]');t.set(x,g+h+1,z,'moss_carpet')
def garden(t):
    """vegetable garden with beehives"""
    x0,z0=20,20
    for x in range(8,14):
        for z in range(6,7): pass
    for x in range(14,23):
        for z in range(23,28):
            if (x,z) in t.H and t.E[x,z]<.9 and pathdist(x,z)>4:
                b=x in(14,22) or z in(23,27);g=G+1
                for y in range(G+t.H[x,z],g+1): t.set(x,y,z,'dirt')
                clear_above(t,x,z,g+1,g+3)
                if b: t.set(x,g,z,'stripped_oak_log[axis=%s]'%('z' if x in(14,22) else 'x'))
                elif x==18: t.set(x,g,z,'water');t.set(x,g-1,z,'dirt')
                else: t.set(x,g,z,'farmland[moisture=7]');t.set(x,g+1,z,['wheat[age=7]','carrots[age=7]','beetroots[age=3]','wheat[age=6]'][(x//2)%4])
    for x,z in((12,20),(23,21)):
        if (x,z) in t.H: y=t.top(x,z);t.set(x,y+1,z,'beehive[facing=north,honey_level=5]') if y and y<G+6 else None
def fallenlog(t):
    P=[(-28,-6),(-21.5,-4.5)]
    ya=G+max(t.H.get((-28,-6),0),t.H.get((-22,-4),0))+1.6
    for i in range(0,15):
        u=i/14;x=lerp(-29,-21.5,u);z=lerp(-8.5,-5.5,u)
        for a in range(-2,3):
            for b in range(-2,3):
                d=math.hypot(a,b)
                if 1.0<d<=2.1: t.set(x,ya+b,z+a,'oak_wood[axis=x]' if (i+a)%5 else 'moss_block',True)
                elif d<=1: t.set(x,ya+b,z+a,None)
def vines(t):
    rnd=random.Random(4)
    for (x,z),q in t.E.items():
        if q>.9 and rnd.random()<.42:
            y=G+t.H[x,z]
            while t.get(x,y,z): y-=1
            n=rnd.randint(1,8);m=rnd.random()
            if t.get(x,y+1,z) is None: continue
            if 'leaves' in t.get(x,y+1,z): t.set(x,y+1,z,'moss_block')
            if m>=.55: # a vine needs the whole column to be free
                n=next((i for i in range(n) if t.get(x,y-i,z)),n)
                if n==0: continue
            for i in range(n):
                if t.get(x,y-i,z): break
                if m<.55: t.set(x,y-i,z,'oak_leaves[persistent=true]' if rnd.random()<.8 else 'azalea_leaves[persistent=true]')
                elif m<.8: t.set(x,y-i,z,'cave_vines[age=25,berries=true]' if i==n-1 else f'cave_vines_plant[berries={"true" if rnd.random()<.4 else "false"}]')
                else: t.set(x,y,z,'hanging_roots');break
    for k in range(9): # roots sticking out below the island
        a=k*.7;r=5+10*h2(k,5,1);x,z=r*math.cos(a),TZ*.45+r*math.sin(a)*.8;y=G-6
        if (round(x),round(z)) not in t.H: continue
        while t.get(x,y,z): y-=1
        L=6+9*h2(k,6,1);c=curve([(x,y+4,z),(x+1.5*math.cos(a),y-L*.4,z+1.5*math.sin(a)),(x+3*math.cos(a+1),y-L,z+3*math.sin(a+1))],7)
        t.limb(c,[1.2]*5+[.8]*4+[.6]*6,WOOD,True)
def plaza(t):
    for x in range(-5,6):
        for z in range(4,15):
            r=math.hypot(x,z-9)
            if r<=5.3:
                a=math.atan2(z-9,x);leaf=abs(math.sin(2.5*a))*3.9
                b='mossy_stone_bricks' if r>4.2 else 'verdant_froglight[axis=y]' if r==0 else 'lime_concrete' if r<leaf else 'green_concrete' if r<leaf+.9 else 'moss_block'
                t.set(x,G,z,b);clear_above(t,x,z,G+1,G+4)
def lamp(t,x,z):
    y=t.top(x,z)
    if y is None or not t.solid(x,y,z): return
    d=1 if x<0 else -1
    for i in(1,2,3): t.set(x,y+i,z,'stripped_dark_oak_log[axis=y]')
    t.set(x,y+4,z,'dark_oak_stairs[facing=%s]'%('west' if d>0 else 'east'));t.set(x+d,y+4,z,'dark_oak_slab[type=bottom]');t.set(x+d,y+3,z,'lantern[hanging=true]');t.set(x,y+5,z,'moss_carpet') if False else None
    t.set(x-d,y+1,z,'fern',True)
def lamps(t):
    for x,z in((-4,16),(4,16),(-4,23),(4,23),(-10,4),(10,4),(-24,0),(22,-1),(-28,7),(28,7)): lamp(t,x,z)
    for s in(-1,1):
        x,z=s*4,28;y=t.top(x,z)
        if y is None: y=G
        for i in range(1,7): t.set(x,y+i,z,'dark_oak_fence')
        t.set(x,y+7,z,'verdant_froglight[axis=y]')
        for dz,f in((1,'south'),(-1,'north')): banner(t,x,y+6,z+dz,'lime',facing=f,pat=(('gradient_up','green'),('flower','white'),('border','green')))
