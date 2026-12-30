package com.cc_rc.client;

import com.erchien.modelloader.loader.ModelImporters;
import com.erchien.modelloader.api.model.ModelMesh;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Replaces only the intact kind-1 skin during PlantHall's original VBO bake. */
@Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class Turbine185 {
    public static final int BASE_HEIGHT=80;
    private static final Geometry[] cache=new Geometry[6];
    private static final boolean[] failed=new boolean[6];
    private record Geometry(float[] xyz,int[] color){}
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent e){
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) mgr->{
            java.util.Arrays.fill(cache,null);
            java.util.Arrays.fill(failed,false);
        });
    }
    static boolean applies(int kind,boolean wreck,int lod){
        return kind==1 && !wreck && lod>=0 && lod<3;
    }
    static String file(boolean green,int lod){
        return "cc_rc:models/turbine185/"+(green?"green":"blue")+"_"+lod+".glb";
    }
    static int[] validate(ModelMesh m){
        if(m.vertexCount<4 || m.vertexCount>120000 || m.vertexCount%4!=0 ||
            m.positions==null || m.positions.length!=m.vertexCount*3 ||
            m.colors==null || m.colors.length!=m.vertexCount*4)throw new IllegalArgumentException("Invalid shell mesh");
        int[] colors=new int[m.vertexCount];
        for(int i=0;i<colors.length;i++){
            int p=i*3;
            if(!(Math.abs(m.positions[p])<=.5 && Math.abs(m.positions[p+2])<=.535 &&
                 m.positions[p+1]>=0 && m.positions[p+1]<=1))throw new IllegalArgumentException("Shell extent");
            int rgb=0;
            for(int j=0;j<3;j++){
                float value=m.colors[i*4+j];
                if(!(value>=0 && value<=1))throw new IllegalArgumentException("Shell color");
                rgb=(rgb<<8)|Math.round(value*255);
            }
            colors[i]=rgb;
        }
        return colors;
    }
    public static void emit(VertexConsumer out,int kind,double length,double width,double height,
                            int lod,boolean wreck,int light,boolean green){
        if(applies(kind,wreck,lod)){
            int key=(green?3:0)+lod;
            if(cache[key]==null && !failed[key]){
                try{
                    var model=ModelImporters.load(ResourceLocation.parse(file(green,lod)));
                    if(model.allMeshes.size()!=1)throw new IllegalStateException("Expected one shell mesh");
                    var mesh=model.allMeshes.get(0);
                    cache[key]=new Geometry(mesh.positions,validate(mesh));
                }catch(Exception|LinkageError ex){
                    failed[key]=true;
                    com.mojang.logging.LogUtils.getLogger().warn("[CCRC] using legacy turbine shell {}",file(green,lod),ex);
                }
            }
            var geometry=cache[key];
            if(geometry!=null){
                float[] xyz=geometry.xyz;
                for(int i=0,p=0;i<geometry.color.length;i++,p+=3){
                    int color=geometry.color[i];
                    out.vertex(xyz[p]*length,xyz[p+1]*height,xyz[p+2]*width)
                       .color(color>>16,(color>>8)&255,color&255,255).uv(.5f,.5f).uv2(light).endVertex();
                }
                return;
            }
        }
        PlantMesh.emit(out,kind,length,width,height,lod,wreck,light,green);
    }
    public static double labelAxis(int kind){return kind==1?.80:1.55;}
    public static double inletHeight(int kind,double height){return kind==1?3.68:height;}
    private Turbine185(){}
}

