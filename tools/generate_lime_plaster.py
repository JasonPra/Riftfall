"""Author a seamless warm lime-plaster texture with subtle trowel marks and fine aggregate."""
from pathlib import Path
from PIL import Image
import math,json
root=Path(__file__).resolve().parents[1]/'src/main/resources';a=root/'assets/riftfall';im=Image.new('RGB',(32,32))
for y in range(32):
 for x in range(32):
  grain=((x*17+y*29+x*y*7)%17-8)*.32
  trowel=2.1*math.sin(2*math.pi*(x+y)/32)+1.5*math.sin(2*math.pi*y/16)+.7*math.sin(2*math.pi*(x-2*y)/8)
  im.putpixel((x,y),tuple(round(c+grain+trowel) for c in (220,212,194)))
p=a/'textures/block/lime_plaster.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
def write(p,d):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(d,indent=2)+'\n')
write(a/'blockstates/lime_plaster.json',{'variants':{'':{'model':'riftfall:block/lime_plaster'}}})
write(a/'models/block/lime_plaster.json',{'parent':'minecraft:block/cube_all','textures':{'all':'riftfall:block/lime_plaster'}})
write(a/'models/item/lime_plaster.json',{'parent':'riftfall:block/lime_plaster'})
write(root/'data/riftfall/loot_table/blocks/lime_plaster.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'riftfall:lime_plaster'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
write(root/'data/riftfall/recipe/lime_plaster.json',{'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':'minecraft:calcite'},{'item':'minecraft:clay_ball'}],'result':{'id':'riftfall:lime_plaster','count':4}})
write(root/'data/minecraft/tags/block/mineable/pickaxe.json',{'replace':False,'values':['riftfall:lime_plaster']})
p=a/'lang/en_us.json';d=json.loads(p.read_text());d['block.riftfall.lime_plaster']='Lime Plaster';write(p,d)
