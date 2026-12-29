package com.cc_rc.block.console;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.cc_rc.block.console.Manager178.*;

@Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT)
public final class Manager178View extends PumpView160 {
 private static final AABB BOUNDS=new AABB(-59,216.52,-430,-55,217.32,-426);
 private static final BlockPos[] PANELS={new BlockPos(-59,216,-427),new BlockPos(-59,216,-429),new BlockPos(-57,216,-430)};
 private static final String[] TITLE={"反应堆控制系统","主控室照明","随机故障演练"};
 private static final int RIM=0x9d8b65, DARK=0x0d0e13, IVORY=0xe6d6ac;
 private Manager178View(PoseStack m,MultiBufferSource src){super(m,src);}
 private void label(String s,double x,double y,double z,double h,double width){Draw149.text(m,src,s,x,y,z,h,width,CREAM);}
 private void base(int i){
  slab(0,0,20.55,13.7,.015,.083,RIM);slab(0,0,20.22,13.38,.084,.144,DARK);
  slab(0,4.35,20.2,.11,.15,.18,RIM);slab(1.48,-1.02,.08,9.3,.15,.17,RIM);
  for(int x=-1;x<=1;x+=2)for(int y=-1;y<=1;y+=2){dot(9.55*x,6.1*y,.15,.18,RIM);line(9.55*x-.12,6.1*y-.05,9.55*x+.12,6.1*y+.05,.06,.24,DARK);}
  for(int j=0;j<12;j++){double a=Math.PI*j/24,b=Math.PI*(j+1)/24;line(-6.7+3.1*Math.sin(a),1.25-3.1*Math.cos(a),-6.7+3.1*Math.sin(b),1.25-3.1*Math.cos(b),.14,.22,IVORY);}
  discAt(-6.7,1.25,.18,1.15,.42,RIM);discAt(-6.7,1.25,.61,.92,.19,0x211e1a);
  if(i==0){slab(5.58,-.86,5.25,9.42,.16,.29,0x823226);slab(5.58,-1.85,4.74,5.13,.30,.48,INK);}
  else for(int j=0;j<2;j++){double y=j==0?1.6:-3;discAt(4,y,.16,1.54,.21,RIM);discAt(4,y,.38,1.32,.16,IVORY);}
 }
 private void discAt(double x,double y,double z,double r,double h,int c){Draw149.disc(m,src,x,y,z,r,h,c);}
 private void draw(int i,CompoundTag d,long now){
  BASE[i].draw(m,src);boolean on=d.getBoolean(LEVER[i]);int fault=d.getInt("fault");boolean active=i==2&&fault>0&&fault<DRILLS.length;
  label(active?"演练 · "+DRILLS[fault]:TITLE[i],0,5.52,.23,1.13,16.9);
  label(i==1?"停止":"闭锁",-7.22,-4.88,.23,1.02,4.1);label(i==1?"顺序":"允许",-2.27,-4.88,.23,1.02,4.1);
  m.pushPose();m.translate(-6.7,1.25,.8);m.mulPose(Axis.ZP.rotationDegrees(on?-76:0));slab(1.14,0,3.8,1.18,0,.62,0x842016);slab(1.14,0,3.82,1.03,.63,.94,0xce3723);m.popPose();
  m.pushPose();m.translate(-.25,.14,.12);lamp(0,1.72,0,!on||active&&now%12<6);lamp(0,-1.74,2,on);m.popPose();
  String key=d.getString("key");boolean tap=now-d.getLong("last")<5;
  if(i==0){boolean show=d.getBoolean("cover");slab(5.58,-1.85,4.10,4.4,.49,.79,0xd4be99);Draw149.text(m,src,"重置",5.58,-1.85,.82,1,3.8,INK);
   m.pushPose();m.translate(5.58,1.24,.88);if(show)m.mulPose(Axis.XP.rotationDegrees(-106));slab(0,-3.04,4.86,6.15,0,.48,0x9c2c19);label("保护盖",0,-3.04,.5,.9,4.3);m.popPose();label(show?"合盖":"系统重置",5.58,2.52,.64,.91,5.15);
  }else for(int j=0;j<2;j++){double y=j==0?1.6:-3;String k=i==1?(j==0?"on":"off"):(j==0?"inject":"release");
   discAt(4,y,.55,1.09,tap&&key.equals(k)?.08:.49,j==0?0x554b3b:0xb82619);label(i==1?(j==0?"顺开":"顺关"):(j==0?"触发":"解除"),7.58,y,.25,1.05,3.54);
  }
 }
 private static final PanelMesh164.Cache[] BASE=new PanelMesh164.Cache[3];
 static {for(int i=0;i<3;i++){int index=i;BASE[i]=new PanelMesh164.Cache((pose,buffer)->new Manager178View(pose,buffer).base(index));}}
 @SubscribeEvent public static void render(RenderLevelStageEvent e){
  if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
  var eye=e.getCamera().getPosition();if(eye.distanceToSqr(-57,217,-428)>16*16||!e.getFrustum().isVisible(BOUNDS))return;
  var mc=Minecraft.getInstance();var w=mc.level;if(w==null||w.dimension()!=Level.OVERWORLD||!w.hasChunkAt(Plant162.CTRL)||!(w.getBlockEntity(Plant162.CTRL) instanceof ConsoleBusBlockEntity b)||!b.getPersistentData().getBoolean("Central149"))return;
  var d=Manager178.read(b.getPersistentData());var m=e.getPoseStack();var batch=PanelBatch163.open(mc.renderBuffers().bufferSource(),b);
  try{var view=new Manager178View(m,batch);for(int i=0;i<3;i++){
   if(!Manager178.desk(w,PANELS[i]))continue;batch.light=LevelRenderer.getLightColor(w,PANELS[i].above());m.pushPose();try{
    m.translate(X[i]-eye.x,Y-eye.y,Z[i]-eye.z);if(i<2)m.mulPose(Axis.YP.rotationDegrees(90));m.mulPose(Axis.XP.rotationDegrees(-67.5f));m.scale(.0625f,.0625f,.0625f);view.draw(i,d,w.getGameTime());
   }finally{m.popPose();}
  }}finally{batch.close();}
 }
}
