"""Generate the original MIROK GUI, menu models and captain skin. Requires Pillow."""
from io import BytesIO
from pathlib import Path
import json, hashlib, zipfile
from PIL import Image, ImageDraw

root=Path(__file__).resolve().parents[2]
files={}
def data(path,d):
    files[path]=json.dumps(d,ensure_ascii=False,separators=(',',':')).encode()
def png(path,im):
    io=BytesIO()
    im.save(io,'PNG')
    files[path]=io.getvalue()
def canvas(x,y):
    global im,d
    im=Image.new("RGBA",(x,y))
    d=ImageDraw.Draw(im)
def rect(x,y,r,b,c):
    d.rectangle((x,y,r,b),fill='#'+c)
def line(x,y,r,b,c,w=1):
    d.line((x,y,r,b),fill='#'+c,width=w)
def poly(c,*points):
    d.polygon(points,fill='#'+c)
def pt(x,y,c):
    d.point((x,y),fill='#'+c)
def cut(x,y,w,h,c,n=1):
    for i in range(n):
        rect(x+n-i,y+i,x+w-1-n+i,y+i,c)
        rect(x+n-i,y+h-1-i,x+w-1-n+i,y+h-1-i,c)
    rect(x,y+n,x+w-1,y+h-1-n,c)

dark='09182b'; navy='102c43'; gold='e4a654'; lemon='ffe7a4'
milk='fff7de'; teal='32ceb8'; ice='acfff2'; coral='f76552'
data("pack.mcmeta",{"pack":{"description":"MIROK • Огни бухты | Java 1.21.11",
                             "min_format":[75,0],"max_format":[75,0]}})
def panorama(x,y):
    # Drawn at two pixels per logical unit. Keep the left 116 units clear for native text.
    def box(a,b,c,e,color):rect(a+x,b+y,c+x,e+y,color)
    def path(color,*pts):poly(color,*[(x+i,y+j) for i,j in pts])
    for i,c in enumerate(['ffd99b','ffc77c','ffb36c','ff9360']):
        box(32+i*13,1+i*3,113,22,c)
    d.ellipse((x+74,y+4,x+90,y+20),fill='#fff9ce')
    box(68,11,92,11,'ffc47e')
    path('649c9e',(21,22),(46,14),(51,16),(62,9),(83,21),(101,10),(113,7),(113,24))
    path('26536b',(53,22),(64,17),(68,18),(75,15),(91,21),(113,11),(113,23))
    box(18,20,113,25,'157b92')
    for a,b,w in [(5,25,14),(25,23,15),(41,21,5),(47,24,16),(84,21,5),(89,24,8),(68,22,10)]:
        box(a,b,a+w,b,'83ebd9' if a<68 else lemon)
    path(navy,(82,25),(93,18),(103,19),(110,15),(113,14),(113,25))
    box(94,8,102,19,navy)
    box(95,9,101,18,milk)
    box(95,12,101,14,coral)
    box(99,9,101,18,'a85749')
    box(93,4,103,9,navy)
    box(95,5,101,7,lemon)
    box(97,5,99,7,milk)
    path('a63941',(92,4),(98,0),(104,4))
    box(98,0,98,1,navy)
    path(milk,(43,21),(50,11),(50,21))
    path(ice,(52,14),(56,21),(52,21))
    box(51,11,51,21,navy)
    path(navy,(41,22),(57,22),(54,24),(44,24))
    for a,b in [(37,6),(44,3),(66,5)]:
        for i,k in enumerate([0,0,1,2,1,0,0]):pt(a+i+x,y+b+k,navy)
    for a,b in [(17,12),(30,14),(9,17)]:box(a,b,a+5,b,milk)

canvas(512,512)
cut(0,0,352,444,dark,6)
cut(2,2,348,440,'328397',5)
cut(4,4,344,436,navy,4)
for x in [5,345]:
    for y in range(12,432,18):
        line(x,y,x,y+7,'287185',2)
        line(x,y+8,x,y+9,gold,2)
