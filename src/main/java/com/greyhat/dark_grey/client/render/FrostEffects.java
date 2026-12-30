package com.greyhat.dark_grey.client.render;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.combat.FrostCombat;
import com.greyhat.dark_grey.network.FrostInput;
import com.greyhat.dark_grey.network.FrostMessage;
import static com.greyhat.dark_grey.combat.FrostPath.*;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

public final class FrostEffects {
    private static final Map<Integer,Motion> ACTIVE=new HashMap<>();
    private static int now, ready;
    static float partial;
    private static World world;

    static final class Motion {
        final FrostMessage message;
        final int start=now;
        final int phase;
        final int life;
        final Motion echo;
        final double[] from;
        Motion(FrostMessage m,Motion previous) {
            message=m; phase=m.phase;
            double[] prior=FrostPose.sample(previous);
            from=prior==null?null:prior.clone();
            life=phase==CUT?RIFT+12:phase==RAISE?LIFT+8:phase==BREAK?BURST+10:WINDOW+2;
            echo=previous!=null && ((phase==BREAK && previous.phase==DRAW)
                || (phase==RETURN && previous.phase==BREAK))?previous:null;
        }
        double age(float tick) { return now-start+tick; }
    }
    public static void register() {
        FrostEffects fx=new FrostEffects();
        MinecraftForge.EVENT_BUS.register(fx);
        FrostPose pose=new FrostPose();
        MinecraftForge.EVENT_BUS.register(pose);
        FMLCommonHandler.instance().bus().register(pose);
        FMLCommonHandler.instance().bus().register(fx);
    }
    static Motion motion(Entity p) { return p==null?null:ACTIVE.get(p.getEntityId()); }
    public static void accept(FrostMessage m) {
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.thePlayer==null || mc.theWorld==null || mc.thePlayer.dimension!=m.dimension) return;
        if(world!=mc.theWorld) reset(mc.theWorld);
        Motion last=ACTIVE.remove(m.caster);
        if(m.phase!=END) ACTIVE.put(m.caster,new Motion(m,last));
        if(mc.thePlayer.getEntityId()==m.caster) {
            ready=m.phase==CUT || m.phase==END?now+COOLDOWN:0;
        }
    }
    public static boolean press(MouseEvent e) {
        Minecraft mc=Minecraft.getMinecraft();
        if(e.button!=0 || !e.buttonstate || mc.currentScreen!=null || mc.thePlayer==null
            || !mc.inGameHasFocus || !FrostCombat.holding(mc.thePlayer)) return false;
        Motion m=motion(mc.thePlayer);
        if(m==null || m.phase==CUT) return false;
        if(m.phase==DRAW || m.phase==RETURN) {
            if(now-m.start>=WINDOW) return false;
            DarkGrey.NETWORK.sendToServer(new FrostInput(m.phase));
        }
        return true;
    }
    private static void reset(World w) {
        world=w; ACTIVE.clear(); ready=now=0;
    }
    @SubscribeEvent public void unload(WorldEvent.Unload e) {
        if(e.world==world) reset(null);
    }
    @SubscribeEvent public void frame(TickEvent.RenderTickEvent e) {
        if(e.phase==TickEvent.Phase.START) partial=e.renderTickTime;
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc=Minecraft.getMinecraft();
        if(e.phase!=TickEvent.Phase.START || mc.isGamePaused()) return;
        if(mc.theWorld!=world) reset(mc.theWorld);
        if(world==null) return;
        now++;
        if(!ACTIVE.isEmpty()) ACTIVE.values().removeIf(m->now-m.start>=m.life);
    }
    @SubscribeEvent public void lock(TickEvent.PlayerTickEvent e) {
        if(!e.player.worldObj.isRemote || e.player!=Minecraft.getMinecraft().thePlayer) return;
        Motion m=motion(e.player);
        if(m==null || m.phase!=RAISE || now-m.start>=LIFT || !FrostCombat.holding(e.player)) return;
        EntityPlayer p=e.player;
        p.motionX=p.motionY=p.motionZ=0;
        p.fallDistance=0;
        p.setPosition(m.message.path.x,m.message.path.y-1+p.yOffset,m.message.path.z);
    }
    @SubscribeEvent public void fov(FOVUpdateEvent e) {
        if(Minecraft.getMinecraft().gameSettings.thirdPersonView!=0) return;
        Motion m=motion(e.entity);
        if(m==null || (m.phase!=DRAW && m.phase!=RETURN)) return;
        e.newfov*=1+(m.phase==DRAW?.145:.078)*ease(1-(now-m.start)/7.);
    }
    @SubscribeEvent public void scene(RenderWorldLastEvent e) {
        if(world==null || ACTIVE.isEmpty()) return;
        for(Motion m:ACTIVE.values()) {
            if(m.message.path==null) continue;
            FrostRift.draw(m,e.partialTicks,world,RenderManager.renderPosX,RenderManager.renderPosY,RenderManager.renderPosZ);
        }
    }
    @SubscribeEvent public void overlay(RenderGameOverlayEvent.Post e) {
        if(e.type!=RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.thePlayer==null || mc.gameSettings.hideGUI || !FrostCombat.holding(mc.thePlayer)) return;
        Motion m=motion(mc.thePlayer);
        int x=e.resolution.getScaledWidth()/2,y=e.resolution.getScaledHeight()-70;
        String title;
        double fraction;
        if(m==null || m.phase==CUT) {
            int left=ready-now;
            if(left<=0) return;
            title="§7霜弦   §b"+((left+19)/20)+" 秒";
            fraction=1-left/(double)COOLDOWN;
        } else {
            double age=m.age(e.partialTicks);
            int duration=m.phase==BREAK?BURST:m.phase==RAISE?LIFT:WINDOW;
            fraction=Math.max(0,1-age/duration);
            int t=(int)Math.ceil(fraction*duration/2);
            title=m.phase==BREAK?"§b贰   §f崩解":m.phase==RAISE?"§b叁   §f斩":
                "§b左键  §f"+(m.phase==DRAW?"崩解":"斩")+"   §b"+t/10+"."+t%10+" 秒";
            if(mc.gameSettings.thirdPersonView==0 && (m.phase==DRAW || m.phase==RETURN) && age<7)
                FrostRift.speed(x,e.resolution.getScaledHeight()/2,age);
        }
        mc.fontRenderer.drawStringWithShadow(title,x-mc.fontRenderer.getStringWidth(title)/2,y,0xffffff);
        Gui.drawRect(x-39,y+11,x+39,y+12,0x9930415d);
        Gui.drawRect(x-39,y+11,x-39+(int)(78*fraction),y+12,0xe085dfff);
    }
}
