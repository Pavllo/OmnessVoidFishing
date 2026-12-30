from lib import *
from yellow import ringpts
ROCK=grady(['deepslate','cobbled_deepslate','deepslate','tuff','smooth_basalt','deepslate','blackstone'],G,G-40,3.5,15,.25)
TILE=tex(['deepslate_tiles','deepslate_tiles','cracked_deepslate_tiles','polished_deepslate','deepslate_bricks'],2.2,5,.5)
OLD=tex(['deepslate_bricks','cracked_deepslate_bricks','polished_deepslate','deepslate_tiles','cobbled_deepslate'],2,6,.5)
CU=tex(['waxed_oxidized_cut_copper','waxed_oxidized_cut_copper','waxed_weathered_cut_copper'],2.5,7,.4)
AM=['amethyst_block','amethyst_block','budding_amethyst']
def crystal(t,c,axis,L,r,pal=None,sides=6,tw=0.0,hollow=None,tipf=.34):
    """cut crystal: hexagonal prism with pointed ends"""
    n=math.sqrt(sum(a*a for a in axis));u=[a/n for a in axis]
    ref=(0,1,0) if abs(u[1])<.9 else (1,0,0)
    v=(u[1]*ref[2]-u[2]*ref[1],u[2]*ref[0]-u[0]*ref[2],u[0]*ref[1]-u[1]*ref[0]);m=math.sqrt(sum(a*a for a in v));v=[a/m for a in v]
    w=(u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0])
    R=math.ceil(L+r+1)
    for x in range(-R,R+1):
        for y in range(-R,R+1):
            for z in range(-R,R+1):
                h=x*u[0]+y*u[1]+z*u[2]
                if abs(h)>L+.5: continue
                a=x*v[0]+y*v[1]+z*v[2];b=x*w[0]+y*w[1]+z*w[2]
                best,k=max((a*math.cos(tw+i*2*math.pi/sides)+b*math.sin(tw+i*2*math.pi/sides),i) for i in range(sides))
                rr=r*min(1,(L-abs(h))/(L*2*tipf)) if abs(h)<=L else 0
                if best<=rr+.35:
                    if hollow and math.hypot(x,z)<hollow: continue
                    t.set(c[0]+x,c[1]+y,c[2]+z,(pal or CP)(k,h/L,best,rr,x,y,z))
def CP(k,h,best,rr,x,y,z):
    if best<rr-1.2: return 'pearlescent_froglight[axis=y]'
    s=['amethyst_block','purple_concrete','amethyst_block','magenta_stained_glass','purpur_block','amethyst_block'][k%6]
    e=n3(x,y,z,2.2,k+20)
    if e>.72: return 'purple_stained_glass'
    if abs(h)>.80: return 'magenta_stained_glass' if e>.45 else 'purple_stained_glass'
    return s
def cpd(x,z): return max(abs(x),abs(z)) and min(abs(x),abs(z)) if math.hypot(x,z)>16 else 9
def build():
    t=T(0,0,0)
    def surf(x,z,h,sl,q):
        if q>.94: return ROCK(x,G,z)
        return TILE(x,G,z)
    def under(x,y,z,d,dn,last):
        if last and dn>.3 and random.random()<.5: return random.choice(['amethyst_block','amethyst_block','pearlescent_froglight[axis=y]','budding_amethyst'])
        return ROCK(x,y,z)
    terrain(t,RC,7,lambda x,z:0,surf,under,24,12,3.5,.9,cpd)
    geode(t);arena(t);claws(t);core(t);ruins(t);gates(t);roots(t)
    t.underlight(5,12)
    islets(t)
    for x in range(-24,25,6): # invisible light so the arena is not dark
        for z in range(-24,25,6):
            if t.get(x,G+5,z) is None and math.hypot(x,z)<24: t.set(x,G+5,z,'light[level=11]')
    return t
