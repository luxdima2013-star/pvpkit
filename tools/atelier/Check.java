package com.example.pvpkit;
import java.util.*;
import com.example.pvpkit.Structures.Site;
class Check {
 static int count, errors;
 static String name;
 static Site site;
 static BlockState at(int x,int z,int y){return site.w.getBlockState(site.pos(x,z,y));}
 static void check(boolean ok,String msg){count++;if(!ok){errors++; if(errors<35)System.out.println(name+": "+msg);}}
 static void free(int x,int z,int y){
    check(at(x,z,y).isAir(),x+","+z+","+y+" is "+at(x,z,y).b().name());
 }
 static void stairs(int start,int left,int bottom,int floor){
    for(int z=left;z<=left+1;z++){
        for(int y=bottom;y<=floor;y++){
            int x=start+y-bottom;
            BlockState step=at(x,z,y);
            check(step.b().name().endsWith("_STAIRS") && step.dir()==site.fwd,"step "+x+","+z+","+y);
            for(int dy=1;dy<=3;dy++)free(x,z,y+dy);
        }
        for(int k=0;k<2;k++){
            free(start-1,z,bottom+k);
            free(start+floor-bottom+1,z,floor+1+k);
        }
        check(!at(start-1,z,bottom-1).isAir(),"approach floor");
        check(!at(start+floor-bottom+1,z,floor).isAir(),"landing floor");
    }
 }
 static void init(String label, Direction d){name=label+" "+d;site=new Site(new ServerWorld(),new BlockPos(21,62,7),d);}
 static void manor(Direction d, Estates.Style style,int depth,int width,int floors,int flags){
    init("manor "+width+"/"+floors,d);
    Estates.manor(site,style,depth,width,floors,flags);
    for(int f=0;f<depth;f++)for(int l=-width/2;l<=width/2;l++)
        if(f==0 || f==depth-1 || Math.abs(l)==width/2)for(int y=0;y<4*floors;y++)
            check(!at(f,l,y).isAir(),"wall gap "+f+","+l+","+y);
    for(int i=0;i<floors-1;i++)
        stairs(i==0?2:3,width/2-((flags&32)==0?2:3),i==0?0:4*i+1,4*i+4);
 }
 static void landmark(String label, Direction d,int depth,int width,int height,java.util.function.Consumer<Site> build){
    init(label,d); build.accept(site);
    for(BlockPos p:site.w.map.keySet()){
        int x=p.x()-21,z=p.z()-7;
        int f=x*d.x+z*d.z,l=x*site.plus.x+z*site.plus.z;
        check(f>=0 && f<depth && Math.abs(l)<=width/2 && p.y()-62<height,"bounds "+p);
    }
    for(int x=0;x<(label.equals("mill")?5:label.equals("tea")?8:7);x++)
        for(int y=0;y<2;y++)check(at(x,0,y).isAir() || at(x,0,y).b().name().endsWith("DOOR"),"entrance");
 }
 // Path checks for two-high players. Only carpet, doors and empty cells count as traversable.
 static boolean pass(int f,int l,int y){
    String block=at(f,l,y).b().name();
    return block.equals("AIR") || block.endsWith("_CARPET") || block.endsWith("_DOOR");
 }
 static Set<BlockPos> floorPath(int f,int l,int feet){
    var seen=new HashSet<BlockPos>();
    var todo=new ArrayDeque<BlockPos>();
    todo.add(new BlockPos(f,feet,l));
    while(!todo.isEmpty()){
        var p=todo.remove();
        if(p.x()<0 || p.x()>=15 || Math.abs(p.z())>7 || seen.contains(p))continue;
        if(!pass(p.x(),p.z(),feet) || !pass(p.x(),p.z(),feet+1) || at(p.x(),p.z(),feet-1).isAir())continue;
        seen.add(p);
        for(var dir:List.of(Direction.N,Direction.E,Direction.S,Direction.W))todo.add(p.offset(dir));
    }
    return seen;
 }
 static void home(String label, Direction d, int depth, int width, int height, java.util.function.Consumer<Site> build){
    init(label,d);
    build.accept(site);
    for(var e:site.w.map.entrySet()){
        BlockPos p=e.getKey();
        int x=p.x()-21,z=p.z()-7;
        int f=x*d.x+z*d.z,l=x*site.plus.x+z*site.plus.z;
        check(f>=0 && f<depth && Math.abs(l)<=width/2 && p.y()-62<height,"bounds "+p);
        if(e.getValue().isOf(Blocks.CHEST))free(f,l,p.y()-61);
    }
    if(label.equals("bridge")){
        for(int f=0;f<=16;f++)for(int l=-1;l<=1;l++){
            int edge=Math.min(f,16-f),floor=Math.min(edge,3)-1;
            var step=at(f,l,floor);
            if(edge>0 && edge<=3)check(step.b().name().endsWith("STAIRS") && step.dir()==(f<8?site.fwd:site.front),"slope");
            else check(!step.isAir(),"bridge floor");
            free(f,l,floor+1);free(f,l,floor+2);
        }
        return;
    }
    var lower=floorPath(0,0,0);
    if(label.equals("garden")){
        for(int side:new int[]{-1,1})for(int f=3;f<=11;f++)
            check(lower.contains(new BlockPos(f,0,side*3)),"blocked pool path");
        check(lower.contains(new BlockPos(12,0,0)),"garden storage");
        return;
    }
    if(label.equals("bakery")){
        check(lower.contains(new BlockPos(8,0,0)),"bakery ovens");
        return;
    }
    stairs(5,3,0,4);
    var upper=floorPath(10,3,5);
    for(int l=3;l<=4;l++){
        check(lower.contains(new BlockPos(4,0,l)),"approach");
        check(upper.contains(new BlockPos(10,5,l)),"turn");
    }
    for(int f=3;f<=11;f++){
        check(lower.contains(new BlockPos(f,0,0)),"kitchen corridor");
        check(upper.contains(new BlockPos(f,5,0)),"balcony corridor");
    }
    check(upper.contains(new BlockPos(2,5,0)),"balcony exit");
    check(upper.contains(new BlockPos(10,5,-2)),"bed");
    check(upper.contains(new BlockPos(11,5,1)),"upstairs storage");
    check(lower.contains(new BlockPos(11,0,2)),"ground storage");
    check(upper.contains(new BlockPos(7,5,-1)),"reading desk");
    for(int f:new int[]{3,13})for(int l=-5;l<=5;l++)for(int y=0;y<=9;y++)check(!at(f,l,y).isAir(),"end wall");
    for(int f=3;f<=13;f++)for(int l:new int[]{-5,5})for(int y=0;y<=9;y++)check(!at(f,l,y).isAir(),"side wall");
    for(int f=4;f<=12;f++)for(int l=-4;l<=4;l++){
        boolean opening=f>=6 && f<=8 && l>=3;
        check(at(f,l,4).isAir()==opening,"unexpected hole in upper floor");
        check(!at(f,l,9).isAir(),"roof gap");
    }
    for(int l:new int[]{-3,-2})for(int f:new int[]{11,12})
        check(at(f,l,5).b().name().endsWith("_BED") && at(f,l,5).dir()==d,"bed orientation");
 }
 public static void main(String[] args){
    for(Direction d:List.of(Direction.N,Direction.E,Direction.S,Direction.W)){
        for(boolean mode:new boolean[]{false,true}){
            Structures.useChests=mode;
            home("captain",d,15,15,15,HarbourHomes::captain);
            home("chalet",d,15,15,17,HarbourHomes::chalet);
            home("clock",d,15,15,20,HarbourHomes::clockHouse);
        }
        home("bakery",d,12,13,10,HarbourHomes::bakery);
        home("garden",d,15,15,12,HarbourHomes::garden);
        home("bridge",d,17,9,10,HarbourHomes::bridge);
        manor(d,Estates.ESTATE,15,13,2,1);
        manor(d,Estates.PAGODA,13,13,3,8);
        manor(d,Estates.VILLA,17,15,2,6);
        manor(d,Estates.MAGE,11,11,4,16);
        manor(d,Estates.GOTHIC,17,15,3,33);
        init("palace",d); Structures.palace(site);stairs(12,6,0,5);
        for(int side:new int[]{-1,1})for(int x=0;x<=4;x++)for(int l=8;l<=12;l++){
            if(x!=0&&x!=4&&l!=8&&l!=12)continue;
            for(int y=0;y<11;y++){
                boolean door=x==2&&l==8&&y<=1;
                BlockState b=at(x,l*side,y);
                check(door?b.isAir():b.isOf(Blocks.CHISELED_STONE_BRICKS)||b.isOf(Blocks.GLASS),"tower "+x+","+l+","+y+" "+b);
            }
        }
        landmark("tea",d,13,13,9,Landmarks::teaHouse);
        landmark("mill",d,11,11,15,Landmarks::windmill);
        landmark("dome",d,15,15,13,Landmarks::observatory);
        int shelves=0;
        for(int x=-2;x<=2;x++)for(int l=-2;l<=2;l++){
            int r=Math.max(Math.abs(x),Math.abs(l));
            if(r==2 && at(7+x,l,0).isOf(Blocks.BOOKSHELF))shelves++;
            if(r==1){free(7+x,l,0);free(7+x,l,1);}
        }
        check(shelves==15,"enchanting shelves");
        for(int[] point:new int[][]{{7,0,6},{5,-1,5},{9,-2,7},{8,4,4},{3,2,5},{11,1,5}}){
            int x=point[0],z=point[1],y=point[2];
            check(!at(x,z,y).isAir(),"missing planet");
            while(y<12 && at(x,z,y+1).isOf(Blocks.IRON_CHAIN))y++;
            check(y<12 && !at(x,z,y+1).isAir(),"detached chain");
        }
        for(var t:List.of(Estates.OAK,Estates.BIRCH,Estates.DARK,Estates.CHERRY,
                           Estates.STONE,Estates.JUNGLE,Estates.ACACIA,Estates.BAMBOO)){
            init("cottage",d);
            if(t==Estates.OAK)Structures.house(site);else Estates.cottage(site,t);
            for(int l:new int[]{-4,4})check(!at(3,l,1).isAir(),"window garden");
            check(floorPath(0,0,0).contains(new BlockPos(4,0,0)),"cottage storage");
            for(int f=1;f<=2;f++){free(f,0,1);free(f,0,2);}
        }
    }
    for(int i=0;i<3;i++){
        name="arena "+i;
        ServerWorld w=new ServerWorld();
        w.setBlockState(new BlockPos(0,196,0),Blocks.BEDROCK.getDefaultState(),0);
        check(!ArenaMaps.isBuilt(w,0,0),"old marker");
        ArenaMaps.build(i,w,0,0);
        check(ArenaMaps.isBuilt(w,0,0),"new marker");
        for(int x=-22;x<=22;x++)for(int z=-22;z<=22;z++){
            if(i==0 && Math.hypot(x,z)>22.5)continue;
            Block b=w.getBlockState(new BlockPos(x,200,z)).b();
            check(b!=Blocks.AIR && b!=Blocks.LAVA && b!=Blocks.WATER,"missing floor "+x+","+z);
            for(int y=201;y<=203;y++){
                BlockState a=w.getBlockState(new BlockPos(x,y,z));
                check(a.isAir()==w.getBlockState(new BlockPos(-x,y,-z)).isAir(),"asymmetry "+x+","+z);
                if(Math.abs(i==2?x:z)<=1 && Math.abs(i==2?z:x)<=19)check(a.isAir(),"lane "+x+","+z);
            }
        }
    }
    System.out.println(count+" checks; "+errors+" errors");if(errors>0)System.exit(1);
 }
}
