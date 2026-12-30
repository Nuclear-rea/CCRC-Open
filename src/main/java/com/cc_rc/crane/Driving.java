package com.cc_rc.crane;

import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static java.lang.Math.*;

@Mod.EventBusSubscriber(modid="cc_rc")
public final class Driving {
    private CabSeat cab;
    private int keys;
    private long inputAt=-100,actionAt=-100,lastAccepted=-100;
    private boolean powered;
    private long nextHorn,lastToggle=-100;
    static void toggle(ServerPlayer p,int seatId){
        if(p==null||!p.isAlive()||p.isSpectator()||!p.mayBuild()||p.level().dimension()!=Level.OVERWORLD||
           !(p.getVehicle() instanceof CabSeat seat)||seat.getId()!=seatId||seat.bridge()<0||seat.bridge()>1)return;
        var world=p.serverLevel();var service=CraneService.get(world);var u=service.units[seat.bridge()];
        if(!u.visible||u.drive.cab!=seat||seat.getFirstPassenger()!=p||!u.near(p)||world.getGameTime()-u.drive.lastToggle<5)return;
        u.drive.lastToggle=world.getGameTime();
        u.antiSway=!u.antiSway;u.changed=true;u.rest=0;
        service.setDirty();
        Assist186.send(p,seat,u);
    }
    boolean busy(){return cab!=null&&cab.isVehicle();}
    void board(ServerLevel w,ServerPlayer p,Hoist u){
        if(busy()||p.isPassenger())throw new IllegalArgumentException("驾驶室已占用或你正在骑乘，请先下车");
        u.control(p,w,false);u.stop();cab=CabSeat.board(w,p,u);keys=0;inputAt=-100;lastAccepted=-100;actionAt=-100;
        lastToggle=-100;Assist186.send(p,cab,u);
    }
    void release(Hoist u){if(cab!=null){var seat=cab;cab=null;keys=0;u.stop();u.release();seat.leave();}}
    static void input(ServerPlayer p,int bits){
        if(bits<0||bits>255||p==null||!(p.getVehicle() instanceof CabSeat seat)||!p.isAlive()||p.isSpectator()||!p.mayBuild()||p.level().dimension()!=Level.OVERWORLD)return;
        ServerLevel w=p.serverLevel();var u=CraneService.get(w).units[seat.bridge()];Driving d=u.drive;long t=w.getGameTime();
        if(d.cab!=seat||!u.visible||p.distanceToSqr(u.x-2.42,225,-413.87)>16||d.lastAccepted==t)return;
        d.lastAccepted=t;d.inputAt=t;
        if((bits&128)!=0){u.stop();d.keys=0;return;}
        d.keys=bits&63;
        if((bits&64)!=0&&t-d.actionAt>=8){
            d.actionAt=t;
            try{u.transfer(w,p,u.cargo==null);CraneService.get(w).setDirty();p.displayClientMessage(Component.literal(u.cargo==null?"已卸货":"已挂载  "+(u.cargo.mass()/1000)+" t"),true);}
            catch(IllegalArgumentException ex){p.sendSystemMessage(Component.literal(ex.getMessage()));}
        }
    }
    void before(ServerLevel w,Hoist u){
        if(cab==null)return;
        if(!cab.isAlive()||!(cab.getFirstPassenger() instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()||!p.mayBuild()||!u.visible||p.level()!=w){release(u);return;}
        if(w.getGameTime()-inputAt>7)keys=0;
        int a=(keys&1)-((keys>>1)&1),b=((keys>>2)&1)-((keys>>3)&1),c=((keys>>4)&1)-((keys>>5)&1);
        if(a==0&&b==0&&c==0){if(u.dx!=u.x||u.dz!=u.z||u.dl!=u.length)u.stop();}
        else if(!u.blocked||c>0||w.getGameTime()%10==0){
            double xx=max(u.id==0?-117.5:-55.5,min(u.id==0?-93.5:-20.5,u.x+b*1.25));
            double zz=max(-413,min(-388,u.z+a*1.0));
            u.go(xx,max(207.3,min(225.9,Hoist.TOP-u.length+c*.8)),zz);
        }
        if(w.getGameTime()%4==0)Assist186.send(p,cab,u);
    }
    void after(ServerLevel w,Hoist u){
        if(cab!=null)cab.follow(u);
        boolean running=u.visible&&abs(u.vx)+abs(u.vz)+abs(u.vl)>.001;
        if(running!=powered){CraneAudio.play(w,new Vec3(u.x,226,u.z),running?"engage":"brake",1.55f);powered=running;}
        if(running&&w.getGameTime()>=nextHorn&&(abs(u.vx)>.03||u.cargo!=null)){
            CraneAudio.play(w,new Vec3(u.x,225,-413.5),"horn",.68f);nextHorn=w.getGameTime()+200;
        }
    }
    static boolean riding(Player p,Vec3 hook,int kind){
        if(kind==0||p.isPassenger()||p.isSpectator()||!p.isAlive()||p.getDeltaMovement().y>.08||p.getAbilities().flying)return false;
        double x=kind==2?.66:kind==1?3.42:2.09,z=kind==2?.66:kind==1?2.09:3.42;
        double offset=p.getY()-(hook.y-1.90);
        return offset>=-.34&&offset<=.23&&abs(p.getX()-hook.x)<=x&&abs(p.getZ()-hook.z)<=z;
    }
    static void carry(Player p,Vec3 delta,double surface){
        p.setPos(p.getX()+delta.x,surface,p.getZ()+delta.z);p.setOnGround(true);p.fallDistance=0;
        if(p.getDeltaMovement().y<0)p.setDeltaMovement(p.getDeltaMovement().multiply(1,0,1));
    }
}
