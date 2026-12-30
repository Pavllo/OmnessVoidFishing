"""check_package.py <world>: compares a world that was unpacked from the ZIP and got its bridges with the map that was built"""
import sys,pickle,collections
from paths import P,REGION
from world import load
from lib import D
built,_=pickle.load(open(P+'parts/world.pkl','rb')) # read by verify.py while the bridges were up
got,entities=load(sys.argv[1]+'/'+REGION);name=lambda b:(b or 'air').split('[')[0]
diff=[(p,b,got.get(p)) for p,b in built.items() if name(b)!=name(got.get(p))]
print('package:',len(built),'blocks,',len(diff),'differences',diff[:10])
def place(q):
    x,z=q['x'],q['z']
    if abs(abs(x)-abs(z))<9 and abs(x)>30: return 'islet'
    if max(abs(x),abs(z))<30: return 'center'
    return 'red' if z<-abs(x) else 'green' if z>abs(x) else 'yellow' if x>0 else 'blue'
full=collections.defaultdict(collections.Counter)
for q in entities:
    if q['id']=='minecraft:chest' and q.get('Items'): full[place(q)][' '.join(sorted(f"{i['id'][10:]}*{i['count']}" for i in q['Items']))]+=1
for w,c in full.items(): print(w,dict(c))
teams=[full[w] for w in('red','yellow','green','blue')]
ok=not diff and all(t==teams[0] and sum(t.values())==4 for t in teams) and sum(full['center'].values())==8 and sum(full['islet'].values())==4
print('PACKAGE OK' if ok else 'PACKAGE FAILED');sys.exit(not ok)
