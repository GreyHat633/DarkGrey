package com.greyhat.dark_grey.client.render;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.combat.MartyrCast;
import com.greyhat.dark_grey.entity.EntityMartyrCloud;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class MartyrHud {
    private static final java.util.Map<Integer, Warning> WARNINGS = new java.util.HashMap<>();
    private static net.minecraft.world.World seen;
    private static final class Warning {
        long end;
        float radius;
    }

    static void warning(net.minecraft.world.World world,com.greyhat.dark_grey.network.WeaponBurstMessage m) {
        if (seen!=world) { WARNINGS.clear(); seen=world; }
        if(m.data[0]<=0) { WARNINGS.remove(m.caster); return; }
        if(m.data[1]<=0 || m.data[1]>25 || m.data[0]>200) return;
        Warning w=new Warning();
        w.end=world.getTotalWorldTime()+(long)m.data[0];
        w.radius=m.data[1];
        WARNINGS.put(m.caster,w);
    }

    @SubscribeEvent
    public void renderBounds(RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if (mc.theWorld==null || mc.thePlayer==null) return;
        if(seen!=mc.theWorld) { WARNINGS.clear(); seen=mc.theWorld; }
        MartyrCast cast=MartyrCast.preview(mc.thePlayer);
        if(cast!=null) bounds(mc.thePlayer,cast.radius(),cast.remaining(),event.partialTicks);
        if(WARNINGS.isEmpty()) return;
        long now=mc.theWorld.getTotalWorldTime();
        java.util.Iterator<java.util.Map.Entry<Integer, Warning>> it=WARNINGS.entrySet().iterator();
        while(it.hasNext()){
            java.util.Map.Entry<Integer, Warning> e=it.next();
            Warning w=e.getValue();
            net.minecraft.entity.Entity p=mc.theWorld.getEntityByID(e.getKey());
            if(w.end<=now || w.end-now>200 || !(p instanceof net.minecraft.entity.player.EntityPlayer) || p.isDead) {
                it.remove(); continue;
            }
            if(p!=mc.thePlayer && p.getDistanceSqToEntity(mc.thePlayer)<=64*64)
                bounds(p,w.radius,w.end-now,event.partialTicks);
        }
    }

    private static void bounds(net.minecraft.entity.Entity p,double r,double left,float pt) {
        double x=p.lastTickPosX+(p.posX-p.lastTickPosX)*pt-net.minecraft.client.renderer.entity.RenderManager.renderPosX;
        double y=p.boundingBox.minY+(p.lastTickPosY-p.posY)*(1-pt)-net.minecraft.client.renderer.entity.RenderManager.renderPosY;
        double z=p.lastTickPosZ+(p.posZ-p.lastTickPosZ)*pt-net.minecraft.client.renderer.entity.RenderManager.renderPosZ;
        // 水平边界和两条淡色经线共同标出实际球体。威力随蓄力增加，半径不变。
        double strength=1-Math.min(1,left/100.);
        double glow=.55+.24*strength+.12*Math.cos((left-pt)*(.31+.22*strength));
        AstralFx.push(x,y+p.height*.5,z);
        try {
            AstralFx.begin();
            int color=left<20?0xff4722:0xff9428;
            for(int i=0;i<96;i++) {
                double a=i*Math.PI/48, b=(i+1)*Math.PI/48;
                double u=Math.cos(a),v=Math.sin(a),s=Math.cos(b),t=Math.sin(b);
                AstralFx.color(color,glow);
                AstralFx.v(u*r,0,v*r); AstralFx.v(s*r,0,t*r);
                AstralFx.color(0xffce66,.13);
                AstralFx.v(s*(r-.38),0,t*(r-.38)); AstralFx.v(u*(r-.38),0,v*(r-.38));
                if(i%4==0) {
                    AstralFx.color(0xffde72,glow);
                    AstralFx.v(u*r-.07*v,-.8,v*r+.07*u); AstralFx.v(u*r+.07*v,-.8,v*r-.07*u);
                    AstralFx.v(u*r+.07*v,.7,v*r-.07*u); AstralFx.v(u*r-.07*v,.7,v*r+.07*u);
                }
                if((i&1)==0) {
                    AstralFx.color(color,.32*glow);
                    for(int axis=0;axis<2;axis++) {
                        double ax=axis==0?1:0,az=1-ax;
                        AstralFx.v(ax*u*r,v*r,az*u*r); AstralFx.v(ax*s*r,t*r,az*s*r);
                        AstralFx.v(ax*s*(r-.13),t*(r-.13),az*s*(r-.13));
                        AstralFx.v(ax*u*(r-.13),v*(r-.13),az*u*(r-.13));
                    }
                }
            }
            AstralFx.T.draw();
        } finally { AstralFx.pop(); }
    }

    private final Set<EntityMartyrCloud> waves = new HashSet<>();
    private final MartyrShockwave refraction = new MartyrShockwave();

    public static void register() {
        MartyrHud hud = new MartyrHud();
        MinecraftForge.EVENT_BUS.register(hud);
        FMLCommonHandler.instance().bus().register(hud);
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent event) {
        if (event.world.isRemote && event.entity instanceof EntityMartyrCloud)
            waves.add((EntityMartyrCloud) event.entity);
    }

    @SubscribeEvent
    public void renderWave(RenderWorldLastEvent event) {
        if (waves.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase camera = mc.renderViewEntity;
        if (camera == null || mc.theWorld == null) return;
        double t = event.partialTicks;
        double x = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * t;
        double y = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * t;
        double z = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * t;
        try {
            if (!refraction.begin()) return;
            try {
                for (EntityMartyrCloud cloud : waves) {
                    if (cloud.worldObj != mc.theWorld || cloud.isDead) continue;
                    refraction.draw(cloud.posX - x, cloud.posY - y, cloud.posZ - z,
                        cloud.ticksExisted + t, cloud.power());
                }
            } finally {
                refraction.end();
            }
        } catch (RuntimeException e) {
            refraction.disable();
            DarkGrey.LOG.warn("核子殉道者气浪折射不可用，保留云体和烟尘", e);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getMinecraft();
        if(seen!=mc.theWorld) { WARNINGS.clear(); seen=mc.theWorld; }
        if (!waves.isEmpty()) {
            waves.removeIf(c -> c.isDead || c.worldObj != mc.theWorld || c.ticksExisted >= MartyrShockwave.LIFE);
            if (waves.isEmpty()) refraction.release();
        }
        if (MartyrCast.preview(mc.thePlayer) == null || mc.playerController == null) return;
        if (mc.currentScreen != null || !mc.inGameHasFocus || !mc.gameSettings.keyBindUseItem.getIsKeyPressed()) {
            if (mc.thePlayer.isUsingItem()) mc.playerController.onStoppedUsingItem(mc.thePlayer);
            MartyrCast.cancel(mc.thePlayer);
        }
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        MartyrCast cast = MartyrCast.preview(mc.thePlayer);
        if (cast == null || mc.gameSettings.hideGUI) return;
        int x = event.resolution.getScaledWidth() / 2, y = event.resolution.getScaledHeight() - 70;
        int tenths = (cast.remaining() + 1) / 2;
        int color = tenths <= 10 ? 0xFFFF5530 : 0xFFFFBD35;
        String title = "核子殉道者  §f" + tenths / 10 + "." + tenths % 10 + " 秒  §7松开取消";
        int half = mc.fontRenderer.getStringWidth(title) / 2;
        String risk = "护甲 0  §c直扣 150%  §6威力 " + Math.round(100 * cast.progress()) + "%";
        half = Math.max(half, mc.fontRenderer.getStringWidth(risk) / 2);
        Gui.drawRect(x - half - 5, y - 15, x + half + 5, y + 14, 0xCC210F0A);
        mc.fontRenderer.drawStringWithShadow(risk, x - mc.fontRenderer.getStringWidth(risk) / 2, y - 11, 0xFFBE85);
        Gui.drawRect(x - half, y + 10, x + half, y + 12, 0xFF5A3324);
        Gui.drawRect(x - half, y + 10, x - half + (int) (2 * half * cast.progress()), y + 12, color);
        mc.fontRenderer.drawStringWithShadow(title, x - half, y, color);
    }
}
