package com.greyhat.dark_grey.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.input.Mouse;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.client.render.KingdomBladeRenderer;
import com.greyhat.dark_grey.client.render.KingdomHud;
import com.greyhat.dark_grey.client.render.RenderKingdomArc;
import com.greyhat.dark_grey.combat.KingdomCombat;
import com.greyhat.dark_grey.component.ComponentAshKingdom;
import com.greyhat.dark_grey.entity.EntityKingdomArc;
import com.greyhat.dark_grey.network.ItanisModeSwitchMessage;
import com.greyhat.dark_grey.network.KingdomChargeMessage;
import com.greyhat.dark_grey.network.KingdomStatusMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 按下只开始计时，松开后才决定普通挥剑或蓄力释放。 */
public final class KingdomChargeInput {
    public static final KingdomChargeInput INSTANCE = new KingdomChargeInput();
    private static final int TAP_MS = 200;
    private EntityPlayer owner;
    private ItemStack stack;
    private ComponentAshKingdom skill;
    private int slot, sequence, started, confirmed;
    private long pressed;
    private EntityKingdomArc preview;

    private void send(int action) {
        DarkGrey.NETWORK.sendToServer(new KingdomChargeMessage(action, slot, sequence));
    }

    private void clear() {
        owner = null;
        stack = null;
        skill = null;
        preview = null;
        confirmed = 0;
    }

    private boolean valid(Minecraft mc) {
        return owner != null && mc.thePlayer == owner && mc.theWorld == owner.worldObj && owner.isEntityAlive()
            && mc.currentScreen == null && mc.inGameHasFocus && !owner.isPlayerSleeping()
            && owner.inventory.currentItem == slot && owner.getCurrentEquippedItem() == stack
            && !KingdomHud.INSTANCE.locked(owner);
    }

    private void cancel(Minecraft mc) {
        if (owner != null && owner == mc.thePlayer && mc.theWorld != null) send(KingdomChargeMessage.CANCEL);
        clear();
    }

    public boolean mouse(MouseEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (event.button == 1 && event.buttonstate && owner != null) cancel(mc);
        if (event.button != 0) return false;
        if (!event.buttonstate && owner != null) {
            if (valid(mc)) release(mc);
            else cancel(mc);
            return true;
        }
        if (!event.buttonstate || p == null || mc.currentScreen != null || !mc.inGameHasFocus
            || !KingdomCombat.held(p)) return false;
        if (owner != null || KingdomHud.INSTANCE.locked(p)) return true;
        ItemStack item = p.getCurrentEquippedItem();
        for (Object part : ((IRPGItemContainer) item.getItem()).getAllComponents()) {
            if (!(part instanceof ComponentAshKingdom)) continue;
            skill = (ComponentAshKingdom) part;
            owner = p;
            stack = item;
            slot = p.inventory.currentItem;
            started = p.ticksExisted;
            pressed = Minecraft.getSystemTime();
            sequence++;
            send(KingdomChargeMessage.BEGIN);
            break;
        }
        return true;
    }

    private void release(Minecraft mc) {
        EntityPlayer p = owner;
        boolean tap = Minecraft.getSystemTime() - pressed < TAP_MS;
        IRPGItemContainer container = (IRPGItemContainer) stack.getItem();
        boolean full = confirmed >= skill.chargeTicks || p.ticksExisted - started >= skill.chargeTicks;
        send(tap || !full ? KingdomChargeMessage.CANCEL : KingdomChargeMessage.RELEASE);
        clear();
        if ((!tap && !full) || !KingdomBladeRenderer.press(p, container, !tap)) return;
        p.swingItem();
        if (!tap) return;
        // 单击实体仍走原版交互距离检查、近战事件和命中回调。
        Entity target = mc.objectMouseOver == null ? null : mc.objectMouseOver.entityHit;
        if (target != null && target != p && !target.isDead) mc.playerController.attackEntity(p, target);
        else DarkGrey.NETWORK.sendToServer(new ItanisModeSwitchMessage());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (owner == null || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!valid(mc) || !Mouse.isButtonDown(0)) {
            cancel(mc);
            return;
        }
        if ((owner.ticksExisted - started) % 10 == 0) send(KingdomChargeMessage.HOLD);
    }

    public void sync(KingdomStatusMessage message) {
        if (owner == null || message.sequence != sequence || message.chargeTicks <= 0) return;
        if (confirmed < skill.chargeTicks && message.charge >= skill.chargeTicks) {
            owner.playSound("random.orb", 0.65F, 1.3F);
        }
        confirmed = message.charge;
    }

    public boolean visible() {
        return owner != null && Minecraft.getSystemTime() - pressed >= TAP_MS;
    }

    public int percent() {
        return !visible() ? 0 : Math.min(100, confirmed * 100 / Math.max(1, skill.chargeTicks));
    }

    @SubscribeEvent
    public void preview(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!visible() || !valid(mc) || mc.renderViewEntity != owner) return;
        if (preview == null) {
            preview = new EntityKingdomArc(owner.worldObj);
            preview.charged = true;
        }
        float t = event.partialTicks;
        double progress = Math.min(1, (confirmed + t) / skill.chargeTicks);
        Vec3 dir = owner.getLook(t).normalize();
        preview.fx = dir.xCoord;
        preview.fy = dir.yCoord;
        preview.fz = dir.zCoord;
        preview.span = skill.waveLength + (skill.chargedLength - skill.waveLength) * progress;
        preview.depth = skill.waveWidth + (skill.chargedWidth - skill.waveWidth) * progress;
        // 蓄力时将弧面收在持剑者附近，避免满蓄力的刃尖预先伸出十格。
        preview.depth *= .30;
        preview.range = preview.depth + 1.05;
        preview.speed = 0;
        double offsetY = owner.boundingBox.minY - owner.posY + owner.height * 0.64;
        RenderKingdomArc.drawCharge(preview, offsetY, owner.ticksExisted + t, progress);
    }
}
