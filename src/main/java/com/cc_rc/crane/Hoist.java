package com.cc_rc.crane;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.UUID;
import static java.lang.Math.*;

/** World-space bridge position, hook position, and operator interlock. One writer, the server tick. */
public final class Hoist {
    public static final double Z=-400.5, TOP=227.90;
    final int id;
    final Driving drive=new Driving();
    long physicsNanos;int steps;
    double x,z,length,dx,dz,dl,vx,vz,vl;
    Vec3 hook;
    Cargo cargo;
    private JoltRig rig;
    boolean antiSway=true;
    private UUID operator;
    private long lease;
    int rest; boolean blocked, visible,changed=true;
    Hoist(int id,CompoundTag t){
        this.id=id;antiSway=!t.contains("AntiSway186")||t.getBoolean("AntiSway186");
        x=id==0?-117.5:-23.5;z=id==0?-401.5:-400.5;length=5.4;
        if(t.contains("x")){
            x=t.getDouble("x");z=t.getDouble("z");length=t.getDouble("rope");
            if(t.contains("payload"))cargo=Cargo.load(t.getCompound("payload"));
        }
        hook=t.contains("hx")?new Vec3(t.getDouble("hx"),t.getDouble("hy"),t.getDouble("hz")):new Vec3(x,TOP-length,z);
        stop();
    }
    CompoundTag save(){
        var t=new CompoundTag();t.putBoolean("AntiSway186",antiSway);t.putDouble("x",x);t.putDouble("z",z);t.putDouble("rope",length);
        t.putDouble("hx",hook.x);t.putDouble("hy",hook.y);t.putDouble("hz",hook.z);
        if(cargo!=null)t.put("payload",cargo.save());return t;
    }
    CraneNet.Frame frame(){return new CraneNet.Frame(id,visible,x,z,length,hook.x,hook.y,hook.z,cargo==null?0:cargo.kind(),cargo==null?0:Block.getId(cargo.state()));}
    void stop(){dx=x;dz=z;dl=length;vx=vz=vl=0;changed=true;}
    void release(){operator=null;}
    void close(){drive.release(this);if(rig!=null){rig.close();rig=null;}stop();rest=0;operator=null;}
    boolean near(ServerPlayer p){return p.distanceToSqr(x,217,Z)<60*60&&p.getY()>192&&p.getY()<241&&p.getZ()>=-422&&p.getZ()<=-379&&p.getX()>=-132&&p.getX()<=-14;}
    void control(ServerPlayer p,ServerLevel w,boolean brake){
        if(!visible||!near(p)||!p.isAlive()||p.isSpectator()||!p.mayBuild()||p.level()!=w)throw new IllegalArgumentException("请在涡轮机大厅内使用可建造的角色操作");
        if(!brake&&operator!=null&&!operator.equals(p.getUUID())&&lease>w.getGameTime())throw new IllegalArgumentException("这台吊车已有操作员");
        if(brake){if(drive.busy())drive.release(this);operator=null;stop();return;}
        operator=p.getUUID();lease=w.getGameTime()+400;
    }
    void go(double tx,double ty,double tz){
        if(!Double.isFinite(tx+ty+tz)||tx<(id==0?-117.5:-55.5)||tx>(id==0?-93.5:-20.5)||abs(tz-Z)>12.5||ty<207.3||ty>225.9)
            throw new IllegalArgumentException("超出轨道行程，检查目标坐标与钩心高度");
        // Keep the westernmost wheel of the east bridge clear of the raised southern buffer at X=-55.
        if(id==1 && tx<x && tx< -50.5 && walledEnd)tx=Math.min(x,-50.5);
        if(blocked && ty>hook.y && rig!=null){
            // The motor may have paid out slack after a collision. Re-tension before lifting.
            rig.close();rig=null;length=TOP-hook.y;
        }
        dx=tx;dz=tz;dl=TOP-ty;blocked=false;changed=true;rest=0;
    }
    void transfer(ServerLevel w,ServerPlayer p,boolean pick){
        if(abs(dx-x)+abs(dz-z)+abs(dl-length)>.01||hypot(hook.x-x,hook.z-z)>.45)throw new IllegalArgumentException("请先停车，等吊钩摆幅减小后再试");
        if(pick){
            if(cargo!=null)throw new IllegalArgumentException("吊钩已挂载货物");
            cargo=Cargo.pick(w,p,hook);
        }else{
            if(cargo==null)throw new IllegalArgumentException("吊钩上没有货物");
            cargo.place(w,p,hook);cargo=null;
        }
        stop();blocked=false;rest=0;
        CraneAudio.play(w,hook,"latch",1.5f);
        if(rig!=null)rig.reset(hook.x,hook.y,hook.z);
    }
    private static double move(double gap,double v,double speed){
        double a=speed/12,goal=copySign(min(speed,sqrt(2*a*abs(gap))),gap);
        double next=v+max(-a,min(a,goal-v));return abs(next)>=abs(gap)&&next*gap>=0?gap:next;
    }
    private static boolean match(ServerLevel w,int x,int z){
        BlockPos p=new BlockPos(x,225,z);return w.hasChunkAt(p)&&Runway184.support(x,z,String.valueOf(ForgeRegistries.BLOCKS.getKey(w.getBlockState(p).getBlock())));
    }
    private boolean clearance(ServerLevel w,Vec3 pos){
        double rx=cargo==null?Runway184.HALF_X:cargo.rx(),rz=cargo==null?Runway184.HALF_Z:cargo.rz();
        double bottom=pos.y-(cargo==null?1.25:cargo.drop());
        var box=new AABB(pos.x-rx,bottom+.015,pos.z-rz,pos.x+rx,pos.y+Runway184.TOP,pos.z+rz);
        if(cargo!=null){
            var head=new AABB(pos.x-Runway184.HALF_X,pos.y-Runway184.BOTTOM,pos.z-Runway184.HALF_Z,
                    pos.x+Runway184.HALF_X,pos.y+Runway184.TOP,pos.z+Runway184.HALF_Z);
            if(!w.hasChunksAt(BlockPos.containing(head.minX,head.minY,head.minZ),BlockPos.containing(head.maxX,head.maxY,head.maxZ))
                    ||w.getBlockCollisions(null,head).iterator().hasNext())return false;
        }
        if(!w.hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ)))return false;
        if(w.getBlockCollisions(null,box).iterator().hasNext())return false;
        var body=cargo==null?box:new AABB(box.minX,box.minY,box.minZ,box.maxX,pos.y-1.90,box.maxZ);
        if(!w.getEntities((net.minecraft.world.entity.Entity)null,body,e->e instanceof net.minecraft.world.entity.LivingEntity && e.isAlive()&&!e.isSpectator()&&!onLoad(e)).isEmpty())return false;
        for(ServerPlayer p:w.players())if(onLoad(p)){
            var rider=p.getBoundingBox().move(pos.x-hook.x,pos.y-1.90-p.getY(),pos.z-hook.z);
            if(rider.maxY>226.30||w.getBlockCollisions(p,rider.deflate(.002)).iterator().hasNext())return false;
        }
        return true;
    }
    private boolean onLoad(net.minecraft.world.entity.Entity e){return cargo!=null && e instanceof ServerPlayer p&&Driving.riding(p,hook,cargo.kind());}
    private boolean walledEnd=true;
    boolean step(ServerLevel w){
        if(id==1){
            var endBlock=new BlockPos(-55,226,Runway184.SOUTH);
            walledEnd=!w.hasChunkAt(endBlock)||!w.getBlockState(endBlock).getCollisionShape(w,endBlock).isEmpty();
            if(walledEnd&&dx<x&&dx< -50.5)dx=Math.min(x,-50.5);
        }
        boolean was=visible;
        visible=!(id==0&&CraneService.damaged(w))&&match(w,(int)floor(x),Runway184.NORTH)&&match(w,(int)floor(x),Runway184.SOUTH);
        if(!visible){if(was)close();return was;}
        if(operator!=null){var p=w.getServer().getPlayerList().getPlayer(operator);if(p==null||!near(p)||p.level()!=w||!p.isAlive()||p.isSpectator()||!p.mayBuild()){stop();operator=null;}else if(dx!=x||dz!=z||dl!=length)lease=w.getGameTime()+400;}
        if(rest>10&&!changed&&was)return false;
        if(rig==null){rig=new JoltRig(x,TOP,z,length);rig.reset(hook.x,hook.y,hook.z);}
        boolean heavy=cargo!=null&&cargo.kind()!=2;
        vx=move(dx-x,vx,heavy?.076:.136);vz=move(dz-z,vz,heavy?.055:.102);vl=move(dl-length,vl,heavy?.056:.095);
        double nx=x+vx,nz=z+vz,nl=length+vl;
        long start=System.nanoTime();
        rig.step(nx,TOP,nz,nl,cargo==null?0:cargo.mass(),206+(cargo==null?1.25:cargo.drop()),antiSway);
        physicsNanos+=System.nanoTime()-start;steps++;
        Vec3 q=new Vec3(rig.x(),rig.y(),rig.z());
        if(!Double.isFinite(q.x+q.y+q.z)||!clearance(w,q)||!match(w,(int)floor(nx),Runway184.NORTH)||!match(w,(int)floor(nx),Runway184.SOUTH)){
            length=TOP-hook.y;stop();blocked=true;rig.reset(hook.x,hook.y,hook.z);rest=11;changed=false;return true;
        }
        rest=abs(vx)+abs(vz)+abs(vl)<1e-7&&q.distanceToSqr(hook)<1e-8&&hypot(q.x-nx,q.z-nz)<.008?rest+1:0;
        if(cargo!=null)for(ServerPlayer p:w.players())if(onLoad(p))Driving.carry(p,q.subtract(hook),q.y-1.90);
        x=nx;z=nz;length=nl;hook=q;changed=false;return true;
    }
}


