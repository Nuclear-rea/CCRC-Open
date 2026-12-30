package com.cc_rc.crane;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="cc_rc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class Assist186 {
    public static final int VERSION=186;
    private static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(
        ResourceLocation.parse("cc_rc:sway186"),()->"1","1"::equals,"1"::equals);
    record Toggle(int seat){}
    record Status(int seat,int unit,boolean enabled,boolean blocked,float mass,float offset,float x,float y,float z){}
    @SubscribeEvent public static void init(FMLCommonSetupEvent event){
        NET.registerMessage(0,Toggle.class,(m,b)->b.writeVarInt(m.seat),b->new Toggle(b.readVarInt()),(m,c)->{
            var ctx=c.get();ctx.enqueueWork(()->Driving.toggle(ctx.getSender(),m.seat));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        NET.registerMessage(1,Status.class,(m,b)->{
            b.writeVarInt(m.seat);b.writeByte(m.unit);b.writeBoolean(m.enabled);b.writeBoolean(m.blocked);
            b.writeFloat(m.mass);b.writeFloat(m.offset);b.writeFloat(m.x);b.writeFloat(m.y);b.writeFloat(m.z);
        },b->new Status(b.readVarInt(),b.readUnsignedByte(),b.readBoolean(),b.readBoolean(),b.readFloat(),
                b.readFloat(),b.readFloat(),b.readFloat(),b.readFloat()),(m,c)->{
            var ctx=c.get();ctx.enqueueWork(()->CabGuide183.receive(m));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static void ask(int seat){NET.sendToServer(new Toggle(seat));}
    static void send(ServerPlayer p,CabSeat seat,Hoist u){
        NET.send(PacketDistributor.PLAYER.with(()->p),new Status(seat.getId(),u.id,u.antiSway,u.blocked,
          u.cargo==null?0:(float)(u.cargo.mass()/1000),(float)Math.hypot(u.x-u.hook.x,u.z-u.hook.z),
          (float)u.hook.x,(float)u.hook.y,(float)u.hook.z));
    }
}
