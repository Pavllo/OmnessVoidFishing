"""Voxel helpers: a dict of blocks, local frames (rotated / mirrored), and the shapes the spawn is built from."""
import math
from contextlib import contextmanager
B={}
def h(x,y=0,z=0,s=0):
    n=(int(x)*374761393+int(y)*668265263+int(z)*1103515245+int(s)*1274126177+12345)&0xffffffff
    n=((n^(n>>13))*1274126177)&0xffffffff; n=((n^(n>>15))*2246822519)&0xffffffff
    return ((n^(n>>16))&0xffff)/65536
def noise(x,y,z,s,seed=0):
    x,y,z=x/s,y/s,z/s; i,j,k=math.floor(x),math.floor(y),math.floor(z); f,g,e=x-i,y-j,z-k
    f=f*f*(3-2*f); g=g*g*(3-2*g); e=e*e*(3-2*e); t=0
    for a in(0,1):
        for b in(0,1):
            for c in(0,1): t+=h(i+a,j+b,k+c,seed+7)*(f if a else 1-f)*(g if b else 1-g)*(e if c else 1-e)
    return t
def mix(*w,seed=0):
    t=sum(b for _,b in w)
    def f(x,y,z):
        r=h(x,y,z,seed)*t
        for n,b in w:
            r-=b
            if r<=0: return n
        return w[0][0]
    return f
# ---- frames: local (t,y,k) -> world. right=+t, out=+k. world names east/south work the same way.
VEC={'east':(1,0),'west':(-1,0),'south':(0,1),'north':(0,-1),'right':(1,0),'left':(-1,0),'out':(0,1),'in':(0,-1)}
NAME={(1,0):'east',(-1,0):'west',(0,1):'south',(0,-1):'north'}
cur=[(1,0,0,1,0,0,0)]     # a,b,c,d,ox,oz,oy : X=a*t+b*k+ox  Z=c*t+d*k+oz
_cache={}
def st(s):
    if '[' not in s: return s
    a,b,c,d=cur[-1][:4]; key=(a,b,c,d,s)
    r=_cache.get(key)
    if r: return r
    n,p=s[:-1].split('['); o=[]
    for kv in p.split(','):
        k,v=kv.split('=')
        if k=='facing' and v in VEC: t,q=VEC[v]; v=NAME[(a*t+b*q,c*t+d*q)]
        elif k=='axis' and v in 'xztk': 
            t,q=(1,0) if v in 'xt' else (0,1); v='x' if a*t+b*q else 'z'
        elif k in VEC: t,q=VEC[k]; k=NAME[(a*t+b*q,c*t+d*q)]
        o.append(k+'='+v)
    r=_cache[key]=n+'['+','.join(o)+']'; return r
def W(x,z):
    a,b,c,d,ox,oz,_=cur[-1]; return a*x+b*z+ox,c*x+d*z+oz
def S(x,y,z,s):
    X,Z=W(x,z); y+=cur[-1][6]
    if callable(s): s=s(X,y,Z)
    if s is None: return
    if s=='air': B.pop((X,y,Z),None)
    else: B[X,y,Z]=st(s)
def G(x,y,z):
    X,Z=W(x,z); return B.get((X,y+cur[-1][6],Z))
def P(x,y,z,s):
    """put only into empty space"""
    if G(x,y,z) is None: S(x,y,z,s)
@contextmanager
def frame(m,ox=0,oz=0,oy=0):
    a,b,c,d,x0,z0,y0=cur[-1]; e,f,g,i=m
    cur.append((a*e+b*g,a*f+b*i,c*e+d*g,c*f+d*i,a*ox+b*oz+x0,c*ox+d*oz+z0,y0+oy))
    try: yield
    finally: cur.pop()
ID=(1,0,0,1); MIR=(0,1,1,0)
ROT={'S':(1,0,0,1),'E':(0,1,-1,0),'N':(-1,0,0,-1),'W':(0,-1,1,0)}
def wall(side,p):
    """frame of a wall: t to the right seen from outside, k outwards, k=0 is the wall plane at distance p"""
    a,b,c,d=ROT[side]; return frame((a,b,c,d),b*p,d*p)
def at(x,z,y=0): return frame(ID,x,z,y)
def box(x0,x1,y0,y1,z0,z1,s):
    for x in range(min(x0,x1),max(x0,x1)+1):
        for y in range(min(y0,y1),max(y0,y1)+1):
            for z in range(min(z0,z1),max(z0,z1)+1): S(x,y,z,s)
