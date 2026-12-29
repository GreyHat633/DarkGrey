package com.greyhat.dark_grey.combat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

/** 冲刺轨迹和碰撞检查由两端共用，移动不写回视角。 */
public final class KingdomRush {
    public static final int TICKS = 4;
    private KingdomRush() {}

    /** 起步、加速、收势。标准 8 格冲刺的四步为 1.55、2.45、2.45、1.55 格。 */
    public static double fraction(double ticks) {
        double t = Math.max(0, Math.min(1, ticks / TICKS));
        return t * (0.4 + 0.6 * t * (3 - 2 * t));
    }

    public static double clearDistance(EntityPlayer p, double fx, double fz, double limit) {
        AxisAlignedBB start = p.boundingBox.contract(0.001, 0.001, 0.001);
        double d = 0;
        while (d < limit) {
            double next = Math.min(d + 0.16, limit);
            // 只测试这一小段的扫掠盒，避免斜向冲刺掠过墙角。
            AxisAlignedBB step = start.getOffsetBoundingBox(fx * d, 0, fz * d)
                .addCoord(fx * (next - d), 0, fz * (next - d));
            if (!KingdomCombat.loaded(p.worldObj, step) || !p.worldObj.func_147461_a(step).isEmpty()) break;
            d = next;
        }
        return d;
    }
}
