package com.cc_rc.crane;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.cc_rc.crane.CraneNet.Frame;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.phys.Vec3;

@Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT)
public final class CraneClient {
    static final Frame[] current=new Frame[2],previous=new Frame[2];
    static final long[] received=new long[2];
    private static final com.cc_rc.command.RotorStand.Anchor[] rotors=new com.cc_rc.command.RotorStand.Anchor[2];
    private static final com.cc_rc.client.RotorDisplay rotorRenderer=new com.cc_rc.client.RotorDisplay();
    static void receive(Frame f){
        var w=Minecraft.getInstance().level;if(w==null||f.id()>1)return;
        int i=f.id();var a=current[i];previous[i]=a;current[i]=f;received[i]=w.getGameTime();
        MotorSound.sample(a,f);
        var p=Minecraft.getInstance().player;
        if(p!=null&&a!=null&&f.show()&&a.load()==f.load()&&f.load()!=0){
            var origin=new Vec3(a.hx(),a.hy(),a.hz());var shift=new Vec3(f.hx(),f.hy(),f.hz()).subtract(origin);
            if(shift.lengthSqr()<1&&Driving.riding(p,origin,f.load()))Driving.carry(p,shift,f.hy()-1.90);
        }
    }
    private static int prior=-1,pulses;
    private static boolean key(long window,int key){return GLFW.glfwGetKey(window,key)==GLFW.GLFW_PRESS;}
    @SubscribeEvent public static void controls(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||!(p.getVehicle() instanceof CabSeat)){prior=-1;return;}
        var o=mc.options;long win=mc.getWindow().getWindow();int bits=0;
        if(mc.screen==null&&mc.isWindowActive()){
            bits=(o.keyUp.isDown()?1:0)|(o.keyDown.isDown()?2:0)|(o.keyLeft.isDown()?4:0)|(o.keyRight.isDown()?8:0)
                |(key(win,GLFW.GLFW_KEY_R)?16:0)|(key(win,GLFW.GLFW_KEY_F)?32:0)|(key(win,GLFW.GLFW_KEY_G)?64:0)|(key(win,GLFW.GLFW_KEY_X)?128:0);
        }
        if(bits!=prior||++pulses>=3){CraneNet.NET.sendToServer((Integer)(prior>=0&&(prior&64)!=0?bits&~64:bits));pulses=0;prior=bits;}
    }
    @SubscribeEvent public static void clear(LevelEvent.Unload e){if(e.getLevel() instanceof ClientLevel)for(int i=0;i<2;i++)previous[i]=current[i]=null;}
    @SubscribeEvent public static void draw(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();var w=mc.level;if(w==null||w.dimension()!=Level.OVERWORLD)return;
        var eye=e.getCamera().getPosition();var pose=e.getPoseStack();var buf=mc.renderBuffers().bufferSource();
        for(int i=0;i<2;i++){
            Frame f=current[i],a=previous[i];if(f==null||!f.show()||w.getGameTime()-received[i]>60||eye.distanceToSqr(f.x(),220,Hoist.Z)>145*145)continue;
            if(!e.getFrustum().isVisible(new AABB(f.x()-9,205,-419,f.x()+9,232,-382)))continue;
            if(a==null||!a.show())a=f;
            double t=Math.min(1,Math.max(0,(w.getGameTime()-received[i]+e.getPartialTick())*.5));
            double x=a.x()+(f.x()-a.x())*t,z=a.z()+(f.z()-a.z())*t;
            double hx=a.hx()+(f.hx()-a.hx())*t,hy=a.hy()+(f.hy()-a.hy())*t,hz=a.hz()+(f.hz()-a.hz())*t;
            pose.pushPose();pose.translate(x-eye.x,226-eye.y,Hoist.Z-eye.z);pose.mulPose(Axis.YP.rotationDegrees(-90));
            CraneModel.draw(pose,buf,34,z-Hoist.Z,hz-Hoist.Z,hy-226,x-hx,-x,f.length(),f.load());pose.popPose();
            if(f.load()!=0){
                int cargoLight=CraneModel.light(hx,hy-(f.load()==2?2.4:5.0),hz);
                pose.pushPose();pose.translate(hx-eye.x,hy-eye.y,hz-eye.z);
                if(f.load()==2){
                    var state=Block.stateById(f.state());pose.translate(0,-2.40,0);
                    if(state.getRenderShape()==net.minecraft.world.level.block.RenderShape.MODEL){pose.translate(-.5,-.5,-.5);mc.getBlockRenderer().renderSingleBlock(state,pose,buf,cargoLight,OverlayTexture.NO_OVERLAY);}
                    else mc.getItemRenderer().renderStatic(new ItemStack(state.getBlock()),ItemDisplayContext.NONE,cargoLight,OverlayTexture.NO_OVERLAY,pose,buf,w,0);
                }else{
                    pose.translate(-.5,-6.49,-.5);
                    if(rotors[i]==null||rotors[i].getBlockState()!=Block.stateById(f.state()))rotors[i]=new com.cc_rc.command.RotorStand.Anchor(net.minecraft.core.BlockPos.ZERO,Block.stateById(f.state()));
                    rotorRenderer.render(rotors[i],e.getPartialTick(),pose,buf,cargoLight,OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
            }
            buf.endBatch();
        }
    }
}
