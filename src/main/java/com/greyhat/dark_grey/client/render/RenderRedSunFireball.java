package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.entity.EntityRedSunFireball;

/** 红日与氦闪共用熔融球面和日冕。只读取实体大小和进度，不改原有蓄力和运动。 */
public final class RenderRedSunFireball extends Render {
    static final ResourceLocation SUN = new ResourceLocation("dark_grey", "textures/effects/helium_sun.png");
    private static final double TAU = Math.PI * 2;

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityRedSunFireball)) return;
        EntityRedSunFireball sun = (EntityRedSunFireball) entity;
        drawSun(x, y + entity.height * 0.5, z, sun.getCurrentSize() * 0.5,
            entity.ticksExisted + partial, sun.getChargeProgress(), true);
    }

    static double density() {
        int particles = Minecraft.getMinecraft().gameSettings.particleSetting;
        return Math.min(1, Math.max(0, Config.particleDensity)) * (particles == 2 ? 0.15 : particles == 1 ? 0.52 : 1);
    }

    static void drawSun(double x, double y, double z, double radius, double age, double charge, boolean gold) {
        if (!(radius > 0)) return;
        double distance = Math.sqrt(x * x + y * y + z * z);
        if (distance < radius * 0.98) return;
        double q = Math.max(0, Math.min(1, charge));
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT
            | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_LIGHTING_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            Minecraft.getMinecraft().getTextureManager().bindTexture(SUN);
            Tessellator m = Tessellator.instance;
            // 低纬熔流比极区更快，第二层逆向漂移。保留暗红斑块和白热裂缝之间的反差。
            sphere(m, radius, age, false, gold, q);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            sphere(m, radius * 1.005, age, true, gold, q);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            // 日冕落在球面与视线相切的圆周上，近距离蓄力时仍贴合球缘。
            GL11.glRotated(Math.toDegrees(Math.atan2(-x, -z)), 0, 1, 0);
            GL11.glRotated(Math.toDegrees(Math.asin(y / distance)), 1, 0, 0);
            double ratio = Math.min(0.98, radius / distance);
            GL11.glTranslated(0, 0, radius * ratio);
            double rim = radius * Math.sqrt(1 - ratio * ratio);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            corona(m, rim, age, q, gold);
            m.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void sphere(Tessellator m, double r, double t, boolean veil, boolean gold, double q) {
        int cols = r > 2 ? 40 : 28, rows = cols / 2;
        m.startDrawingQuads();
        m.setBrightness(0xF000F0);
        m.setColorRGBA_I(veil ? (gold ? 0xFFED82 : 0xFF9928) : (gold ? 0xFFFFEE : 0xFFDFCE),
            veil ? (int) ((gold ? 102 : 30) + (gold ? 83 : 44) * q) : 255);
        for (int j = 0; j < rows; j++) {
            double v = j / (double) rows, w = (j + 1.0) / rows;
            for (int i = 0; i < cols; i++) {
                double u = i / (double) cols, next = (i + 1.0) / cols;
                surface(m, r, u, v, t, veil);
                surface(m, r, next, v, t, veil);
                surface(m, r, next, w, t, veil);
                surface(m, r, u, w, t, veil);
            }
        }
        m.draw();
    }

    private static void surface(Tessellator m, double r, double u, double v, double t, boolean veil) {
        double lat = Math.PI * (v - 0.5);
        double a = TAU * u + (veil ? -0.009 : 0.013) * t
            + 0.13 * Math.sin(lat * 5 + t * 0.063 + (veil ? 1.8 : 0));
        double ring = r * Math.cos(lat);
        double wave = Math.sin(a * 4 + t * 0.061) * Math.sin(lat * 6 + t * 0.044);
        m.addVertexWithUV(ring * Math.cos(a), r * Math.sin(lat), ring * Math.sin(a), u,
            0.5 + (v - 0.5) * 0.9 + 0.04 * wave);
    }

    private static double noise(int seed) {
        return MartyrCloudMesh.random(seed * 31 + 193);
    }

    private static void corona(Tessellator m, double r, double t, double q, boolean gold) {
        int edge = gold ? 0xFFEA78 : 0xFF9627;
        int fire = gold ? 0xFF991D : 0xFF490B;
        for (int i = 0; i < 96; i++) {
            double a = TAU * i / 96, b = TAU * (i + 1) / 96;
            double u = envelope(a, t, q), v = envelope(b, t, q);
            band(m, r, a, b, 0.985, 0.985, 1.043, 1.043, edge, 224, 103);
            band(m, r, a, b, 1.042, 1.042, u, v, fire, 109, 0);
            band(m, r, a, b, 1, 1, 1.35 + 0.18 * q, 1.35 + 0.18 * q, fire, 44, 0);
        }
        // 不同寿命的等离子流沿切线漂移，脚点之间的弧线持续抬升、扭转、收束。
        // 切向流动的宽焰根部互相重叠，焰尖在上升时逐渐随涡流向后弯。
        double density = density();
        int tongues = 84 + (int) (70 * density);
        for (int i = 0; i < tongues; i++) {
            double phase = noise(i + 985) + t / (11 + noise(i + 402) * 16);
            double p = phase - Math.floor(phase);
            int seed = i * 193 + (int) phase;
            double power = Math.sin(Math.PI * p);
            double base = i * 2.399963 + t * 0.012 + noise(seed) * 0.14;
            double height = (0.065 + 0.245 * noise(seed + 79)) * power * (0.65 + 0.58 * q);
            double width = (0.022 + 0.045 * noise(seed + 146)) * power;
            double drift = 0.15 * Math.sin(base * 7 - 0.18 * t) + 0.15 * p;
            double a = base, u = 0.986, w = width;
            for (int k = 1; k <= 8; k++) {
                double f = k / 8.0;
                double b = base + drift * f * f + f * 0.056 * Math.sin(7 * f + i - 0.37 * t);
                double v = 0.986 + height * f;
                double next = width * (1 - f) * (1 + 0.28 * Math.sin(11 * f - 0.44 * t + i));
                int alpha = (int) ((gold ? 164 : 128) * power * (1 - f * f));
                int tint = f < 0.4 ? edge : fire;
                for (int side = -1; side <= 1; side += 2) {
                    m.setColorRGBA_I(tint, alpha);
                    m.addVertex(r * u * Math.cos(a), r * u * Math.sin(a), 0);
                    m.addVertex(r * v * Math.cos(b), r * v * Math.sin(b), 0);
                    m.setColorRGBA_I(fire, 0);
                    m.addVertex(r * v * Math.cos(b + side * next), r * v * Math.sin(b + side * next), 0);
                    m.addVertex(r * u * Math.cos(a + side * w), r * u * Math.sin(a + side * w), 0);
                }
                a = b; u = v; w = next;
            }
        }
        int arcs = 13 + (int) (19 * density);
        for (int i = 0; i < arcs; i++) {
            double life = t / (14 + 22 * noise(i + 8)) + noise(i + 91);
            double p = life - Math.floor(life);
            double bloom = Math.sin(Math.PI * p);
            int seed = i + 1709 * (int) life;
            double start = TAU * noise(seed + 40) + t * 0.014 + 0.29 * p;
            double span = (0.13 + 0.32 * noise(seed + 23)) * (i % 4 == 0 ? -1 : 1);
            double height = (0.08 + 0.25 * noise(seed + 55)) * (0.56 + 0.65 * q) * bloom;
            double a = start, u = 0.99;
            for (int k = 1; k <= 13; k++) {
                double f = k / 13.0, curve = Math.sin(f * Math.PI);
                double b = start + span * f + curve * (0.12 * p + 0.04 * Math.sin(t * 0.29 + i + f * 7));
                double v = 0.99 + height * curve * (1 + 0.18 * Math.sin(i + t * 0.36 - 9 * f));
                double width = 0.028 + 0.042 * (1 - f);
                band(m, r, a, b, u - width, v - width, u + width, v + width, fire, (int) (148 * bloom), 0);
                band(m, r, a, b, u, v, u + width * 0.31, v + width * 0.31, edge, (int) (129 * bloom), 5);
                a = b; u = v;
            }
        }
        for (int i = 0; i < (int) (66 * density()); i++) {
            double p = (noise(i) + t / (12 + 16 * noise(i + 2))) % 1;
            double a = i * 2.39996 + t * 0.017 + p * 0.28;
            double u = 1 + p * (0.18 + 0.42 * noise(i + 3)) * (0.65 + 0.35 * q);
            band(m, r, a, a + 0.013, u, u, u + 0.036, u + 0.036, edge, (int) (222 * (1 - p)), 0);
        }
    }

    private static double envelope(double a, double t, double q) {
        return 1.13 + 0.12 * q + 0.046 * Math.sin(a * 13 - t * 0.26) + 0.036 * Math.sin(a * 23 - t * 0.32);
    }

    private static void band(Tessellator m, double r, double a, double b, double la, double lb, double ha,
        double hb, int color, int inner, int outer) {
        double x = r * Math.cos(a), y = r * Math.sin(a), u = r * Math.cos(b), v = r * Math.sin(b);
        m.setColorRGBA_I(color, inner);
        m.addVertex(x * la, y * la, 0); m.addVertex(u * lb, v * lb, 0);
        m.setColorRGBA_I(color, outer);
        m.addVertex(u * hb, v * hb, 0); m.addVertex(x * ha, y * ha, 0);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return SUN; }
}
