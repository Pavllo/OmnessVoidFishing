"""Building blocks for the Olujni arhipelag map (an original map)."""
import math, random, json, functools
G=100; D=88; RI=32; RC=24
A={}; BE={}; BR={}
F=['north','east','south','west']
SIDES={'left':0}

# ---------- noise ----------
def h2(x,z,s=0):
    s=int(s*10) if isinstance(s,float) else s
    n=(x*374761393+z*668265263+s*982451653)&0xffffffff; n=((n^(n>>13))*1274126177)&0xffffffff
    return ((n^(n>>16))&0xffff)/65535
@functools.lru_cache(1<<20)
def h3(x,y,z,s=0): return h2(x+y*57,z+y*131,s+y*7)
def _s(u): return u*u*(3-2*u)
def n2(x,z,sc,s=0):
    x/=sc;z/=sc;a,b=math.floor(x),math.floor(z);u,v=_s(x-a),_s(z-b)
    return (h2(a,b,s)*(1-u)+h2(a+1,b,s)*u)*(1-v)+(h2(a,b+1,s)*(1-u)+h2(a+1,b+1,s)*u)*v
def n3(x,y,z,sc,s=0):
    x/=sc;y/=sc;z/=sc;a,c,b=math.floor(x),math.floor(y),math.floor(z);u,w,v=_s(x-a),_s(y-c),_s(z-b)
    def L(c): return (h3(a,c,b,s)*(1-u)+h3(a+1,c,b,s)*u)*(1-v)+(h3(a,c,b+1,s)*(1-u)+h3(a+1,c,b+1,s)*u)*v
    return L(c)*(1-w)+L(c+1)*w
def clamp(v,a=0,b=1): return a if v<a else b if v>b else v
def smooth(a,b,v): return _s(clamp((v-a)/(b-a)))
def lerp(a,b,t): return a+(b-a)*t

# ---------- textures ----------
def tex(pal,sc=4,seed=0,jit=.3,con=1.8):
    n=len(pal)
    def f(x,y,z):
        v=(n3(x,y,z,sc,seed)-.5)*con+.5+(random.random()-.5)*jit
        return pal[clamp(int(v*n),0,n-1)]
    return f
def grady(pal,y0,y1,sc=3,seed=0,spread=.22,jit=.1):
    n=len(pal)
    def f(x,y,z):
        t=(y-y0)/(y1-y0)+(n3(x,y,z,sc,seed)-.5)*2*spread+(random.random()-.5)*jit
        return pal[clamp(int(t*n),0,n-1)]
    return f
def pick(b,x=0,y=0,z=0):
    if callable(b): return b(x,y,z)
    return b if isinstance(b,str) or b is None else random.choice(b)

# ---------- rotation ----------
def rotst(b,r):
    if '[' not in b or r==0: return b
    n,s=b[:-1].split('['); o=[]
    for kv in s.split(','):
        k,v=kv.split('=')
        if k=='facing' and v in F: v=F[(F.index(v)+r)%4]
        elif k=='axis' and r%2 and v in 'xz': v='z' if v=='x' else 'x'
        elif k=='rotation': v=str((int(v)+4*r)%16)
        elif k in F: k=F[(F.index(k)+r)%4]
        o.append(k+'='+v)
    return n+'['+','.join(o)+']'
def rotp(x,z,r):
    for _ in range(r%4): x,z=-z,x
    return x,z

