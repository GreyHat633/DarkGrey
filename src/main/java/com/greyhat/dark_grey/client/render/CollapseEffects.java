package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;

import com.greyhat.dark_grey.entity.EntityKingdomArc;

import static com.greyhat.dark_grey.client.render.RenderKingdomArc.noise;
import static com.greyhat.dark_grey.client.render.RenderKingdomArc.star;

/** 坍缩的外晕、沿途残雾和终点星尘。沿用剑气的两个绘制批次，不生成额外实体。 */
final class CollapseEffects {
    private static final double INTERVAL = 2.0;
    private static final double WAKE_TICKS = 16;
    private static final double GATHER = 4;

    private CollapseEffects() {}

    private static double ease(double t) {
        t = Math.min(1, Math.max(0, t));
        return t * t * (3 - 2 * t);
    }

    private static double endTime(EntityKingdomArc arc, double age) {
        return age - arc.reach() / arc.speed;
    }

    // 每隔两格留下一道位置固定的云纹。由经过这一点之后的时间决定扩张和衰减。
    private static double wakeAge(EntityKingdomArc arc, double age, int i) {
        return (age - i * INTERVAL / arc.speed) / WAKE_TICKS;
    }

    static void clouds(Tessellator m, EntityKingdomArc a, double age, double head,
        double brightness, CollapsePalette colors) {
        double power = colors.amount;
        double fade = 1 - ease(a.fadeProgress(age));
        if (fade > 0) {
            // 外晕扩展到主刃两侧，保留原有亮刃标示真实判定。
            band(m, a, head, age * 0.16, 1.06 + 0.30 * power, 0.64 + 1.45 * power,
                colors.halo, (64 + 75 * power) * brightness * fade);
        }
        if (a.speed <= 0) return; // 本地蓄力预览没有尾迹或终结效果。
        for (int i = (int) (head / INTERVAL); i > 0; i--) {
            double t = wakeAge(a, age, i);
            if (t >= 1) break;
            if (t <= 0) continue;
            double opacity = ease(t * 6) * (1 - ease(t));
            band(m, a, i * INTERVAL, 2.4 * i + t * 1.7, 0.92 + 0.30 * t, 0.7 + 1.45 * t,
                i % 2 == 0 ? 0xFF2239 : 0xF50E5F, 79 * opacity);
        }
        double elapsed = endTime(a, age);
        if (elapsed <= 0 || elapsed >= EntityKingdomArc.DUST_TICKS) return;
        double gather = ease(elapsed / GATHER);
        double burst = Math.max(0, (elapsed - GATHER) / (EntityKingdomArc.DUST_TICKS - GATHER));
        double spread = 1 - Math.pow(1 - burst, 3);
        double glow = gather * (1 - ease(burst));
        // 先压成一道暖色亮带，再向两翼展开，最后只留下微红的弥散星雾。
        band(m, a, head, 0.6 + 2 * burst, 1 - 0.34 * gather + 0.8 * spread,
            1.15 - 0.7 * gather + 2.55 * spread, 0xFF2147, 177 * glow);
        if (burst < 0.32) {
            band(m, a, head, 0.6, 1 - 0.34 * gather + 0.8 * spread, 0.23 + spread,
                0xFFA351, 222 * glow * (1 - ease(burst / 0.32)));
        }
    }

    private static void band(Tessellator m, EntityKingdomArc a, double front, double angle,
        double width, double height, int color, double opacity) {
        if (opacity < 1 || front <= 0) return;
        m.setColorRGBA_I(color, (int) opacity);
        double extent = Math.min(1, Math.sqrt(front / a.depth));
        for (int i = 0; i < 24; i++) {
            double u = i / 12.0 - 1, v = (i + 1) / 12.0 - 1;
            corner(m, a, front, angle, extent, width, height, u, -1);
            corner(m, a, front, angle, extent, width, height, v, -1);
            corner(m, a, front, angle, extent, width, height, v, 1);
            corner(m, a, front, angle, extent, width, height, u, 1);
        }
    }

    private static void corner(Tessellator m, EntityKingdomArc a, double front, double angle, double extent,
        double width, double height, double f, int side) {
        double u = f * extent, taper = 1 - f * f;
        double phase = 8.4 * f + angle;
        double x = u * a.span * 0.5 * width;
        double y = height * (side + 0.22 * Math.sin(phase)) * (0.32 + 0.68 * taper);
        double z = front - a.setback(u) - (1.15 + side * 0.84 + 0.24 * Math.cos(phase)) * taper;
        m.addVertexWithUV(x, y, Math.max(0.04, z), 0.5 + f * 0.5, 0.5 - side * 0.5);
    }

    static void dust(Tessellator m, EntityKingdomArc a, double age, double head, double density) {
        for (int i = (int) (head / INTERVAL); i > 0; i--) {
            double t = wakeAge(a, age, i);
            if (t >= 1) break;
            if (t <= 0) continue;
            double light = ease(t * 6) * (1 - ease(t));
            double dist = i * INTERVAL;
            double extent = Math.min(1, Math.sqrt(dist / a.depth));
            for (int j = 0; j < (int) (14 * density); j++) {
                int seed = i * 31 + j;
                double u = (2 * noise(seed) - 1) * extent;
                double z = dist - a.setback(u) - 1.2 * noise(seed + 313);
                if (z < 0.1) continue;
                double x = u * a.span * (0.48 + 0.11 * t);
                double y = (noise(seed + 331) - 0.5) * (1.2 + t * 2) + 0.25 * t;
                star(m, x, y, z, (j == 0 ? 0.1 : 0.045) * (1 - 0.55 * t),
                    j % 4 == 0 ? 0xFFBA75 : 0xFF3552, light * (0.7 + 0.3 * Math.cos(seed + age)));
            }
        }
        double elapsed = endTime(a, age);
        if (elapsed <= 0 || elapsed >= EntityKingdomArc.DUST_TICKS) return;
        double extent = Math.min(1, Math.sqrt(head / a.depth));
        double pull = ease(elapsed / GATHER);
        double t = Math.max(0, (elapsed - GATHER) / (EntityKingdomArc.DUST_TICKS - GATHER));
        double spread = 1 - Math.pow(1 - t, 3);
        double light = (1 - ease(t)) * ease(elapsed / 2);
        double flash = pull * (1 - ease(t * 4));
        if (flash > 0) star(m, 0, 0, Math.max(0.04, head - 0.48), 0.93 * flash, 0xFFE6B6, flash);
        // 按固定种子分配初始位置和速度。粉尘从弧线上散开，逐渐上浮、熄灭。
        for (int i = 0; i < (int) (210 * density); i++) {
            double u = extent * (noise(i + 89) * 2 - 1);
            double theta = i * 2.39996 + t * 0.77;
            double r = spread * (0.3 + 2.28 * noise(i + 381));
            double x = u * a.span * 0.5 * (1 - 0.34 * pull + 0.54 * spread) + r * Math.cos(theta);
            double y = (noise(i + 583) - 0.5) * (1 - 0.8 * pull) + r * Math.sin(theta) + 0.85 * t;
            double z = head - a.setback(u) - 0.2 - noise(i + 278) * (1.55 - pull + 2 * spread);
            if (z < 0.04) continue;
            double size = (i % 13 == 0 ? 0.17 : 0.043 + 0.045 * noise(i + 11)) * (1 - t * 0.72);
            int color = i % 7 == 0 ? 0xFFDF96 : i % 3 == 0 ? 0xFF7037 : 0xFF2341;
            star(m, x, y, z, size, color, light * (0.7 + 0.3 * Math.cos(i + elapsed * 0.78)));
        }
    }
}
