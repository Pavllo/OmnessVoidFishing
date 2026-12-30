"""dev helper: write only the difference to the world state (state.pkl) as datapack 'dev:NNN' tiles"""
import sys,pickle,os,shutil,gzip,struct,re,json,collections
sys.path.insert(0,'/home/user/spawn')
import design; from nbt import write_tiles
B=design.B; f='/home/user/spawn/state.pkl'
old=pickle.load(open(f,'rb')) if os.path.exists(f) and '--full' not in sys.argv else {}
D={p:s for p,s in B.items() if old.get(p)!=s}
D.update({p:'minecraft:air' for p in old if p not in B})
root='/home/user/spawn/dev/'; shutil.rmtree(root,ignore_errors=True)
n=write_tiles(D,root,'dev'); pickle.dump(B,open(f,'wb')); print('changed',len(D),'of',len(B),'tiles',n)
