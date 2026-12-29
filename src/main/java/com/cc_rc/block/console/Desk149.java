package com.cc_rc.block.console;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Server owns the desk. The 15 graph histories are shared with ComputerCraft. */
final class Desk149 {
    static final double LEFT=-37.85,CENTER=-17.95,GRID=0,RIGHT=39.6,TRIP=39.3;
    static final float LX=.644f,SX=.935f,SY=.88f,GX=1.106f,GY=.952f,TX=1.39f;
    static final double[] COVERS={-6.1,-1.63,1.99,5.61};
    static int lids(CompoundTag d){int legacy=d.getInt("cover");return d.contains("lids159")?d.getInt("lids159")&15:legacy>=1&&legacy<=4?1<<(legacy%4):0;}
    static final double KNOB=5.95,CLEAR=-4.55;
    static double knobY(int i){return -.93-i*4.23;}
    private static final BlockPos ADDRESS=new BlockPos(-70,216,-450);
    private static final String[] ROW=new String[31];
    static {for(int y=2;y<=30;y+=2)ROW[y]="PLOTTER_RBROW_"+(y<10?"0":"")+y;}
    static int get(ConsoleBusBlockEntity b,String key){return b.getPersistentData().getCompound("Desk149").getInt(key);}
    static boolean selectedZone(ConsoleBusBlockEntity b,String id){return (get(b,"zones") & (1<<((id.charAt(0)-65)*4+id.charAt(1)-49)))!=0;}
    static String hit(double u,double v){
        double y=v+40;if(Math.abs(y)>8)return null;
        if(u<-26.6)return LeftHit149.hit((u-LEFT)/LX,y/SY);
        if(u>30.45)return RightHit149.valves((u-RIGHT)/SX,y/SY);
        if(u>9.2)return RightHit149.hit((u-TRIP)/TX,y/SY);
        if(u>=-9.2)return RodGrid149.hit((u-GRID)/GX,y/GY);
        double x=(u-CENTER)/SX;y/=SY;
        if(y>=2.08&&y<=7.38)for(int i=0;i<COVERS.length;i++)if(Math.abs(x-COVERS[i])<1.54)return y>=4.93?"lid"+i:i==0?"A3":"mode"+(i-1);
        if(Math.hypot(x-CLEAR,y+3.25)<1.55)return "clear";
        for(int i=0;i<2;i++)if(Math.hypot(x-KNOB,y-knobY(i))<1.8)return i==0?"up":"down";
        return null;
    }
    static boolean use(Level w,ConsoleBusBlockEntity b,Player p,ConsoleSlopeGeometry.Target t){
        if(t==null||!b.getPersistentData().getBoolean("Central149")||t.v()>=-32||!w.mayInteract(p,b.getBlockPos())||!b.getFormState().name().equals("FULL"))return false;
        String k=hit(t.u(),t.v());if(k==null)return false;
        if(!w.isClientSide){
            CompoundTag d=b.getPersistentData().getCompound("Desk149");
            boolean hinge=k.startsWith("lid");
            if(hinge||k.startsWith("mode")||k.equals("A3")){
                int index=hinge?k.charAt(3)-48:k.equals("A3")?0:1+k.charAt(4)-48;
                int mask=lids(d),bit=1<<index;long now=w.getGameTime();
                if(index>0&&hinge&&t.v()+40>5.55*SY){
                    feedback(p,"当前模式："+ShiftLog169.mode(d.getInt("mode"))+(d.getInt("trip")!=0?"，停堆保护中":"，请点击下方保护盖或按键"));
                    return true;
                }
                if((mask&bit)==0||hinge){
                    if((mask&bit)==0&&hinge&&t.v()+40>5.55*SY)return false;
                    d.putInt("lids159",mask^bit);d.putInt("cover",0);d.putLong("flip159_"+index,now);
                    ShiftLog169.write(b,p,(index==0?"A3-5":ShiftLog169.mode(index-1))+"保护盖  "+((mask&bit)==0?"关→开":"开→关"));
                    if(index>0&&(mask&bit)==0)feedback(p,ShiftLog169.mode(index-1)+"模式盖已打开"+(d.getInt("trip")!=0?"，停堆保护中，模式已锁定":"，请再按下方按键"));
                    Clicks164.play(w,p.blockPosition(),0);
                    sync(b);return true;
                }
                if(now-d.getLong("flip159_"+index)<4){
                    if(index>0)feedback(p,"保护盖正在打开，请稍后再按");
                    return true;
                }
                if(index>0&&d.getInt("trip")!=0){
                    feedback(p,"停堆保护中，模式已锁定。故障解除并复位后再切换");
                    return true;
                }
                d.putLong("tap159_"+index,now);
            }
            String note=applyKey(b,p,k);ShiftLog169.write(b,p,note==null?null:"主控台 "+note);Clicks164.play(w,p.blockPosition(),k.startsWith("ISO_")||k.startsWith("OCC_")||k.startsWith("drain")||k.equals("auto")||k.equals("SHUT_RODS")?1:k.equals("SCRAM_KEY")?0:2);sync(b);
        }return true;
    }
    private static void sync(ConsoleBusBlockEntity b){b.setChanged();b.getLevel().sendBlockUpdated(b.getBlockPos(),b.getBlockState(),b.getBlockState(),3);}
    private static void feedback(Player p,String text){p.displayClientMessage(net.minecraft.network.chat.Component.literal(text),true);}
    private static void pulse(CompoundTag d,String key,long tick){d.remove(d.getString("pressed"));d.putString("pressed",key);d.putInt(key,1);d.putLong("release",tick+5);}
    private static int mask(int[] r){return 49+r[3]/6;}
    private static int bit(int[] r){return 1<<(r[3]%6);}
    private static int points(ConsoleCcBridge cc,int[] r){Double x=cc.getPoint(ROW[r[1]],mask(r));return x==null?0:(int)Math.round(x);}
    private static boolean selected(ConsoleCcBridge cc,int[] r){return r[2]==2&&(points(cc,r)&bit(r))!=0;}
    private static void clear(ConsoleCcBridge cc){for(int y=2;y<=30;y+=2)for(int i=49;i<=50;i++)cc.setPoint(ROW[y],i,0);}
    private static void mode(ConsoleCcBridge cc,CompoundTag d,int i){d.putInt("mode",i);for(int j=0;j<3;j++)cc.setCompValue("ALM_R_"+(char)('A'+j)+"2",i==j?1.:0.);}
    static String applyKey(ConsoleBusBlockEntity b,Player p,String k){
        var d=b.getPersistentData().getCompound("Desk149");
        if(k.length()==5&&k.charAt(2)=='-')return switchRod(b.getCcBridge(),k);
        if(!k.equals("set")){
            String before=ShiftLog169.desk(d,k);act(b,k);
            if(k.startsWith("mode")){
                var plant=b.getPersistentData().getCompound("Plant162");
                String current=ShiftLog169.mode(d.getInt("mode"));
                String status=d.getInt("trip")!=0?"，停堆保护中":plant.getBoolean("offline")?"，模拟电脑离线":"";
                feedback(p,(before.equals(current)?"当前模式：":"已选择模式：")+current+status);
            }
            if(k.equals("clear")||k.equals("ACK")||k.equals("SILENCE")||k.equals("RESET"))return ShiftLog169.label(k)+" 指令";
            return ShiftLog169.delta(ShiftLog169.label(k),before,ShiftLog169.desk(d,k));
        }
        int old=d.getInt("target"),entry=d.getInt("entry");
        int lo=0,hi=4800;
        boolean rejected=entry<lo||entry>hi;
        act(b,k);
        String msg;
        if(rejected){d.putBoolean("retry168",true);msg="未写入 "+entry+" MW，当前目标 "+old+" MW，本次可设 "+lo+" 至 "+hi+" MW";}
        else {var plant=b.getPersistentData().getCompound("Plant162");String state=d.getInt("trip")!=0?"停堆保护中":d.getInt("mode")==0?"停堆模式":d.getInt("auto")==0?"自动棒未投入":plant.getBoolean("offline")?"模拟电脑离线":"已提交";
         msg="自动棒目标已保存 "+entry+" MW，"+state;}
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(msg),true);
        return rejected?null:ShiftLog169.delta("自动棒目标",old+" MW",d.getInt("target")+" MW");
    }
    private static String switchRod(ConsoleCcBridge cc,String k){
        int x=Integer.parseInt(k.substring(0,2)),y=Integer.parseInt(k.substring(3));
        for(int[] r:RodGrid149.rods())if(r[0]==x&&r[1]==y&&r[2]==2){
            int old=points(cc,r),flag=bit(r);
            if(cc.setPoint(ROW[y],mask(r),old^flag))return "选棒指令 "+k+((old&flag)==0?"  未选→选中":"  选中→未选");
            break;
        }
        return null;
    }
    static void act(ConsoleBusBlockEntity b,String k){
        var cc=b.getCcBridge();var d=b.getPersistentData().getCompound("Desk149");long time=b.getLevel().getGameTime();
        if(k.length()==5&&k.charAt(2)=='-'){
            switchRod(cc,k);
        }else if(k.startsWith("key")){pulse(d,k,time);if(d.getBoolean("retry168")){d.remove("retry168");d.putInt("entry",0);}d.putInt("entry",(d.getInt("entry")*10+k.charAt(3)-48)%10000);}
        else if(k.startsWith("mode")){
            if(d.getInt("trip")==0)mode(cc,d,k.charAt(4)-48);
        }else switch(k){
            case "A3" -> {d.putInt("trip",1);mode(cc,d,0);d.putInt("drive",0);clear(cc);cc.setCompValue("ALM_L_A1",1.);}
            case "up","down" -> {int dir=k.equals("up")?-1:1;if(d.getInt("trip")==0)d.putInt("drive",d.getInt("drive")==dir?0:dir);}
            case "clear" -> {clear(cc);d.putInt("drive",0);pulse(d,k,time);}
            case "set" -> {pulse(d,k,time);d.remove("retry168");if(d.getInt("entry")>=0&&d.getInt("entry")<=4800){d.putInt("target",d.getInt("entry"));d.putInt("entry",0);}}
            case "reset" -> {pulse(d,k,time);d.remove("retry168");d.putInt("entry",0);}
            case "ACK","SILENCE","RESET" -> {Plant162.action(b,k.equals("ACK")?1:k.equals("SILENCE")?2:3);pulse(d,k,time);d.putInt("alarmState",k.equals("RESET")?0:k.equals("ACK")?1:2);if(k.equals("RESET")){cc.setCompValue("ALM_L_A1",0.);d.putInt("trip",0);}}
            case "SCRAM_KEY" -> {if(d.getInt(k)==1){d.putInt(k,0);d.putInt("keyIn",0);}else if(d.getInt("keyIn")==0)d.putInt("keyIn",1);else d.putInt(k,1);}
            case "SCRAM_ON","SCRAM_OFF" -> {if(d.getInt("SCRAM_KEY")==1)d.putInt("SCRAM_OFF",k.equals("SCRAM_OFF")?1:0);}
            default -> d.putInt(k,d.getInt(k)==0?1:0);
        }
    }
    static void tick(TickEvent.LevelTickEvent ev){
        Level w=ev.level;if(w.isClientSide||ev.phase!=TickEvent.Phase.END||w.dimension()!=Level.OVERWORLD||!w.hasChunkAt(ADDRESS))return;
        if(!(w.getBlockEntity(ADDRESS) instanceof ConsoleBusBlockEntity b)||!b.getPersistentData().getBoolean("Central149"))return;
        var cc=b.getCcBridge();cc.markAttached();var d=b.getPersistentData().getCompound("Desk149");long t=w.getGameTime();
        if(b.getPersistentData().contains("Plant162")&&b.getFormState()==ConsoleBusBlockEntity.State.FULL)Electrics164.tick((net.minecraft.server.level.ServerLevel)w,b,b.getPersistentData().getCompound("TG161"),t);
        if(t%4==0&&b.getPersistentData().contains("TG161")&&b.getFormState()==ConsoleBusBlockEntity.State.FULL)Turbine161.tick(b,t);
        if(t%4==0)Plant162.tick(b,t);
        if(d.contains("pressed")&&t>=d.getLong("release")){d.remove(d.getString("pressed"));d.remove("pressed");sync(b);}
        if(t%4!=0||!b.getFormState().name().equals("FULL")||cc.getPoint(ROW[2],10)==null)return;
        int dir=d.getInt("drive"),zones=0,count=0;boolean trip=d.getInt("trip")!=0,moving=false;
        for(int[] r:RodGrid149.rods()){
            boolean chosen=selected(cc,r);if(chosen){count++;int col=(r[0]-2)/8,row=(r[1]-2)/8;if(row==0||row==3)col=Math.max(1,Math.min(2,col));zones|=1<<(row*4+col);}
            boolean bank=r[2]==3&&d.contains("SHUT_RODS");if(!trip&&!bank&&(!chosen||dir==0))continue;
            Double v=cc.getPoint(ROW[r[1]],r[0]);if(v==null)continue;
            double next=Math.min(100,Math.max(0,v+(trip?5:bank?(d.getInt("SHUT_RODS")!=0?.4:-.4):dir*.3)));if(Math.abs(next-v)>1e-5){cc.setPoint(ROW[r[1]],r[0],next);if(chosen)moving=true;}
        }
        if(zones!=d.getInt("zones")||count!=d.getInt("count")||(!moving&&dir!=0)){
            if(!moving)d.putInt("drive",0);d.putInt("zones",zones);d.putInt("count",count);cc.setCompValue("ALM_R_B1",count>12?1.:0.);sync(b);
        }
    }
}
