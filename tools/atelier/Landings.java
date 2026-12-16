package com.example.pvpkit;
import static com.example.pvpkit.JumpCourse.Contact.*;
import static com.example.pvpkit.SkyPlaza.*;
class Landings {
 static JumpCourse.Contact at(JumpCourse c,int i,double x,double y,double z,boolean ground,double last) {
   return c.contact(i,x-.3,x+.3,y,z-.3,z+.3,ground,last);
 }
 static boolean packet(JumpCourse.Landing motion,JumpCourse.Pad pad,double x,double y,double z,boolean ground){
   return motion.sample(pad,x-.3,x+.3,y,z-.3,z+.3,ground);
 }
 static void sprint(JumpCourse.Pad p,int delta){
   var m=new JumpCourse.Landing();
   double x=(p.x0()+p.x1())*.5,y=p.top(),z=(p.z0()+p.z1())*.5;
   // Last two samples of a vanilla jump before a landing one block up, level or down.
   double low=delta==1?.02442:delta==0?.1213:.16214;
   double high=delta==1?.17676:delta==0?.4952:.67647;
   m.reset(x-.6,y+high,z);
   assert !packet(m,p,x-.3,y+low,z,false);
   assert !packet(m,p,x-.3,y+low,z,false); // duplicate end-of-tick sample
   assert packet(m,p,x+.4,y+.4199999869,z,false);
   assert !packet(m,p,x+.4,y+.4199999869,z,false);
   for(int side:new int[]{-1,1}){
     double edge=side<0?p.x0():p.x1();
     m.reset(edge+side*.24,y+low,z);
     assert packet(m,p,edge+side*.53,y,z,true);
     m.reset(edge+side*.24,y+low,z);
     assert !packet(m,p,edge+side*.53,y,z,false);
     m.reset(edge+side*.34,y+low,z);
     assert !packet(m,p,edge+side*.53,y,z,true);
   }
   m.reset(x,y+high,z);
   assert !packet(m,p,x,y+low,z,false);
   assert !packet(m,p,x+.3,y-.3,z,false); // continued falling
   assert !packet(m,p,x+.5,y+.42,z,false);
   m.reset(x,y+high,z+4);
   assert !packet(m,p,x,y+low,z+4,false);
   assert !packet(m,p,x,y+.42,z+4,false); // bounce outside the pad
   m.reset(x,y+high,z);
   assert !packet(m,p,x,y+low,z,false);
   assert !packet(m,p,x+2,y+.42,z,false); // implausibly large displacement
   m.reset(x,y+low,z);
   assert !packet(m,p,x+.3,y+.42,z,false); // no descent
 }
 public static void main(String[] args) {
   int jumps=0,edges=0;
   for(int id=1;id<=31;id++) {
     JumpCourse c=JumpCourse.get(id);
     ServerWorld w=new ServerWorld();
     if(id==1)new SkyPlaza(w,0,0).build();
     else {
       c.build(w,0,0);
       if(id==2)w.setBlockState(new BlockPos(-1,FLOOR-1,0),Blocks.CHISELED_POLISHED_BLACKSTONE.getDefaultState(),0);
       var old=new java.util.HashMap<>(w.map);
       c.decorate(w,0,0);
       int skyline=0;
       for(var entry:w.map.entrySet()){
           var point=entry.getKey();
           if(Math.max(Math.abs(point.x()),Math.abs(point.z()))!=40 || point.y()<=FLOOR)continue;
           if(!old.containsKey(point))skyline++;
           else assert old.get(point).equals(entry.getValue());
           for(var step:c.path)assert Math.max(Math.abs(point.x()-step.x()),Math.abs(point.z()-step.z()))>=6;
       }
       assert skyline>=300:id+" "+skyline;
       var once=new java.util.HashMap<>(w.map);
       c.decorate(w,0,0);
       assert once.equals(w.map);
     }
     for(int i=0;i<c.length();i++){
       jumps++;
       var from=c.pad(i); var to=c.pad(i+1);
       sprint(to,to.top()-from.top());
       for(int a=to.x0();a<to.x1();a++)for(int b=to.z0();b<to.z1();b++){
         assert !w.getBlockState(new BlockPos(a,to.top()-1,b)).isAir();
         for(int j=0;j<3;j++)assert w.getBlockState(new BlockPos(a,to.top()+j,b)).isAir();
       }
       double x=(to.x0()+to.x1())*.5,y=to.top(),z=(to.z0()+to.z1())*.5;
       assert at(c,i,x,y,z,true,y)==ADVANCE;
       assert at(c,i,x,y,z,false,y+.24)==ADVANCE;
       assert at(c,i,x,y+.42,z,true,y)==WAIT;
       assert at(c,i,x,y+.2,z,false,y+.5)==WAIT;
       assert at(c,i,x,y,z,false,y-.4)==WAIT;
       assert at(c,i,x,Math.min(y,from.top())-2,z,false,y)==FALL;
       assert at(c,i,0,270,0,true,270)==OFF_ROUTE;
       for(double a:new double[]{to.x0()-.295,to.x1()+.295})for(double b:new double[]{to.z0()-.295,to.z1()+.295}){
         assert at(c,i,a,y,b,true,y+.3)==ADVANCE;edges++;
       }
       assert at(c,i,to.x0()-.305,y,z,true,y)!=ADVANCE;
       assert at(c,i,(from.x0()+from.x1())*.5,from.top(),(from.z0()+from.z1())*.5,true,from.top())==WAIT;
       if(i+2<=c.length()){
         var skip=c.pad(i+2);
         assert at(c,i,skip.x0()+.5,skip.top(),skip.z0()+.5,true,skip.top())!=ADVANCE;
       }
     }
   }
   var c=JumpCourse.get(2);
   var s=c.path.get(0);
   // Test standing and running takeoffs with the new launch offset, facing the particles.
   double a=Math.toRadians(c.yaw(0));
   for(double d:new double[]{0,1.42,1.7,2.4,3.3,3.75}){
     double x=s.x()+.5-Math.sin(a)*(1+d),z=s.z()+.5+Math.cos(a)*(1+d);
     var result=at(c,0,x,FLOOR+s.y()+1,z,true,FLOOR+s.y()+1.2);
     assert result==(d==0?WAIT:ADVANCE):d+" "+result;
   }
   System.out.println("OK "+jumps+" sprint jumps / "+edges+" edge checks, 31 tracks, previous map upgrade and first landing");
 }
}
