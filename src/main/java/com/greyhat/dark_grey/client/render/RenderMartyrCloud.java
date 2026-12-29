package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.entity.EntityMartyrCloud;

import static com.greyhat.dark_grey.client.render.MartyrCloudMesh.clamp;
import static com.greyhat.dark_grey.client.render.MartyrCloudMesh.ease;
import static com.greyhat.dark_grey.client.render.MartyrCloudMesh.random;

/** 云体、半透明黑灰与发光余烬各自使用独立的混合方式。 */
public final class RenderMartyrCloud extends Render {
    // 同一年龄的云体形状完全相同。多朵云重叠时避免在每帧来回重建体素网格。
    private final MartyrCloudMesh[] cache = new MartyrCloudMesh[4];
    private final int[] ages = { -1, -1, -1, -1 };
    private int cursor;
    private MartyrCloudMesh meshFor(int age) {
        for (int i = 0; i < cache.length; i++) if (ages[i] == age && cache[i] != null) return cache[i];
        int slot = cursor++ & 3;
        if (cache[slot] == null) cache[slot] = new MartyrCloudMesh();
        cache[slot].build(age);
        ages[slot] = age;
        return cache[slot];
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityMartyrCloud)) return;
        float power = ((EntityMartyrCloud) entity).power();
        if (power <= 0) return;
        double age = entity.ticksExisted + partial;
        if (age >= EntityMartyrCloud.LIFETIME) return;
        int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
        double density = clamp(Config.particleDensity) * (setting == 2 ? 0 : setting == 1 ? 0.5 : 1);
        MartyrCloudMesh mesh = meshFor(entity.ticksExisted);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT
            | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glScalef(power, power, power);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            Tessellator m = Tessellator.instance;
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            double scale = MartyrCloudMesh.scale(age);
            double fade = ease((age - 94) / 26);
            double size = scale * (1 - fade);
            double inset = (scale - size) * 0.5;
            for (int n = 0; n < mesh.count; n++) {
                int i = mesh.surface[n];
                double px = MartyrCloudMesh.x(i) * scale + inset;
                int layer = MartyrCloudMesh.y(i);
                // 越接近云顶，消散时的上浮越短，让碎块也保持在云顶以内。
                double drift = fade <= 0 ? 0 : fade * (0.5 + 1.8 * random(i)) * clamp((MartyrCloudMesh.Y - 3 - layer) * 0.3);
                double py = layer * scale + inset + drift;
                double pz = MartyrCloudMesh.z(i) * scale + inset;
                cube(m, px, py, pz, size, mesh.faces[n], mesh.color(i), 255);
            }
            m.draw();

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            if (density > 0) {
                // 黑色在加法混合下不可见，先按透明度绘制炭屑，再叠加发光粒子。
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                m.startDrawingQuads();
                m.setBrightness(0xF000F0);
                soot(m, age, density, scale);
                m.draw();
            }
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            for (int i = 0; i < (int) (160 * density); i++) {
                double t = clamp((age - random(i + 481) * 23) / (46 + 48 * random(i)));
                if (t == 0 || t == 1) continue;
                double angle = i * 2.399963 + t * 0.5;
                double r = (5 + 19 * random(i + 391)) * (1 - Math.pow(1 - t, 3));
                double h = 0.4 + (1.5 + 22.5 * random(i + 911)) * t * (2 - t);
                double side = (0.13 + 0.3 * random(i + 517)) * (1 - 0.75 * t);
                cube(m, Math.cos(angle) * r, h, Math.sin(angle) * r, side, 63,
                    i % 3 == 0 ? 0xFFE847 : 0xFF4312, (int) (167 * Math.sin(Math.PI * t)));
            }
            m.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void soot(Tessellator m, double age, double density, double scale) {
        double cap = MartyrCloudMesh.capHeight(age) * scale;
        double rim = MartyrCloudMesh.capRadius(age) * scale;
        for (int i = 0; i < (int) (144 * density); i++) {
            double birth = random(i + 1307) * 81;
            double t = (age - birth) / (29 + random(i + 2901) * 17);
            if (t <= 0 || t >= 1) continue;
            double theta = i * 2.399963 + t * 0.68 + 0.16 * Math.sin(t * 6 + i);
            double r, h;
            if (i % 3 == 0) {
                // 下层烟尘被气浪带离地面，随后下落。
                r = (4 + random(i + 913) * 20) * (1 - Math.pow(1 - t, 3));
                h = 0.35 + (2.2 + random(i + 47) * 9.5) * Math.sin(Math.PI * t);
            } else if (i % 3 == 1) {
                // 由云柱两侧上卷至云底。
                r = (6.8 + 6.5 * t + random(i + 712) * 2.1) * scale;
                h = cap * (0.14 + 0.67 * t);
            } else {
                // 从伞沿下方向外翻出，再沿外缘上浮。
                r = rim + (4.2 + random(i + 315) * 2.0 + 1.1 * Math.sin(t * Math.PI)) * scale;
                h = cap + scale * (-6.8 + t * 13 + 1.4 * Math.cos(theta * 5));
            }
            double s = (0.29 + 0.69 * random(i + 1742)) * (1 - 0.64 * t) * (scale / MartyrCloudMesh.UNIT);
            r = Math.min(r, MartyrCloudMesh.RADIUS - 0.71 * s);
            double opacity = ease(t * 5) * (1 - ease((t - 0.49) / 0.51)) * (1 - ease((age - 99) / 21));
            cube(m, Math.cos(theta) * r - s / 2, h, Math.sin(theta) * r - s / 2,
                s, 63, i % 4 == 0 ? 0x261C1C : 0x100D0D, (int) (184 * opacity));
        }
    }

    private static int shade(int c, int light) {
        return (((c & 0xFF00FF) * light >>> 8) & 0xFF00FF) | (((c & 0x00FF00) * light >>> 8) & 0x00FF00);
    }

    private static void cube(Tessellator m, double x, double y, double z, double s, int mask, int c, int a) {
        double u = x + s, v = y + s, w = z + s;
        if ((mask & 3) != 0) m.setColorRGBA_I(shade(c, 198), a);
        if ((mask & 1) != 0) {
            m.addVertex(x,y,z); m.addVertex(x,y,w); m.addVertex(x,v,w); m.addVertex(x,v,z);
        }
        if ((mask & 2) != 0) {
            m.addVertex(u,y,w); m.addVertex(u,y,z); m.addVertex(u,v,z); m.addVertex(u,v,w);
        }
        if ((mask & 12) != 0) m.setColorRGBA_I(shade(c, 230), a);
        if ((mask & 4) != 0) {
            m.addVertex(u,y,z); m.addVertex(x,y,z); m.addVertex(x,v,z); m.addVertex(u,v,z);
        }
        if ((mask & 8) != 0) {
            m.addVertex(x,y,w); m.addVertex(u,y,w); m.addVertex(u,v,w); m.addVertex(x,v,w);
        }
        if ((mask & 16) != 0) {
            m.setColorRGBA_I(shade(c, 157), a);
            m.addVertex(x,y,w); m.addVertex(x,y,z); m.addVertex(u,y,z); m.addVertex(u,y,w);
        }
        if ((mask & 32) != 0) {
            m.setColorRGBA_I(c, a);
            m.addVertex(x,v,z); m.addVertex(x,v,w); m.addVertex(u,v,w); m.addVertex(u,v,z);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return null; }
}
