"""Validate the shipped archive. Optionally draw a schematic of /menu from its sprites."""
import json,sys,zipfile
from io import BytesIO
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
root=Path(__file__).resolve().parents[2]
z=zipfile.ZipFile(root/'packs/mirok-harbor-2.zip')
assert z.testzip() is None
def img(path):
    im=Image.open(BytesIO(z.read(path)))
    im.load()
    return im
def read(path):return json.loads(z.read(path))
assert read('pack.mcmeta')['pack']['min_format']==[75,0]
assert not any('/villager/' in path for path in z.namelist())
skin=img('assets/mirok/textures/entity/jamshut.png')
assert skin.size==(64,64)
for x,y,w,h in [(0,8,32,8),(16,20,24,12),(40,20,16,12),(32,52,16,12),(0,20,16,12),(16,52,16,12)]:
    assert skin.crop((x,y,x+w,y+h)).getchannel('A').getextrema()==(255,255)
tex=img('assets/minecraft/textures/gui/container/generic_54.png')
assert tex.size==(512,512)
sprites={}
for path in z.namelist():
    if not path.startswith('assets/minecraft/items/'):continue
    item=Path(path).stem
    model=read(path)['model']
    base='block' if item in ('bricks','lime_concrete','sea_lantern','crafting_table') else 'item'
    assert model['fallback']['model']=='minecraft:'+base+'/'+item
    for case in model['cases']:
        key=case['when'].split(':')[1]
        assert case['model']['model']=='mirok:item/'+key
        assert read('assets/mirok/models/item/'+key+'.json')['textures']['layer0']=='mirok:item/'+key
        sprites[key]=img('assets/mirok/textures/item/'+key+'.png')
        assert sprites[key].size==(16,16)
def panel(rows):
    h=34+rows*36
    sheet=Image.new('RGBA',(352,h+192))
    sheet.paste(tex.crop((0,0,352,h)))
    sheet.paste(tex.crop((0,252,352,444)),(0,h))
    for y in [36+i*36 for i in range(rows)]+[h+28,h+64,h+100,h+144]:
        for x in range(16,310,36):
            assert sheet.crop((x,y,x+32,y+32)).getchannel('A').getextrema()==(255,255)
    return sheet
for n in range(1,7):panel(n)
print(len(sprites),'models, 1–6 rows OK')
if len(sys.argv)<2:sys.exit(0)
sheet=panel(5)
icons={2:'play',4:'store',6:'person',11:'boat',12:'jump',13:'light',14:'quest',15:'duel',
       22:'info',29:'gem',30:'build',31:'trade',32:'home',33:'arena',40:'trophy',44:'close'}
for i in range(45):
    x,y=16+36*(i%9),36+36*(i//9)
    key=icons.get(i)
    if not key and i//9 in [0,4]:key=['end','wave','calm','calm','calm','calm','calm','wave','end'][i%9]
    if not key and i%9 in [0,8]:key='side'
    if key:sheet.alpha_composite(sprites[key].resize((32,32),Image.Resampling.NEAREST),(x,y))
draw=ImageDraw.Draw(sheet)
font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',16)
draw.text((18,8),'MIROK  •  1 500 монет',fill='#006367',font=font)
draw.text((18,218),'Инвентарь',fill='#384149',font=font)
view=Image.new('RGB',(800,910),'#0a1c30')
view.paste(sheet.resize((704,812),Image.Resampling.NEAREST),(48,49),sheet.getchannel('A').resize((704,812),Image.Resampling.NEAREST))
view.save(sys.argv[1])
