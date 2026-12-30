package com.cc_rc.crane;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="cc_rc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class CabAccess183 {
    private static final SimpleChannel LINK=NetworkRegistry.newSimpleChannel(
        ResourceLocation.parse("cc_rc:crane_board183"),()->"1","1"::equals,"1"::equals);
    private record Board(int side){}
    @SubscribeEvent public static void setup(FMLCommonSetupEvent e){
        LINK.registerMessage(0,Board.class,(m,b)->b.writeByte(m.side()),b->new Board(b.readUnsignedByte()),(m,c)->{
            var ctx=c.get();
            ctx.enqueueWork(()->board(ctx.getSender(),m.side()));
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static void ask(int id){LINK.sendToServer(new Board(id));}
    static boolean eligible(Player p){
        return p!=null&&p.level().dimension()==Level.OVERWORLD&&p.isAlive()&&!p.isSpectator()&&p.mayBuild()
            &&!p.isPassenger()&&!p.isVehicle()&&!p.isSleeping()&&!p.isShiftKeyDown()&&p.getMainHandItem().isEmpty()
            &&p.getX()>=-132&&p.getX()<=-14&&p.getZ()>=-422&&p.getZ()<=-379&&p.getY()>192&&p.getY()<241;
    }
    static boolean aimed(Player p,double bridgeX){
        var start=p.getEyePosition();var dir=p.getLookAngle();
        double t=CabAim183.hit(bridgeX,start.x,start.y,start.z,dir.x,dir.y,dir.z);
        if(t<0)return false;
        if(t<.05)return true;
        var end=start.add(dir.scale(t-.025));
        return p.level().clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }
    private static void board(ServerPlayer p,int id){
        if(id<0||id>1||!eligible(p))return;
        var level=p.serverLevel();var unit=CraneService.get(level).units[id];
        if(!unit.visible||!unit.near(p)||!aimed(p,unit.x)){
            p.displayClientMessage(Component.literal("请靠近并重新瞄准驾驶室"),true);return;
        }
        try{
            unit.drive.board(level,p,unit);
        }catch(IllegalArgumentException ex){
            p.displayClientMessage(Component.literal(ex.getMessage()),true);
        }
    }
    private CabAccess183(){}
}
