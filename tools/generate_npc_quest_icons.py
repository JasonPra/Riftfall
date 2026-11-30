"""Small shaded pixel icons shared by every NPC quest provider (16px cells)."""
from pathlib import Path
from PIL import Image, ImageDraw
sheet = Image.new('RGBA', (128,16))
for index in range(7):
    im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
    dark='#362c27'; gold='#f4c84d'; light='#ffe7a2'
    if index==0:
        d.rounded_rectangle((5,0,11,11),radius=1,fill=dark)
        d.rectangle((6,1,10,9),fill=gold);d.line((6,1,6,7),fill=light)
        d.rectangle((5,12,11,15),fill=dark);d.rectangle((6,12,10,14),fill=gold)
    elif index==1:
        d.rectangle((1,2,14,14),fill=dark)
        for y in [3,7,11]:
            d.rectangle((2,y,13,y+2),fill='#ab743d');d.line((2,y,13,y),fill='#ddae6d');d.line((4,y+1,8,y+1),fill='#805431')
    elif index==2:
        d.rectangle((0,3,15,14),fill=dark)
        for row,y in enumerate([4,8,12]):
            for x in range(-2 if row%2 else 1,15,7):
                d.rectangle((max(1,x),y,min(14,x+5),min(13,y+2)),fill='#858b90');d.line((max(1,x),y,min(14,x+5),y),fill='#bcc3c7')
    elif index==3:
        d.polygon([(1,10),(4,4),(12,4),(15,10),(12,14),(3,14)],fill=dark)
        d.polygon([(2,10),(5,5),(11,5),(14,10),(11,12),(4,12)],fill='#8e9ba8')
        d.polygon([(5,5),(11,5),(12,8),(4,8)],fill='#e1ebef');d.line((4,12,11,12),fill='#607184')
    elif index==4:
        d.rectangle((1,3,14,14),fill=dark);d.rectangle((2,4,13,13),fill='#94623c')
        d.line((3,4,3,13),fill='#d6a66b');d.line((7,4,7,13),fill='#67472d');d.line((11,4,11,13),fill='#67472d')
        d.rectangle((1,5,14,6),fill='#434a54');d.rectangle((1,11,14,12),fill='#434a54');d.point((3,5),fill='#b8c3c9')
    elif index==5:
        d.line((4,13,10,4),fill=dark,width=5);d.line((4,12,10,4),fill='#ab743d',width=3);d.line((4,12,9,5),fill='#e1ac65')
        d.polygon([(5,1),(9,0),(15,5),(14,9),(11,8),(5,4)],fill=dark)
        d.polygon([(6,2),(9,1),(14,5),(13,7),(10,6),(6,3)],fill='#a6b3bc');d.line((7,2,11,3),fill='#eef3ed',width=2)
    else:
        d.line([(2,8),(6,12),(14,3)],fill=dark,width=5);d.line([(2,7),(6,11),(14,2)],fill=gold,width=3);d.line([(2,6),(6,10),(13,2)],fill=light)
    sheet.paste(im,(index*16,0))
root=Path(__file__).resolve().parents[1]
sheet.save(root/'src/main/resources/assets/riftfall/textures/gui/npc_quest_icons.png')