for y in [0,248]:
    cut(3,3+y,346,30,gold,4)
    cut(5,5+y,342,26,'ffe2a8',3)
    line(9,5+y,341,5+y,milk)
    if not y:panorama(232,5)
    else:
        for x in range(177,339,24):
            for j in range(2):
                k=15+y+j*6
                for a in range(0,23):
                    pt(x+a,k+abs(6-abs(11-a))//2,'d49755')
        # Compass star on the inventory divider
        for n,c in [(12,navy),(8,teal),(4,milk)]:
            x=160; k=18+y
            poly(c,(x,k-n),(x+3,k-3),(x+n,k),(x+3,k+3),(x,k+n),(x-3,k+3),(x-n,k),(x-3,k-3))
for y in [3,251,427]:
    for x in [4,335]:
        cut(x,y,13,13,navy,3); cut(x+2,y+2,9,9,gold,2)
        cut(x+4,y+4,5,5,lemon,1);pt(x+5,y+5,milk)
for row,y in enumerate([36,72,108,144,180,216,280,316,352,396]):
    for col in range(9):
        x=16+36*col
        cut(x-2,y-2,36,36,dark,3)
        cut(x-1,y-1,34,34,('38808b' if row<6 else '52788a') if row!=9 else gold,2)
        cut(x,y,32,32,('173550' if row<6 else '203f57') if row!=9 else '25506a',2)
        rect(x+1,y+1,x+30,y+1,'10283e')
        line(x+3,y+32,x+28,y+32,'2b6777')
        line(x+2,y+32,x+6,y+32,'7ab6ac' if row!=9 else lemon)
for x in range(13,339,8):rect(x,389,x+3,390,'337789')
rect(118,389,234,390,gold)
for x in [117,176,235]:cut(x-3,387,6,6,lemon,2)
background=im
png('assets/minecraft/textures/gui/container/generic_54.png',im)

# Standalone wide player skin. Keep villager and player defaults untouched.
canvas(64,64)
hair='402638'; braid='7e4140'; skin='e8a26c'; shade='c77658'
coat='136378'; sea='228b93'; hem='17405b'; leather='673841'
# Hair, neatly trimmed beard, eyes and ears
rect(8,0,23,7,hair)
rect(0,8,31,15,hair)
for x in (4,6,9,13,16,19,21,24,28,30):line(x,9,x,12,braid)
for x in (4,18):rect(x,12,x+1,13,shade)
rect(9,10,14,14,skin)
rect(8,11,8,13,shade);rect(15,11,15,13,shade)
pt(9,10,hair);pt(10,10,braid);pt(14,10,hair)
for x in (9,13):
    line(x,11,x+1,11,hair)
    line(x,12,x+1,12,milk)
pt(10,12,navy);pt(13,12,navy)
line(11,13,12,13,shade);line(9,14,14,14,braid);line(11,14,12,14,milk)
# Peaked cap with brass insignia and projecting visor
rect(40,0,47,7,hem);rect(32,8,63,9,navy);line(32,9,63,9,gold)
rect(40,10,47,10,dark);line(43,8,44,8,lemon)
# Double-breasted coat and red kerchief
rect(20,16,35,19,coat)
rect(16,20,39,31,coat)
for x in (16,28):rect(x,20,x+3,31,hem)
for x in (20,27,32,39):line(x,20,x,30,sea)
rect(22,20,25,25,navy)
for x in (21,26):
    for y in (22,24,26):pt(x,y,gold)
line(16,28,39,28,leather);line(23,28,24,28,lemon)
line(16,31,39,31,gold)
line(16,36,39,36,'b73643');rect(22,36,25,37,coral);line(24,38,24,40,'cb3946')
# Golden anchor on back
line(35,22,35,26,lemon);line(33,23,37,23,gold)
for x in (33,37):pt(x,25,gold)
line(34,26,36,26,gold)
for x,y in ((40,20),(32,52)):
    rect(x+4,y-4,x+7,y-1,sea);rect(x+8,y-4,x+11,y-1,shade)
    rect(x,y,x+15,y+11,coat)
    rect(x,y,x+15,y+1,sea);line(x,y+2,x+15,y+2,gold)
    rect(x,y+7,x+15,y+9,navy);line(x,y+8,x+15,y+8,lemon)
    rect(x,y+10,x+15,y+11,shade);rect(x+4,y+10,x+7,y+11,skin)
for x,y in ((0,20),(16,52)):
    rect(x+4,y-4,x+11,y-1,dark);rect(x,y,x+15,y+11,navy)
    rect(x+4,y+1,x+7,y+5,hem);rect(x,y+6,x+15,y+10,leather)
    line(x,y+6,x+15,y+6,braid);pt(x+5,y+7,gold);line(x,y+11,x+15,y+11,dark)
png('assets/mirok/textures/entity/jamshut.png',im)

sprites={}
def save(key):
    sprites[key]=im
    png('assets/mirok/textures/item/'+key+'.png',im)
    data('assets/mirok/models/item/'+key+'.json',{'parent':'minecraft:item/generated',
         'textures':{'layer0':'mirok:item/'+key}})
def tile(edge,main):
    canvas(16,16);cut(0,0,16,16,dark,3);cut(1,1,14,14,edge,2)
    cut(2,2,12,12,main,2);line(4,1,9,1,milk);line(3,14,12,14,navy)
def star(x,y,c):
    line(x-1,y,x+1,y,c);line(x,y-1,x,y+1,c)
for name,c in [('end',gold),('wave',teal),('calm','256376'),('side','397589'),('ember',coral)]:
    canvas(16,16)
    cut(0,0,16,16,navy,2)
    for i in range(16):
        y=5+abs(4-i%8)//2
        pt(i,y,c);pt(i,y+3,'245872')
    if name in ['end','ember']:
        poly(c,(7,1),(14,7),(7,14),(1,7));poly(navy,(7,3),(12,7),(7,12),(3,7));star(7,7,lemon)
    if name=='side':
        canvas(16,16);line(7,0,7,15,'379896');line(8,0,8,15,navy);star(7,7,gold)
    save(name)
for name,c,b in [('close','ffae87','a73645'),('check',ice,'137762'),('minus',lemon,'a94441'),('back',ice,'1f5a78'),('next',ice,'1f5a78')]:
    tile(c,b)
    if name=='close':
        line(5,5,11,11,milk,2);line(5,11,11,5,milk,2)
    if name=='check':
        line(4,8,7,11,milk,2);line(7,11,12,5,milk,2)
    if name=='minus':rect(4,7,11,8,milk)
    if name in ('back','next'):
        pts=[(3,8),(8,3),(8,6),(12,6),(12,9),(8,9),(8,12)]
        poly(milk,*[(15-x if name=='next' else x,y) for x,y in pts])
    save(name)
tile(lemon,'136076')
poly(ice,(3,6),(6,3),(10,3),(13,6),(8,13))
poly(teal,(3,6),(12,6),(8,13))
poly(milk,(6,6),(8,3),(10,6));poly('179492',(6,7),(10,7),(8,12))
save('gem')
tile(teal,'194560')
poly(milk,(4,9),(8,3),(8,9));poly(coral,(9,5),(12,9),(9,9))
line(3,10,12,10,gold);line(5,11,11,11,lemon);line(6,12,9,12,ice)
save('boat')
tile(gold,'2e4970')
rect(6,6,9,12,milk);rect(6,8,9,9,coral);rect(5,4,10,6,navy);rect(6,5,9,5,lemon)
poly(coral,(5,4),(8,2),(11,4));line(4,12,11,12,teal);pt(4,6,lemon);pt(11,6,lemon)
save('light')
tile(ice,'285b81')
poly(coral,(3,8),(8,3),(13,8));rect(5,8,11,12,lemon);rect(7,9,9,12,'7a453e');line(5,8,11,8,'b56548')
save('home')
tile(gold,'663e4b')
for i in [4,7,10]:
    for x in range(3,12):
        pt(x,i,lemon);pt(x,i+1,'de7952')
    for x in ([5,10] if i==7 else [8]):rect(x,i,x,i+1,navy)
save('build')
tile(teal,'2c4a6b')
for y,c,q in [(6,ice,0),(10,lemon,1)]:
    line(4,y,11,y,c,2)
    poly(c,*[(15-x if q else x,j+y) for x,j in [(9,-3),(12,0),(9,3)]])
save('trade')
tile(lemon,'743b58')
for i in range(4):
    rect(3+i*2,10-2*i,6+i*2,11-2*i,milk)
    line(3+i*2,10-2*i,6+i*2,10-2*i,teal)
star(5,5,lemon);save('jump')
tile(teal,'19546a')
rect(4,4,11,11,'e6a054');rect(4,4,11,5,lemon)
for x in [6,9]:line(x,4,x,11,'854334');line(4,x,11,x,'854334')
save('quest')
tile(coral,'422e54')
for q in range(2):
    def slash(x,y,b):
        for xx in [x, x+1]:pt(15-xx if q else xx,y,b)
    for i in range(3,13):slash(i,15-i,ice if i>5 else gold)
    for i in range(3,8):slash(i,i+5,lemon)
save('duel')
tile(teal,'173754')
cut(5,3,6,6,lemon,2);cut(3,9,10,4,teal,1);line(6,9,9,9,milk)
save('person')
tile(ice,'1a4160')
cut(3,3,10,10,gold,3);cut(4,4,8,8,navy,2)
poly(milk,(5,11),(7,7),(9,8));poly(coral,(10,4),(7,7),(9,8));pt(8,7,lemon)
save('play')
tile(lemon,'265775')
rect(4,7,11,11,'7e5440');rect(5,8,10,10,'ffbd65');rect(7,8,8,11,navy)
for x in range(3,13,2):rect(x,4,x+1,6,coral if x%4==3 else milk)
save('store')
tile(teal,'16415a')
rect(4,4,11,11,lemon);rect(5,4,10,10,milk)
for y in [5,7,9]:line(6,y,9,y,'875343')
line(4,11,11,11,gold);save('info')
tile(coral,'4d3656')
for x in [3,7,11]:rect(x,4,x+1,6,lemon)
rect(3,6,12,12,lemon);rect(4,8,11,12,'d48756')
rect(6,9,9,12,navy);rect(7,8,8,10,navy)
save('arena')
tile(gold,'2f4d70')
rect(3,4,12,7,lemon);rect(4,5,11,6,navy);rect(5,4,10,8,gold)
rect(6,8,9,9,gold);rect(7,10,8,11,lemon);line(5,12,10,12,lemon);star(7,6,milk)
save('trophy')
png('pack.png',sprites['light'].resize((128,128),Image.Resampling.NEAREST))
# Only simple generated item models. Ordinary stacks never use our private string.
models={'barrier':'close','arrow':'back next','lime_dye':'check','red_dye':'minus',
 'lime_concrete':'check','cyan_stained_glass_pane':'end','blue_stained_glass_pane':'wave',
 'black_stained_glass_pane':'calm','gray_stained_glass_pane':'side',
 'orange_stained_glass_pane':'ember','emerald':'gem store','oak_boat':'boat',
 'sea_lantern':'light','oak_door':'home','written_book':'trade',
 'feather':'jump','crafting_table':'quest','iron_sword':'duel','nether_star':'play',
 'name_tag':'person','book':'info trophy','bricks':'build arena'}
for item,icons in models.items():
    base='block' if item in ('bricks','lime_concrete','sea_lantern','crafting_table') else 'item'
    cases=[{'when':'mirok:'+key, 'model':{'type':'minecraft:model','model':'mirok:item/'+key}}
           for key in icons.split()]
    data('assets/minecraft/items/'+item+'.json',{'model':{
        'type':'minecraft:select','property':'minecraft:custom_model_data','index':0,
        'cases':cases,'fallback':{'type':'minecraft:model','model':'minecraft:'+base+'/'+item}}})
target=root/'packs/mirok-harbor-2.zip'
with zipfile.ZipFile(target,'w') as z:
    for name,value in sorted(files.items()):
        z.writestr(zipfile.ZipInfo(name,(2026,1,1,0,0,0)),value,zipfile.ZIP_DEFLATED)
print(target,hashlib.sha1(target.read_bytes()).hexdigest(),target.stat().st_size)
