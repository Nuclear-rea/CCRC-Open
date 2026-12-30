package com.cc_rc.crane;

import java.util.*;
import com.erchien.modelloader.api.*;
import com.erchien.modelloader.client.render.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Replace the visible running surface without disturbing the live Create shafts or their block entities. */
@Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT)
public final class RailSkin184 {
    private static final Map<String,ModelHandle> handles=new HashMap<>();
    private static final Map<String,ModelInstance> instances=new HashMap<>();
    private static final Set<String> failed=new HashSet<>();
    private static final String[] tracks={"","run186_1","run186_2","","run186_4","","run186_6"};
    private static final String STATIC="run186_6";
    private record Piece(int x,int z,int len,boolean stop,boolean turn,AABB box,BlockPos probe){}
    private static final List<Piece> pieces=new ArrayList<>();
    static {
        for(int z:new int[]{Runway184.NORTH,Runway184.SOUTH}){
            add(-122,-88,z,new int[]{6,6,6,6,6,4});
            add(-61,-17,z,new int[]{6,6,6,6,6,6,6,2});
        }
    }
    private static void add(int start,int end,int z,int[] spans){
        int x=start;
        for(int len:spans){
            pieces.add(new Piece(x,z,len,false,z==Runway184.SOUTH,
              new AABB(x,224.7,z-.2,x+len,226.14,z+1.2),new BlockPos(x+len/2,225,z)));
            x+=len;
        }
        if(x!=end)throw new IllegalStateException("rail length");
        for(int at:new int[]{start,end-1}){
            if(start==-61 && at==start)at=-55;
            pieces.add(new Piece(at,z,0,true,at>end-2,
                new AABB(at==-55?-61:at,226,z,at+1.4,228.3,z+1),new BlockPos(at,225,z)));
        }
    }
    private static ModelInstance model(String key){
        if(failed.contains(key))return null;
        var instance=instances.get(key);
        if(instance!=null)return instance;
        var h=handles.computeIfAbsent(key,k->ModelLoaderAPI.load(
                ResourceLocation.parse("cc_rc:models/crane/"+k+".glb"),
                new LoadOptions().batchStatic(false).pbr(false).retainCpuGeometry(false)));
        if(h.isFailed()){failed.add(key);com.mojang.logging.LogUtils.getLogger().warn("[Rail184] import failed {}",key,h.error());return null;}
        if(!h.isReady())return null;
        instance=h.newInstance();
        if(instance==null)return null;
        instance.options().attached().anchor(RenderOptions.Anchor.ORIGIN).cull(RenderOptions.CullMode.FORCE_NO_CULL);
        instances.put(key,instance);
        return instance;
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();var w=mc.level;var p=mc.player;
        if(w==null||p==null||w.dimension()!=Level.OVERWORLD||p.getX()<-156||p.getX()>12||
           p.getZ()<-427||p.getZ()>-369||p.getY()<186||p.getY()>250){
            if(!handles.isEmpty())release();return;
        }
        var context=RenderContext.of(e);
        for(var part:pieces){
            if(!e.getFrustum().isVisible(part.box))continue;
            boolean ok=true;
            for(int i=0;i<Math.max(1,part.len);i++){
                var at=new BlockPos(part.x+i,225,part.z);
                if(!w.hasChunkAt(at)){ok=false;break;}
                var name=ForgeRegistries.BLOCKS.getKey(w.getBlockState(at).getBlock());
                if(name==null||!Runway184.support(at.getX(),at.getZ(),name.toString())){ok=false;break;}
            }
            if(!ok){
                // Keep the remaining sleepers and rail visible on either side of a real break.
                if(!part.stop)for(int i=0;i<part.len;i++){
                    int x=part.x+i;var at=new BlockPos(x,225,part.z);
                    if(!w.hasChunkAt(at))continue;
                    var name=ForgeRegistries.BLOCKS.getKey(w.getBlockState(at).getBlock());
                    if(name!=null&&Runway184.support(x,part.z,name.toString())){
                        drawPiece(new Piece(x,part.z,1,false,part.turn,part.box,at),w,e,context);
                    }
                }
                continue;
            }
            drawPiece(part,w,e,context);
        }
    }
    private static void drawPiece(Piece part,Level w,RenderLevelStageEvent e,RenderContext context){
            var camera=e.getCamera().getPosition();var pose=e.getPoseStack();
            String key=part.stop?"buffer186":STATIC;
            pose.pushPose();
            try{
                var instance=model(key);if(instance==null)return;
                double x=part.x+(part.stop?(part.x==-18?.98:.5):part.turn?part.len:0);
                double y=226;
                if(part.stop&&part.x==-55){
                    var wall=new BlockPos(-55,226,Runway184.SOUTH);
                    if(w.hasChunkAt(wall)&&w.getBlockState(wall).getCollisionShape(w,wall).isEmpty())x=-60.5;
                    else x=-54.25;
                }
                pose.translate(x-camera.x,y-camera.y,part.z+.5-camera.z);
                if(part.turn)pose.mulPose(Axis.YP.rotationDegrees(180));
                instance.options().light(LevelRenderer.getLightColor(w,part.probe.above(2)));
                instance.render(pose,context);
            }catch(RuntimeException|LinkageError err){
                if(failed.add(key))com.mojang.logging.LogUtils.getLogger().warn("[Rail184] using existing support {}",key,err);
            }finally{pose.popPose();}
    }
    private static void release(){
        for(var instance:instances.values())instance.dispose();
        for(var h:handles.values())ModelLoaderAPI.unload(h.location());
        handles.clear();instances.clear();failed.clear();
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){release();}
    @Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        @SubscribeEvent public static void register(RegisterClientReloadListenersEvent e){
            e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) mgr->release());
        }
    }
}





