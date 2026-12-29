package com.greyhat.dark_grey.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.component.ComponentHeliumFlash;
import com.greyhat.dark_grey.network.ItanisModeSwitchMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class HeliumInput {
    private static final String CLICK = "DarkGreyHeliumClick";

    public static void register() {
        HeliumInput input = new HeliumInput();
        FMLCommonHandler.instance().bus().register(input);
        MinecraftForge.EVENT_BUS.register(input);
    }

    public static boolean press(MouseEvent event) {
        if (event.button != 0 || !event.buttonstate) return false;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.currentScreen != null || !mc.inGameHasFocus || !player.isEntityAlive()) return false;
        ComponentHeliumFlash skill = ComponentHeliumFlash.held(player);
        if (skill == null) return false;
        NBTTagCompound data = player.getEntityData();
        long wait = data.getLong(CLICK) - player.ticksExisted;
        if (wait > 0 && wait <= skill.swingTicks) return true;
        data.setLong(CLICK, player.ticksExisted + skill.swingTicks);
        player.swingItem();
        Entity target = mc.objectMouseOver == null ? null : mc.objectMouseOver.entityHit;
        // 近战使用原版距离检查和物品回调。空挥走已有服务端左键队列，两条路径互斥。
        if (target != null && !target.isDead && target != player) mc.playerController.attackEntity(player, target);
        else DarkGrey.NETWORK.sendToServer(new ItanisModeSwitchMessage());
        return true;
    }

    @SubscribeEvent
    public void animate(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.worldObj.isRemote) return;
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(ComponentHeliumFlash.ANIMATION)) return;
        long age = player.ticksExisted - data.getLong(ComponentHeliumFlash.ANIMATION);
        ComponentHeliumFlash skill = ComponentHeliumFlash.held(player);
        if (skill == null || age >= skill.animationTicks || age < -1) {
            data.removeTag(ComponentHeliumFlash.ANIMATION);
            return;
        }
        player.swingProgress = Math.max(0, age) / (float) skill.animationTicks;
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (p == null || mc.gameSettings.hideGUI) return;
        ComponentHeliumFlash skill = ComponentHeliumFlash.held(p);
        if (skill == null) return;
        int cd = skill.cooldown(p), boost = skill.boost(p);
        int wait = (int) Math.max(0, p.getEntityData().getLong(CLICK) - p.ticksExisted);
        int time = ((boost > 0 ? boost : cd) + 1) / 2;
        String label = boost > 0 ? "§d氦闪强化 " : cd > 0 ? "§7氦闪冷却 " : "§b氦闪";
        if (time > 0) label += time / 10 + "." + time % 10 + " 秒";
        long flash = p.getEntityData().getLong(ComponentHeliumFlash.SUN_FLASH) - p.ticksExisted;
        if (flash > 0 && flash <= 14) label += "  §e红日触发";
        else if (ComponentHeliumFlash.redSun(p)) label += "  §6红日联动";
        int x = event.resolution.getScaledWidth() / 2, y = event.resolution.getScaledHeight() - 68;
        mc.fontRenderer.drawStringWithShadow(label, x - mc.fontRenderer.getStringWidth(label) / 2, y - 10, 0xFFFFFF);
        Gui.drawRect(x - 32, y, x + 32, y + 2, 0xBB181024);
        Gui.drawRect(x - 32, y, x + 32 - 64 * Math.min(wait, skill.swingTicks) / skill.swingTicks, y + 2,
            boost > 0 ? 0xFFFF89DF : 0xFF7BE5FF);
    }
}
