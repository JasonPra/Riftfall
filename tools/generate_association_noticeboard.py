"""Generate the original framed noticeboard model, shaded bulletin texture and item data."""
from PIL import Image,ImageDraw
from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]/'src/main/resources';a=root/'assets/riftfall'
p=a/'textures/block';p.mkdir(parents=True,exist_ok=True)
im=Image.new('RGBA',(32,32),(104,76,48));d=ImageDraw.Draw(im)
for y in range(32):
 for x in range(32):
  if (x*7+y*13)%11<3:d.point((x,y),fill=(116,85,52))
for box in [(3,5,13,20),(17,3,28,16),(14,20,25,29)]:
 x,y,x2,y2=box;d.rectangle((x+1,y+1,x2+1,y2+1),fill=(61,43,32));d.rectangle(box,fill=(216,202,158));d.rectangle((x+1,y+3,x2-1,y+3),fill=(92,72,56));
 for yy in range(y+6,y2-1,3):d.line((x+2,yy,x2-2,yy),fill=(139,116,81))
 d.rectangle((x+4,y,x+5,y+1),fill=(174,124,50))
im.save(p/'association_notices.png')
model={'parent':'minecraft:block/block','textures':{'wood':'minecraft:block/spruce_planks','notices':'riftfall:block/association_notices','particle':'minecraft:block/spruce_planks'},'elements':[]}
def elem(fr,to,tex):return {'from':fr,'to':to,'faces':{f:{'texture':'#'+tex} for f in ['north','south','east','west','up','down']}}
model['elements']=[elem([1,2,15],[15,14,16],'wood'),elem([2,3,14.9],[14,13,15],'notices'),elem([1,2,14],[2,14,16],'wood'),elem([14,2,14],[15,14,16],'wood'),elem([2,2,14],[14,3,16],'wood'),elem([2,13,14],[14,14,16],'wood')]
# Map the complete bulletin texture to the front face rather than a thin atlas strip.
model['elements'][1]['faces']['north']['uv']=[0,0,16,16]
def write(path,obj):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,indent=2)+'\n')
write(a/'models/block/association_noticeboard.json',model)
write(a/'models/item/association_noticeboard.json',{'parent':'riftfall:block/association_noticeboard'})
write(a/'blockstates/association_noticeboard.json',{'variants':{f'facing={f}':{'model':'riftfall:block/association_noticeboard','y':r} for f,r in [('north',0),('east',90),('south',180),('west',270)]}})
write(root/'data/riftfall/loot_table/blocks/association_noticeboard.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'riftfall:association_noticeboard'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
write(root/'data/riftfall/recipe/association_noticeboard.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['PPP','PAP','PPP'],'key':{'P':{'tag':'minecraft:planks'},'A':{'item':'minecraft:paper'}},'result':{'id':'riftfall:association_noticeboard','count':1}})
lang=a/'lang/en_us.json';d=json.loads(lang.read_text());d['block.riftfall.association_noticeboard']='Association Noticeboard';lang.write_text(json.dumps(d,indent=2,ensure_ascii=False)+'\n')
