package com.greyhat.dark_grey.client.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.component.ComponentUndergroundSun;
import com.greyhat.dark_grey.entity.EntityUndergroundSunOrb;
import com.greyhat.dark_grey.network.SunLaunchInput;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** 使用已同步的光球实体。客户端生成数据只有主人实体编号，不含 UUID。 */
public final class SunOrbHud {
    public static final SunOrbHud INSTANCE = new SunOrbHud();
    private final List<EntityUndergroundSunOrb> tracked = new ArrayList<>();

    @SubscribeEvent
    public void join(EntityJoinWorldEvent event) {
        if (!event.world.isRemote || !(event.entity instanceof EntityUndergroundSunOrb)) return;
        EntityUndergroundSunOrb orb = (EntityUndergroundSunOrb) event.entity;
        // 加入世界时生成数据可能尚未读完，在使用时再判断归属。
        for (int i = tracked.size() - 1; i >= 0; i--) {
            EntityUndergroundSunOrb old = tracked.get(i);
            if (old == orb) return;
            if (old.isDead || old.getOrbState() == EntityUndergroundSunOrb.STATE_FLYING
                || old.worldObj == orb.worldObj && old.getEntityId() == orb.getEntityId()) tracked.remove(i);
        }
        tracked.add(orb);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) tracked.removeIf(orb -> orb.worldObj == event.world);
    }

    private int count(EntityPlayer player, boolean forLaunch) {
        int total = 0;
        for (int i = tracked.size() - 1; i >= 0; i--) {
            EntityUndergroundSunOrb orb = tracked.get(i);
            if (orb.isDead || orb.getOrbState() != EntityUndergroundSunOrb.STATE_FOLLOWING
                || orb.worldObj != player.worldObj || player.worldObj.getEntityByID(orb.getEntityId()) != orb) {
                tracked.remove(i);
            } else if (orb.getOwnerEntity() == player && (!forLaunch || orb.supportsLinkedLaunch())) {
                total++;
            }
        }
        return total;
    }

    public void press(MouseEvent event) {
        if (event.button != 0 || !event.buttonstate || tracked.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || !mc.inGameHasFocus || mc.currentScreen != null || !player.isEntityAlive()
            || player.isPlayerSleeping()) return;
        ItemStack held = player.getHeldItem();
        if (held == null || held.stackSize <= 0 || ComponentUndergroundSun.isSun(held)) return;
        if (count(player, true) > 0) DarkGrey.NETWORK.sendToServer(new SunLaunchInput());
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.gameSettings.hideGUI || mc.currentScreen != null
            || !player.isEntityAlive() || player.isPlayerSleeping()) return;
        int stored = count(player, false);
        if (stored == 0 && !ComponentUndergroundSun.isSun(player.getHeldItem())) return;
        ComponentUndergroundSun skill = ComponentUndergroundSun.registered();
        if (skill == null) return;
        int max = skill.capacity();

        // 固定在快捷栏右侧，让出中间的时针、剑势、蓄力等提示。
        int width = event.resolution.getScaledWidth();
        int left = width / 2 + 97;
        int room = width - left - 4;
        int y = event.resolution.getScaledHeight() - 18;
        String value = stored + "/" + max;
        String line = "地底太阳 " + value;
        if (mc.fontRenderer.getStringWidth(line) + 8 > room) line = "光球 " + value;
        if (mc.fontRenderer.getStringWidth(line) + 8 > room) line = value;
        int textWidth = mc.fontRenderer.getStringWidth(line);
        int span = Math.min(room, Math.max(52, textWidth + 8));
        if (span < textWidth) return;
        int tint = stored == 0 ? 0xC0AF93 : stored >= max ? 0xFFF3A7 : 0xFFCE74;
        Gui.drawRect(left, y - 3, left + span, y + 15, 0xAC21161B);
        mc.fontRenderer.drawStringWithShadow(line, left + (span - textWidth) / 2, y, tint);
        for (int i = 0; i < max; i++) {
            int x = left + 3 + (span - 5) * i / max;
            int end = left + 2 + (span - 5) * (i + 1) / max;
            Gui.drawRect(x, y + 10, end, y + 12, i < stored ? 0xFFFFBF4D : 0xFF675142);
        }
    }
}
