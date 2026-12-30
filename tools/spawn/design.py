import sys,time
sys.path.insert(0,'/home/user/spawn')
from lib import B
import island
T=time.time(); SOLID=island.build(); print('island',len(B),round(time.time()-T,1),'s')
parts=[]
for name in('tower','portals','docks','air','props','light'):
    try: m=__import__(name)
    except ModuleNotFoundError as e:
        if e.name!=name: raise
        print('no',name); continue
    n=len(B); t=time.time(); m.build(); print(name,len(B)-n,round(time.time()-t,1),'s')
    if name=='portals': island.hanging()
B={k:('minecraft:'+v) for k,v in B.items()}
