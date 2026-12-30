"""send the changes to the test server (differences only)"""
import sys,os,pickle
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import export
from paths import P,PACK
which=sys.argv[1].split(',');
st=P+'parts/placed.pkl';old=pickle.load(open(st,'rb')) if os.path.exists(st) else {}
fd=PACK+'data/dev/function';os.makedirs(fd,exist_ok=True)
for f in os.listdir(fd): os.remove(fd+'/'+f)
i=0;con=open(P+'console','w');names=[]
for w in which:
    A,BE,CH,BR=pickle.load(open(P+f'parts/{w}.pkl','rb'))
    o=old.get(w,({},{}))
    dead=[p for p in o[0] if p not in A];ch={p:b for p,b in A.items() if o[0].get(p)!=b or o[1].get(p)!=BE.get(p)}
    c=[f'setblock {x} {y} {z} air' for x,y,z in dead]+export.cmds(ch,{p:v for p,v in BE.items() if p in ch})
    print(w,'changed',len(ch),'removed',len(dead),'commands',len(c))
    for k in range(0,len(c),8000):
        n=f'{w}{k//8000}';open(f'{fd}/{n}.mcfunction','w').write('\n'.join(c[k:k+8000]));names.append(n)
    old[w]=(A,BE)
con.write('minecraft:reload\n'+''.join(f'function dev:{n}\n' for n in names));con.close()
pickle.dump(old,open(st,'wb'))
