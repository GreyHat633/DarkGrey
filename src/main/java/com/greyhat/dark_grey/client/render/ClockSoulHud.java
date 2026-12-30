package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.component.ComponentSuspendedClockhand;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** 只读当前手中那一把时针的物品数据，不另行预测灵魂消耗或击杀奖励。 */
public final class ClockSoulHud {
    private static final int LIMIT = ComponentSuspendedClockhand.MAX_SOUL_VALUE;
    private static final int HALF = ComponentSuspendedClockhand.HALF_SOUL;

    private int displayed = -1;
    private String label;

    static String text(int souls) {
        String state = souls == 0 ? "  §c再击破碎"
            : souls == LIMIT ? "  §d愚者的倒悬"
            : souls >= HALF ? "  §e时停" : "";
        return "灵魂 §f" + souls + " §7/ " + LIMIT + state;
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.gameSettings.hideGUI || mc.currentScreen != null
            || !player.isEntityAlive() || player.isPlayerSleeping()) return;
        ItemStack stack = player.getHeldItem();
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof IRPGItemContainer)
            || !"suspended_clockhand".equals(((IRPGItemContainer) stack.getItem()).getRpgItemId())) return;

        int souls = ComponentSuspendedClockhand.getSoulValue(stack);
        if (souls != displayed) {
            label = text(souls);
            displayed = souls;
        }
        int tint = souls == 0 ? 0xFF8073 : souls == LIMIT ? 0xE2B2FF : souls >= HALF ? 0xFFDA80 : 0x93DEFF;
        int center = event.resolution.getScaledWidth() / 2;
        int occupied = Math.max(GuiIngameForge.left_height, GuiIngameForge.right_height);
        int y = Math.max(5, event.resolution.getScaledHeight() - Math.max(80, occupied + 18));
        int width = mc.fontRenderer.getStringWidth(label);
        int half = Math.max(62, (width + 1) / 2);
        int left = center - half;
        int right = center + half;
        // 仅满罐时填满进度条，正中刻度对应半罐。
        int fill = souls == 0 ? 0 : Math.max(1, 2 * half * souls / LIMIT);
        Gui.drawRect(left - 4, y - 3, right + 4, y + 15, 0xA0151120);
        Gui.drawRect(left, y + 10, right, y + 12, 0xFF514659);
        if (fill > 0) Gui.drawRect(left, y + 10, left + fill, y + 12, 0xFF000000 | tint);
        Gui.drawRect(center, y + 9, center + 1, y + 13, 0xFFFFEACA);
        mc.fontRenderer.drawStringWithShadow(label, center - width / 2, y, tint);
    }
}
