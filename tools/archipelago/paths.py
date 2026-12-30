"""Working directory of the generator, never in git: MAP_DIR or run/archipelago."""
import os
ROOT=os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..'))
P=os.path.join(os.environ.get('MAP_DIR') or os.path.join(ROOT,'run','archipelago'),'')
WORLD=P+'server/world/'
REGION='dimensions/minecraft/overworld/region'
PACK=WORLD+'datapacks/archipelago/'
OUT=P+'out/'
REPORT=P+'data/reports/blocks.json'