class T:
    def __init__(s,cx,cz,r,y=0): s.c=(cx,cz); s.r=r; s.y=y; s.tag={}
    def w(s,x,z):
        x,z=rotp(x,z,s.r); return x+s.c[0],z+s.c[1]
    def key(s,x,y,z):
        X,Z=s.w(round(x),round(z)); return (X,round(y)+s.y,Z)
    def set(s,x,y,z,b,keep=False,nbt=None):
        x,y,z=round(x),round(y),round(z); k=s.key(x,y,z)
        if keep and k in A: return False
        v=pick(b,x,y,z)
        BE.pop(k,None)
        if v is None: A.pop(k,None)
        else:
            A[k]=rotst(v,s.r)
            if nbt: BE[k]=nbt
        return True
    def get(s,x,y,z): return A.get(s.key(x,y,z))
    def solid(s,x,y,z):
        b=s.get(x,y,z)
        return b is not None and not any(w in b for w in NONSOLID)
    def box(s,x0,y0,z0,x1,y1,z1,b,keep=False):
        for x in range(min(x0,x1),max(x0,x1)+1):
            for y in range(min(y0,y1),max(y0,y1)+1):
                for z in range(min(z0,z1),max(z0,z1)+1): s.set(x,y,z,b,keep)
    def disc(s,cx,cz,r,y,b,keep=False,inner=-1):
        R=math.ceil(r)
        for x in range(-R,R+1):
            for z in range(-R,R+1):
                d=math.hypot(x,z)
                if inner<d<=r+.3: s.set(cx+x,y,cz+z,b,keep)
    def cyl(s,cx,cz,r,y0,y1,b,hollow=False,keep=False):
        for y in range(y0,y1+1): s.disc(cx,cz,r,y,b,keep,r-.8 if hollow else -1)
    def ball(s,cx,cy,cz,r,b,ry=None,keep=False,rough=0,seed=0,top=False,sc=2.5):
        ry=ry or r;R=math.ceil(r+1);Y=math.ceil(ry+1)
        for x in range(-R,R+1):
            for z in range(-R,R+1):
                for y in range(0 if top else -Y,Y+1):
                    d=math.sqrt((x/r)**2+(z/r)**2+(y/ry)**2)
                    if rough: d+=(n3(cx+x,cy+y,cz+z,sc,seed)-.5)*2*rough
                    if d<=1.03: s.set(cx+x,cy+y,cz+z,b,keep)
    def limb(s,pts,rads,b,keep=False):
        """rounded limb through points with a changing radius"""
        for i in range(len(pts)-1):
            p,q=pts[i],pts[i+1];r0,r1=rads[i],rads[i+1];m=max(r0,r1)
            v=[q[k]-p[k] for k in range(3)];l2=sum(a*a for a in v) or 1e-9
            lo=[math.floor(min(p[k],q[k])-m) for k in range(3)];hi=[math.ceil(max(p[k],q[k])+m) for k in range(3)]
            for x in range(lo[0],hi[0]+1):
                for y in range(lo[1],hi[1]+1):
                    for z in range(lo[2],hi[2]+1):
                        u=clamp(((x-p[0])*v[0]+(y-p[1])*v[1]+(z-p[2])*v[2])/l2)
                        d=math.dist((x,y,z),[p[k]+v[k]*u for k in range(3)])
                        if d<=lerp(r0,r1,u): s.set(x,y,z,b,keep)
        for i in range(len(pts)-1): # thin parts stay connected
            if min(rads[i],rads[i+1])<.8: s.line(pts[i],pts[i+1],b,keep)
    def ring3(s,c,n,r,b,w=.55,inner=-1,keep=False):
        """disc perpendicular to n (rings around a tube)"""
        L=math.sqrt(sum(a*a for a in n));n=[a/L for a in n];R=math.ceil(r)+1
        for x in range(round(c[0])-R,round(c[0])+R+1):
            for y in range(round(c[1])-R,round(c[1])+R+1):
                for z in range(round(c[2])-R,round(c[2])+R+1):
                    v=(x-c[0],y-c[1],z-c[2]);h=sum(a*b_ for a,b_ in zip(v,n))
                    if abs(h)<=w and inner<math.sqrt(max(0,sum(a*a for a in v)-h*h))<=r: s.set(x,y,z,b,keep)
    def underlight(s,step=5,lvl=13,drop=2):
        """invisible light below the island so the underside is not black"""
        for (x,z) in s.H:
            if x%step==0 and z%step==0:
                y=G-1
                while s.get(x,y,z): y-=1
                if all(s.get(x,y-k,z) is None for k in range(1,drop+1)): s.set(x,y-drop,z,f'light[level={lvl}]')
        for (x,z) in s.H: # side rocks
            if s.E.get((x,z),0)>.93 and (x*3+z)%6==0:
                r=math.hypot(x,z);X,Z=round(x*(1+4/r)),round(z*(1+4/r))
                if s.get(X,G-7,Z) is None: s.set(X,G-7,Z,f'light[level={lvl}]')
    def line(s,p,q,b,keep=False):
        n=max(1,math.ceil(max(abs(p[k]-q[k]) for k in range(3))))
        for i in range(n+1): s.set(*[lerp(p[k],q[k],i/n) for k in range(3)],b,keep)
    def sculpt(s,lo,hi,sdf,b,keep=False):
        for x in range(lo[0],hi[0]+1):
            for y in range(lo[1],hi[1]+1):
                for z in range(lo[2],hi[2]+1):
                    if sdf(x,y,z)<=0: s.set(x,y,z,b,keep)
    def top(s,x,z,hi=70,lo=-50):
        for y in range(G+hi,G+lo,-1):
            if s.get(x,y,z): return y
        return None
    def chest(s,x,y,z,f='south',loot='kit',kind='chest'):
        s.set(x,y,z,f'{kind}[facing={f}]'); CH[s.key(x,y,z)]=loot
