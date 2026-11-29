"""Author the original 32px skill-category sprites; no external image sources."""
from pathlib import Path
from PIL import Image, ImageDraw
ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'src/main/resources/assets/riftfall/textures/gui/skill_categories.png'
COLORS = ['d86472','69baf2','ed6b85','66daca','e9b56b','91cf70','b38aff','e1bf69','d68de7','e99d66']
atlas = Image.new('RGBA', (320,32))
for i, accent in enumerate(COLORS):
    im=Image.new('RGBA',(32,32)); d=ImageDraw.Draw(im)
    c='#'+accent; dark='#091421'; steel='#b6d1dc'; light='#eff9fa'
    d.polygon([(3,0),(28,0),(31,3),(31,28),(28,31),(3,31),(0,28),(0,3)],fill='#0a1422')
    d.polygon([(4,1),(27,1),(30,4),(30,27),(27,30),(4,30),(1,27),(1,4)],fill='#25394b')
    d.polygon([(4,2),(27,2),(29,4),(29,27),(27,29),(4,29),(2,27),(2,4)],fill='#111f31')
    d.line([(4,2),(27,2),(29,4)],fill=c,width=1)
    d.line([(2,5),(2,25)],fill='#40586b')
    d.rectangle((5,27,15,27),fill='#263d50')
    if i==0: # crossed blades, unmistakable combat silhouette
        d.polygon([(6,5),(10,6),(25,21),(22,24),(7,9)],fill=dark)
        d.polygon([(7,5),(10,7),(24,21),(22,22),(8,8)],fill=steel)
        d.line((8,6,23,21),fill=light,width=1)
        d.polygon([(24,4),(25,8),(10,23),(7,20),(22,5)],fill=dark)
        d.polygon([(23,5),(24,8),(10,22),(8,20),(22,6)],fill=steel)
        d.line((23,6,9,20),fill=light,width=1)
        d.line((6,18,12,24),fill=c,width=3);d.line((7,23,5,25),fill='#c8a065',width=3)
        d.line((19,18,25,24),fill=c,width=2)
    elif i==1: # shield
        d.polygon([(5,6),(15,3),(25,6),(24,16),(21,21),(15,25),(9,21),(6,16)],fill=steel)
        d.polygon([(7,8),(15,5),(23,8),(22,16),(19,20),(15,23),(11,20),(8,16)],fill='#264773')
        d.polygon([(8,8),(14,6),(14,21),(10,18)],fill=c)
        d.line((15,6,15,22),fill=light,width=1);d.line((8,12,22,12),fill=steel,width=2)
    elif i==2: # heart and restoration glint
        d.polygon([(5,8),(8,5),(12,5),(15,8),(18,5),(22,5),(25,8),(25,13),(15,24),(5,13)],fill='#6c293c')
        d.polygon([(6,8),(9,6),(12,6),(15,10),(18,6),(22,6),(24,9),(23,13),(15,21),(7,13)],fill=c)
        d.line((8,8,11,8),fill='#ffd1d9',width=2)
        d.rectangle((14,11,16,18),fill=light);d.rectangle((11,13,19,15),fill=light)
    elif i==3: # swept wing
        d.polygon([(6,22),(9,13),(16,5),(26,3),(23,9),(17,10),(24,9),(21,14),(15,15),(21,14),(18,19),(12,20),(10,25)],fill='#22575c')
        d.polygon([(7,21),(10,13),(17,6),(25,4),(22,8),(15,11),(22,10),(19,13),(13,16),(19,15),(16,18),(10,20),(9,23)],fill=c)
        d.line((8,21,20,7),fill=light,width=1)
        d.line((4,14,7,14),fill=c);d.line((3,18,6,18),fill=steel)
    elif i==4: # pick and mineral
        d.line((9,25,21,8),fill='#63422c',width=5);d.line((9,24,21,8),fill=c,width=2)
        d.polygon([(5,8),(11,4),(18,4),(24,9),(26,15),(22,12),(17,8),(11,8),(5,11)],fill=steel)
        d.line((7,7,12,5,18,5,23,9),fill=light,width=1)
        d.polygon([(4,22),(7,19),(11,20),(12,24),(8,27),(4,25)],fill='#3b786f');d.rectangle((6,21,8,23),fill='#96e5c4')
    elif i==5: # living leaf
        d.polygon([(7,23),(5,16),(7,9),(14,5),(25,4),(25,12),(21,20),(15,24)],fill='#315a3c')
        d.polygon([(8,21),(7,15),(9,10),(15,7),(23,6),(22,13),(19,19),(14,22)],fill=c)
        d.line((7,25,22,8),fill=light,width=1);d.line((12,19,11,13),fill='#437854');d.line((16,15,21,15),fill='#437854')
        d.line((4,9,6,9),fill='#bfdc9c');d.line((23,23,26,23),fill='#bfdc9c')
    elif i==6: # crystalline magic focus
        d.polygon([(15,3),(23,11),(19,22),(11,22),(7,11)],fill='#4a3479')
        d.polygon([(15,4),(21,11),(15,23),(9,11)],fill=c)
        d.polygon([(15,4),(15,21),(9,11)],fill='#dacaff');d.line((15,5,20,11),fill=light)
        d.line((5,6,5,10),fill=light);d.line((3,8,7,8),fill=light)
        d.line((24,18,24,22),fill=c);d.line((22,20,26,20),fill=c)
    elif i==7: # mechanical system cog with luminous core
        for box in [(12,3,18,7),(12,23,18,26),(3,12,7,18),(23,12,26,18),(6,6,10,10),(21,6,25,10),(6,21,10,25),(21,21,25,25)]:d.rectangle(box,fill=c)
        d.ellipse((6,6,24,24),fill='#80663c');d.ellipse((7,7,23,23),fill=c);d.ellipse((10,10,20,20),fill='#182a3c')
        d.polygon([(15,10),(20,15),(15,20),(10,15)],fill='#69d9e3');d.rectangle((14,13,16,15),fill=light)
        d.arc((8,8,22,22),190,285,fill='#fff0bc',width=1)
    elif i==8: # special eye / four-point star
        d.polygon([(15,3),(19,11),(27,15),(19,19),(15,26),(11,19),(3,15),(11,11)],fill='#593b73')
        d.polygon([(15,4),(17,12),(25,15),(17,18),(15,24),(13,18),(5,15),(13,12)],fill=c)
        d.polygon([(8,15),(12,11),(18,11),(22,15),(18,19),(12,19)],fill='#16233b');d.ellipse((12,11,18,19),fill=light);d.rectangle((14,12,16,18),fill='#8055b1')
    else: # smithing hammer and anvil
        d.polygon([(4,17),(25,17),(21,21),(17,22),(18,25),(8,25),(10,22),(6,21)],fill=steel)
        d.line((5,17,24,17),fill=light,width=2);d.rectangle((9,25,19,26),fill='#658394')
        d.line((13,16,20,7),fill='#755139',width=3);d.line((13,15,20,7),fill=c,width=1)
        d.polygon([(10,5),(13,2),(22,8),(19,12)],fill=c);d.line((12,4,21,9),fill='#ffe0af',width=1)
        d.line((5,7,5,10),fill='#ffda89');d.line((3,8,7,8),fill='#ffda89')
    atlas.alpha_composite(im,(i*32,0))
OUT.parent.mkdir(parents=True,exist_ok=True);atlas.save(OUT)
print(OUT)
