"""Layered kite shield with a shaded cloth face, metal rim and real rear grip."""
from pathlib import Path
import json,random
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
assets=ROOT/'src/main/resources/assets/riftfall'
texture=assets/'textures/item';texture.mkdir(exist_ok=True)
rng=random.Random(481)
face=Image.new('RGBA',(32,64))
for y in range(64):
 for x in range(32):
  n=rng.randint(-5,5);light=1.13-.32*x/31-.1*y/63
  base=(28,64,90)
  color=tuple(max(0,min(255,int(c*light)+n)) for c in base)
  # A gold association star and a narrow, tapering lower stripe.
  crest=abs(x-15.5)+abs(y-23)<9 or (abs(x-15.5)<1.6 and 12<y<45) or (abs(y-23)<1.6 and 6<x<25)
  if crest:color=(max(0,min(255,210+n)),max(0,min(255,164+n)),max(0,min(255,62+n)))
  if (x+y*7)%47==0:color=tuple(max(0,c-12) for c in color)
  face.putpixel((x,y),color+(255,))
face.save(texture/'guard_kite_face.png')
metal=Image.new('RGBA',(32,32))
for y in range(32):
 for x in range(32):
  v=158+rng.randint(-10,10)+(12 if x%8==0 else 0)-(7 if y%8==7 else 0)
  metal.putpixel((x,y),(v-8,v,v+8,255))
metal.save(texture/'guard_kite_metal.png')
elements=[]
def box(fr,to,textures,uv=None):
 faces={d:{'texture':textures.get(d,textures.get('all','#metal'))} for d in ['north','south','east','west','up','down']}
 if uv:
  faces['north']['uv']=uv;faces['south']['uv']=uv
 elements.append({'from':fr,'to':to,'faces':faces})
# Tapered outline; the inset painted layer is separate from the structural rim.
bands=[(7,-5,9,-3),(6,-3,10,1),(4,1,12,6),(2,6,14,12),(1,12,15,21),(2,21,14,23),(4,23,12,24)]
for x0,y0,x1,y1 in bands:
 uv=[(x0-1)/14*16,(24-y1)/29*16,(x1-1)/14*16,(24-y0)/29*16]
 box([x0,y0,7.4],[x1,y1,9],{'all':'#metal','south':'#wood'},uv)
 if x1-x0>2:
  box([x0+.65,y0+.1,7.1],[x1-.65,y1-.1,7.4],{'all':'#metal','north':'#face'},[(x0-.35)/14*16,(24-y1+.1)/29*16,(x1-1.65)/14*16,(24-y0-.1)/29*16])
for x in [4,11]:box([x,9,9],[x+1,17,10],{'all':'#leather'})
box([5,12,10],[11,13,11.2],{'all':'#leather'})
display={'thirdperson_righthand':{'rotation':[0,-90,0],'translation':[0,0,0],'scale':[.8,.8,.8]},'thirdperson_lefthand':{'rotation':[0,-90,0],'translation':[0,0,0],'scale':[.8,.8,.8]},'firstperson_righthand':{'rotation':[0,0,8],'translation':[-2,-2,-3],'scale':[.75,.75,.75]},'firstperson_lefthand':{'rotation':[0,0,-8],'translation':[2,-2,-3],'scale':[.75,.75,.75]},'gui':{'rotation':[8,160,0],'translation':[0,-1,0],'scale':[.62,.62,.62]},'ground':{'translation':[0,3,0],'scale':[.35,.35,.35]},'fixed':{'rotation':[0,180,0],'scale':[.7,.7,.7]}}
model={'parent':'minecraft:block/block','textures':{'face':'riftfall:item/guard_kite_face','metal':'riftfall:item/guard_kite_metal','wood':'minecraft:block/spruce_planks','leather':'minecraft:block/brown_terracotta','particle':'riftfall:item/guard_kite_face'},'elements':elements,'display':display}
(assets/'models/item/guard_kite_shield.json').write_text(json.dumps(model,indent=2)+'\n')
(assets/'item_skins/guard_kite_shield.json').write_text(json.dumps({'renderer':'minecraft:shield','alwaysInHand':True},indent=2)+'\n')
cap=ROOT/'src/main/resources/data/riftfall/capabilities/weapons/guard_kite_shield.json';cap.write_text('{"type":"epicfight:shield"}\n')
tag=ROOT/'src/main/resources/data/riftfall/tags/item/guard_parry_shields.json';tag.write_text('{"replace":false,"values":["riftfall:guard_kite_shield"]}\n')
r=ROOT/'src/main/resources/data/riftfall/recipe/guard_kite_shield.json';r.write_text(json.dumps({'type':'minecraft:crafting_shaped','category':'equipment','pattern':['PIP','PSP',' G '],'key':{'P':{'tag':'minecraft:planks'},'I':{'item':'minecraft:iron_ingot'},'S':{'item':'minecraft:shield'},'G':{'item':'minecraft:gold_ingot'}},'result':{'id':'riftfall:guard_kite_shield','count':1}},indent=2)+'\n')
