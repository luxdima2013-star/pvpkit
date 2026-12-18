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
            assert w.getBlockState(p).isAir():p;
            assert seen.stream().anyMatch(a->Math.abs(p.x()-a.x())+Math.abs(p.z()-a.z())==1):p;
        }
        for(int x:new int[]{-2,0,2})assert seen.contains(new BlockPos(x,FLOOR+3,2));
        for(int x:new int[]{-8,8})assert seen.contains(new BlockPos(x,FLOOR+3,-4));
        for(var e:w.map.entrySet())if(e.getValue().isOf(Blocks.WATER)){
            for(var d:List.of(Direction.N,Direction.E,Direction.S,Direction.W))
                assert !w.getBlockState(e.getKey().offset(d)).isAir():e.getKey();
        }
    }
    // The map from 3.24 contains the original port and the casino on top of it.
    static void upgradeHarbour(ServerWorld fresh){
        var old=new ServerWorld();
        Port.plan().blocks.forEach((p,b)->old.map.put(p.add(0,FLOOR,0),b.getDefaultState()));
        CasinoHall.classic().blocks.forEach((p,b)->old.map.put(p.add(0,FLOOR,0),b.getDefaultState()));
        var custom=new BlockPos(4,FLOOR+5,5);
        var marker=new BlockPos(0,FLOOR-1,0);
        old.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        old.map.put(marker,Blocks.GILDED_BLACKSTONE.getDefaultState());
        var patch=new SkyPlaza(old,0,0);
        assert patch.previous() && !patch.ready();
        patch.begin();
        assert !patch.advance(2017) && patch.reserved();
        patch=new SkyPlaza(old,0,0);
        patch.build();
        assert patch.ready() && old.getBlockState(custom).isOf(Blocks.DIAMOND_BLOCK);
        var expected=new HashSet<>(old.map.keySet());
        for(var plan:List.of(Port.terraces(),CasinoHall.plan(),Port.festival(),CasinoHall.decor()))
            plan.blocks.keySet().forEach(p->expected.add(p.add(0,FLOOR,0)));
        for(var p:expected)if(p.y()>FLOOR && !p.equals(custom)){
            assert old.getBlockState(p).equals(fresh.getBlockState(p)):p;
        }
        walk(old);
        assert Port.jumpGate(2,3,3) && Port.jumpGate(5,4,3);
        for(int i=0;i<6;i++){
            int x=5+i*3,z=i%2,y=3+i;
            assert !Port.jumpGate(x,y,z);
            var p=new BlockPos(x,FLOOR+y,z);
            assert old.getBlockState(p).isAir();
            for(int j=1;j<=4;j++)assert old.getBlockState(p.add(0,j,0)).isAir():p;
        }
        for(int sign:new int[]{-1,1}){
            for(int z=2;z<=9;z++){
                int floor=Math.min(8,z);
                for(int y=1;y<=2;y++)assert old.getBlockState(new BlockPos(sign*20,FLOOR+floor+y,z)).isAir():z;
                assert !old.getBlockState(new BlockPos(sign*20,FLOOR+floor,z)).isAir();
            }
        }
        System.err.println("3.24 harbour: resumed upgrade, protected custom block, both hill trails, removed floating steps");
    }

    static void upgradeCourt(ServerWorld fresh){
        var old=new ServerWorld();
        var zero=new BlockPos(TrialCourt.X,Waves.FLOOR,TrialCourt.Z);
        for(int x=-14;x<=14;x++)for(int z=-14;z<=14;z++)for(int y=0;y<=10;y++){
            var b=TrialCourt.legacy(x,y,z);
            if(b!=null)old.map.put(zero.add(x,y,z),b.getDefaultState());
        }
        old.map.put(zero.add(0,-1,0),Blocks.BEDROCK.getDefaultState());
        assert TrialCourt.reserved(old) && !TrialCourt.ready(old);
        for(var p:List.of(zero.add(14,3,0),zero.add(18,3,0))){
            var saved=old.getBlockState(p);
            old.map.put(p,Blocks.DIAMOND_BLOCK.getDefaultState());
            assert TrialCourt.plan(old)==null && old.getBlockState(p).isOf(Blocks.DIAMOND_BLOCK);
            old.map.put(p,saved);
        }
        var patch=TrialCourt.plan(old);
        for(int i=0;i<13;i++)assert patch.advance(old) && patch.pending();
        patch=TrialCourt.plan(old);
        while(patch.pending())assert patch.advance(old);
        for(var p:old.map.keySet())assert old.getBlockState(p).equals(fresh.getBlockState(p)):p;
        for(var p:fresh.map.keySet())assert old.getBlockState(p).equals(fresh.getBlockState(p)):p;
        assert TrialCourt.ready(old);
        var blocked=new ServerWorld();
        var build=TrialCourt.plan(blocked);
        var first=zero.add(-Waves.RADIUS,0,-Waves.RADIUS);
        blocked.map.put(first,Blocks.DIAMOND_BLOCK.getDefaultState());
        assert !build.advance(blocked) && blocked.getBlockState(first).isOf(Blocks.DIAMOND_BLOCK);
        System.err.println("3.24 court: resumed upgrade, protected before and during build, matches new arena");
    }

    // Traverse a two-block-high path with at most a one-block change in either direction.
    static Set<BlockPos> reach(ServerWorld world,BlockPos start,int radius){
        var queue=new ArrayDeque<BlockPos>();
        var seen=new HashSet<BlockPos>();
        queue.add(start);
        while(!queue.isEmpty()){
            var p=queue.remove();
            if(!seen.add(p))continue;
            for(var d:List.of(Direction.N,Direction.E,Direction.S,Direction.W)){
                var n=p.offset(d);
                if(Math.abs(n.x()-start.x())>=radius || Math.abs(n.z()-start.z())>=radius)continue;
                for(int dy=-1;dy<=1;dy++){
                    var q=n.add(0,dy,0);
                    if(world.getBlockState(q.add(0,-1,0)).isAir() || !world.getBlockState(q).isAir()
                        || !world.getBlockState(q.add(0,1,0)).isAir() || seen.contains(q))continue;
                    if(dy!=0 && !world.getBlockState((dy<0?q:p).add(0,2,0)).isAir())continue;
                    queue.add(q);
                }
            }
        }
        return seen;
    }

    static void courtRoutes(ServerWorld court){
        var start=new BlockPos(TrialCourt.X,Waves.FLOOR+1,TrialCourt.Z);
        var path=reach(court,start,Waves.RADIUS);
        for(int i=0;i<Waves.CAP;i++){
            int[] p=Waves.spawn(1,i);
            assert path.contains(start.add(p[0],0,p[1]));
        }
        for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++){
            int r=Math.max(Math.abs(x),Math.abs(z));
            int h=TrialCourt.rise(Math.abs(x),Math.abs(z));
            if(r==Waves.BLUE || r==Waves.BLUE+1 || h>0 && !(Math.abs(x)==10 && Math.abs(z)==10))
                assert path.contains(start.add(x,h,z)):x+","+z;
        }
        System.err.println("Waves: 12 gates, both tide rings and all terraces reachable");
    }

    static void duelRoutes(int i,ServerWorld arena){
        var start=new BlockPos(0,ArenaMaps.FY+1,0);
        var path=reach(arena,start,ArenaMaps.R+1);
        for(int s:new int[]{-1,1}){
            assert path.contains(start.add(i==2?0:s*Arena.SPAWN,0,i==2?s*Arena.SPAWN:0));
            int[] crest=switch(i){
                case 0->new int[]{6,11};
                case 1->new int[]{10,8};
                case 3->new int[]{11,10};
                default->new int[]{13,0};
            };
            assert path.contains(start.add(crest[0]*s,3,crest[1]*s)):i;
        }
        var before=new HashMap<>(arena.map);
        ArenaMaps.mosaic(i,arena,0,0);
        assert before.equals(arena.map);
        var marker=new BlockPos(0,ArenaMaps.FY-2,0);
        if(i<3){
        var sample=switch(i){
            case 0->new BlockPos(15,ArenaMaps.FY+14,15);
            case 1->new BlockPos(20,ArenaMaps.FY+16,20);
            default->new BlockPos(19,ArenaMaps.FY+14,0);
        };
        assert !arena.getBlockState(sample).isAir();
        arena.map.put(marker,Blocks.CHISELED_COPPER.getDefaultState());
        arena.map.remove(sample);
        ArenaMaps.mosaic(i,arena,0,0);
        assert before.equals(arena.map);
        arena.map.put(marker,Blocks.CHISELED_COPPER.getDefaultState());
        arena.map.put(sample,Blocks.DIAMOND_BLOCK.getDefaultState());
        ArenaMaps.mosaic(i,arena,0,0);
        assert arena.getBlockState(sample).isOf(Blocks.DIAMOND_BLOCK);
        arena.map.put(sample,before.get(sample));
        }
        for(int x=-22;x<=22;x++)for(int z=-22;z<=22;z++){
            if(i==0 && Math.hypot(x,z)>22.5)continue;
            assert arena.getBlockState(new BlockPos(x,ArenaMaps.CEILING,z)).isOf(Blocks.BARRIER);
        }
    }

    static void upgrade325(ServerWorld fresh){
        var old=new ServerWorld();
        for(var plan:List.of(Port.plan(),Port.terraces(),CasinoHall.plan()))
            plan.blocks.forEach((p,b)->old.map.put(p.add(0,FLOOR,0),b.getDefaultState()));
        var marker=new BlockPos(0,FLOOR-1,0);
        old.map.put(marker,Blocks.WAXED_CUT_COPPER.getDefaultState());
        var custom=new BlockPos(0,FLOOR+23,20);
        assert fresh.getBlockState(custom).isOf(Blocks.OCHRE_FROGLIGHT);
        old.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        var before=new HashMap<>(old.map);
        var patch=new SkyPlaza(old,0,0);
        assert patch.previous();
        patch.begin();
        assert !patch.advance(561) && patch.reserved();
        patch=new SkyPlaza(old,0,0);
        patch.build();
        assert patch.ready();
        var changes=Waterfront.plan().blocks;
        for(var e:before.entrySet()){
            if(!e.getValue().isAir() && !e.getKey().equals(marker) && !changes.containsKey(e.getKey().add(0,-FLOOR,0)))assert old.getBlockState(e.getKey()).equals(e.getValue()):e;
        }
        for(var plan:List.of(Port.festival(),CasinoHall.decor()))
            for(var p:plan.blocks.keySet()){
                var q=p.add(0,FLOOR,0);
                if(!custom.equals(q))assert old.getBlockState(q).equals(fresh.getBlockState(q)):q;
            }
        walk(old);
        System.err.println("3.25 harbour: matched old decorations replaced");
    }
    static void court325(ServerWorld fresh){
        var old=new ServerWorld();
        var zero=new BlockPos(TrialCourt.X,Waves.FLOOR,TrialCourt.Z);
        for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++)for(int y=0;y<=14;y++){
            var b=TrialCourt.baseTile(x,y,z);
            if(b!=null)old.map.put(zero.add(x,y,z),b.getDefaultState());
            if(y<=4)assert old.getBlockState(zero.add(x,y,z)).equals(fresh.getBlockState(zero.add(x,y,z)));
        }
        old.map.put(zero.add(0,-1,0),Blocks.REINFORCED_DEEPSLATE.getDefaultState());
        var build=TrialCourt.plan(old);
        assert build!=null && build.pending();
        assert build.advance(old) && build.pending();
        build=TrialCourt.plan(old);
        while(build.pending())assert build.advance(old);
        assert old.map.equals(fresh.map);
        System.err.println("3.25 court: resumed upgrade, movement layer unchanged");
    }

    static void retireAirport(boolean v330){
        var old=new ServerWorld();
        int r=Airfield.R,rx=v330?r:Airfield.RX;
        var centre=new BlockPos(Airfield.X,Airfield.Y,Airfield.Z);
        var original=Airfield.plan(old);
        assert Airfield.retire(old)==null;
        for(int i=0;!(v330?original.design330(i):original.design331(i));i++)assert i<100;
        for(int x=-rx;x<=rx;x++)for(int z=-r;z<=r;z++)for(int y=0;y<=Airfield.H;y++){
            var block=original.at(x,y,z);
            if(block!=null)old.map.put(centre.add(x,y,z),block.getDefaultState());
        }
        var mark=centre.add(0,-1,0);
        old.map.put(mark,(v330?Blocks.CRYING_OBSIDIAN:Blocks.REINFORCED_DEEPSLATE).getDefaultState());
        assert old.map.size()==(v330?382925:543043):old.map.size();
        old.generatedTop=Airfield.Y+Airfield.H+1;
        var custom=centre.add(100,12,56);
        var keep=centre.add(0,-40,1);
        var prior=old.getBlockState(custom);
        old.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        old.map.put(keep,Blocks.DIAMOND_BLOCK.getDefaultState());
        var build=Airfield.retire(old);
        boolean ok=true;
        while(ok && build.pending())ok=build.advance(old);
        assert !ok && old.getBlockState(custom).isOf(Blocks.DIAMOND_BLOCK) && Airfield.legacy(old);
        old.map.put(custom,prior);
        build=Airfield.retire(old);
        int ticks=0;
        while(build.percent()<64){
            assert build.advance(old);
            assert ++ticks<4000;
        }
        assert Airfield.legacy(old);
        build=Airfield.retire(old);
        while(build.pending()){
            assert build.advance(old);
            assert ++ticks<8000;
        }
        old.map.values().removeIf(BlockState::isAir);
        assert Airfield.retire(old)==null && old.map.size()==1 && old.getBlockState(keep).isOf(Blocks.DIAMOND_BLOCK);
        System.err.println("Airport: old "+(v330?"3.30":"3.31")+" retirement, collision and interrupted cleanup OK");
    }

    static void airport() throws Exception {
        var c=new ServerWorld();
        int r=Airfield.R,rx=Airfield.RX,h=Airfield.H;
        var start=new BlockPos(Airfield.X,Airfield.Y+1,Airfield.Z);
        var custom=start.add(112,38,119);
        c.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        c.heightOverride=custom;
        var build=Airfield.plan(c);
        boolean ok=true;
        while(build.pending() && ok)ok=build.advance(c);
        assert !ok && c.map.size()==1 && !Airfield.reserved(c);
        c.map.clear();
        c.heightOverride=null;
        build=Airfield.plan(c);
        int ticks=0;
        while(c.map.size()<10000){
            assert build.advance(c);
            assert ++ticks<2000;
        }
        assert Airfield.reserved(c);
        build=Airfield.plan(c);
        int last=0;
        while(build.pending()){
            int before=c.map.size();
            assert build.advance(c) && c.map.size()-before<=721;
            assert build.percent()>=last;
            last=build.percent();
            assert ++ticks<6000;
        }
        assert !Airfield.plan(c).pending();
        var path=reach(c,start,rx);
        for(int wave:new int[]{1,3,4,6,7,10}){
            var s=Airfield.sector(wave);
            for(int i=-2;i<=2;i++)assert path.contains(start.add(s.x()+i,0,s.z())):s;
            var pads=new HashSet<BlockPos>();
            for(int k=0;k<12;k++){
                var d=s.gate(k);
                var p=start.add(d[0],0,d[1]);
                assert pads.add(p) && path.contains(p):s+" "+p;
                for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)for(int y=0;y<3;y++)
                    assert c.getBlockState(p.add(i,y,j)).isAir():s+" "+p.add(i,y,j);
            }
        }
        for(int x=-rx;x<=rx;x++)for(int z=-r;z<=r;z++){
            assert !c.getBlockState(start.add(x,-1,z)).isAir();
            assert c.getBlockState(start.add(x,h-1,z)).isOf(Blocks.TINTED_GLASS);
            if(Math.abs(x)==rx || Math.abs(z)==r){
                boolean wall=false;
                for(int y=0;y<h-1;y++){
                    var b=c.getBlockState(start.add(x,y,z));
                    if(b.isOf(Blocks.BARRIER))wall=true;
                    if(wall)assert !b.isAir();
                }
                assert wall;
            }
        }
        for(int[] d:new int[][]{{56,20,-96},{-48,10,-13},{36,10,-8},{-76,0,85},{34,0,104},{-106,0,37}})
            assert path.contains(start.add(d[0],d[1],d[2])):Arrays.toString(d);
        for(int[] d:new int[][]{{0,0,0},{56,20,-96},{-48,10,-13},{36,10,-8},{-76,0,85},{34,0,104},{-106,0,37},{120,0,10}}){
            var origin=start.add(d[0],d[1],d[2]);
            for(int seed=0;seed<16;seed++){
                var spot=Airfield.approach(c,origin,seed,p->true);
                assert spot!=null && path.contains(spot):origin+" -> "+spot;
            }
        }
        for(int[] d:new int[][]{{-149,-46,5},{-148,82,5},{-96,40,9},{-96,-50,11},
                {149,-50,9},{149,9,5},{96,-50,9},{96,36,5}}){
            for(int f=0;f<=d[2];f++){
                var landing=start.add(d[0]+Integer.signum(d[0])*3,f*6,d[1]);
                assert path.contains(landing):"Missing stair landing "+landing;
            }
        }
        for(int[] d:new int[][]{{-41,10,-7},{55,11,61},{55,11,92},{-14,2,-58},{36,2,-58}})assert path.contains(start.add(d[0],d[1],d[2])):Arrays.toString(d);
        System.err.println("Airport: "+c.map.size()+" blocks, "+path.size()+" walkable positions, 72 gates, restart, collision and roof OK");
        retireAirport(true); retireAirport(false);
        String output=System.getenv("MIROK_AIRFIELD");
        if(output!=null)try(var out=new java.io.PrintWriter(output)){
            c.map.forEach((p,b)->{
                if(p.y()>=Airfield.Y && p.y()<Airfield.Y+h && !b.isOf(Blocks.BARRIER))
                    out.println((p.x()-Airfield.X)+" "+(p.y()-Airfield.Y)+" "+(p.z()-Airfield.Z)+" "+b.b().name());
            });
        }
    }

    static void city(){
        var c=new ServerWorld();
        var start=new BlockPos(City.X,City.Y+1,City.Z);
        var custom=start.add(27,30,30);
        c.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        var build=City.plan(c);
        boolean ok=true;
        while(build.pending() && ok)ok=build.advance(c);
        assert !ok && c.map.size()==1 && !City.reserved(c);
        c.map.clear();
        build=City.plan(c);
        while(c.map.size()<1000)assert build.advance(c);
        assert City.reserved(c);
        build=City.plan(c);
        int ticks=0;
        while(build.pending()){
            int before=c.map.size();
            assert build.advance(c) && c.map.size()-before<=201;
            assert ++ticks<400;
        }
        assert !City.plan(c).pending();
        var path=reach(c,start,City.R);
        for(int k=0;k<12;k++){
            int[] d=City.spawn(0,k);
            BlockPos p=start.add(d[0],0,d[1]);
            assert path.contains(p):p;
            for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)for(int h=0;h<3;h++)
                assert c.getBlockState(p.add(i,h,j)).isAir():p.add(i,h,j);
        }
        for(int i:new int[]{-12,-5,-2,2,5,12})assert path.contains(start.add(i,0,0)) && path.contains(start.add(0,0,i)):i;
        for(int x=-City.R;x<=City.R;x++)for(int z=-City.R;z<=City.R;z++){
            assert !c.getBlockState(start.add(x,-1,z)).isAir();
            assert c.getBlockState(start.add(x,City.H-1,z)).isOf(Blocks.TINTED_GLASS);
            if(Math.max(Math.abs(x),Math.abs(z))==City.R)for(int y=0;y<City.H-1;y++)
                assert !c.getBlockState(start.add(x,y,z)).isAir();
        }
        var shown=new ServerWorld();
        c.map.forEach((p,b)->{if(p.y()<City.Y+City.H)shown.map.put(p.add(-City.X,0,-City.Z),b);});
        System.err.println("City: "+c.map.size()+" blocks, "+path.size()+" reachable cells, safe restart and 12 clear gates");
        dump("Волны · Город 07",shown,City.Y);
    }

    static void coast(ServerWorld w){
        var path=reach(w,new BlockPos(0,FLOOR+3,0),WEST);
        for(var p:List.of(new BlockPos(-48,FLOOR+2,0),new BlockPos(-54,FLOOR+2,7),new BlockPos(-74,FLOOR+5,0)))
            assert path.contains(p):p;
        for(int[] d:new int[][]{{-Lagoon.ARRIVAL,3,Lagoon.DECK_Z},{107,3,26},{108,3,23},{104,3,23},{100,3,23},{65,3,17},{80,5,26},{111,3,26},{128,8,7},{130,8,-22},{137,8,9}})
            assert path.contains(new BlockPos(-d[0],FLOOR+d[1],d[2])):Arrays.toString(d);
        var bay=new ServerWorld();
        w.map.forEach((p,b)->{if(p.x()>=-R)bay.map.put(p,b);});
        Waterfront.classic().blocks.forEach((p,b)->bay.map.put(p.add(0,FLOOR,0),b.getDefaultState()));
        var marker=new BlockPos(0,FLOOR-1,0);
        bay.map.put(marker,Blocks.WAXED_OXIDIZED_COPPER.getDefaultState());
        var playerBlock=new BlockPos(-88,FLOOR+7,-12);
        bay.map.put(playerBlock,Blocks.DIAMOND_BLOCK.getDefaultState());
        var extension=new SkyPlaza(bay,0,0);
        assert extension.originalBay();
        extension.begin();
        assert !extension.advance(9000) && extension.expanding();
        new SkyPlaza(bay,0,0).build();
        assert extension.ready() && bay.getBlockState(playerBlock).isOf(Blocks.DIAMOND_BLOCK);
        w.map.forEach((p,b)->{if(!p.equals(playerBlock))assert bay.getBlockState(p).equals(b):p;});
        walk(bay);
        String out=System.getenv("MIROK_COAST");
        if(out!=null)try(var writer=new java.io.PrintWriter(out)){
            w.map.forEach((p,b)->{if(!b.isAir() && !b.isOf(Blocks.BARRIER))
                writer.println(p.x()+" "+(p.y()-FLOOR)+" "+p.z()+" "+b.b().name());});
        }catch(java.io.IOException e){throw new RuntimeException(e);}
        // The build may have been interrupted after the old wall was removed.
        var old=new ServerWorld();
        for(var plan:List.of(Port.plan(),Port.terraces(),CasinoHall.plan(),Port.festival(),CasinoHall.decor()))
            plan.blocks.forEach((p,b)->old.map.put(p.add(0,FLOOR,0),b.getDefaultState()));
        var custom=new BlockPos(8,FLOOR+4,1);
        old.map.put(custom,Blocks.DIAMOND_BLOCK.getDefaultState());
        old.map.put(new BlockPos(0,FLOOR-1,0),Blocks.WAXED_CHISELED_COPPER.getDefaultState());
        var patch=new SkyPlaza(old,0,0);
        assert patch.previous();
        patch.begin();
        assert !patch.advance(5300) && patch.reserved();
        new SkyPlaza(old,0,0).build();
        assert old.getBlockState(custom).isOf(Blocks.DIAMOND_BLOCK);
        Waterfront.plan().blocks.forEach((p,b)->{
            BlockPos pos=p.add(0,FLOOR,0);
            if(!pos.equals(custom))assert old.getBlockState(pos).isOf(b):pos;
        });
        walk(old);
        System.err.println("3.28: custom block protected, beach and ship accessible from spawn");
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
        coast(w);
        upgradeHarbour(w);
        upgrade325(w);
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
        var complete=CasinoHall.plan();
        complete.blocks.putAll(CasinoHall.decor().blocks);
        Waterfront.plan().blocks.forEach((p,b)->complete.blocks.replace(p,b));
        complete.blocks.forEach((p,b)->{
            BlockPos pos=p.add(0,FLOOR,0);
            assert w.getBlockState(pos).isOf(b):pos;
            if(!pos.equals(changed))assert old.getBlockState(pos).isOf(b):pos;
            hall.map.put(p,b.getDefaultState());
        });
        walk(old);
        System.err.println("Casino: 3.23 upgrade, paths and tables OK");
        var harbour=new ServerWorld();
        w.map.forEach((p,b)->{if(p.y()>=FLOOR && Math.abs(p.x())<=28 && p.z()>=-27 && p.z()<=28 &&
                (p.y()>FLOOR || Math.hypot(p.x()/26.,p.z()/22.)<=1))harbour.map.put(p,b);});
        dump("Бухта MIROK · центр",harbour,FLOOR);
        dump("Бухта · весь спавн",w,FLOOR);
        dump("Казино · Ультра Додеп",hall,0);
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
        upgradeCourt(court);
        court325(court);
        courtRoutes(court);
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
        for(int id=2;id<=7;id++){
            var course=JumpCourse.get(id);
            var track=new ServerWorld();
            course.build(track,0,0);
            course.decorate(track,0,0);
            dump("Паркур · "+course.region(),track,FLOOR);
        }
// PLANS
        String[] maps={"Колизей","Руины","Бастион","Ледяной храм"};
        for(int i=0;i<4;i++){
            var arena=new ServerWorld();
            ArenaMaps.build(i,arena,0,0);
            duelRoutes(i,arena);
            dump("Дуэль · "+maps[i],arena,ArenaMaps.FY);
        }
        city();
        airport();
    }
}