def arena(t):
    """sunken arena with ring-shaped half-block steps"""
    for x in range(-24,25):
        for z in range(-24,25):
            if (x,z) not in t.H: continue
            r=math.hypot(x,z);a=math.atan2(z,x)
            hh=0 if r>17.4 else -min(6,int((17.4-r)/1.0)+1)  # in half blocks
            y=G+math.floor(hh/2) if hh%2==0 else G+(hh-1)//2+0
            for q in range(G-4,G+7): 
                if hh%2==0 and q>G+hh//2: t.set(x,q,z,None)
                if hh%2 and q>G+(hh+1)//2: t.set(x,q,z,None)
            ring=int(17.4-r)
            if hh==0:
                if r<=18.6: t.set(x,G,z,CU)
                elif 21.0<r<=21.9 and t.E[x,z]<.95: t.set(x,G,z,'polished_deepslate')
                elif abs(math.sin(8*a))<.10: t.set(x,G,z,'chiseled_deepslate')
            elif hh==-6:
                f=G-3
                star=abs(math.sin(4*a))*5.6+3.4
                b=TILE(x,f,z)
                if 10.2<r<=11.4: b=CU(x,f,z)
                elif 7.4<r<=8.3: b='polished_deepslate'
                elif 8.3<r<=10.2: b='chiseled_deepslate' if abs(math.sin(12*a))<.2 else 'deepslate_bricks'
                elif r<=7.4: b='amethyst_block' if abs(math.sin(2*a))<.13 else 'crying_obsidian' if abs(math.cos(2*a))<.13 else 'waxed_oxidized_cut_copper' if abs(r-5.3)<.55 else b
                t.set(x,f,z,b);t.set(x,f-1,z,'deepslate')
            else:
                if hh%2: t.set(x,G+(hh+1)//2,z,'waxed_oxidized_cut_copper_slab[type=bottom]' if hh in(-1,) else 'deepslate_tile_slab[type=bottom]' if hh!=-3 else 'polished_deepslate_slab[type=bottom]');t.set(x,G+(hh-1)//2,z,'deepslate_bricks')
                else: t.set(x,G+hh//2,z,'polished_deepslate' if hh==-4 else 'deepslate_bricks')
    f=G-3
    for x,z,a in ringpts(0,0,9.3,8,math.pi/8): t.set(x,f,z,'sea_lantern')
    # central podium with the enchanting table
    for x in range(-4,5):
        for z in range(-4,5):
            r=math.hypot(x,z)
            if r<=3.4: t.set(x,f+1,z,'polished_deepslate_slab[type=bottom]' if r>2.5 else 'polished_deepslate')
            if r<=1.5: t.set(x,f+2,z,'waxed_oxidized_cut_copper_slab[type=bottom]' if r>.5 else 'enchanting_table')
    for x,z in((2,2),(-2,2),(2,-2),(-2,-2)): t.set(x,f+2,z,'candle[candles=4,lit=true]') if False else t.set(x,f+2,z,'amethyst_cluster[facing=up]')
    # eight chests in stone niches
    for x,z,a in ringpts(0,0,8.8,8,math.pi/8):
        x,z=round(x),round(z)
        fc=('west' if x>0 else 'east') if abs(x)>abs(z) else ('north' if z>0 else 'south')
        bx,bz={'west':(1,0),'east':(-1,0),'north':(0,1),'south':(0,-1)}[fc];sx,sz=bz,bx
        t.set(x,f,z,'chiseled_deepslate')
        t.chest(x,f+1,z,fc,'middle')
        for y in(1,2,3): t.set(x+bx,f+y,z+bz,OLD if y<3 else 'chiseled_deepslate')
        for s in(-1,1):
            t.set(x+bx+sx*s,f+1,z+bz+sz*s,OLD);t.set(x+bx+sx*s,f+2,z+bz+sz*s,'deepslate_brick_wall')
        t.set(x+bx,f+4,z+bz,'soul_lantern');t.set(x,f+3,z,'waxed_oxidized_cut_copper_slab[type=bottom]')
def claws(t):
    """four claws that hold the storm"""
    pal=grady(['deepslate_bricks','polished_blackstone','blackstone','polished_basalt[axis=y]','smooth_basalt','polished_basalt[axis=y]','waxed_weathered_copper','waxed_oxidized_copper'],G,G+43,2.4,31,.07,.1)
    for k in range(4):
        a=math.pi/4+k*math.pi/2;c,s=math.cos(a),math.sin(a)
        P=curve([(20.5*c,G-3,20.5*s),(22.6*c,G+9,22.6*s),(21*c,G+21,21*s),(15*c,G+32,15*s),(7.4*c,G+39,7.4*s),(4.6*c,G+38,4.6*s)],12);n=len(P)
        R=[lerp(3.7,.7,(i/(n-1))**.9) for i in range(n)]
        t.limb(P,R,pal)
        for i in(6,16,26,36): # bronze hoops
            d=[P[i+1][j]-P[i][j] for j in range(3)];t.ring3(P[i],d,R[i]+.75,CU,.6,R[i]-1)
        for i in range(10,n-8,5): # thorns on the outside
            p=P[i];d=[P[i+1][j]-P[i][j] for j in range(3)];m=math.dist((0,0,0),d);nx=(d[1]/m)*c;ny=-(d[0]*c+d[2]*s)/m;nz=(d[1]/m)*s
            if ny<0: ny=-ny*0
            L=R[i]+2.2;t.limb([p,(p[0]+nx*L,p[1]+ny*L+1.2,p[2]+nz*L)],[R[i]*.55,.5],['polished_basalt[axis=y]','smooth_basalt'],True)
        # amethyst veins on the inside
        for i in range(2,n-6):
            p=P[i];d=[P[i+1][j]-P[i][j] for j in range(3)];m=math.dist((0,0,0),d);inx=-(d[1]/m)*c;iny=(d[0]*c+d[2]*s)/m;inz=-(d[1]/m)*s
            q=(p[0]+inx*R[i]*.96,p[1]+iny*R[i]*.96,p[2]+inz*R[i]*.96)
            t.set(*q,'pearlescent_froglight[axis=y]' if i%4==0 else 'amethyst_block')
        e=P[-1];t.set(e[0],e[1]-1,e[2],'waxed_oxidized_lightning_rod[facing=down]')
        # lightning from the claw tip to the crystal
        rnd=random.Random(k+40);q=(round(e[0]),round(e[1])-2,round(e[2]));tgt=(2.0*c,G+30,2.0*s);pts=[q]
        for i in range(1,5): u=i/5;pts.append((lerp(q[0],tgt[0],u)+rnd.uniform(-1.3,1.3),lerp(q[1],tgt[1],u),lerp(q[2],tgt[2],u)+rnd.uniform(-1.3,1.3)))
        pts.append(tgt)
        for u,v in zip(pts,pts[1:]): t.line(u,v,['light_blue_stained_glass','white_stained_glass','sea_lantern'],True)
        # larger lightning from the claw shoulder
        p=P[30];pts=[(p[0]-3*c,p[1]-2,p[2]-3*s)];tgt=(5.5*c,G+21,5.5*s)
        for i in range(1,6): u=i/6;pts.append((lerp(pts[0][0],tgt[0],u)+rnd.uniform(-1.6,1.6),lerp(pts[0][1],tgt[1],u)+rnd.uniform(-1.4,1.4),lerp(pts[0][2],tgt[2],u)+rnd.uniform(-1.6,1.6)))
        pts.append(tgt)
        for u,v in zip(pts,pts[1:]): t.line(u,v,['light_blue_stained_glass','sea_lantern','white_stained_glass'],True)
        # base
        for x in range(-6,7):
            for z in range(-6,7):
                X,Z=round(20.5*c)+x,round(20.5*s)+z;r=math.hypot(X-20.5*c,Z-20.5*s)
                if 3.6<r<5.4 and (X,Z) in t.H and math.hypot(X,Z)>17.6 and h2(X,Z,3)<.62: t.set(X,G+1,Z,random.choice(['cobbled_deepslate','deepslate_brick_slab[type=bottom]','cobbled_deepslate_slab[type=bottom]','deepslate_brick_wall','amethyst_cluster[facing=up]']),True)
def core(t):
    """floating storm crystal and orbiting shards"""
    crystal(t,(0,G+21,0),(.12,1,.06),13,5.0,None,6,.3)
    rnd=random.Random(77)
    for k in range(14):
        a=k*2*math.pi/14+rnd.uniform(-.1,.1);r=rnd.uniform(9.2,11.4);y=G+20+4.2*math.sin(a+.6)
        crystal(t,(round(r*math.cos(a)),round(y),round(r*math.sin(a))),(math.cos(a)*.8+rnd.uniform(-.4,.4),1,math.sin(a)*.8+rnd.uniform(-.4,.4)),rnd.uniform(1.6,3.2),rnd.uniform(.75,1.25),lambda k,h,b,rr,x,y,z:random.choice(['amethyst_block','purpur_block','magenta_stained_glass','purple_stained_glass']))
    for i in range(300): # broken ring
        a=i*2*math.pi/300;seg=int(a*14/(2*math.pi)*1.0)
        if n2(i,3,17,5)<.42: continue
        for dr in(0,.9): t.set((13+dr)*math.cos(a),G+20.5-4.2*math.sin(a+.6)*.9,(13+dr)*math.sin(a),CU,True)
def ruins(t):
    """ruined ring of pillars and cover"""
    for i,(x,z,a) in enumerate(ringpts(0,0,19.6,16,math.pi/16)):
        x,z=round(x),round(z)
        if min(abs(x),abs(z))<4.5 or t.get(x,G+1,z): continue
        h=[5,3,7,2,6,4,3,7][i%8]
        t.set(x,G+1,z,'chiseled_deepslate')
        for y in range(2,h+1): t.set(x,G+y,z,'polished_basalt[axis=y]' if y%3 else 'polished_deepslate')
        t.set(x,G+h+1,z,'deepslate_tile_slab[type=bottom]' if h<6 else 'chiseled_deepslate')
        if h>=6: t.set(x,G+h+2,z,'soul_lantern')
        else:
            X,Z=round(x*1.08),round(z*1.08)
            if (X,Z) in t.H: t.set(X,G+1,Z,'polished_basalt[axis=x]' if abs(x)<abs(z) else 'polished_basalt[axis=z]',True)
    for k in range(4): # cover in the arena
        for s in(-1,1):
            for q,(rr,off) in enumerate(((13.4,.33),(13.4,.42),(13.4,.24))):
                a=k*math.pi/2+s*off;x,z=round(rr*math.cos(a)),round(rr*math.sin(a));y=t.top(x,z)
                if y and y<G+2:
                    if 'slab' in t.get(x,y,z): t.set(x,y,z,'deepslate_bricks')
                    for i in range(1,[4,3,2][q]): t.set(x,y+i,z,OLD)
                    t.set(x,y+[4,3,2][q],z,'deepslate_brick_slab[type=bottom]' if q else 'deepslate_brick_wall')
def gates(t):
    """four gates in team colours: they show whose bridge it is"""
    for k,(col,gl) in enumerate((('blue','light_blue'),('red','orange'),('yellow','yellow'),('lime','green'))):
        g=T(0,0,k) # local +z -> south, west, north, east
        col={0:'lime',1:'blue',2:'red',3:'yellow'}[k];acc={0:'verdant_froglight[axis=y]',1:'sea_lantern',2:'shroomlight',3:'ochre_froglight[axis=y]'}[k];con={0:'lime_concrete',1:'blue_concrete',2:'red_concrete',3:'yellow_concrete'}[k]
        for s in(-1,1):
            for y in range(1,9):
                w=1 if y<3 or y>6 else 0
                for a in range(-w,w+1):
                    for b in range(-w,w+1): g.set(s*5+a,G+y,20+b,OLD if y not in(2,7) else 'polished_deepslate')
                if w==0: g.set(s*5,G+y,20,con if y in(4,5) else 'polished_basalt[axis=y]')
            P=curve([(s*5,G+9,20),(s*5.6,G+12.5,20),(s*3,G+15.2,20),(s*.8,G+14.4,20)],8)
            g.limb(P,[1.3]*8+[1.05]*8+[.8]*9,grady(['polished_blackstone','polished_basalt[axis=y]','smooth_basalt','waxed_oxidized_copper'],G+8,G+16,2,9,.05))
            g.set(s*5,G+6,18,None);g.set(s*4,G+5,20,None)
            banner(g,s*5,G+6,18,{'lime':'lime','blue':'blue','red':'red','yellow':'yellow'}[col],facing='north',pat=(('gradient_up','black'),('border','black')));banner(g,s*5,G+6,22,col,facing='south',pat=(('gradient_up','black'),('border','black')))
            g.set(s*5,G+6,19,OLD);g.set(s*5,G+6,21,OLD)
        g.set(0,G+12,20,acc);hang(g,0,G+14,20,1,acc,'iron_chain[axis=y]')
        for z in range(18,28):
            for x in range(-3,4):
                if g.get(x,G,z) or z<24: g.set(x,G,z,con if abs(x)==3 and z%3 else 'polished_deepslate' if abs(x)==3 else TILE);g.set(x,G-1,z,'deepslate_bricks',True)
                for y in range(1,6): 
                    if g.get(x,G+y,z) and abs(x)<=3: g.set(x,G+y,z,None)
def geode(t):
    """cracked geode on the underside of the island"""
    for cx,cy,cz,r in((9,G-13,9,6.5),(-10,G-12,-6,5.5)):
        for x in range(-8,9):
            for y in range(-8,9):
                for z in range(-8,9):
                    d=math.sqrt(x*x+y*y+z*z)+(n3(x,y,z,2.5,14)-.5)*1.6
                    X,Y,Z=cx+x,cy+y,cz+z
                    if Y>G-5: continue
                    if d<r-2.2: t.set(X,Y,Z,None)
                    elif d<r-1.2 and t.get(X,Y,Z): t.set(X,Y,Z,random.choice(AM))
                    elif d<r-.3 and t.get(X,Y,Z): t.set(X,Y,Z,'calcite')
                    elif d<r+.5 and t.get(X,Y,Z): t.set(X,Y,Z,'smooth_basalt')
        t.set(cx,cy,cz,'light[level=14]')
def roots(t):
    """crystals hanging below the centre"""
    rnd=random.Random(5)
    for i in range(15):
        a=i*2.399;r=16*math.sqrt((i+.5)/15);x,z=round(r*math.cos(a)),round(r*math.sin(a));y=G-5
        if (x,z) not in t.H: continue
        while t.get(x,y,z): y-=1
        L=rnd.uniform(3.5,8)*(1.25-r/24);crystal(t,(x,round(y-L*.35),z),(rnd.uniform(-.3,.3),1,rnd.uniform(-.3,.3)),L,rnd.uniform(1.1,2.1))
    for i in range(12): # chains with rock shards
        a=i*math.pi/6+.2;x,z=round(21*math.cos(a)),round(21*math.sin(a));y=G-2
        if (x,z) not in t.H: continue
        while t.get(x,y,z): y-=1
        n=rnd.randint(4,11)
        for k in range(n): t.set(x,y-k,z,'iron_chain[axis=y]',True)
        t.set(x,y-n,z,'soul_lantern[hanging=true]' if i%3 else 'deepslate')
def islets(t):
    """four rune islets on the diagonals, with treasure"""
    th={0:(['sand','smooth_sandstone'],['moss_block','grass_block']),1:(['moss_block','grass_block'],['snow_block','snow_block']),2:(['snow_block','snow_block'],['blackstone','smooth_basalt']),3:(['blackstone','smooth_basalt'],['sand','smooth_sandstone'])}
    for k in range(4):
        a=math.pi/4+k*math.pi/2;cx,cz=round(56*math.cos(a)),round(56*math.sin(a));A1,A2=th[k];Y=G-1
        for x in range(-11,12):
            for z in range(-11,12):
                r=math.hypot(x,z);e=8.3*(1+.1*math.sin(3*math.atan2(z,x)+k)+(n2(cx+x,cz+z,3,k)-.5)*.4)
                if r>e: continue
                q=r/e;d=int(2+11*(1-q**1.9)*(.6+.7*n2(cx+x,cz+z,2.6,k+5)));h=int(2.2*(1-q)*n2(cx+x,cz+z,4,k+8)*1.6)
                side=(x*-math.sin(a)+z*math.cos(a))+(n2(cx+x,cz+z,3,k+3)-.5)*4
                for i in range(-h,d+1): t.set(cx+x,Y-i,cz+z,random.choice(A1 if side<0 else A2) if i==-h else ROCK(cx+x,Y-i*2,cz+z) if i<d or random.random()<.6 else 'amethyst_block')
        g=t.top(cx,cz) # obelisk with a rune
        for x in range(-2,3):
            for z in range(-2,3):
                for y in range(G-1,g+1): t.set(cx+x,y,cz+z,'deepslate_bricks')
                clear_above(t,cx+x,cz+z,g+1,g+4);t.set(cx+x,g,cz+z,'polished_deepslate' if max(abs(x),abs(z))<2 else 'deepslate_tiles')
        ox,oz=cx-(1 if cx>0 else -1)*0,cz
        for y in range(1,8): t.set(ox,g+y,oz,'chiseled_deepslate' if y in(1,7) else 'crying_obsidian' if y==4 else 'polished_deepslate')
        for p,q in((1,0),(-1,0),(0,1),(0,-1)): t.set(ox+p,g+1,oz+q,'deepslate_tile_wall');t.set(ox+p,g+2,oz+q,'soul_lantern' if p else 'deepslate_tile_wall') if p else None
        crystal(t,(ox,g+11,oz),(.1,1,.1),2.8,1.3)
        fx=-1 if cx>0 else 1;fz=-1 if cz>0 else 1
        t.chest(cx+fx*2,g+1,cz+fz*2,'west' if fx<0 else 'east','islet')
        rnd=random.Random(k+9);n=0 # a few exposed ores
        cells=[p for p in list(A) if abs(p[0]-cx)<9 and abs(p[2]-cz)<9 and p[1]<G-2 and A[p] in('deepslate','tuff','cobbled_deepslate','smooth_basalt','blackstone')]
        cells.sort();rnd.shuffle(cells)
        for p,o in zip(cells,['deepslate_gold_ore']*8+['deepslate_diamond_ore']*5+['deepslate_lapis_ore']*6+['deepslate_iron_ore']*10): A[p]=o
        for x in range(-9,10,6):
            for z in range(-9,10,6): t.set(cx+x,G-15,cz+z,'light[level=11]',True)
