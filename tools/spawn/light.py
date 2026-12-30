"""Invisible light blocks: keeps the spawn readable at night, a warmer right side and a cooler left side."""
from lib import *
import collections
LV={'E':13,'S':10,'N':10,'W':10,'up':10,'down':7}
def build(step=5):
    keys=B.keys(); xs=[p[0] for p in keys]; zs=[p[2] for p in keys]; ys=[p[1] for p in keys]
    # outside air by flood fill on a coarse grid is not needed: skip rooms explicitly
    def room(x,y,z):
        if max(abs(x),abs(z))<=9 and y<77: return True
        if -26<=x<=-9 and 0<=z<=10 and y<16: return True
        if -26<=z<=-9 and 0<=x<=10 and y<16: return True
        if abs(x+22)<=4 and abs(z-6)<=4 and y<52: return True
        if abs(z+22)<=4 and abs(x-6)<=4 and y<58: return True
        return False
    occ={(p[0]//4,p[1]//4,p[2]//4) for p in keys}; near={(a+i,b+j,c+k) for a,b,c in occ for i,j,k in((0,0,0),(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))}
    n=0
    for x in range(min(xs)-3,max(xs)+4,step):
        for y in range(min(ys)-3,max(ys)+4,step):
            for z in range(min(zs)-3,max(zs)+4,step):
                if (x//4,y//4,z//4) not in near or (x,y,z) in B or room(x,y,z): continue
                best=0
                for d in range(1,5):
                    for dx,dy,dz,k in((-d,0,0,'E'),(0,0,-d,'S'),(0,0,d,'N'),(d,0,0,'W'),(0,-d,0,'up'),(0,d,0,'down')):
                        if (x+dx,y+dy,z+dz) in B: best=max(best,LV[k])
                    if best: break
                if best: S(x,y,z,'light[level=%d]'%best); n+=1
    print('lights',n)
