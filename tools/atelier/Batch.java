package com.example.pvpkit;
import java.util.*;
import java.util.function.BiConsumer;

// Dry run for solid-block modules. Final coordinates only, bottom up.
final class Batch {
    final List<Map.Entry<BlockPos,BlockState>> entries;
    int cursor;
    Batch(Map<BlockPos,BlockState> map) {
        entries=map.entrySet().stream().filter(e->!e.getValue().isAir())
                .map(Map.Entry::copyOf)
                .sorted(Comparator.comparingInt((Map.Entry<BlockPos,BlockState> e)->e.getKey().y())
                        .thenComparingInt(e->e.getKey().z()).thenComparingInt(e->e.getKey().x())).toList();
    }
    int advance(int limit,BiConsumer<BlockPos,BlockState> write) {
        if(limit<1)throw new IllegalArgumentException();
        int n=0;
        while(cursor<entries.size() && n<limit){
            var e=entries.get(cursor);
            write.accept(e.getKey(),e.getValue());
            cursor++;n++;
        }
        return n;
    }
    static void verify(ServerWorld world){
        var expected=new HashMap<>(world.map);
        expected.entrySet().removeIf(e->e.getValue().isAir());
        Batch b=new Batch(world.map);
        Map<BlockPos,BlockState> copy=new HashMap<>();
        int count;
        while((count=b.advance(250,copy::put))>0)assert count<=250;
        assert copy.equals(expected);
    }
}