CH={}
NONSOLID=('water','lava','grass[','short_','tall_','fern','vine','lantern','torch','carpet','dandelion','poppy','daisy','bluet','tulip','cornflower','allium','orchid','lily','snow[','chain','banner','fence','wall','rail','rod','coral[','bush','roots','sprouts','campfire','petals','wildflowers','litter','icicle','cluster','bud','candle','button','fungus','shrub','cane','dripleaf','sapling','spike','dripstone[')

def curve(ctrl,n=24):
    """Catmull-Rom through the control points"""
    P=[ctrl[0]]+list(ctrl)+[ctrl[-1]];o=[]
    for i in range(1,len(P)-2):
        for j in range(n):
            t=j/n
            o.append(tuple(.5*((2*P[i][k])+(-P[i-1][k]+P[i+1][k])*t+(2*P[i-1][k]-5*P[i][k]+4*P[i+1][k]-P[i+2][k])*t*t+(-P[i-1][k]+3*P[i][k]-3*P[i+1][k]+P[i+2][k])*t**3) for k in range(len(P[0]))))
    o.append(tuple(ctrl[-1]));return o

# ---------- terrain ----------
def pathdist(x,z):
    a=min(abs(math.hypot(x,z-D)-D),max(0,math.hypot(x,z-9)-3.2)); return min(a,abs(x)) if z>0 else a
def edge(a,x,z,R,seed):
    return R*(1+.05*math.sin(3*a+seed)+.035*math.sin(5*a+2.1*seed)+.02*math.sin(11*a+seed*3))+(n2(x,z,5,seed)-.5)*3.5
def terrain(t,R,seed,hf,surf,under,depth,nl=15,flat=3.5,lobe=.8,pd=pathdist):
    rnd=random.Random(seed*77)
    lob=[]
    for _ in range(nl):
        a=rnd.random()*6.283;r=R*.72*math.sqrt(rnd.random());lob.append((r*math.cos(a),r*math.sin(a),rnd.uniform(2.6,5.5),depth*rnd.uniform(.3,lobe)*(1-.45*r/R)))
    H={};E={}
    for x in range(-R-6,R+7):
        for z in range(-R-6,R+7):
            r=math.hypot(x,z);e=edge(math.atan2(z,x),x,z,R,seed)
            if r>e: continue
            q=r/e;p=pd(x,z);h=hf(x,z)*smooth(flat,flat+5,p)
            if q>.94 and p>flat: h-=1+(q>.98)
            H[x,z]=round(h);E[x,z]=q
    for (x,z),h in H.items():
        q=E[x,z]
        d=2+depth*max(0,1-q**2.1)**1.25*(.45+.55*n2(x,z,6,seed+3)+.15*n2(x,z,2.2,seed+4))
        for lx,lz,lr,ll in lob:
            c=math.hypot(x-lx,z-lz)/lr
            if c<1: d+=ll*(1-c)**1.35*(.8+.4*h2(x,z,seed))
        d=int(d)
        sl=max(abs(h-H.get((x+a,z+b),h-3)) for a,b in((1,0),(-1,0),(0,1),(0,-1)))
        lowest=min([H.get((x+a,z+b),h) for a,b in((1,0),(-1,0),(0,1),(0,-1))])
        t.set(x,G+h,z,surf(x,z,h,sl,q))
        for y in range(G+h-1,G-d-1,-1):
            t.set(x,y,z,under(x,y,z,G+h-y,(G-y)/depth, y==G-d))
    t.H=H;t.E=E;t.bot={k:G-2 for k in H}
    return H
