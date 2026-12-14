package com.example.pvpkit;

// Local design study. Positive Z goes inland, front faces north.
final class Harbour {
    final ServerWorld world=new ServerWorld();
    final Block beam=Blocks.DARK_OAK_LOG, stone=Blocks.STONE_BRICKS, light=Blocks.SHROOMLIGHT;
    void put(int x,int y,int z,Block b){
        world.setBlockState(new BlockPos(x,y,z),b.getDefaultState(),Block.NOTIFY_LISTENERS);
    }
    void post(int x,int z,int low,int high,Block b){
        for(int y=low;y<=high;y++)put(x,y,z,b);
    }
    void house(int x,int z,int height,Block wall,Block roof){
        for(int i=-4;i<=4;i++)for(int j=0;j<=8;j++){
            post(x+i,z+j,0,2,stone);
            boolean edge=Math.abs(i)==4 || j==0 || j==8;
            for(int y=3;y<=height;y++){
                boolean frame=y==6 || y==height || Math.abs(i)==4 && j%4==0 || j%8==0 && i==0;
                Block b=frame?beam:wall;
                if((y==4||y==5||y==8||y==9) && (j%8==0 && Math.abs(i)==2 || Math.abs(i)==4 && j%4==2))b=light;
                if(!edge)b=y==6?Blocks.SPRUCE_PLANKS:Blocks.AIR;
                if(j==0&&i==0&&y<6)b=Blocks.AIR;
                put(x+i,y,z+j,b);
            }
        }
        for(int i=-5;i<=5;i++){
            int y=height+6-Math.abs(i);
            if(Math.abs(i)<5)for(int j:new int[]{0,8})
                post(x+i,z+j,height+1,y-1,i==0?beam:Math.abs(i)==1?light:wall);
            for(int j=-1;j<=9;j++){
                put(x+i,y,z+j,j==-1||j==9||i==0?beam:roof);
                if(i!=0)put(x+i,y-1,z+j,j==-1||j==9?beam:roof);
            }
        }
        post(x+3,z+6,height+3,height+7,Blocks.BRICKS);
        for(int i=-3;i<=3;i++)put(x+i,6,z-1,Blocks.SPRUCE_SLAB);
        for(int i:new int[]{-3,3})post(x+i,z-1,3,5,beam);
        put(x,5,z-1,Blocks.LANTERN);
    }
    void pine(int x,int z,int h,int base){
        post(x,z,base,base+h,Blocks.SPRUCE_LOG);
        for(int y=3;y<=h+1;y++)for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++){
            double r=(h+1-y)*.34+(y%2==0?.9:.2);
            if(Math.hypot(a,b)<=r)put(x+a,base+y,z+b,Blocks.SPRUCE_LEAVES);
        }
    }
    void beacon(int x,int z){
        for(int h=0;h<=24;h++)for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++){
            double r=Math.hypot(a,b);
            double radius=h<4?5:h<9?3.7:h<17?3:h==17||h==20?4.3:h<20?2.8:24-h;
            if(r>radius)continue;
            Block block=h<4?stone:h>=21?Blocks.RED_TERRACOTTA:h==17||h==20?beam:
                h>=18?((Math.abs(a)==2&&Math.abs(b)==1)?beam:light):
                (h/3)%2==0?Blocks.RED_CONCRETE:Blocks.WHITE_CONCRETE;
            if(h>=4&&h<=16&&a==0&&b<0&&h%4==0)block=light;
            put(x+a,h,z+b,block);
        }
        post(x,z,24,27,beam);
        for(int i=1;i<=4;i++)put(x+i,27-i/3,z,Blocks.YELLOW_WOOL);
    }
    void stall(int x,int z,Block stripe){
        for(int a=-2;a<=2;a++) {
            for(int b=0;b<=3;b++)put(x+a,6+(b==1||b==2?1:0),z+b,a%2==0?stripe:Blocks.WHITE_WOOL);
            put(x+a,3,z,Blocks.OAK_PLANKS);
        }
        for(int a:new int[]{-2,2})for(int b:new int[]{0,3})post(x+a,z+b,3,5,beam);
        put(x,4,z,Blocks.BARREL);
    }
    void docks(){
        for(int z=-17;z<=-4;z++)for(int x=-2;x<=2;x++) {
            put(x,2,z,Blocks.SPRUCE_PLANKS);
            if(Math.abs(x)==2 && (z+17)%4==0){
                post(x,z,0,3,beam);
                put(x,4,z,Blocks.LANTERN);
            }
        }
        for(int i=-5;i<=5;i++){
            int r=Math.min(2,5-Math.abs(i));
            for(int a=-r;a<=r;a++)put(8+a,1,-12+i,Blocks.OAK_PLANKS);
            for(int side:new int[]{-1,1})put(8+side*r,2,-12+i,beam);
        }
        post(8,-12,2,12,beam);
        for(int h=3;h<=11;h++)for(int i=1;i<=1+(11-h)/2;i++)
            put(8+(h>5&&h<10?1:0),h,-12-i,h==5?Blocks.RED_CONCRETE:Blocks.WHITE_WOOL);
        for(int i=1;i<=3;i++)put(8,12,-12+i,Blocks.RED_CONCRETE);
    }
    void square(){
        for(int x=-5;x<=5;x++)for(int z=-4;z<=5;z++){
            double r=Math.hypot(x,z);
            if(Math.abs(r-4)<.45 || Math.abs(x)+Math.abs(z)==2)put(x,2,z,Blocks.DARK_PRISMARINE);
            if(Math.abs(x)==3&&Math.abs(z)==3)put(x,2,z,Blocks.SEA_LANTERN);
        }
        put(0,2,0,Blocks.GOLD_BLOCK);
        for(int side:new int[]{-1,1}){
            post(5*side,2,3,9,beam);
            put(5*side,10,2,Blocks.LANTERN);
            for(int i=6;i<=13;i++) {
                if(i<9 || i>11)put(i*side,3,4,Blocks.SPRUCE_PLANKS);
                if(i!=10 && i!=9 && i!=11)put(i*side,4,4,i%2==0?Blocks.AZALEA:Blocks.FLOWERING_AZALEA);
            }
            for(int i:new int[]{4,13}){
                post(side*i,-5,3,5,beam);
                put(side*i,6,-5,Blocks.LANTERN);
            }
        }
        for(int x=-4;x<=4;x++){
            int y=7+Math.abs(x)/2;
            put(x,y,2,Blocks.OAK_FENCE);
            if(x%2==0)put(x,y-1,2,x==0?Blocks.YELLOW_WOOL:x%4==0?Blocks.CYAN_WOOL:Blocks.RED_WOOL);
        }
        for(int i=0;i<5;i++){
            int x=-13+i;
            post(x,-13+i%2,0,1+i%3,Blocks.MOSSY_COBBLESTONE);
        }
    }

    static ServerWorld build(){
        Harbour g=new Harbour();
        for(int x=-25;x<=25;x++)for(int z=-21;z<=21;z++){
            if(Math.pow(x/26.0,2)+Math.pow(z/22.0,2)>1)continue;
            int h=z< -5-0.017*x*x?0:2;
            if(z>=-4&&Math.abs(x)>14||z>=14)h+=Math.max(0,(int)((Math.hypot(x,z)-14)*.54+Math.sin(z*.68)));
            g.post(x,z,0,h-1,g.stone);
            g.put(x,h,z,h==0?Blocks.WATER:h==2 && Math.abs(x)<14?((x+z)%4==0?Blocks.COBBLESTONE:g.stone):Blocks.GRASS_BLOCK);
        }
        g.house(-10,5,10,Blocks.WHITE_TERRACOTTA,Blocks.OXIDIZED_COPPER);
        g.house(0,7,12,Blocks.YELLOW_TERRACOTTA,Blocks.RED_TERRACOTTA);
        g.house(10,5,10,Blocks.WHITE_TERRACOTTA,Blocks.DARK_PRISMARINE);
        g.stall(-8,-3,Blocks.RED_CONCRETE);
        g.stall(8,-3,Blocks.CYAN_CONCRETE);
        g.beacon(-17,-6);
        g.pine(-18,6,9,4);
        g.pine(17,9,11,4);
        g.pine(20,3,8,4);
        g.pine(17,-2,7,3);
        g.square();
        g.docks();
        return g.world;
    }
}
