package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityHeliumFlash;

/** 每格一团星云，爆开后留下向外扩散的星屑。 */
public final class RenderHeliumFlash extends Render {
    private static final ResourceLocation GAS = new ResourceLocation("dark_grey", "textures/effects/kingdom_nebula.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityHeliumFlash)) return;
        EntityHeliumFlash e = (EntityHeliumFlash) entity;
        double age = entity.ticksExisted + partial;
        if (e.solar) {
            y += e.diameter * 0.5;
            if (e.impactDistance() < 0) {
                RenderRedSunFireball.drawSun(x, y, z, e.diameter * 0.5, age * 1.6, 0.84, false);
                return;
            }
        }
        double density = RenderRedSunFireball.density();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
            | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_LIGHTING_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(false);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            Minecraft.getMinecraft().getTextureManager().bindTexture(GAS);
            if (e.solar) {
                double since = age - Math.ceil(e.impactDistance() / e.speed);
                puff(e, x, y, z, age, Math.max(0, since), 41, density, 1);
            } else {
                for (int i = 0; i < e.lanes; i++) {
                    for (int n = 0; n < e.nodes(i); n++) {
                        double since = age - e.delay - e.step * n;
                        double d = Math.min(e.reach[i], n + 1);
                        double reveal = MartyrCloudMesh.ease((age - n * Math.min(0.65, e.delay * 0.45 / e.length)) / 2.0);
                        if (reveal == 0 || since >= EntityHeliumFlash.FADE) continue;
                        puff(e, x + e.dx[i] * d, y + e.dy[i] * d, z + e.dz[i] * d, age, since,
                            53 * n + 571 * i, density, reveal);
                    }
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void puff(EntityHeliumFlash e, double x, double y, double z, double age, double since,
        int seed, double density, double reveal) {
        double distance = Math.sqrt(x * x + y * y + z * z);
        if (distance < 0.12 || since >= EntityHeliumFlash.FADE) return;
        // 正对长粉尘链时降低远处尚未引爆的星云亮度，保留近处爆闪和侧面观感。
        double alignment = Math.abs((x * e.dx[0] + y * e.dy[0] + z * e.dz[0]) / distance);
        double axial = e.solar ? 0 : MartyrCloudMesh.ease((alignment - 0.77) / 0.18);
        double fade = reveal * Math.min(1, distance / 2.4) * (e.enhanced && !e.solar ? 0.67 : 1)
            * (1 - 0.71 * axial);
        if (!e.solar && since < 0 && distance > 6) {
            fade *= 1 - 0.6 * axial * MartyrCloudMesh.ease((distance - 6) / 4);
        }
        double t = MartyrCloudMesh.clamp(since / EntityHeliumFlash.FADE);
        double burst = 1 - Math.pow(1 - t, 3);
        double size = e.solar ? e.radius : 0.49 * reveal + 0.52 * burst;
        double a = seed + age * 0.064;
        int cool = e.solar ? 0xFF5824 : e.enhanced ? 0xFF68C9 : 0x669BFF;
        int hot = e.solar || e.scorch ? 0xFFCE58 : 0xCDF9FF;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotated(Math.toDegrees(Math.atan2(-x, -z)), 0, 1, 0);
            GL11.glRotated(Math.toDegrees(Math.asin(y / distance)), 1, 0, 0);
            if (!e.solar) GL11.glTranslated(0.095 * Math.cos(a), 0.12 * Math.sin(a), 0);
            Tessellator m = Tessellator.instance;
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            double light = fade * (1 - t) * (since < 0 ? 0.62 + 0.17 * Math.cos(a) : 1);
            for (int i = 0; i < 3; i++) {
                double angle = i == 1 ? -a : a + i * 2.1;
                double r = size * (1.05 - 0.14 * i);
                m.setColorRGBA_I(i == 0 ? cool : i == 1 && !e.solar ? 0xBC6AFF : hot, (int) (165 * light));
                double u = Math.cos(angle) * r, v = Math.sin(angle) * r;
                double ox = 0.22 * r * Math.sin(angle + i), oy = 0.27 * r * Math.cos(2 * angle + i);
                m.addVertexWithUV(ox-u+v, oy-v-u, 0, 0, 1);
                m.addVertexWithUV(ox+u+v, oy+v-u, 0, 1, 1);
                m.addVertexWithUV(ox+u-v, oy+v+u, 0, 1, 0);
                m.addVertexWithUV(ox-u-v, oy-v+u, 0, 0, 0);
            }
            m.draw();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            if (since >= 0) {
                double ring = e.radius * (0.13 + 0.87 * burst);
                for (int i = 0; i < 28; i++) {
                    double b = i * Math.PI / 14, c = (i + 1) * Math.PI / 14;
                    double inner = ring * (0.78 + 0.20 * t);
                    m.setColorRGBA_I(hot, (int) (196 * light * (1 - t)));
                    m.addVertex(Math.cos(b)*ring, Math.sin(b)*ring, 0);
                    m.addVertex(Math.cos(c)*ring, Math.sin(c)*ring, 0);
                    m.setColorRGBA_I(cool, 0);
                    m.addVertex(Math.cos(c)*inner, Math.sin(c)*inner, 0);
                    m.addVertex(Math.cos(b)*inner, Math.sin(b)*inner, 0);
                }
            }
            double flare = since < 0 ? Math.max(0, 1 + since / 4) : Math.max(0, 1 - since / 5);
            star(m, 0, 0, 0.04, size * (0.09 + 0.28 * flare), hot, (int) (214 * light));
            int limit = (int) ((e.solar ? 68 : 16) * density);
            for (int i = 0; i < limit; i++) {
                double b = a + 2.39996 * i;
                double f = MartyrCloudMesh.random(i + seed);
                double d = (0.22 + 0.83 * f) * (size * 0.65 + burst * e.radius * 0.95);
                double px = Math.cos(b) * d, py = Math.sin(b) * d - t * t * 0.42;
                double pulse = 0.55 + 0.45 * Math.sin(b + age * 0.31);
                star(m, px, py, d * Math.cos(i * 17) * 0.6, (0.015 + 0.047 * pulse) * (e.solar ? 2 : 1),
                    i % 3 == 0 ? hot : cool, (int) (222 * light * pulse));
            }
            m.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void star(Tessellator m, double x, double y, double z, double r, int color, int alpha) {
        double w = r * 0.17;
        m.setColorRGBA_I(color, alpha);
        m.addVertex(x-r,y-w,z); m.addVertex(x+r,y-w,z); m.addVertex(x+r,y+w,z); m.addVertex(x-r,y+w,z);
        m.addVertex(x-w,y-r,z); m.addVertex(x+w,y-r,z); m.addVertex(x+w,y+r,z); m.addVertex(x-w,y+r,z);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return GAS; }
}
