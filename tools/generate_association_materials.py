"""Original shaded 128px material atlases for articulated medieval NPC garments.
The client applies persisted skin/hair/eye palettes only to the explicit mask.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import math,json
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/riftfall'
OUT=ROOT/'textures/entity/association';OUT.mkdir(parents=True,exist_ok=True)
PALETTES={
'courier':((62,91,97),(136,99,57)),
'receptionist':((46,64,91),(104,55,50)),
'quartermaster':((67,76,57),(101,83,52)),
'appraiser':((87,62,88),(142,110,62)),
'guard':((62,69,80),(93,53,44)),
'peasant':((139,122,88),(92,80,61)),
'mage':((46,63,96),(93,77,119)),
'blacksmith':((89,84,73),(60,51,41)),
'alchemist':((60,84,72),(115,95,57)),
'tailor':((84,62,78),(151,132,99)),
'farmer':((113,103,70),(139,114,66)), 'fisherman':((65,83,85),(102,91,67)),
'shepherd':((103,91,72),(155,147,121)), 'mason':((96,100,100),(120,113,97)),
'fletcher':((84,94,66),(125,94,60)), 'leatherworker':((109,82,56),(144,109,66)),
'cartographer':((58,83,89),(130,109,70)), 'cleric':((101,66,88),(162,137,83)),
'butcher':((116,82,69),(171,157,126)), 'architect':((66,91,112),(151,118,69)), 'ranger':((55,82,62),(132,105,64))}
mask=Image.new('RGBA',(128,128),(0,0,0,255));md=ImageDraw.Draw(mask)
# R = skin, G = hair; blue/black regions keep the authored material color.
md.rectangle((0,0,31,15),fill=(255,0,0,255))
for rect in [(8,0,15,7),(0,8,7,15),(16,8,31,15),(8,8,15,9),(64,64,99,95)]:md.rectangle(rect,fill=(0,255,0,255))
for rect in [(6,11,7,13),(16,11,17,13),(40,16,55,31)]:md.rectangle(rect,fill=(255,0,0,255))
md.rectangle((32,32,63,63),fill=(255,0,0,255))
mask.save(OUT/'material_mask.png')
def material(im,rect,color,kind):
 x0,y0,x1,y1=rect
 for y in range(y0,y1):
  for x in range(x0,x1):
   u=x-x0;v=y-y0;noise=((x*19+y*37+x*y*3)%13-6)/140
   fold=.07*math.cos(u*.72)+.035*math.cos(v*.48)-.11*(v/(y1-y0))
   edge=.1 if u%16 in (0,1) else -.12 if u%16 in (14,15) else 0
   if kind=='cloth':light=.83+fold+noise+(.035 if (u+v)%2==0 else -.015)
   elif kind=='leather':light=.73+fold+noise*2+edge
   elif kind=='metal':light=.67+.24*math.cos(u*.36)+noise*.3
   else:light=.85+fold+noise+edge*.5
   if v%16==2 and kind in ('cloth','leather'):light-=.12
   im.putpixel((x,y),tuple(max(0,min(255,round(c*light))) for c in color)+(255,))
for role,(cloth,trim) in PALETTES.items():
 im=Image.new('RGBA',(128,128),(0,0,0,0));d=ImageDraw.Draw(im)
 # Standard humanoid UV regions underneath the independently modeled layers.
 material(im,(0,0,32,16),(255,255,255),'skin')
 material(im,(0,16,16,32),(71,64,53),'cloth')
 material(im,(16,16,40,32),cloth,'cloth')
 material(im,(40,16,56,32),(255,255,255),'skin')
 material(im,(32,32,64,64),(255,255,255),'skin')
 material(im,(64,0,96,32),cloth,'cloth')
 material(im,(96,0,128,32),trim,'cloth')
 material(im,(64,32,96,64),(110,108,100) if role=='mason' else (123,84,49) if role!='blacksmith' else (83,61,43),'leather')
 material(im,(96,32,128,64),(214,181,102),'metal')
 material(im,(64,64,100,96),(255,255,255),'hair')
 material(im,(100,64,128,96),(217,205,161),'cloth')
 material(im,(64,96,96,128),(206,194,157),'cloth')
 material(im,(96,96,128,128),(70,133,120),'metal')
 if role=='farmer':
  material(im,(64,96,128,128),(190,161,88),'cloth')
 if role=='butcher':
  for x,y in [(70,105),(78,114),(83,108),(75,119)]:d.rectangle((x,y,x+1,y+2),fill=(115,72,58))
 # Hand-drawn face depth around the eyes, cheeks, nose and mouth.
 for x,y,c in [(9,12,211),(14,12,211),(11,12,237),(12,12,245),(11,13,198),(12,13,208),(10,15,216),(13,15,216)]:d.point((x,y),fill=(c,c,c,255))
 # Stitched vertical borders, worn hems and tiny gold fasteners add material detail.
 for x in (66,93,98,125):
  for y in range(3,31,3):d.point((x,y),fill=tuple(min(255,c+28) for c in (cloth if x<96 else trim))+(255,))
 for y in (5,13,21):d.rectangle((79,y,80,y+1),fill=(181,153,83,255))
 if role=='peasant':
  d.rectangle((73,12,80,20),fill=(105,90,62));d.rectangle((73,12,80,20),outline=(159,141,99))
  for x in range(74,80,2):d.point((x,12),fill=(202,183,133))
 if role=='blacksmith':
  for x,y in [(69,41),(78,53),(85,39),(91,57)]:d.line((x,y,x+2,y+1),fill=(54,40,29))
 if role=='tailor':
  for y in range(65,95,3):d.line((104,y,108 if y%2 else 111,y),fill=(96,79,58))
 im.save(OUT/(role+'.png'))
lang=ROOT/'lang/en_us.json';data=json.loads(lang.read_text())
for role in PALETTES:data['entity.riftfall.association_npc.'+role]={'courier':'Courier',
'receptionist':'Association Clerk','quartermaster':'Association Quartermaster','appraiser':'Association Appraiser','guard':'Association Guard','peasant':'Peasant','mage':'Association Mage','blacksmith':'Blacksmith','alchemist':'Alchemist','tailor':'Tailor'}.get(role,role.replace('_',' ').title())
lang.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
print('Authored profession-specific shaded outfits and one skin/hair material mask.')
