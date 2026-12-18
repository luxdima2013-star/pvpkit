"""Generate an offline scene viewer from the actual Java builders in pvpkit-mod.zip."""
from pathlib import Path
import json, os, re, shutil, subprocess, sys, tempfile, zipfile

base=Path(__file__).resolve().parent
archive=Path(sys.argv[1]) if len(sys.argv)>1 else base.parents[1]/'pvpkit-mod.zip'
target=Path(sys.argv[2]) if len(sys.argv)>2 else Path('mirok.html')
tmp=tempfile.TemporaryDirectory()
root=Path(tmp.name)
bundle=zipfile.ZipFile(archive)
def read(name):
    return bundle.read('pvpkit/src/main/java/com/example/pvpkit/'+name+'.java').decode()
menu=read('BuildMenu')
catalog=menu[menu.index('        add(0,'):menu.index('        add(3,')]
plans=re.findall(r'add\([012], Items\.\w+, ("[^"]+"), Formatting\.\w+,\s*(?:\d+,\s*){5}(.+?),\s*"',catalog,re.S)
assert len(plans)==len(re.findall(r'\badd\(',catalog)), 'Update catalog parser'
calls='\n'.join(f'        plan({title}, {fn});' for title,fn in plans)
export=(base/'Export.java').read_text().replace('// PLANS',calls)
(root/'Export.java').write_text(export)
src=export
for f in ['Structures','Estates','Landmarks','HarbourHomes','Details','ArenaMaps','SkyPlaza','Port','JumpCourse','Simple','TrialCourt','Waves','CasinoHall','Waterfront','Lagoon','City','Airfield','Aftermath','Tenements','WaveBuild']:
    s=read(f)
    s=s.replace('net.minecraft.world.Heightmap.Type.WORLD_SURFACE','0').replace('net.minecraft.world.chunk.ChunkStatus.FULL','0')
    s=s.replace('net.minecraft.state.property.Properties.PERSISTENT','Properties.PERSISTENT')
    s=s.replace('import com.example.pvpkit.mixin.ChunkAccess;','')
    src+=s
    s=re.sub(r'import net\..*;','',s).replace('net.minecraft.util.math.Direction','Direction').replace('net.minecraft.block.FarmlandBlock','FarmlandBlock').replace('net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()', 'java.nio.file.Path.of(".")')
    (root/(f+'.java')).write_text(s)
stubs='package com.example.pvpkit;\nimport java.util.*;\n'
for k,t in [('Blocks','Block'),('Items','Item'),('Properties','String')]:
    stubs+='class '+k+' {\n'
    for name in sorted(set(re.findall(r'\b'+k+r'\.(\w+)',src))):
        stubs+=f'static final {t} {name} = new {t}("{name}");\n'
    stubs+='}\n'
