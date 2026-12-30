from lib import *
def build():
    """storm vortex of clouds far below the map"""
    t=T(0,0,0);rnd=random.Random(1)
    Y0=G-52
    for x in range(-126,127):
        for z in range(-126,127):
            r=math.hypot(x,z)
            if r>126 or r<6: continue
            a=math.atan2(z,x)
            ph=(4*a+5.2*math.log(r/6))%(2*math.pi);arm=.5+.5*math.cos(ph)      # four arms
            n=n2(x,z,11,1)*.6+n2(x,z,5,2)*.4
            v=arm*.95+n*.95-1.08-(.35*smooth(95,126,r))
            if v<=0: continue
            th=min(3,int(v*7)+1);y=Y0+int(9*(r/126)**1.4)+int(3*(n2(x,z,14,5)-.5))
            for i in range(-(th//2),th-th//2):
                core=v>.28 and i==0
                if r<30: b='purple_stained_glass' if n>.5 else 'magenta_stained_glass' if n>.4 else 'light_blue_stained_glass'
                elif r<58: b='light_blue_stained_glass' if n>.55 else 'light_gray_stained_glass'
                else: b='white_stained_glass' if n>.42 else 'light_gray_stained_glass'
                if core and h2(x,z,7)<.05: b='pearlescent_froglight[axis=y]' if r<45 else 'sea_lantern'
                elif core and v>.42: b='white_wool' if r>58 else 'light_gray_wool' if r>30 else 'purple_wool'
                t.set(x,y+i,z,b)
    return t
