package com.cc_rc.block.console;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
final class Lid160 {
 static double angle(CompoundTag d,int i,double tick){
  boolean open=(Desk149.lids(d)&(1<<i))!=0;
  double a=Math.max(0,Math.min(1,(tick-d.getLong("flip159_"+i))/4.5));a=a*a*(3-2*a);
  return -107*(open?a:1-a);
 }
 static Vec3 local(Vec3 p,ConsoleFrame f,int index,double theta){
  var d=p.subtract(f.toWorld(0,-40,0));
  double x=(d.dot(f.u())*16/f.u().lengthSqr()-Desk149.CENTER)/Desk149.SX-Desk149.COVERS[index];
  double y=d.dot(f.v())*16/f.v().lengthSqr()/Desk149.SY-5.24;
  double z=(16*d.dot(f.n())+.032-.048-.55)/1.285;
  return new Vec3(x,y*Math.cos(theta)+z*Math.sin(theta),z*Math.cos(theta)-y*Math.sin(theta));
 }
 static final AABB BOX=new AABB(-1.525,-3.12,0,1.525,0,.757);
 // Button tops sit above the console plane. Test their actual volume before projecting to the desk.
 // 0..3 select a cover, 5..7 an exposed mode key. A3-5 keeps its original input path.
 static int pick(CompoundTag d,ConsoleFrame frame,Vec3 eye,Vec3 end,long tick){
  double best=2;int j=-1;
  for(int i=0;i<4;i++){
   double rot=Math.toRadians(angle(d,i,tick));var a=local(eye,frame,i,rot);var z=local(end,frame,i,rot);var hit=BOX.clip(a,z);
   if(hit.isPresent()){double t=hit.get().distanceToSqr(a)/Math.max(1.e-8,z.distanceToSqr(a));if(t<best){best=t;j=i;}}
   if(i==0||(Desk149.lids(d)&(1<<i))==0)continue;
   double press=Math.min(1,Math.max(0,(tick-d.getLong("tap159_"+i))/4.0));
   double top=.493-.179*Math.sin(press*Math.PI);
   var button=new AABB(-1.30,2.36-5.24,(.245-.55)/1.285,1.30,5.02-5.24,(top-.55)/1.285);
   a=local(eye,frame,i,0);z=local(end,frame,i,0);hit=button.clip(a,z);
   if(hit.isPresent()){double t=hit.get().distanceToSqr(a)/Math.max(1.e-8,z.distanceToSqr(a));if(t<best){best=t;j=i+4;}}
  }
  return j;
 }
 static boolean use(Level w,ConsoleBusBlockEntity b,Player player,Vec3 end){
  var d=b.getPersistentData().getCompound("Desk149");long now=w.getGameTime();
  int j=pick(d,Join148.frame(b,0),player.getEyePosition(),end,now);
  if(j<0)return false;
  boolean button=j>=4;j&=3;
  if(!button&&now-d.getLong("flip159_"+j)<5)return true;
  return Desk149.use(w,b,player,new ConsoleSlopeGeometry.Target(b.getBlockPos(),Direction.SOUTH,(float)(Desk149.CENTER+Desk149.SX*Desk149.COVERS[j]),-40+(button?3.68f:5.2f)*Desk149.SY));
 }
}