def shell(x0,x1,y0,y1,z0,z1,s):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            if x in(x0,x1) or z in(z0,z1): box(x,x,y0,y1,z,z,s)
def ring(c,y,s,cx=0,cz=0,cut=0):
    for i in range(-c,c+1):
        for j in range(-c,c+1):
            if max(abs(i),abs(j))==c and abs(i)+abs(j)<=2*c-cut: S(cx+i,y,cz+j,s)
def slab(c,y,s,cx=0,cz=0,cut=0,hole=-1):
    for i in range(-c,c+1):
        for j in range(-c,c+1):
            if max(abs(i),abs(j))>hole and abs(i)+abs(j)<=2*c-cut: S(cx+i,y,cz+j,s)
def eaves(c,y,stairs,cx=0,cz=0,half='top',inward=True):
    """a ring of stairs, high side towards the building (top half = overhang under a cornice)"""
    for i in range(-c,c+1):
        for x,z,f in((i,c,'north'),(i,-c,'south'),(c,i,'west'),(-c,i,'east')):
            S(cx+x,y,cz+z,'%s[facing=%s,half=%s]'%(stairs,f,half))
def gear(ct,cy,k,r,s,n=None,spokes=4,hub=None,thick=1,flat=False,rim=2.2,phase=0.,sp=.75,axle=None):
    n=n or max(6,round(r*2)); R=int(r+2)
    for i in range(-R,R+1):
        for j in range(-R,R+1):
            d=math.hypot(i,j); a=math.atan2(j,i)+phase
            if d>r+.6: continue
            if d>r-.55:
                if math.cos(a*n)<=.02: continue
            elif d<r-.55-rim and d>1.9:
                on=False
                for q in range(spokes):
                    w=q*2*math.pi/spokes+(math.pi/2)
                    if i*math.cos(w)+j*math.sin(w)>0 and abs(-i*math.sin(w)+j*math.cos(w))<sp: on=True
                if not on: continue
            if r>3.4 and d<.5 and axle is None: continue
            if r<=3.4 and d<.5: continue
            t=hub if hub and .5<=d<1.9 else s
            for q in range(thick):
                if flat: S(ct+i,cy+q,k+j,t)
                else: S(ct+i,cy+j,k+q,t)
    if axle:
        for q in range(thick+1):
            if flat: S(ct,cy+q,k,axle)
            else: S(ct,cy,k+q,axle)
CU='waxed_cut_copper'; CB='waxed_copper_block'; CH='waxed_chiseled_copper'
def pipe(pts,w=2,s=CB,j=CU,every=5):
    x,y,z=pts[0]
    def put(t):
        for a in range(w):
            for b in range(w):
                for c in range(w): S(x+a,y+b,z+c,t)
    put(j)
    n=0
    for a,b,c in pts[1:]:
        while (x,y,z)!=(a,b,c):
            x+=(a>x)-(a<x); y+=(b>y)-(b<y); z+=(c>z)-(c<z); n+=1
            put(j if n%every==0 else s)
        put(j)
def flange(x,y,z,w=2,s=CU):
    """collar round a vertical pipe whose low corner is x,z"""
    for a in range(-1,w+1):
        for b in range(-1,w+1):
            if (a in(-1,w)) and (b in(-1,w)): continue
            if a in(-1,w) or b in(-1,w): S(x+a,y,z+b,s)
def chain(p,q,sag=0,s='iron_chain'):
    """grid path from p to q, one axis per step, optionally hanging down in the middle"""
    x0,y0,z0=p; x1,y1,z1=q; n=max(1,abs(x1-x0)+abs(z1-z0)); X,Y,Z=p; N=n*4; last=None
    def go(ax,d):
        nonlocal X,Y,Z
        P(X,Y,Z,'%s[axis=%s]'%(s,ax))
        if ax=='x': X+=d
        elif ax=='z': Z+=d
        else: Y+=d
    for k in range(1,N+1):
        t=k/N; fx=x0+(x1-x0)*t; fz=z0+(z1-z0)*t; fy=y0+(y1-y0)*t-sag*4*t*(1-t)
        while abs(fy-Y)>=.75: go('y',1 if fy>Y else -1)
        ex,ez=fx-X,fz-Z
        while abs(ex)>.51 or abs(ez)>.51:
            if abs(ex)>=abs(ez): go('x',1 if ex>0 else -1)
            else: go('z',1 if ez>0 else -1)
            ex,ez=fx-X,fz-Z
    P(X,Y,Z,'%s[axis=y]'%s)