def stonelike(b): return b and any(b.startswith(w) for w in t_stone)
t_stone=('stone','deepslate','tuff','andesite','diorite','granite','basalt','smooth_basalt','blackstone','sandstone','smooth_sandstone','terracotta','yellow_terracotta','orange_terracotta','brown_terracotta','white_terracotta','red_terracotta','packed_ice','calcite','cobbled_deepslate','mossy_cobblestone','cinnabar','cobblestone','sulfur')
QUOTA={'coal_ore':70,'iron_ore':80,'copper_ore':30,'gold_ore':36,'redstone_ore':24,'lapis_ore':24,'diamond_ore':20,'emerald_ore':6}
def ores(t,seed,R):
    """the same number of ores on every team island, in veins"""
    rnd=random.Random(seed); cnt={}
    cells=[(x,z) for (x,z) in t.H if math.hypot(x,z)<R*.85]
    for ore,q in QUOTA.items():
        n=0;tries=0
        while n<q and tries<60000:
            tries+=1
            x,z=rnd.choice(cells);y=G-rnd.randint(3,20)
            for _ in range(rnd.randint(2,6)):
                if n>=q: break
                if stonelike(t.get(x,y,z)) and (y<G-2): t.set(x,y,z,ore);n+=1
                d=rnd.choice(((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)));x+=d[0];y+=d[1];z+=d[2]
        cnt[ore]=n
    return cnt
def river(t,pts,w,fluid,bed,bank,level=None,only=None):
    """channel with fluid: pts=(x,z), the level follows the terrain and never rises"""
    P=curve(pts,20);lv=[];cur=99
    for x,z in P:
        k=(round(x),round(z)); h=t.H.get(k)
        if h is not None: cur=min(cur,h)
        lv.append(cur)
    cells={}
    for i,(x,z) in enumerate(P):
        for a in range(-3,4):
            for b in range(-3,4):
                X,Z=round(x)+a,round(z)+b;d=math.hypot(X-x,Z-z)
                if d<=w and (X,Z) in t.H and ((X,Z) not in cells or d<cells[X,Z][0]): cells[X,Z]=(d,lv[i])
    for (x,z),(d,l) in cells.items():
        for y in range(G+l+1,G+l+40): t.set(x,y,z,None)
        t.set(x,G+l-1,z,bed);t.set(x,G+l,z,fluid)
    for (x,z),(d,l) in cells.items():
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            k=(x+a,z+b)
            if k in cells or k not in t.H: continue
            for y in range(G+min(l,t.H[k])-1,G+l+1):
                if not t.solid(k[0],y,k[1]): t.set(k[0],y,k[1],bank)
    t.tag.setdefault('river',{}).update({k:v[1] for k,v in cells.items()})
    return cells
def seal(t,fluid,bank):
    """close every source side from which the fluid would fall into the void instead of the basin"""
    n=0
    for (X,y,Z),b in list(A.items()):
        if b!=fluid or y<G-12: continue
        for a,c in((1,0),(-1,0),(0,1),(0,-1)):
            k=(X+a,y,Z+c)
            if A.get(k) is not None: continue
            yy=y-1
            while yy>40 and A.get((X+a,yy,Z+c)) is None: yy-=1
            if A.get((X+a,yy,Z+c))!=fluid: A[k]=pick(bank,*k);n+=1
    return n
