"""build.py red,yellow,...: writes parts/<name>.pkl with the blocks, block data, chests and bridge steps"""
import sys,os,time,importlib,pickle
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from lib import *; import export
from paths import P
which=sys.argv[1].split(',');random.seed(7);t0=time.time()
os.makedirs(P+'parts',exist_ok=True)
for w in which:
    A.clear();BE.clear();CH.clear();BR.clear();random.seed(7)
    m=importlib.import_module(w)
    if w=='bridges':
        ar={}
        for q in('red','yellow','green','blue','center'): ar.update(pickle.load(open(P+f'parts/{q}.pkl','rb'))[0])
        t=m.build(ar);A.update({p:b for p,(b,o) in BR.items()})
    else: t=m.build()
    bad=export.check(A)
    print(w,len(A),'blocks',getattr(t,'ores',''),'BAD STATES:' if bad else 'ok',bad,round(time.time()-t0,1),'s')
    pickle.dump((dict(A),dict(BE),dict(CH),dict(BR)),open(P+f'parts/{w}.pkl','wb'))
    if bad: sys.exit(1)
