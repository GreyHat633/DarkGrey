package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import com.greyhat.dark_grey.combat.KingdomCombat;
import com.greyhat.dark_grey.network.KingdomStatusMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class KingdomHud {

    public static final KingdomHud INSTANCE = new KingdomHud();
    private KingdomStatusMessage status;
    private int received;
    private EntityPlayer owner;

    public void update(KingdomStatusMessage next) {
        owner = Minecraft.getMinecraft().thePlayer;
        if (owner == null) return;
        received = owner.ticksExisted;
        status = next;
        com.greyhat.dark_grey.client.event.KingdomChargeInput.INSTANCE.sync(next);
        if (next.rift > 0 && KingdomCombat.held(owner)) {
            net.minecraft.client.settings.KeyBinding.setKeyBindState(
                Minecraft.getMinecraft().gameSettings.keyBindAttack.getKeyCode(), false);
        }
    }

    boolean guarding(EntityPlayer p) {
        return owner==p && status!=null && p.ticksExisted-received<status.guard && status.guard>0;
    }

    public boolean locked(EntityPlayer player) {
        return owner == player && status != null && status.rift > 0 && player.ticksExisted - received < status.rift;
    }

    private static String seconds(int ticks) {
        int tenths = (ticks + 1) / 2;
        return tenths / 10 + "." + tenths % 10 + "s";
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || status == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (owner == null || owner != mc.thePlayer || owner.ticksExisted - received > Math.max(24, status.rift)) {
            status = null;
            owner = null;
            return;
        }
        if (mc.gameSettings.hideGUI || !owner.isEntityAlive() || !KingdomCombat.held(owner)) return;
        String ability;
        if (status.rift > 0) {
            ability = "§d无限大撕裂 §f" + seconds(status.rift)
                + (status.dash > 0 ? " §7冷却 " + seconds(status.dash) : " §b右键就绪");
        } else if (status.guard > 0) {
            ability = "§b格挡中 " + seconds(status.guard);
        } else if (status.cooldown > 0) {
            ability = "§7格挡 " + seconds(status.cooldown);
        } else {
            ability = "§b格挡就绪";
        }
        String line = status.rift > 0 ? "§7左键锁定   " + ability
            : (status.cooldown > 0 && status.guard == 0 ? "§7剑势暂停   " : "§9剑势 §f" + status.count
                + "§7/" + status.required + "   ") + ability;
        int y = event.resolution.getScaledHeight() - 68;
        com.greyhat.dark_grey.client.event.KingdomChargeInput input =
            com.greyhat.dark_grey.client.event.KingdomChargeInput.INSTANCE;
        boolean charging = status.rift == 0 && input.visible();
        int percent = charging ? input.percent() : 0;
        if (charging) {
            line = percent == 100 ? "✦ 坍缩 §f已蓄满 · 松开发射" : "坍缩 §f" + percent + "% §7· 松开取消";
        }
        int tint = charging ? CollapsePalette.at(percent / 100.0).label : 0xFFFFFF;
        int x = event.resolution.getScaledWidth() / 2;
        int half = mc.fontRenderer.getStringWidth(line) / 2;
        Gui.drawRect(x - half - 4, y - 3, x + half + 4, y + 12, 0x880A0A21);
        int fill = charging ? 2 * half * percent / 100 : 2 * half * status.count / Math.max(1, status.required);
        Gui.drawRect(x - half, y + 10, x - half + fill, y + 11, charging ? (0xFF000000 | tint) : 0xFF9085FF);
        mc.fontRenderer.drawStringWithShadow(line, x - half, y, tint);
    }
}