def paths(t,pal,w=2.6,extra=()):
    done=set()
    for (x,z),h in t.H.items():
        d=pathdist(x,z)
        for px,pz,pr in extra: d=min(d,math.hypot(x-px,z-pz)-pr+w)
        if d<=w+(n2(x,z,2,5)-.5)*1.4 and (x,z) not in t.tag.get('river',{}):
            t.set(x,G+h,z,pal); done.add((x,z))
    t.tag['path']=done
    return done
def scatter(t,n,rmax,on,what,seed,cond=None):
    rnd=random.Random(seed);c=0
    for _ in range(n*12):
        if c>=n: break
        x,z=rnd.randint(-rmax,rmax),rnd.randint(-rmax,rmax)
        if (x,z) not in t.H or (x,z) in t.tag.get('path',()) or (cond and not cond(x,z)): continue
        y=t.top(x,z)
        if y is None: continue
        b=t.get(x,y,z)
        if b and any(b==o or b.startswith(o+'[') for o in on):
            w=rnd.choice(what)
            if callable(w): w(x,y+1,z)
            elif w=='tall': t.set(x,y+1,z,'tall_grass[half=lower]');t.set(x,y+2,z,'tall_grass[half=upper]')
            elif w.startswith('2:'): t.set(x,y+1,z,w[2:]+'[half=lower]');t.set(x,y+2,z,w[2:]+'[half=upper]')
            else: t.set(x,y+1,z,w)
            c+=1
def clear_above(t,x,z,y0,y1):
    for y in range(y0,y1+1): t.set(x,y,z,None)
def gable(t,x0,x1,z0,z1,y,ax,mat,wall,over=1,half=None):
    """gable roof; mat = base name (such as 'spruce'), the ridge runs along axis ax"""
    st,sl,pl=mat
    a0,a1,b0,b1=(x0,x1,z0,z1) if ax=='x' else (z0,z1,x0,x1)
    n=(b1-b0+1)
    f0,f1=('south','north') if ax=='x' else ('east','west')
    def S(a,yy,b,v):
        t.set(*((a,yy,b) if ax=='x' else (b,yy,a)),v)
    i=0
    while True:
        lo,hi=b0-1+i,b1+1-i
        if lo>hi: break
        for a in range(a0-over,a1+over+1):
            if lo==hi: S(a,y+i,lo,sl+'[type=bottom]')
            else:
                S(a,y+i,lo,f'{st}[facing={f0}]');S(a,y+i,hi,f'{st}[facing={f1}]')
                if a in(a0-over,a1+over) and hi-lo>2: S(a,y+i,lo+1,f'{st}[facing={f1},half=top]');S(a,y+i,hi-1,f'{st}[facing={f0},half=top]')
        for a in(a0,a1):
            for b in range(lo+1,hi): S(a,y+i,b,wall)
        i+=1
    return y+i
def banner(t,x,y,z,col,rot=None,facing=None,pat=()):
    p='{patterns:['+','.join('{pattern:"minecraft:%s",color:"%s"}'%(a,c) for a,c in pat)+']}'
    if facing: t.set(x,y,z,f'{col}_wall_banner[facing={facing}]',nbt=p)
    else: t.set(x,y,z,f'{col}_banner[rotation={rot}]',nbt=p)
def tip(t,x,y,z,n,block='pointed_dripstone',up=False):
    """spike with the right thickness; y is where it touches the surface"""
    d=1 if up else -1; v='up' if up else 'down'
    for i in range(n):
        k=n-1-i
        th='tip' if k==0 else 'frustum' if k==1 else 'base' if i==0 else 'middle'
        t.set(x,y+d*i,z,f'{block}[thickness={th},vertical_direction={v}]')
def hang(t,x,y,z,n,end='lantern[hanging=true]',ch='iron_chain[axis=y]'):
    for i in range(n): t.set(x,y-i,z,ch)
    t.set(x,y-n,z,end)
