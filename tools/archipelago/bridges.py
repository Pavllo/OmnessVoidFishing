from lib import *
TH={'R':dict(deck=['polished_blackstone_bricks','polished_blackstone_bricks','cracked_polished_blackstone_bricks','blackstone'],slab='polished_blackstone_brick_slab',edge=['red_nether_bricks','polished_blackstone'],wall='red_nether_brick_wall',under=['blackstone','polished_blackstone_bricks','basalt[axis=y]'],lamp='shroomlight',post='polished_blackstone_brick_wall',line='red_concrete'),
 'Y':dict(deck=['smooth_sandstone','cut_sandstone','smooth_sandstone','sandstone'],slab='smooth_sandstone_slab',edge=['mud_bricks','cut_sandstone'],wall='sandstone_wall',under=['sandstone','smooth_sandstone','cut_sandstone'],lamp='ochre_froglight[axis=y]',post='sandstone_wall',line='yellow_concrete'),
 'G':dict(deck=['spruce_planks','oak_planks','spruce_planks','moss_block'],slab='spruce_slab',edge=['stripped_dark_oak_wood[axis=y]','dark_oak_wood[axis=y]'],wall='oak_fence',under=['dark_oak_wood[axis=y]','mossy_cobblestone','oak_wood[axis=y]'],lamp='verdant_froglight[axis=y]',post='dark_oak_fence',line='lime_concrete'),
 'B':dict(deck=['stone_bricks','polished_andesite','stone_bricks','packed_ice'],slab='stone_brick_slab',edge=['snow_block','polished_andesite'],wall='stone_brick_wall',under=['stone_bricks','packed_ice','andesite'],lamp='sea_lantern',post='stone_brick_wall',line='blue_concrete'),
 'C':dict(deck=['deepslate_tiles','deepslate_bricks','deepslate_tiles','cracked_deepslate_tiles'],slab='deepslate_tile_slab',edge=['polished_deepslate','waxed_oxidized_cut_copper'],wall='deepslate_brick_wall',under=['deepslate_bricks','deepslate','amethyst_block'],lamp='pearlescent_froglight[axis=y]',post='deepslate_brick_wall',line='waxed_oxidized_cut_copper')}
def bridge(t,arena,pt,L,rise,A1,A2,gate=None):
    """pt(s,k)->(x,z). Deck 5 blocks wide, gentle half-block climb, the theme blends from island to island"""
    seen={}
    for i in range(int(L*4)+1):
        s=min(L,i/4);h=rise*math.sin(math.pi*s/L)
        for q in range(-14,15):
            k=q/4;x,z=pt(s,k);p=(round(x),round(z));e=math.hypot(p[0]-x,p[1]-z)
            if p not in seen or e<seen[p][0]: seen[p]=(e,h,k,s)
    for (x,z),(_,h,k,s) in seen.items():
        o=min(s,L-s);u=s/L;hh=int(h*2+.5);y=G+hh//2
        mid=1-abs(2*u-1)
        v=u+(n2(x,z,4,6)-.5)*.16
        th=TH[A1] if v<.36 else TH[A2] if v>.64 else TH['C']
        if A2=='C': th=TH[A1] if v<.62 else TH['C']
        def put(yy,b,f=False):
            if (x,yy,z) not in arena or arena[(x,yy,z)].startswith('light['): BR[(x,yy,z)]=(rotst(pick(b,x,yy,z),0),o)
        ed=abs(k)>2.55
        if abs(k)>3.4: continue
        si=int(round(s));seg=si%9
        edge_=ed and h2(x,z,4)<.96
        if not ed:
            line=abs(abs(k)-1.9)<.3 and seg in(0,1,2,3)
            put(y,th['line'] if line and not hh%2 else th['deck'])
            if hh%2: put(y+1,th['slab']+'[type=bottom]')
        else:
            put(y,th['edge'])
            if hh%2: put(y+1,th['edge'])
            top=y+(hh%2)
            broken=n2(si,int(k>0)*9,2.6,33)<.33 and seg!=4
            if seg==4: put(top+1,th['edge']);put(top+2,th['post']);put(top+3,th['post']);put(top+4,th['lamp']);put(top+5,th['slab']+'[type=bottom]')
            elif not broken: put(top+1,th['wall'])
        # ribs and arch below the deck
        dep=1+3.6*(1-mid)**2.4+(1.3 if si%9 in(4,5) else 0)-abs(k)*.45+(n2(x,z,2,8)-.5)*1.2
        for i in range(1,int(dep)+1): put(y-i,th['under'])
        if abs(k)<.3 and si%9==0 and 5<s<L-5:
            d=int(dep)+1
            for i in range(d,d+3): put(y-i,'iron_chain[axis=y]')
            put(y-d-3,'lantern[hanging=true]' if th is not TH['C'] and th is not TH['B'] else 'soul_lantern[hanging=true]')
    if gate: # crystal arch in the middle of the long bridges
        h=rise;y0=G+int(h*2+.5)//2
        def P(s,k,y,b):
            x,z=pt(s,k);p=(round(x),round(y),round(z))
            if p not in arena: BR[p]=(b,min(s,L-s))
        for sg in(-1,1):
            c=curve([(3.1,y0-3),(4.4,y0+3),(4.2,y0+7),(2.4,y0+10.2),(.9,y0+10.8)],10)
            for i,(k,y) in enumerate(c):
                for ds in(-.6,0,.6) if i<30 else (0,):
                    P(L/2+ds,sg*k,y,'polished_deepslate' if i<8 else 'polished_basalt[axis=y]' if i<26 else 'waxed_oxidized_copper')
                    if i<16: P(L/2+ds,sg*(k+.8),y,'deepslate_bricks')
        for dy,r in((7,0),(8,1),(9,1),(10,1),(11,1),(12,0),(13,0)):
            for a in range(-r,r+1):
                for b in range(-r,r+1):
                    if abs(a)+abs(b)<=r: P(L/2+a,b,y0+dy,'pearlescent_froglight[axis=y]' if a==b==0 and 7<dy<12 else 'amethyst_block' if dy<12 else 'purple_stained_glass')
def build(arena):
    t=T(0,0,0)
    # angle 0 = east (yellow), 90 = south (green), 180 = west (blue), 270 = north (red)
    order=['Y','G','B','R'];off=.335
    for k in range(4):
        a0=k*math.pi/2;L=D*(math.pi/2-2*off)
        bridge(t,arena,lambda s,q,a0=a0:((D-q)*math.cos(a0+off+s/D),(D-q)*math.sin(a0+off+s/D)),L,6,order[k],order[(k+1)%4],True)
        L2=D-RI-RC+9
        dx,dz=round(math.cos(a0)),round(math.sin(a0))
        bridge(t,arena,lambda s,q,dx=dx,dz=dz:(dx*(D-RI+5-s)-dz*q,dz*(D-RI+5-s)+dx*q),L2,3.5,order[k],'C')
    return t
