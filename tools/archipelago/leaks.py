"""lists the open sides of water and lava sources; only the planned outlets should appear"""
import pickle
from paths import P
for w,f in(('yellow','water'),('green','water'),('red','lava')):
    A,_,_,_=pickle.load(open(P+f'parts/{w}.pkl','rb'))
    print(w,'open source sides:',[(x,y,z,a,c) for (x,y,z),b in A.items() if b==f and 90<y<106 for a,c in((1,0),(-1,0),(0,1),(0,-1)) if A.get((x+a,y,z+c)) is None and not (A.get((x+a,y-1,z+c)) or '').startswith(f)])
