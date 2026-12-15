package com.example.pvpkit;
import java.util.*;
import java.util.function.Consumer;
import static com.example.pvpkit.SkyPlaza.*;

class Export {

    static void dump(String title,ServerWorld w,int y0) {
        System.out.println("@"+title);
        w.map.entrySet().stream()
          .filter(e->!(e.getKey().y() < -1 && e.getValue().isOf(Blocks.DIRT)) && !e.getValue().isAir() && !e.getValue().isOf(Blocks.BARRIER))
          .sorted(Comparator.comparingInt((Map.Entry<BlockPos,BlockState> e)->e.getKey().y())
                  .thenComparingInt(e->e.getKey().z()).thenComparingInt(e->e.getKey().x()))
          .forEach(e->{
            var p=e.getKey();
            var b=e.getValue();
            System.out.println(p.x()+" "+(p.y()-y0)+" "+p.z()+" "+b.b().name()+" "+b.dir());
          });
    }
    static void plan(String title,Consumer<Structures.Site> make) {
        var world=new ServerWorld();
        make.accept(new Structures.Site(world,new BlockPos(0,0,0),Direction.S));
        dump(title,world,0);
    }
    static void walk(ServerWorld w) {
        var seen=new HashSet<BlockPos>();
        var next=new ArrayDeque<BlockPos>();
        next.add(new BlockPos(0,FLOOR+3,0));
        while(!next.isEmpty()){
            var p=next.remove();
            if(Math.abs(p.x())>25 || Math.abs(p.z())>24 || seen.contains(p))continue;
            var ground=w.getBlockState(p.add(0,-1,0));
            if(ground.isAir() || ground.isOf(Blocks.WATER) || !w.getBlockState(p).isAir()
                || !w.getBlockState(p.add(0,1,0)).isAir())continue;
            seen.add(p);
            for(var d:List.of(Direction.N,Direction.E,Direction.S,Direction.W))next.add(p.offset(d));
        }
        assert seen.contains(new BlockPos(0,FLOOR+3,8));
        assert seen.contains(new BlockPos(0,FLOOR+3,24));
        for(int side:new int[]{-1,1}){
            for(int z:new int[]{5,10,19})assert seen.contains(new BlockPos(side*2,FLOOR+3,z));
            assert CasinoHall.table(side*2,3,6)==0 && CasinoHall.table(side*3,4,10)==3;
            assert CasinoHall.table(side*3,3,19)==(side<0?1:2);
        }
        assert CasinoHall.table(0,3,13)==-1;
        for(int[] post:Port.POSTS){
            var p=new BlockPos(post[0],FLOOR+post[1],post[2]);
            assert w.getBlockState(p).isOf(Blocks.SEA_LANTERN);
            assert seen.stream().anyMatch(a->Math.abs(p.x()-a.x())+Math.abs(p.z()-a.z())==1):p;
        }
        for(int x:new int[]{-2,0,2})assert seen.contains(new BlockPos(x,FLOOR+3,2));
        for(int x:new int[]{-8,8})assert seen.contains(new BlockPos(x,FLOOR+3,-4));
        for(var e:w.map.entrySet())if(e.getValue().isOf(Blocks.WATER)){
            for(var d:List.of(Direction.N,Direction.E,Direction.S,Direction.W))
                assert !w.getBlockState(e.getKey().offset(d)).isAir():e.getKey();
        }
    }
    public static void main(String[] args) throws Exception {
        var w=new ServerWorld();
        var plaza=new SkyPlaza(w,0,0);
        plaza.begin();
        int ticks=1;
        while(!plaza.advance(350))ticks++;
        System.err.println("Spawn batches: "+ticks);
        assert plaza.ready();
        Batch.verify(w);
        assert w.getBlockState(new BlockPos(-2,FLOOR+3,3)).isOf(Blocks.CRAFTING_TABLE);
        for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++)
            assert !w.getBlockState(new BlockPos(x,FLOOR,z)).isAir();
        for(int y=3;y<=4;y++) assert w.getBlockState(new BlockPos(0,FLOOR+y,0)).isAir();
        walk(w);
        var previous=new ServerWorld();
        var field=SkyPlaza.class.getDeclaredField("legacy");
        field.setAccessible(true);
        ((Map<BlockPos,Block>)field.get(plaza)).forEach((pos,b)->previous.map.put(pos,b.getDefaultState()));
        var custom=new BlockPos(26,FLOOR+6,25);
        previous.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        var migration=new SkyPlaza(previous,0,0);
        migration.begin();
        migration.advance(13000);
        new SkyPlaza(previous,0,0).build();
        assert previous.getBlockState(custom).isOf(Blocks.DIAMOND_BLOCK);
        for(var e:w.map.entrySet())assert previous.getBlockState(e.getKey()).equals(e.getValue()):e;
        walk(previous);
        // Simulate an interrupted 3.23 upgrade including one custom block in the former town hall.
        var old=new ServerWorld();
        Port.plan().blocks.forEach((p,b)->old.map.put(p.add(0,FLOOR,0),b.getDefaultState()));
        old.map.put(new BlockPos(0,FLOOR-1,0),Blocks.LODESTONE.getDefaultState());
        var changed=new BlockPos(4,FLOOR+4,8);
        old.map.put(changed,Blocks.DIAMOND_BLOCK.getDefaultState());
        var patch=new SkyPlaza(old,0,0);
        assert patch.previous();
        patch.begin();
        assert !patch.advance(1050) && patch.reserved();
        patch=new SkyPlaza(old,0,0);
        patch.build();
        assert patch.ready() && old.getBlockState(changed).isOf(Blocks.DIAMOND_BLOCK);
        var hall=new ServerWorld();
        CasinoHall.plan().blocks.forEach((p,b)->{
            BlockPos pos=p.add(0,FLOOR,0);
            assert w.getBlockState(pos).isOf(b):pos;
            if(!pos.equals(changed))assert old.getBlockState(pos).isOf(b):pos;
            hall.map.put(p,b.getDefaultState());
        });
        walk(old);
        System.err.println("Casino: 3.23 upgrade, paths and tables OK");
        var harbour=new ServerWorld();
        w.map.forEach((p,b)->{if(p.y()>=FLOOR && Math.abs(p.x())<=26 && p.z()>=-21 && p.z()<=25 &&
                (p.y()>FLOOR || Math.hypot(p.x()/26.,p.z()/22.)<=1))harbour.map.put(p,b);});
        dump("Бухта MIROK · центр",harbour,FLOOR);
        dump("Бухта · весь спавн",w,FLOOR);
        dump("Ультра Додеп · 777",hall,0);
        var court=new ServerWorld();
        var corner=new BlockPos(TrialCourt.X,Waves.FLOOR+1,TrialCourt.Z);
        court.map.put(corner,Blocks.DIAMOND_BLOCK.getDefaultState());
        assert TrialCourt.plan(court)==null && court.map.size()==1;
        court.map.clear();
        var build=TrialCourt.plan(court);
        assert build!=null && build.pending();
        assert build.advance(court) && court.map.size()==180;
        build=TrialCourt.plan(court); // resume a partially built arena
        while(build.pending()){
            int before=court.map.size();
            boolean ok=build.advance(court);
            assert ok && court.map.size()-before<=180;
        }
        assert TrialCourt.ready(court);
        int size=court.map.size();
        assert !TrialCourt.plan(court).pending() && court.map.size()==size;
        int r=Waves.RADIUS;
        for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++){
            assert !court.getBlockState(corner.add(i,-1,j)).isAir();
            assert !court.getBlockState(corner.add(i,Waves.HEIGHT-1,j)).isAir();
            if(Math.abs(i)==r || Math.abs(j)==r)for(int y=0;y<Waves.HEIGHT-1;y++)
                assert !court.getBlockState(corner.add(i,y,j)).isAir();
        }
        for(int wave=1;wave<=10;wave++)for(int m=0;m<Waves.CAP;m++){
            int[] spawn=Waves.spawn(wave,m);
            for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)for(int k=0;k<3;k++)
                assert court.getBlockState(corner.add(spawn[0]+i,k,spawn[1]+j)).isAir();
        }
        dump("Волны · Адмирал глубин",court,Waves.FLOOR);
// PLANS
        String[] maps={"Колизей","Руины","Бастион"};
        for(int i=0;i<3;i++){
            var arena=new ServerWorld();
            ArenaMaps.build(i,arena,0,0);
            dump("Дуэль · "+maps[i],arena,ArenaMaps.FY);
        }
    }
}
