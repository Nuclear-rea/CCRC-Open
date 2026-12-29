package com.cc_rc.block.console;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.lytharalab.gfbs.main.api.LampServerAPI;
import org.lytharalab.gfbs.main.simulation.audio.bus.GFBsBus;

/** Panel134B manager's existing L-shaped desk. No extra block entities or chunk tickets. */
@Mod.EventBusSubscriber(modid="cc_rc")
public final class Manager178 {
 static final String TAG="Manager178";
 static final double Y=216.5625+Math.tan(Math.PI/8)*.5, COS=Math.cos(Math.PI/8), SIN=Math.sin(Math.PI/8);
 static final double[] X={-58.5,-58.5,-56.45}, Z={-426.78,-428.19,-429.5};
 static final String[] LEVER={"enable","sequence","permit"};
 static final String[] DRILLS={"","给水不足","外网失电","热井低液位","汽轮机跳闸"};
 static final String[] CUES={"","alarm_no_water","mechanical_grid_alarm","alarm_hotwell_dry","unit36_trip"};
 static final String CHANNEL="ccrc_manager_drill178";
 static final Vec3 ORIGIN=new Vec3(-61.5,218,-434);
 static final ResourceLocation DESK=ResourceLocation.parse("cc_rc:desk_cabinet_slope");
 static final Map<BlockPos,Integer> ORDER=new HashMap<>();
 static {int i=0;for(BlockPos p:Lights167.bank)ORDER.put(p,i++);ORDER.put(Plant162.CTRL,i);}
 static final int SIZE=ORDER.size();
 static boolean desk(Level w,BlockPos p){return w.hasChunkAt(p)&&DESK.equals(ForgeRegistries.BLOCKS.getKey(w.getBlockState(p).getBlock()));}
 static CompoundTag read(CompoundTag root){return root.getCompound("Desk149").getCompound(TAG);}
 public static boolean allow(CompoundTag root,BlockPos p,boolean want){
  if(!want)return false;var desk=root.getCompound("Desk149");if(!desk.contains(TAG))return true;
  var state=desk.getCompound(TAG);if(!state.contains("count"))return true;
  Integer i=ORDER.get(p);return i==null||i<state.getInt("count");
 }
 public static Vec3 aim(String key){
  int i=switch(key){case "enable","cover","reset"->0;case "sequence","on","off"->1;case "permit","inject","release"->2;default->throw new IllegalArgumentException(key);};
  double u=(key.equals(LEVER[i])?-4:i==0?5.5:4)/16.,v=(key.equals(LEVER[i])?-.5:key.equals("reset")?-1.9:key.equals("cover")?2.3:key.equals("on")||key.equals("inject")?1.6:-3)/16.;
  return new Vec3(X[i]+(i<2?-v*COS:u),Y+v*SIN,Z[i]+(i<2?-u:-v*COS));
 }
 public static String hit(Vec3 eye,Vec3 dir,CompoundTag state){
  for(int i=0;i<3;i++){
   double dz=i<2?eye.x-X[i]:eye.z-Z[i],vz=i<2?dir.x:dir.z,den=dir.y*COS+vz*SIN;
   if(den>=-.00001)continue;double t=-((eye.y-Y)*COS+dz*SIN)/den;if(t<0||t>6)continue;
   double u=(i<2?Z[i]-eye.z-dir.z*t:eye.x+dir.x*t-X[i])*16,v=-(dz+vz*t)*16/COS;
   if(v< -5.8||v>4.7)continue;
   if(u>=-9&&u<=1.55)return LEVER[i];
   if(u<1.8||u>9.7)continue;
   if(i==0)return !state.getBoolean("cover")||v>1.3?"cover":"reset";
   return i==1?(v>-.7?"on":"off"):(v>-.7?"inject":"release");
  }return null;
 }
 @SubscribeEvent public static void click(PlayerInteractEvent.RightClickBlock e){
  var pos=e.getPos();if(pos.getY()!=216||!(pos.getX()==-59&&pos.getZ()>=-429&&pos.getZ()<=-427||pos.getZ()==-430&&pos.getX()>=-58&&pos.getX()<=-56))return;
  var w=e.getLevel();var p=e.getEntity();if(w.dimension()!=Level.OVERWORLD||p.isSpectator()||e.getHand()!=InteractionHand.MAIN_HAND||!e.getItemStack().isEmpty()||!desk(w,pos)||!w.hasChunkAt(Plant162.CTRL)||!(w.getBlockEntity(Plant162.CTRL) instanceof ConsoleBusBlockEntity b)||!b.getPersistentData().getBoolean("Central149")||!w.mayInteract(p,pos)||!w.mayInteract(p,Plant162.CTRL))return;
  Vec3 eye=p.getEyePosition(),ray=e.getHitVec().getLocation().subtract(eye);if(ray.lengthSqr()>36||ray.lengthSqr()<.001)return;
  String k=hit(eye,ray.normalize(),read(b.getPersistentData()));if(k==null)return;
  if(!w.isClientSide)act(b,p,k);e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(w.isClientSide));
 }
 static void tell(Player p,String msg){p.displayClientMessage(Component.literal(msg),true);}
 static void endDrill(ServerLevel w,CompoundTag d){if(d.getInt("fault")!=0)GFBsBus.stop(CHANNEL,w.players());d.remove("fault");d.remove("expires");}
 public static void act(ConsoleBusBlockEntity b,Player p,String k){
  if(!(b.getLevel() instanceof ServerLevel w)||b.getFormState()!=ConsoleBusBlockEntity.State.FULL)return;
  var root=b.getPersistentData();if(!root.contains("Desk149"))return;var desk=root.getCompound("Desk149");
  if(!desk.contains(TAG))desk.put(TAG,new CompoundTag());var d=desk.getCompound(TAG);long now=w.getGameTime();String info;
  if(k.equals(d.getString("key"))&&now>=d.getLong("last")&&now-d.getLong("last")<4)return;
  switch(k){
   case "enable"->{boolean on=!d.getBoolean(k);d.putBoolean(k,on);d.remove("cover");info=on?"系统重置已允许":"系统重置已闭锁";}
   case "cover"->{if(!d.getBoolean("enable")){tell(p,"先将系统重置切到允许");return;}boolean open=!d.getBoolean(k);d.putBoolean(k,open);d.putLong("flip",now);info=open?"保护盖已开，按下重置按钮执行复位":"保护盖已关闭";}
   case "reset"->{if(!d.getBoolean("enable")||!d.getBoolean("cover")||now-d.getLong("flip")<4){tell(p,"请解锁并打开保护盖，稍后再按重置");return;}
    Desk149.act(b,"RESET");d.remove("cover");d.remove("enable");info="已发送主控复位，系统重置已闭锁";}
   case "sequence"->{boolean on=!d.getBoolean(k);d.putBoolean(k,on);if(!on)d.remove("direction");info=on?"顺序照明已允许":"照明顺序已停止";}
   case "on","off"->{if(!d.getBoolean("sequence")){tell(p,"先将照明选择开关切到顺序");return;}
    boolean on=k.equals("on");if(!d.contains("count"))d.putInt("count",on?0:SIZE);d.putInt("direction",on?1:-1);info=on?"主控灯组顺开，受照明电源控制":"主控灯组顺关";}
   case "permit"->{boolean on=!d.getBoolean(k);d.putBoolean(k,on);if(!on)endDrill(w,d);info=on?"故障演练已允许":"故障演练已闭锁";}
   case "inject"->{if(!d.getBoolean("permit")){tell(p,"先将演练开关切到允许");return;}if(d.getInt("fault")!=0){tell(p,"已有演练在进行，请先解除");return;}
    int n=1+w.random.nextInt(DRILLS.length-1);d.putInt("fault",n);d.putLong("expires",now+600);info="演练 · "+DRILLS[n]+"，30 秒后自动解除";
    for(var player:w.players())if(player.position().distanceToSqr(ORIGIN)<48*48){tell(player,info);GFBsBus.play("Broadcast",CHANNEL,ResourceLocation.parse("cc_rc:"+CUES[n]),.55f,1,1,false,ORIGIN,false,80,16,48,List.of(player));}}
   case "release"->{endDrill(w,d);info="演练已解除";}
   default->{return;}
  }
  d.putString("key",k);d.putLong("last",now);tell(p,info);Clicks164.play(w,p.blockPosition(),k.equals("cover")?0:2);ShiftLog169.write(b,p,"值班经理室 "+info);Turbine161.sync(b);
 }
 @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e){
  if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel w)||w.dimension()!=Level.OVERWORLD||(w.getGameTime()&1)!=0||!w.hasChunkAt(Plant162.CTRL)||!(w.getBlockEntity(Plant162.CTRL) instanceof ConsoleBusBlockEntity b))return;
  var root=b.getPersistentData();var desk=root.getCompound("Desk149");if(!desk.contains(TAG))return;var d=desk.getCompound(TAG);
  if(d.getInt("fault")!=0&&w.getGameTime()>=d.getLong("expires")){endDrill(w,d);Turbine161.sync(b);}
  int dir=d.getInt("direction");if(dir==0||!d.getBoolean("sequence"))return;
  int count=Math.max(0,Math.min(SIZE,d.getInt("count"))),i=dir>0?count:count-1;
  if(i>=0&&i<SIZE){boolean on=dir>0;BlockPos pos=i==SIZE-1?Plant162.CTRL:Lights167.bank.get(i);
   if(!w.hasChunkAt(pos))return;
   var memo=root.getCompound("Strip167");var tg=root.getCompound("TG161");var grid=LampServerAPI.getGrid(w);
   if(grid.flashTicks()>0)return;
   boolean powered=grid.powered()&&(!tg.contains("lightingLive")||tg.getBoolean("lightingLive"));
   if(on&&!powered)return;
   if(i==SIZE-1){root.getCompound("CCRCBridge147").putBoolean("Dark",!on);memo.remove("bridge");Join148.refresh(w,b);Turbine161.sync(b);}
   else{var s=w.getBlockState(pos);var id=ForgeRegistries.BLOCKS.getKey(s.getBlock());if(id!=null&&id.getNamespace().equals("cc_rc")&&(id.getPath().equals("panel_strip")||id.getPath().equals("angle_strip"))&&s.hasProperty(BlockStateProperties.LIT)){
    if(s.getValue(BlockStateProperties.LIT)!=on)w.setBlock(pos,s.setValue(BlockStateProperties.LIT,on),2);
    memo.remove(String.valueOf(pos.asLong()));}}
   count+=on?1:-1;d.putInt("count",count);b.setChanged();
  }
  if(dir>0?count>=SIZE:count<=0){d.remove("direction");Turbine161.sync(b);}
 }
}