def islet(t,cx,cz,y,r,d,top,rock,seed,basin=None,liquid=None):
    """small islet; with a basin it catches a waterfall"""
    for x in range(-int(r)-2,int(r)+3):
        for z in range(-int(r)-2,int(r)+3):
            q=math.hypot(x,z)/(r*(1+(n2(cx+x,cz+z,3,seed)-.5)*.35))
            if q>1: continue
            dd=int(1+d*(1-q**1.8)*(.6+.6*n2(cx+x,cz+z,2.5,seed+1)))
            for i in range(dd+1): t.set(cx+x,y-i,cz+z,top if i==0 else rock)
            if basin:
                qq=math.hypot(x,z)/basin
                if qq<=1: t.set(cx+x,y,cz+z,liquid);t.set(cx+x,y-1,cz+z,rock);t.set(cx+x,y-2,cz+z,rock,True)
                elif qq<=1.6 and (x+z)%2==0: t.set(cx+x,y+1,cz+z,rock)
    if basin: # close the basin rim
        for x in range(-int(r)-2,int(r)+3):
            for z in range(-int(r)-2,int(r)+3):
                if math.hypot(x,z)<=basin:
                    for a,b in((1,0),(-1,0),(0,1),(0,-1)):
                        if t.get(cx+x+a,y,cz+z+b) is None: t.set(cx+x+a,y,cz+z+b,rock);t.set(cx+x+a,y-1,cz+z+b,rock,True)
def mine(t,ex,ez,dx,mat,seed):
    """mine: stairs down from the entrance and a gallery below the island"""
    floor,post,beam,lamp,stair,slab=mat
    x,z,y=ex,ez,G+t.H.get((ex,ez),0)
    n=9
    for i in range(n+1): # stairs
        for w in(-1,0,1):
            X=x+dx*i
            for h in range(1,5): t.set(X,y-i+h,z+w,None)
            t.set(X,y-i,z+w,f'{stair}[facing={"west" if dx>0 else "east"}]' if i else floor)
            t.set(X,y-i-1,z+w,floor)
    y0=y-n
    X0=x+dx*(n+1);gal=[]
    pts=curve([(X0,z),(X0+dx*5,z-3),(X0+dx*9,z-9),(X0+dx*7,z-16),(X0+dx*2,z-19)],16)
    for i,(px,pz) in enumerate(pts):
        for a in range(-2,3):
            for b in range(-2,3):
                if math.hypot(a,b)<=1.9:
                    cx,cz=round(px)+a,round(pz)+b
                    if min(t.E.get((cx+u,cz+v),1) for u in(-2,2) for v in(-2,2))>.86: continue
                    for h in range(1,4): 
                        if abs(math.hypot(a,b))<1.6 or h<3: t.set(cx,y0+h,cz,None)
                    t.set(cx,y0,cz,floor);gal.append((cx,cz))
        if i%16==8:
            nx=pts[min(i+1,len(pts)-1)];ang=math.atan2(nx[1]-pz,nx[0]-px)
            for s in(-1,1):
                qx,qz=round(px-math.sin(ang)*2*s),round(pz+math.cos(ang)*2*s)
                for h in(1,2,3): t.set(qx,y0+h,qz,post)
            for s in(-1,0,1): t.set(px-math.sin(ang)*s,y0+4,pz+math.cos(ang)*s,beam)
            t.set(px,y0+3,pz,lamp+'[hanging=true]' if lamp=='lantern' else lamp)
    for i,(px,pz) in enumerate(pts):
        if i%8==0 and t.get(px,y0+2,pz) is None: t.set(px,y0+2,pz,'light[level=11]')
    for px,pz in reversed(pts):
        px,pz=round(px),round(pz)
        if (px,pz) in gal and all(t.get(px,y0+h,pz) is None for h in(1,2)): break
    t.chest(px,y0+1,pz,'south','mine')
    if t.get(px+1,y0+1,pz) is None: t.set(px+1,y0+1,pz,'crafting_table')
    return y0
