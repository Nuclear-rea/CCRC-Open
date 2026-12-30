package com.cc_rc.crane;
import java.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import com.cc_rc.crane.CraneNet.Frame;

public final class CraneContact {
    public static List<VoxelShape> append(List<VoxelShape> input,Entity e,Vec3 v,AABB bb,Level w){
        if(!(e instanceof Player p)||p.isSpectator()||w.dimension()!=Level.OVERWORLD)return input;
        var sweep=bb.expandTowards(v).inflate(.01);ArrayList<VoxelShape> out=null;
        if(bb.maxY<205||bb.minY>232||bb.maxZ< -419||bb.minZ> -382||bb.maxX< -126||bb.minX> -14)return input;
        for(int i=0;i<2;i++){
            Frame f=w.isClientSide?CraneClient.current[i]:CraneService.active==null?null:CraneService.active.units[i].frame();
            if(f==null||!f.show()||sweep.maxX<f.x()-9||sweep.minX>f.x()+9)continue;
            if(out==null)out=new ArrayList<>(input);
            for(int side:new int[]{-1,1}){
                double x=f.x()+1.74*side;
                add(out,sweep,new AABB(x-.46,226.48,-414.9,x+.46,228.4,-386.1));
                x=f.x()+2.84*side;
                add(out,sweep,new AABB(x-.64,228.82,-414.9,x+.64,229,-386.1));
            }
            add(out,sweep,new AABB(f.x()-2.18,228.38,f.z()-1.68,f.x()+2.18,230.86,f.z()+1.68));
            add(out,sweep,new AABB(f.hx()-Runway184.HALF_X,f.hy()-Runway184.BOTTOM,f.hz()-Runway184.HALF_Z,
                    f.hx()+Runway184.HALF_X,f.hy()+Runway184.TOP,f.hz()+Runway184.HALF_Z));
            if(f.load()!=0){double x=f.load()==2?.49:f.load()==1?3.38:2.10,z=f.load()==2?.49:f.load()==1?2.10:3.38;
                add(out,sweep,new AABB(f.hx()-x,f.hy()-(f.load()==2?2.90:6.49),f.hz()-z,f.hx()+x,f.hy()-1.9,f.hz()+z));}
        }
        return out==null?input:out;
    }
    private static void add(List<VoxelShape> out,AABB sweep,AABB box){if(sweep.intersects(box))out.add(Shapes.create(box));}
}
