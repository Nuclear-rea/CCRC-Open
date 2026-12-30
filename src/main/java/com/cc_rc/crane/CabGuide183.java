package com.cc_rc.crane;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import static com.ccnrcom.rp.client.RpTheme.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT)
public final class CabGuide183 {
    private static final net.minecraftforge.client.settings.IKeyConflictContext CAB_ONLY=new net.minecraftforge.client.settings.IKeyConflictContext(){
        public boolean isActive(){
            var mc=Minecraft.getInstance();
            return mc.screen==null && mc.player!=null && mc.player.getVehicle() instanceof CabSeat;
        }
        public boolean conflicts(net.minecraftforge.client.settings.IKeyConflictContext other){
            return other==this || other==KeyConflictContext.IN_GAME || other==KeyConflictContext.UNIVERSAL;
        }
    };
    private static final KeyMapping SWAY=new KeyMapping("key.cc_rc.anti_sway",CAB_ONLY,
        InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_KP_8,"key.categories.cc_rc.crane");
    private static Assist186.Status state;
    private static long received;
    private static boolean held;
    static void receive(Assist186.Status s){
        var mc=Minecraft.getInstance();
        if(mc.player==null||!(mc.player.getVehicle() instanceof CabSeat seat)||seat.getId()!=s.seat())return;
        state=s;received=mc.level.getGameTime();
    }
    private static final KeyMapping GUIDE=new KeyMapping("key.cc_rc.crane_guide",CAB_ONLY,
        InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_KP_7,"key.categories.cc_rc.crane");
    @Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){event.register(GUIDE);event.register(SWAY);}
    }
    @Mod.EventBusSubscriber(modid="cc_rc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        @SubscribeEvent public static void register(net.minecraftforge.client.event.RegisterClientReloadListenersEvent event){
            event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                manager->CraneModel.releaseCab());
        }
    }
    @SubscribeEvent public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event){
        riding=null;state=null;held=false;expanded=false;aimed=-1;cooldown=0;CraneModel.releaseCab();
    }
    private static CabSeat riding;
    private static boolean expanded;
    private static int aimed=-1,cooldown;
    private static int safeColor(boolean alert,boolean enabled){
        return alert?DANGER:enabled?FRIENDLY:TEXT_DIM;
    }
    private static int target(Minecraft mc){
        var p=mc.player;
        if(mc.screen!=null||!mc.isWindowActive()||!CabAccess183.eligible(p))return -1;
        if(mc.hitResult!=null&&mc.hitResult.getType()==HitResult.Type.ENTITY)return -1;
        for(int i=0;i<2;i++){
            var f=CraneClient.current[i];
            if(f!=null&&f.show()&&p.level().getGameTime()-CraneClient.received[i]<=60&&CabAccess183.aimed(p,f.x()))return i;
        }
        return -1;
    }
    @SubscribeEvent public static void interact(InputEvent.InteractionKeyMappingTriggered e){
        if(!e.isUseItem()||e.getHand()!=InteractionHand.MAIN_HAND)return;
        int id=target(Minecraft.getInstance());
        if(id<0)return;
        e.setSwingHand(false);e.setCanceled(true);
        if(cooldown==0){cooldown=10;CabAccess183.ask(id);}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(cooldown>0)cooldown--;
        CabSeat now=mc.player!=null&&mc.player.getVehicle() instanceof CabSeat seat?seat:null;
        if(now!=riding){
            riding=now;state=null;held=false;expanded=false;cooldown=0;
            if(now!=null){
                // Face the front glazing when mounting. Do not lock subsequent free look.
                var p=mc.player;p.setYRot(0);p.yRotO=0;p.setYHeadRot(0);p.yHeadRotO=0;p.setXRot(16);p.xRotO=16;
            }
        }
        while(GUIDE.consumeClick())if(now!=null&&mc.screen==null)expanded=!expanded;
        boolean click=false;
        while(SWAY.consumeClick())click=true;
        if(now!=null&&mc.screen==null&&click&&!held)Assist186.ask(now.getId());
        held=SWAY.isDown();
        aimed=now==null?target(mc):-1;
    }
    private static String key(KeyMapping k){return k.getTranslatedKeyMessage().getString();}
    private static String hint(){
        if(GUIDE.isUnbound())return "请在控制设置中绑定驾驶指南";
        return "["+(GUIDE.isDefault()?"小键盘 7":key(GUIDE))+"] "+(expanded?"收起指南":"驾驶指南");
    }
    private static void text(GuiGraphics g,Font f,String s,int x,int y,int rgb,int max){
        float scale=Math.min(1f,max/(float)Math.max(1,f.width(s)));
        g.pose().pushPose();g.pose().translate(x,y+(1-scale)*4,0);g.pose().scale(scale,scale,1);
        g.drawString(f,s,0,0,rgb,false);g.pose().popPose();
    }
    private static void row(GuiGraphics g,Font f,int y,String keys,String action,boolean alert){
        controlBox(g,12,y,72,y+15,alert);
        text(g,f,keys,17,y+3,alert?DANGER:TEXT_BRIGHT,51);
        text(g,f,action,81,y+3,TEXT_SECONDARY,109);
    }
    private static String fmt(String format,Object... values){return String.format(java.util.Locale.ROOT,format,values);}
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.options.hideGui||mc.player==null||mc.screen!=null)return;
        var g=e.getGuiGraphics();var f=mc.font;
        int w=g.guiWidth(),h=g.guiHeight();
        if(!(mc.player.getVehicle() instanceof CabSeat seat)){
            if(aimed<0)return;
            String prompt=(aimed==0?"西":"东")+"天车   ["+key(mc.options.keyUse)+"]  进入驾驶室";
            int width=Math.min(f.width(prompt)+22,w-12),x=(w-width)/2,y=h/2+17;
            hudCard(g,x,y,x+width,y+21,PANEL_BORDER);
            text(g,f,prompt,x+10,y+6,TEXT_PRIMARY,width-18);
            return;
        }
        if(riding!=seat)return;
        var o=mc.options;var s=state;
        boolean valid=s!=null&&s.seat()==seat.getId()&&mc.level.getGameTime()-received<30;
        boolean alarm=valid&&(s.blocked()||s.offset()>.45f);
        String assist=valid?(s.enabled()?"已开启":"已关闭"):"同步中";
        String button=SWAY.isDefault()?"小键盘 8":key(SWAY);
        float scale=Math.min(1f,Math.min((w*.46f-8)/205f,(h-25)/260f));
        g.pose().pushPose();g.pose().translate(10,12,0);g.pose().scale(scale,scale,1);
        hudCard(g,0,0,204,100,PANEL_BORDER);
        accentBar(g,2,3,6,23,alarm?DANGER:TEXT_BRIGHT);
        text(g,f,(seat.getX()<-75?"西":"东")+"天车   /   行车控制",12,8,TEXT_PRIMARY,122);
        text(g,f,!valid?"连接中":s.blocked()?"遇阻制动":alarm?"等待消摆":s.mass()>0?"带载":"空钩",145,8,alarm?DANGER:TEXT_SECONDARY,53);
        g.fill(12,23,192,24,BORDER_DIM);
        text(g,f,"载荷",12,30,TEXT_DIM,31);
        text(g,f,valid?fmt("%.2f t",s.mass()):"—",43,30,TEXT_PRIMARY,54);
        text(g,f,"摆幅",108,30,TEXT_DIM,30);
        text(g,f,valid?fmt("%.2f m",s.offset()):"—",139,30,alarm?DANGER:TEXT_PRIMARY,54);
        g.fill(12,45,192,48,BORDER_DIM);
        if(valid)g.fill(12,45,12+Math.min(180,Math.round(180*s.offset())),48,alarm?DANGER:TEXT_BRIGHT);
        g.fill(92,43,94,50,TEXT_PRIMARY);
        text(g,f,valid?fmt("钩心   X %.1f    Y %.1f    Z %.1f",s.x(),s.y(),s.z()):"等待吊钩数据",12,54,TEXT_SECONDARY,180);
        controlBox(g,10,70,105,92,valid&&s.enabled());
        text(g,f,"["+button+"] 防摆 "+assist,14,76,valid&&s.enabled()?TEXT_BRIGHT:TEXT_DIM,87);
        text(g,f,hint(),111,76,TEXT_SECONDARY,84);
        if(expanded){
            hudCard(g,0,105,204,260,PANEL_BORDER);
            text(g,f,"驾驶指南",12,113,TEXT_PRIMARY,92);
            text(g,f,"CCNR  /  RP",135,113,TEXT_DIM,60);
            row(g,f,130,key(o.keyUp)+" / "+key(o.keyDown),"小车前进 / 后退",false);
            row(g,f,148,key(o.keyLeft)+" / "+key(o.keyRight),"大车左移 / 右移",false);
            row(g,f,166,"R / F","升钩 / 降钩",false);
            row(g,f,184,"G","挂载 / 卸货",false);
            row(g,f,202,"X","紧急停车",true);
            row(g,f,220,key(o.keyShift),"离开驾驶室",false);
            text(g,f,"停车后，摆幅不超过 0.45 m 再挂卸",12,243,TEXT_DIM,180);
        }
        g.pose().popPose();
    }
    private CabGuide183(){}
}