stubs+="""
record Block(String name) {
    static int NOTIFY_ALL,NOTIFY_LISTENERS,FORCE_STATE,SKIP_DROPS;
    BlockState getDefaultState(){return new BlockState(this,null);}
}
record BlockState(Block b,Direction dir) {
    BlockState with(Object key,Object value) {return new BlockState(b,value instanceof Direction d ? d : dir);}
    boolean isAir(){return isOf(Blocks.AIR);}
    boolean isOf(Block other){return b==other;}
    boolean contains(Object o){return true;}
    boolean isReplaceable(){return isAir();}
    String getFluidState(){return "";}
}
enum Direction {
    N(0,-1), E(1,0), S(0,1), W(-1,0), UP(0,0);
    static final Direction NORTH=N,EAST=E,SOUTH=S,WEST=W; int x,z;
    Direction(int x,int z){this.x=x;this.z=z;}
    int getOffsetX(){return x;}
    int getOffsetZ(){return z;}
    Direction rotateYClockwise(){return values()[(ordinal()+1)%4];}
    Direction rotateYCounterclockwise(){return values()[(ordinal()+3)%4];}
    Direction getOpposite(){return values()[(ordinal()+2)%4];}
}
record BlockPos(int x,int y,int z) {
    int getX(){return x;} int getY(){return y;} int getZ(){return z;}
    BlockPos add(int a,int b,int c){return new BlockPos(x+a,y+b,z+c);}
    BlockPos up(){return up(1);} BlockPos up(int n){return add(0,n,0);}
    BlockPos offset(Direction d){return add(d.x,0,d.z);}
}
interface ChunkAccess {
    java.util.concurrent.CompletableFuture<?> pvpkit$requestChunk(int x,int z,int status,boolean create);
}
class ServerWorld implements ChunkAccess {
    ServerWorld getWorldBorder(){return this;}
    boolean contains(BlockPos pos){return true;}
    int getTopYInclusive(){return 319;} BlockPos heightOverride;
    int generatedTop=180;
    int getTopY(int t,int x,int z){
        return heightOverride!=null && heightOverride.x()==x && heightOverride.z()==z?heightOverride.y()+1:generatedTop;
    }
    ServerWorld getChunkManager(){return this;}
    public java.util.concurrent.CompletableFuture<?> pvpkit$requestChunk(int x,int z,int status,boolean create){
        return java.util.concurrent.CompletableFuture.completedFuture(this);
    }
    Map<BlockPos,BlockState> map=new HashMap<>();
    void setBlockState(BlockPos p, BlockState b,int flag){map.put(p,b);}
    BlockState getBlockState(BlockPos p){return map.getOrDefault(p,Blocks.AIR.getDefaultState());}
    BlockEntity getBlockEntity(BlockPos p){return null;}
}
class BlockEntity {}
interface Inventory { void setStack(int i, ItemStack stack); }
record Item(String name){}
record ItemStack(Item item,int n){ItemStack copy(){return this;}}
enum DoubleBlockHalf {LOWER,UPPER}
enum BedPart {HEAD,FOOT}
enum SlabType {TOP,BOTTOM}
class FarmlandBlock { static int MOISTURE; }
class Arena { static int SPAWN=17; }
"""
(root/'Stubs.java').write_text(stubs)
for name in ['Check.java','Batch.java','Landings.java']:
    shutil.copy(base/name,root)
compiler=['javac','--release','21'] if 'ECJ' not in os.environ else ['java','-jar',str(Path(os.environ['ECJ']).resolve()),'-21','-nowarn']
subprocess.run(compiler+['-encoding','UTF-8','-d',str(root),*map(str,root.glob('*.java'))],check=True)
def run(main):
    return subprocess.check_output(['java','-ea','-cp',str(root),'com.example.pvpkit.'+main],text=True,cwd=root)
subprocess.run(['java','-ea','-cp',str(root),'com.example.pvpkit.Check'],cwd=root,check=True)
print(run('Landings').strip())
scenes=[]
for line in run('Export').splitlines():
    if line.startswith('@'):
        scene=dict(name=line[1:],palette=[],blocks=[])
        scenes.append(scene)
    else:
        x,y,z,block,dir=line.split()
        palette=scene['palette']
        if block not in palette: palette.append(block)
        scene['blocks'].append([int(x),int(y),int(z),palette.index(block),'NESW'.find(dir)])
for scene in scenes:
    assert scene['blocks']
    print(scene['name'],len(scene['blocks']))
html=(base/'viewer.html').read_text()
data=json.dumps(scenes,ensure_ascii=False,separators=(',',':')).replace('<','\\u003c')
labels=re.findall(r'sign\(world,"\w+","([^"]+)","(\w+)",([-.\d]+),([-.\d]+),([-.\d]+),([.\d]+)f\);',read('Hub'))
assert len(labels)==6
signs=json.dumps([[name,colour,*map(float,xyz)] for name,colour,*xyz in labels],ensure_ascii=False)
target.write_text(html.replace('/*DATA*/[]',data).replace('/*SIGNS*/[]',signs),encoding='utf8')
