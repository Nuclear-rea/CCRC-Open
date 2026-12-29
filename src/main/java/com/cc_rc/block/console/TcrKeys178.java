package com.cc_rc.block.console;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Inverse of the two TCR cabinet transforms. Keep all authority and interlocks in Turbine161.hit. */
@Mod.EventBusSubscriber(modid="cc_rc")
public final class TcrKeys178 {
 private static final double Y=225.97671356,S=Math.sin(Math.PI/8),C=Math.cos(Math.PI/8);
 private static final ResourceLocation SLOPE=ResourceLocation.parse("cc_rc:desk_cabinet_slope"),WALL=ResourceLocation.parse("cc_rc:controller_block");
 private static int unit(BlockPos p){int x=p.getX();return x>=-84&&x<=-77?0:x>=-73&&x<=-66?1:-1;}
 private static boolean wall(BlockPos p){return p.getZ()==-407&&p.getY()==226;}
 private static boolean slope(BlockPos p){return p.getZ()==-408&&p.getY()==225;}
 private static int origin(int i){return i==0?-76:-65;}
 static int route(Level w,ConsoleBusBlockEntity b,Player p,Vec3 eye,BlockHitResult click,boolean commit){
  var pos=click.getBlockPos();int i=unit(pos);boolean face=wall(pos);
  if(i<0||!face&&!slope(pos)||eye.z>=-407||click.getType()!=HitResult.Type.BLOCK)return -1;
  if(!(face?WALL:SLOPE).equals(ForgeRegistries.BLOCKS.getKey(w.getBlockState(pos).getBlock())))return -1;
  var ray=click.getLocation().subtract(eye);double distance=ray.length();if(distance<.01||distance>6)return -1;
  var dir=ray.scale(1/distance);
  var check=w.clip(new ClipContext(eye,click.getLocation().add(dir.scale(.02)),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
  if(check.getType()!=HitResult.Type.BLOCK||!pos.equals(check.getBlockPos())||check.getLocation().distanceToSqr(click.getLocation())>.01)return -1;
  double x,y;
  if(face){
   if(dir.z<.01)return -1;
   double t=(-407.01-eye.z)/dir.z;if(t<0||t>distance+.04)return -1;
   x=((origin(i)-eye.x-dir.x*t)*16-17.42)/.635;
   y=((eye.y+dir.y*t-226)*16-.72)/.945;
  }else{
   double dot=dir.y*C-dir.z*S;if(dot>-.04)return -1;
   double t=((.04+.89*.91)/16-(eye.y-Y)*C+(eye.z+407)*S)/dot;
   if(t<0||t>distance+.10)return -1;
   x=((origin(i)-eye.x-dir.x*t)*16-1.8)/1.05;
   y=(-((eye.y+dir.y*t-Y)*S+(eye.z+dir.z*t+407)*C)*16-.28)/.727;
  }
  if(!Double.isFinite(x)||!Double.isFinite(y)||x<0||x>=88)return -1;
  int key=Turbine161.pick(x,y,face);if(key<0)return -1;
  if(commit&&!Turbine161.hit(w,b,p,x+88*i,y,face))return -1;
  return i*100+key;
 }
 @SubscribeEvent(priority=EventPriority.LOWEST)
 public static void click(PlayerInteractEvent.RightClickBlock e){
  var pos=e.getPos();if(unit(pos)<0||!wall(pos)&&!slope(pos)||e.getHand()!=InteractionHand.MAIN_HAND||!e.getItemStack().isEmpty())return;
  var w=e.getLevel();var p=e.getEntity();if(w.dimension()!=Level.OVERWORLD||p.isSpectator()||!p.mayBuild()||!w.mayInteract(p,pos)||!w.mayInteract(p,Plant162.CTRL)||e.getUseBlock()==net.minecraftforge.eventbus.api.Event.Result.DENY)return;
  if(!w.hasChunkAt(Plant162.CTRL)||!(w.getBlockEntity(Plant162.CTRL) instanceof ConsoleBusBlockEntity b)||b.getFormState()!=ConsoleBusBlockEntity.State.FULL||!b.getPersistentData().getBoolean("Central149")||!b.getPersistentData().contains("TG161"))return;
  if(route(w,b,p,p.getEyePosition(),e.getHitVec(),!w.isClientSide)>=0){e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(w.isClientSide));}
 }
 private TcrKeys178(){}
}
