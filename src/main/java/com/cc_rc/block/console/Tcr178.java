package com.cc_rc.block.console;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** A second view of the existing turbine instruments. No separate simulation, control or network path. */
@Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT)
public final class Tcr178 {
 private static final AABB ROOM=new AABB(-84,225.4,-408.45,-65,228.04,-406.95);
 private static final BlockPos[] WALL={new BlockPos(-69,226,-407),new BlockPos(-80,226,-407)};
 private static final BlockPos[] DESK={new BlockPos(-69,225,-408),new BlockPos(-80,225,-408)};
 private static final BlockPos[] LIGHT={new BlockPos(-69,227,-408),new BlockPos(-80,227,-408)};
 private static final AABB[] BAY={new AABB(-73,225.4,-408.45,-65,228.04,-406.95),new AABB(-84,225.4,-408.45,-76,228.04,-406.95)};
 private static final ResourceLocation BOARD=ResourceLocation.parse("cc_rc:controller_block"),SLOPE=ResourceLocation.parse("cc_rc:desk_cabinet_slope");
 private static final String[] STATUS={"主汽供应","冲转投入","同期表投入","自动同期","发电机并网","旁路投入","自动旁路","直连模式","汽机跳闸","运行闭锁"};
 private static final String[] FLAGS={"noSteam","roll","scope","auto","online","bypassOn","reg","direct","trip","blocked"};
 private static final String[] ID={"B","A"};
 // Reuse the exact two existing phone models, keeping access local to this client-side view.
 private static final MethodHandle PHONE=phone();
 private static MethodHandle phone(){
  try{return MethodHandles.privateLookupIn(ChiefMeters167.class,MethodHandles.lookup()).findVirtual(ChiefMeters167.class,"phone",MethodType.methodType(void.class,int.class));}
  catch(ReflectiveOperationException ex){throw new IllegalStateException("ChiefMeters167.phone",ex);}
 }
 private static void placePhone(ChiefMeters167 meters,int n,double x){
  var m=meters.m;m.pushPose();try{m.translate(x-ChiefKeys167.phoneX(n),-.72,0);PHONE.invokeExact(meters,n);}
  catch(Throwable ex){throw new IllegalStateException("TCR phone",ex);}finally{m.popPose();}
 }
 private static void instruments(TurbineView161 v){
  var m=v.m;var d=v.d;
  v.tag("机组 "+v.id+"  /  运行条件",10.3,30,19.6,2.48);
  for(int i=0;i<STATUS.length;i++){
   double y=27.1-i*2.76;boolean on=d.getBoolean(FLAGS[i]);if(i==0)on=!on;
   v.tag(STATUS[i],8.26,y,14.9,2.03);
   v.lamp(17.04,y,2,i<8?on:!on);v.lamp(19.22,y,0,i<8?!on:on);
  }
  v.tag("发电机 "+v.id+"  /  负荷 MW",32.38,30,20.35,2.48);
  v.digital(v.pad(d.getInt("mw"),4),32.38,25.36,19.7,5.68);
  m.pushPose();m.translate(17.42,.72,0);m.scale(.635f,.945f,.88f);v.scope();m.popPose();
  m.pushPose();m.translate(38,10.0,0);m.scale(1.36f,1.36f,1);v.dial(0,0,true,d.getInt("rpm"),3600);m.popPose();
  v.tag("机组转速",38,3.83,8.4,1.95);
  v.digital(v.pad(d.getInt("rpm"),4),26.78,18.72,10.38,4.42);
  v.digital(Deaerator160.decimal(Draw149.value(v.b,v.p+"VIB",0))+" μm",37.72,18.72,10.38,4.42);
  v.tag("主阀  /  旁路 %",51.1,30,14.3,2.48);v.twin(51.1,16.85,true);
  v.tag("流量  /  压力",66.44,30,14.3,2.48);v.twin(66.44,16.85,false);
  v.tag("蒸汽调节",51.1,3.35,13.76,2.05);v.tag("%   /   kPa",66.44,3.35,13.76,2.05);
  v.tag("主汽压力记录",84.95,30,19.8,2.48);
  m.pushPose();m.translate(84.95,15.86,0);m.scale(1.23f,1.25f,1);m.translate(-78.56,-10.93,0);Recorder161.draw(v);m.popPose();
  v.tag("压力  kPa",84.95,3.35,17.84,2.05);
 }
 private static void annunciator(TurbineView161 v){
  v.tag("TCR    /    汽轮机 "+v.id+"    /    告警",112,29.84,30.5,2.85);
  var m=v.m;m.pushPose();m.translate(112,16,.068);m.scale(.686f,.686f,.8f);AlarmPanel151.turbine(v.b,m,v.src,v.id);m.popPose();
 }
 @SubscribeEvent public static void render(RenderLevelStageEvent e){
  if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
  var eye=e.getCamera().getPosition();if(eye.z>=-406.9||eye.distanceToSqr(-75,226.6,-407.5)>18*18||!e.getFrustum().isVisible(ROOM))return;
  var mc=Minecraft.getInstance();var level=mc.level;
  if(level==null||level.dimension()!=Level.OVERWORLD||!level.hasChunkAt(Plant162.CTRL)||!(level.getBlockEntity(Plant162.CTRL) instanceof ConsoleBusBlockEntity bus)||!bus.getPersistentData().contains("TG161"))return;
  var m=e.getPoseStack();var batch=PanelBatch163.open(mc.renderBuffers().bufferSource(),bus);
  try{
   Draw149.sample(bus);
   for(int i=0;i<ID.length;i++){
    if(!e.getFrustum().isVisible(BAY[i])||!level.hasChunkAt(WALL[i]))continue;
    batch.far=eye.distanceToSqr(WALL[i].getX()+.5,226.5,-407)>100;batch.light=LevelRenderer.getLightColor(level,LIGHT[i]);
    var v=new TurbineView161(bus,m,batch,ID[i]);
    for(int j=0;j<2;j++){
     boolean wall=j==0;
     if(!(wall?BOARD:SLOPE).equals(ForgeRegistries.BLOCKS.getKey(level.getBlockState(wall?WALL[i]:DESK[i]).getBlock())))continue;
     m.pushPose();try{
       m.translate((i==0?-65:-76)-eye.x,(wall?226:225.97671356)-eye.y,(wall?-407.01:-407)-eye.z);
      m.mulPose(Axis.YP.rotationDegrees(180));if(!wall)m.mulPose(Axis.XP.rotationDegrees(-67.5f));m.scale(.0625f,.0625f,.0625f);
       if(wall){instruments(v);annunciator(v);}else{
        placePhone(new ChiefMeters167(bus,m,batch),i,112);
        m.translate(1.8,-.28,.04);m.scale(1.05f,.727f,.89f);v.controls();
       }
     }finally{m.popPose();}
    }
   }
  }finally{batch.close();}
 }
}
