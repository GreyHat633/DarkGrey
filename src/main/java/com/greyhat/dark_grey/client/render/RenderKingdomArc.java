package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.combat.KingdomRush;
import com.greyhat.dark_grey.entity.EntityKingdomArc;

/** Curved nebula texture underneath the luminous edge, spiral arms and twinkling stars. */
public final class RenderKingdomArc extends Render {

    private static final ResourceLocation NEBULA = new ResourceLocation(
        "dark_grey", "textures/effects/kingdom_nebula.png");
    private static final int[] COLORS = CollapsePalette.at(0).edge;
    private static final int[] CRIMSON = CollapsePalette.at(1).edge;
    private static final double[] EDGE = { 1.0, 0.68, 0.4, 0.19, 0.08, 0.0 };
    private static final int[] ALPHA = { 0, 38, 76, 160, 230, 248 };

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityKingdomArc)) return;
        EntityKingdomArc arc = (EntityKingdomArc) entity;
        draw(arc, x, y, z, arc.ticksExisted + partial, 1, CollapsePalette.at(arc.charged ? 1 : 0));
    }

    /** 本地预览不加入实体列表，也不触发服务端伤害。 */
    public static void drawCharge(EntityKingdomArc arc, double offsetY, double age, double progress) {
        double brightness = 0.24 + progress * 0.40 + 0.055 * Math.sin(age * 0.29);
        draw(arc, 0, offsetY, 0, age, brightness, CollapsePalette.at(progress));
    }

    private static void draw(EntityKingdomArc arc, double x, double y, double z, double age, double brightness,
        CollapsePalette colors) {
        int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
        double density = Math.min(1, Config.particleDensity) * (setting == 2 ? 0 : setting == 1 ? 0.5 : 1);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT
            | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotated(Math.toDegrees(Math.atan2(arc.fx, arc.fz)), 0, 1, 0);
            GL11.glRotated(-Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, arc.fy)))), 1, 0, 0);
            // 仅压缩本地蓄力预览的纵深。两翼继续展开，雾气和刃尖一起留在手边。
            // 使用刃面自己的坐标轴，仰视、俯视都不会改变和身体之间的距离。
            if (arc.charged && arc.isWave() && arc.speed == 0 && arc.range > 0) {
                GL11.glTranslated(0, 0, .50);
                GL11.glScaled(1, .40, (.64 + .18 * colors.amount) / arc.range);
            }
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            Tessellator mesh = Tessellator.instance;
            if (arc.impact) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glRotated(-32, 0, 0, 1);
                mesh.startDrawingQuads();
                mesh.setBrightness(0xF000F0);
                flash(mesh, age, density, arc.charged);
                mesh.draw();
                return;
            }
            Minecraft.getMinecraft().getTextureManager().bindTexture(NEBULA);
            mesh.startDrawingQuads();
            mesh.setBrightness(0xF000F0);
            if (arc.trail) trailClouds(mesh, arc, age);
            else {
                if (arc.fadeProgress(age) < 1) arcClouds(mesh, arc, age, brightness, colors);
                if (arc.charged) CollapseEffects.clouds(mesh, arc, age, head(arc, age), brightness, colors);
            }
            mesh.draw();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            mesh.startDrawingQuads();
            mesh.setBrightness(0xF000F0);
            if (arc.trail) nebula(mesh, arc, age, density);
            else {
                if (arc.fadeProgress(age) < 1) blade(mesh, arc, age, density, brightness, colors);
                if (arc.charged && arc.speed > 0 && density > 0) {
                    double tip = head(arc, age);
                    double weight = (1 - arc.fadeProgress(age)) * Math.min(1, tip / 1.4);
                    // 星点仅标记真正造成伤害的刃锋，后面的雾气自然淡出。
                    for (int i=-3; i<=3 && weight>0; i++) {
                        double u=i/3.0, d=tip-arc.setback(u);
                        if(d>.05) star(mesh, u*arc.span*.5, 0, d,
                            i==0?.155:.09, colors.spark, weight*.88);
                    }
                    CollapseEffects.dust(mesh, arc, age, tip, density);
                }
            }
            mesh.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static double dissolve(double t) {
        return 1 - t * t * (3 - 2 * t);
    }

    private static double trailAge(double age) {
        return Math.min(1, Math.max(0, (age - KingdomRush.TICKS)
            / (EntityKingdomArc.TRAIL_TICKS - KingdomRush.TICKS)));
    }

    private static double head(EntityKingdomArc a, double age) {
        if (a.speed == 0) return a.range;
        return Math.min(a.reach(), (a.charged ? Math.max(0, age - .5) : age + .2) * a.speed);
    }

    // 主刃后方两道分叉光丝随剑气运动，散开时逐渐断为星点。
    private static void filaments(Tessellator m, EntityKingdomArc a, double head, double age,
        double extent, double decay, CollapsePalette colors) {
        for (int sign = -1; sign <= 1; sign += 2) {
            for (int i = 0; i < 48; i++) {
                double u = extent * (i / 24.0 - 1), v = extent * ((i + 1) / 24.0 - 1);
                filament(m, a, head, age, u, sign, 0, decay, colors);
                filament(m, a, head, age, v, sign, 0, decay, colors);
                filament(m, a, head, age, v, sign, 1, decay, colors);
                filament(m, a, head, age, u, sign, 1, decay, colors);
            }
        }
    }

    private static void filament(Tessellator m, EntityKingdomArc a, double head, double age, double u,
        int sign, int edge, double decay, CollapsePalette colors) {
        double taper = 1 - u * u;
        double phase = 10 * u - age * 0.87 + sign * 2;
        double y = sign * (0.19 + 0.095 * Math.sin(phase) + edge * 0.078 + 0.42 * decay) * taper
            * (1 + 1.8 * colors.amount);
        double z = head - a.setback(u) - (0.5 + 0.26 * Math.cos(phase) + 0.32 * edge) * taper;
        double light = (a.speed == 0 ? 0.45 : 1) * dissolve(decay) * taper * (0.66 + 0.34 * Math.cos(phase - 0.6));
        m.setColorRGBA_I(sign > 0 ? colors.upper : colors.lower, edge == 0 ? (int) (210 * light) : 0);
        m.addVertex(u * a.span * 0.5, y, Math.max(0, z));
    }

    private static void flash(Tessellator m, double age, double density, boolean red) {
        double t = Math.min(1, age / EntityKingdomArc.FLASH_TICKS);
        double light = (1 - t) * (1 - t);
        // 只在该次挥剑首次命中时产生十字斩光。环和碎星没有二次伤害。
        star(m, 0, 0, -0.08, 0.76 * light, red ? 0xFFE6B1 : 0xD7FBFF, light);
        for (int i = 0; i < 32; ++i) {
            double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
            double r = 0.08 + Math.sqrt(t) * 0.94;
            m.setColorRGBA_I(red ? 0xFF4636 : 0xBCA3FF, (int) (230 * light));
            m.addVertex(r * Math.cos(a), r * Math.sin(a), -0.05);
            m.addVertex(r * Math.cos(b), r * Math.sin(b), -0.05);
            m.setColorRGBA_I(red ? 0xB30015 : 0x5379FF, 0);
            m.addVertex((r + 0.15) * Math.cos(b), (r + 0.15) * Math.sin(b), -0.05);
            m.addVertex((r + 0.15) * Math.cos(a), (r + 0.15) * Math.sin(a), -0.05);
        }
        for (int i = 0; i < (int) (23 * density); ++i) {
            double angle = i * 2.4, dx = Math.cos(angle), dy = Math.sin(angle);
            double r = Math.sqrt(t) * (0.5 + noise(i + 38) * 0.94);
            double w = 0.034 * (1 - t), z = -0.15 - t * noise(i);
            m.setColorRGBA_I((red ? CRIMSON : COLORS)[2 + i % 3], (int) (255 * (1 - t)));
            m.addVertex(dx * r, dy * r, z);
            m.addVertex(dx * r * 0.75 - dy * w, dy * r * 0.75 + dx * w, z);
            m.addVertex(dx * r * 0.42, dy * r * 0.42, z);
            m.addVertex(dx * r * 0.75 + dy * w, dy * r * 0.75 - dx * w, z);
        }
    }

    private static void arcClouds(Tessellator m, EntityKingdomArc a, double age, double brightness,
        CollapsePalette colors) {
        double head = head(a, age);
        double extent = Math.min(1, Math.sqrt(head / a.depth));
        double decay = a.fadeProgress(age);
        double fade = dissolve(decay);
        m.setColorRGBA_I(colors.cloud, (int) (221 * fade * brightness));
        for (int i = 0; i < 40; i++) {
            double u = i / 20.0 - 1, v = (i + 1) / 20.0 - 1;
            for (int j = 0; j < 5; j++) {
                cloudEdge(m, a, head, age, extent, u, j / 5.0);
                cloudEdge(m, a, head, age, extent, v, j / 5.0);
                cloudEdge(m, a, head, age, extent, v, (j + 1) / 5.0);
                cloudEdge(m, a, head, age, extent, u, (j + 1) / 5.0);
            }
        }
    }

    private static void cloudEdge(Tessellator m, EntityKingdomArc a, double head, double age, double extent,
        double s, double v) {
        double u = s * extent, taper = 1 - u * u;
        double ripple = Math.sin(8 * u + 4 * v + age * 0.48) * 0.09;
        double y = (0.34 - 0.73 * v + ripple) * taper * (1 + a.fadeProgress(age)) * (a.charged ? 1.6 : 1);
        double z = head - a.setback(u) - v * Math.min(a.charged ? 4.4 : 2.1, a.depth * 0.7) * taper;
        m.addVertexWithUV(u * a.span * 0.5, y, Math.max(0, z), s * 0.5 + 0.5, v);
    }

    private static void trailClouds(Tessellator m, EntityKingdomArc a, double age) {
        double time = trailAge(age);
        double length = a.range * KingdomRush.fraction(age);
        double flare = Math.min(1, Math.max(0, age - KingdomRush.TICKS + 1)) * dissolve(Math.min(1, time * 2.8));
        double fade = dissolve(time);
        // Crossing planes keep the cloud visible both from the side and from above.
        for (int k = 0; k < 2; ++k) {
            m.setColorRGBA_I(k == 0 ? 0xF0B8FF : 0x89BDFF, (int) (208 * fade));
            for (int i = 0; i < 24; ++i) {
                double u = i / 24.0, v = (i + 1) / 24.0;
                cloudPlane(m, length, time, k, u, -1);
                cloudPlane(m, length, time, k, v, -1);
                cloudPlane(m, length, time, k, v, 1);
                cloudPlane(m, length, time, k, u, 1);
            }
        }
        // Keep the warm center below the crosshair as the spiral expands.
        if (flare <= 0) return;
        m.setColorRGBA_I(0xFFEDF8, (int) (155 * flare));
        double radius = 1.12 + time * 0.7;
        double theta = -0.35 + time * 0.85;
        for (int corner = 0; corner < 4; corner++) {
            double u = corner == 0 || corner == 3 ? -1 : 1;
            double v = corner < 2 ? -1 : 1;
            double x = radius * (u * Math.cos(theta) - 0.55 * v * Math.sin(theta));
            double y = radius * (u * Math.sin(theta) + 0.55 * v * Math.cos(theta));
            m.addVertexWithUV(x, y - 0.09, a.range + 1.45, u * 0.5 + 0.5, 0.5 - v * 0.5);
        }
    }

    private static void cloudPlane(Tessellator m, double length, double time, int k, double t, int side) {
        double angle = 2.8 * t + k * Math.PI / 2 + time * 1.1;
        double r = side * (1.0 + time * 0.6 + 0.15 * Math.sin(t * 9));
        m.addVertexWithUV(Math.cos(angle) * r, Math.sin(angle) * r, t * length, t, (side + 1) * 0.5);
    }

    private static void blade(Tessellator m, EntityKingdomArc a, double age, double density, double brightness,
        CollapsePalette colors) {
        double head = head(a, age);
        double decay = a.fadeProgress(age);
        double fade = dissolve(decay) * brightness;
        double core = fade * (1 - decay);
        // Reveal the tips as the arc leaves the player, never extending behind them.
        double extent = Math.min(1, Math.sqrt(head / a.depth));
        for (int i = 0; i < 48; ++i) {
            double u = extent * (i / 24.0 - 1), v = extent * ((i + 1) / 24.0 - 1);
            for (int layer = 0; layer < COLORS.length; layer++) {
                edge(m, a, head, u, layer, core, colors);
                edge(m, a, head, v, layer, core, colors);
                edge(m, a, head, v, layer + 1, core, colors);
                edge(m, a, head, u, layer + 1, core, colors);
            }
            // A vertical glow keeps the cutting edge visible from the wielder's eye level.
            for (int side = -1; side <= 1; side += 2) {
                rim(m, a, head, u, 0, fade, colors);
                rim(m, a, head, v, 0, fade, colors);
                rim(m, a, head, v, side, fade, colors);
                rim(m, a, head, u, side, fade, colors);
            }
        }
        filaments(m, a, head, age, extent, decay, colors);
        for (int i = 0; i < (int) ((a.charged ? 138 : 78) * density); i++) {
            double u = extent * (2 * noise(i + 9) - 1);
            double z = head - a.setback(u) - noise(i + 109) * (1.9 - u * u) * (a.charged ? 1.8 : 1);
            if (z < 0) continue;
            double y = (noise(i + 219) - 0.5) * 0.72 + Math.sin(age * 0.7 + i) * 0.08;
            y *= 1 + 2.2 * colors.amount;
            double size = (i % 7 == 0 ? 0.105 : 0.043) * (0.72 + 0.28 * Math.cos(age * 1.5 + i));
            double drift = decay * (0.45 + 0.8 * noise(i + 11));
            double glow = Math.sqrt(fade) * (0.70 + 0.30 * Math.sin(i + age * 1.42));
            star(m, u * (a.span * (0.5 + 0.09 * colors.amount) + drift), y + drift * Math.sin(i * 3.7) + decay * 0.25,
                z - drift * 0.5, size * (1 + 0.3 * decay) * (a.charged ? 1.45 : 1),
                i % 8 == 0 ? colors.accent : colors.edge[1 + i % 4], glow);
        }
    }

    private static void edge(Tessellator m, EntityKingdomArc a, double head, double u, int k, double fade, CollapsePalette colors) {
        double taper = 1 - u * u;
        double lag = EDGE[k] * Math.min(1.65, a.depth * 0.55) * taper;
        m.setColorRGBA_I(colors.edge[Math.min(4, k)], (int) (fade * ALPHA[k]));
        m.addVertex(u * a.span * 0.5, u * 0.08 - 0.06 * lag, Math.max(0, head - a.setback(u) - lag));
    }

    private static void rim(Tessellator m, EntityKingdomArc a, double head, double u, int side, double fade, CollapsePalette colors) {
        m.setColorRGBA_I(side == 0 ? colors.rim : colors.outer,
            side == 0 ? (int) (fade * 195) : 0);
        m.addVertex(u * a.span * 0.5, 0.08 * u + side * (a.charged ? 0.38 : 0.21) * (1 - u * u), head - a.setback(u));
    }

    private static void nebula(Tessellator m, EntityKingdomArc a, double age, double density) {
        double time = trailAge(age);
        double length = a.range * KingdomRush.fraction(age);
        double flare = Math.min(1, Math.max(0, age - KingdomRush.TICKS + 1)) * dissolve(Math.min(1, time * 2.8));
        double fade = dissolve(time);
        for (int ribbon = 0; ribbon < 7; ++ribbon) {
            for (int i = 0; i < 36; i++) {
                double u = i / 36.0, v = (i + 1) / 36.0;
                strand(m, length, ribbon, u, 0, time, fade);
                strand(m, length, ribbon, v, 0, time, fade);
                strand(m, length, ribbon, v, 1, time, fade);
                strand(m, length, ribbon, u, 1, time, fade);
            }
        }
        for (int i = 0; i < (int) (120 * density); i++) {
            double angle = 6.283 * noise(i + 5) + time;
            double radius = (0.2 + noise(i + 161)) * (0.65 + time);
            double z = noise(i + 307) * length + time;
            // A brief burst at the endpoint also reads from the first-person camera.
            if (i % 4 == 0 && flare > 0) {
                z = a.range + 0.65 + noise(i + 490) * 1.3;
                radius += 0.45;
            }
            star(m, radius * Math.cos(angle), radius * Math.sin(angle) + 0.28, z,
                (i % 6 == 0 ? 0.13 : 0.055) * (1 - time), i % 9 == 0 ? 0xFF97DD : COLORS[1 + i % 4],
                Math.sqrt(fade));
        }
        star(m, 0, -0.09, a.range + 1.45, 0.19 * flare, 0xFFE4B7, flare);
    }

    private static void strand(Tessellator m, double length, int ribbon, double t, int edge, double time, double fade) {
        double angle = t * 8.7 + ribbon * 2.4 + time * 1.8;
        double width = ribbon < 3 ? 0.48 : 0.115;
        double r = (0.22 + 0.07 * ribbon + edge * width + time * 0.48) * (0.5 + 0.5 * Math.sin(Math.PI * t));
        m.setColorRGBA_I(COLORS[ribbon % 4], edge == 0 ? (int) (fade * (ribbon < 3 ? 115 : 238)) : 0);
        m.addVertex(Math.cos(angle) * r, Math.sin(angle) * r, t * length);
    }

    static double noise(int i) {
        double n = Math.sin(i * 76.37) * 7324.792;
        return n - Math.floor(n);
    }

    static void star(Tessellator m, double x, double y, double z, double r, int color, double fade) {
        m.setColorRGBA_I(color, (int) (255 * fade));
        m.addVertex(x - r, y, z);
        m.addVertex(x, y - r * 0.22, z);
        m.addVertex(x + r, y, z);
        m.addVertex(x, y + r * 0.22, z);
        m.addVertex(x, y - r * 1.25, z);
        m.addVertex(x + r * 0.22, y, z);
        m.addVertex(x, y + r * 1.25, z);
        m.addVertex(x - r * 0.22, y, z);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return NEBULA; }
}
