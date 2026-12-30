package com.greyhat.dark_grey.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import com.greyhat.dark_grey.combat.KingdomCombat;
import com.greyhat.dark_grey.combat.KingdomRush;
import com.greyhat.dark_grey.network.KingdomDashMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 原版玩家移动包自动上报每一步。碰撞、重力和插值都由游戏处理。 */
public final class KingdomStride {
    public static final KingdomStride INSTANCE = new KingdomStride();

    private EntityPlayer runner;
    private KingdomDashMessage dash;
    private double startX, startZ;
    private int elapsed;

    public void begin(KingdomDashMessage message) {
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        double length = Math.hypot(message.dx, message.dz);
        if (p == null || !p.isEntityAlive() || !KingdomCombat.held(p) || message.dimension != p.dimension
            || !Double.isFinite(length) || length < 0.01 || length > 24.001) return;
        com.greyhat.dark_grey.client.render.WeaponMotion.dash(p);
        runner = p;
        dash = message;
        startX = p.posX;
        startZ = p.posZ;
        elapsed = 0;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.player.worldObj.isRemote || runner == null) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (runner != p || !p.isEntityAlive() || !KingdomCombat.held(p) || p.isRiding() || p.isPlayerSleeping()
            || p.dimension != dash.dimension) {
            runner = null;
            return;
        }
        if (event.player != p) return;
        double t = KingdomRush.fraction(++elapsed);
        double dx = startX + dash.dx * t - p.posX, dz = startZ + dash.dz * t - p.posZ;
        double d = Math.hypot(dx, dz);
        double expected = Math.hypot(dash.dx, dash.dz) * (t - KingdomRush.fraction(elapsed - 1));
        if (d > expected + 0.85 || d < 0.001) {
            runner = null;
            return;
        }
        double safe = KingdomRush.clearDistance(p, dx / d, dz / d, d);
        double x = p.posX, z = p.posZ;
        p.motionX = p.motionZ = 0;
        p.moveEntity(dx / d * safe, 0, dz / d * safe);
        if (elapsed >= KingdomRush.TICKS || safe + 0.001 < d
            || Math.hypot(p.posX - x - dx, p.posZ - z - dz) > 0.05) runner = null;
    }
}
