package com.cc_rc.block.console;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.lytharalab.gfbs.main.api.*;
import org.lytharalab.gfbs.main.content.acomplex.lamp.*;
import org.lytharalab.gfbs.main.simulation.render.len.LenTemporalProgram;
@Mod.EventBusSubscriber(modid="cc_rc") public final class Lights167 {
 static final List<BlockPos> bank=new ArrayList<>();
 static {for(int x=-63;x<=-30;x++)bank.add(new BlockPos(x,221,-448));for(int x=-48;x<=-31;x++)bank.add(new BlockPos(x,221,-443));for(int z=-447;z<=-443;z++)bank.add(new BlockPos(-30,221,z));for(int z=-446;z<=-430;z++)bank.add(new BlockPos(-73,221,z));for(int x=-73;x<=-61;x++)bank.add(new BlockPos(x,221,-429));for(int z=-431;z<=-430;z++)bank.add(new BlockPos(-61,221,z));}
 static final Map<ServerLevel,Boolean> pending=new WeakHashMap<>();
 @SubscribeEvent public static void change(LampGridEvent e){if(e.level().dimension()==Level.OVERWORLD)pending.put(e.level(),true);}
 @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e){
  if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel w)||w.dimension()!=Level.OVERWORLD)return;
  long now=w.getGameTime();boolean pulse=pending.remove(w)!=null;
  if(!pulse&&now%2!=0||!w.hasChunkAt(Plant162.CTRL)||!(w.getBlockEntity(Plant162.CTRL) instanceof ConsoleBusBlockEntity b)||!b.getPersistentData().getBoolean("Central149"))return;
  var root=b.getPersistentData();var g=LampServerAPI.getGrid(w);boolean power=g.powered()&&root.getCompound("TG161").getBoolean("lightingLive");
  if(!root.getCompound("TG161").contains("lightingLive"))power=g.powered();
  if(!root.contains("Strip167"))root.put("Strip167",new CompoundTag());var memo=root.getCompound("Strip167");
  boolean flash=g.flashTicks()>0;
  if(!pulse&&!flash&&now%20!=0&&memo.contains("power")&&memo.getBoolean("power")==power&&!memo.getBoolean("flash"))return;
  LenTemporalProgram program=null;
  if(flash){var tag=new CompoundTag();LampServerController.appendActiveFlash(w,tag);var f=tag.getCompound("activeFlash");if(!f.isEmpty())program=LenTemporalProgram.flash(f.getLong("serverGameTime"),f.getInt("duration"),f.getDouble("frequency"),f.getBoolean("finalState"),f.getLong("seed"));}
  boolean dirty=!memo.contains("power")||memo.getBoolean("power")!=power||memo.getBoolean("flash")!=flash;
  memo.putBoolean("power",power);memo.putBoolean("flash",flash);
  for(BlockPos p:bank){if(!w.hasChunkAt(p))continue;var s=w.getBlockState(p);var id=ForgeRegistries.BLOCKS.getKey(s.getBlock());if(id==null||!id.getNamespace().equals("cc_rc")||!(id.getPath().equals("panel_strip")||id.getPath().equals("angle_strip")))continue;
   boolean lit=s.getValue(BlockStateProperties.LIT);String k=String.valueOf(p.asLong());boolean want=program==null?power:LampFlashTiming.isLit(p.asLong(),program,now);
   want=Manager178.allow(root,p,want);
   if(!want&&lit){memo.putBoolean(k,true);dirty=true;w.setBlock(p,s.setValue(BlockStateProperties.LIT,false),2);}
   if(want&&memo.getBoolean(k)){if(!lit)w.setBlock(p,s.setValue(BlockStateProperties.LIT,true),2);memo.remove(k);dirty=true;}
  }
  var bridge=root.getCompound("CCRCBridge147");boolean want=program==null?power:LampFlashTiming.isLit(Plant162.CTRL.asLong(),program,now);
  want=Manager178.allow(root,Plant162.CTRL,want);
  if(!want&&!bridge.getBoolean("Dark")){memo.putBoolean("bridge",true);bridge.putBoolean("Dark",true);dirty=true;}
  if(want&&memo.getBoolean("bridge")){bridge.putBoolean("Dark",false);memo.remove("bridge");dirty=true;}
  // Dark controls the diffuser texture. Refresh the linked cell block light too.
  if(dirty || pulse || now%100==0)Join148.refresh(w,b);
  if(dirty){b.setChanged();w.sendBlockUpdated(Plant162.CTRL,b.getBlockState(),b.getBlockState(),2);}
 }
}
