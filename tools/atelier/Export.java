package com.example.pvpkit;
import java.util.*;
import java.util.function.Consumer;
import static com.example.pvpkit.SkyPlaza.*;

class Export {
// KIOSKS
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
    public static void main(String[] args) {
        var harbour=Harbour.build();
        Batch.verify(harbour);
        for(int z=-16;z<=7;z++)for(int y=3;y<=4;y++)assert harbour.getBlockState(new BlockPos(0,y,z)).isAir();
        dump("Эскиз · Рыбацкая бухта", harbour,0);
        var w=new ServerWorld();
        new SkyPlaza(w,0,0).build();
        kiosks(w);
        assert w.getBlockState(new BlockPos(-2,FLOOR+1,-3)).isOf(Blocks.CRAFTING_TABLE);
        for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++)
            assert !w.getBlockState(new BlockPos(x,FLOOR,z)).isAir();
        for(int y=1;y<=2;y++) assert w.getBlockState(new BlockPos(0,FLOOR+y,0)).isAir();
        dump("Спавн · Небесная площадь",w,FLOOR);
// PLANS
    }
}
