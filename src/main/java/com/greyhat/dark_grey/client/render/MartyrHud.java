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
