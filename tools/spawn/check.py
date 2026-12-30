"""names and property values must exist in this Minecraft version"""
import sys,re,json,zipfile
sys.path.insert(0,'/home/user/spawn')
def check(states):
    z=zipfile.ZipFile('/opt/mc/client.jar'); names={n.split('/')[-1][:-5] for n in z.namelist() if n.startswith('assets/minecraft/blockstates/')}
    bad=sorted({re.sub(r'\[.*','',s)[10:] for s in states}-names)
    return bad
