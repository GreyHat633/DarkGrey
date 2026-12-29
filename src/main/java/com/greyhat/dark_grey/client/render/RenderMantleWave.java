package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityMantleWave;

/** 沿地表裂开的熔岩与冷却岩壳。波前和石柱均为临时网格，不放置方块。 */
public final class RenderMantleWave extends Render {
    private static final double TAU = Math.PI * 2;
    private static final int N = 144;
    private static final double[] X = new double[N + 1], Z = new double[N + 1];
    private static final int[] BASALT = { 0x453742, 0x675663, 0x362E40, 0x564557, 0x302838, 0x493942 };
    static {
        for (int i = 0; i <= N; i++) {
            X[i] = Math.cos(TAU * i / N);
            Z[i] = Math.sin(TAU * i / N);
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityMantleWave)) return;
        EntityMantleWave e = (EntityMantleWave) entity;
        if (!e.pillar && (e.terrain == null || e.travel < 1)) return;
        double age = e.ticksExisted + partial;
        double fade = e.pillar ? clamp((e.PILLAR_TICKS - age) / 4) : clamp((e.travel + 5 - age) / 5);
        if (fade <= 0) return;
        double density = RenderRedSunFireball.density();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
            | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glDepthMask(e.pillar && fade == 1);
            Tessellator m = Tessellator.instance;
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            if (e.pillar) pillar(m, age, e.rise, fade, density);
            else front(m, e, age, fade, density);
            m.draw();
            if (!e.pillar && density > 0) {
                double dist2 = x * x + y * y + z * z;
                if (dist2 < 40 * 40) {
                    GL11.glDepthMask(true);
                    m.startDrawingQuads();
                    m.setBrightness(0xF000F0);
                    rubble(m, e, age, fade, density * (dist2 < 24 * 24 ? 1 : 0.5));
                    m.draw();
                }
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private static double rand(int i) { return MartyrCloudMesh.random(i); }

    private static void band(Tessellator m, int i, double a, double b, double y, double h,
        int inner, int outer, double alpha, double beta) {
        m.setColorRGBA_I(inner, (int) (255 * alpha));
        m.addVertex(X[i] * a, y, Z[i] * a);
        m.addVertex(X[i + 1] * a, h, Z[i + 1] * a);
        m.setColorRGBA_I(outer, (int) (255 * beta));
        m.addVertex(X[i + 1] * b, h, Z[i + 1] * b);
        m.addVertex(X[i] * b, y, Z[i] * b);
    }

    private static void front(Tessellator m, EntityMantleWave e, double age, double fade, double density) {
        double r = e.radius * clamp(age / e.travel);
        if (r < 0.01) return;
        double prev = e.terrain.height(r, 0) - e.y0;
        for (int i = 0; i < N; i++) {
            double a = prev;
            prev = e.terrain.height(X[i + 1] * r, Z[i + 1] * r) - e.y0;
            if (!Double.isFinite(a) || !Double.isFinite(prev) || Math.abs(a - prev) > 1.01) continue;
            double noise = rand(i + 41), light = fade * (0.82 + 0.18 * Math.sin(age * 0.24 + i * 0.33));
            double y = a + 0.065, h = prev + 0.065;
            double back = Math.max(0, r - 0.20 - noise * 0.16);
            band(m, i, Math.max(0, back - 0.68), back, y, h, 0x522535, 0xF55510, 0, light * 0.65);
            band(m, i, back, Math.max(back, r - 0.058), y + 0.012, h + 0.012, 0xAF3612, 0xFF9622, light * 0.65, light);
            band(m, i, Math.max(0, r - 0.058), r, y + 0.018, h + 0.018, 0xFFE5A0, 0xFFB432, light, light);
            band(m, i, r, r + 0.22, y, h, 0xFF7723, 0xF64A0C, light * 0.7, 0);
            if (r > 0.5 && i % 3 != 1) {
                double height = (0.045 + 0.12 * noise) * fade;
                m.setColorRGBA_I(0xFF8223, (int) (180 * light));
                m.addVertex(X[i] * r, y, Z[i] * r);
                m.addVertex(X[i + 1] * r, h, Z[i + 1] * r);
                m.setColorRGBA_I(0xFFB851, 0);
                m.addVertex(X[i + 1] * r, h + height, Z[i + 1] * r);
                m.addVertex(X[i] * r, y + height, Z[i] * r);
            }
            if (i % 8 != 0 || r < 0.6 || rand(372 + i) > density * Math.min(1, r * 0.24)) continue;
            double t = (age / 13 + noise * 3) % 1;
            double dist = Math.max(0, r - 0.45 * t);
            double size = (0.025 + rand(512 + i) * 0.065) * Math.sin(t * Math.PI);
            block(m, X[i] * dist, y + (0.44 + 0.64 * noise) * Math.sin(Math.PI * t),
                Z[i] * dist, size, i, fade, true);
        }
    }

    private static double smooth(double t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    /** 碎石锚定在地面，波经过时快速拱起、缓慢回落。仅画最近两圈，共用地表缓存。 */
    private static void rubble(Tessellator m, EntityMantleWave e, double age, double fade, double density) {
        final double spacing = 0.625;
        double phase = age * e.radius / (e.travel * spacing) - 0.5;
        int newest = (int) Math.floor(phase);
        for (int row = Math.max(0, newest - 1); row <= newest; row++) {
            double center = (row + 0.5) * spacing;
            if (center > e.radius) continue;
            int count = Math.min(72, (int) Math.ceil(center * 8.5));
            for (int j = 0; j < count; j++) {
                int seed = row * 257 + j;
                if (rand(seed + 851) > density) continue;
                double t = (phase - row - 0.20 * rand(seed + 31)) / 1.8;
                if (t <= 0 || t >= 1) continue;
                double lift = fade * (t < 0.28 ? smooth(t / 0.28) : smooth((1 - t) / 0.72));
                if (lift < 0.035) continue;
                int angle = (j * N / count + row * 19) % N;
                double r = center + (rand(seed + 79) - 0.5) * 0.18;
                double x = X[angle] * r, z = Z[angle] * r;
                double y = e.terrain.height(x, z) - e.y0;
                if (!Double.isFinite(y)) continue;
                double h = (0.38 + 0.48 * rand(seed + 509)) * lift;
                double width = (0.22 + 0.17 * rand(seed + 117)) * Math.min(1, lift * 3);
                double depth = width * (0.52 + 0.31 * rand(seed + 211));
                int turn = (angle + N - 6 + (int) (13 * rand(seed + 53))) % N;
                double u = X[turn], v = Z[turn];
                double ax = x - v * width, az = z + u * width;
                double bx = x + v * width, bz = z - u * width;
                double dx = u * depth, dz = v * depth;
                double high = y + h, low = y + h * (0.59 + 0.36 * rand(seed + 68));
                int shade = BASALT[seed % BASALT.length];
                face(m, ax-dx, az-dz, high, bx-dx, bz-dz, high, y, shade);
                face(m, bx-dx, bz-dz, high, bx+dx, bz+dz, low, y, 0x2F2632);
                face(m, bx+dx, bz+dz, low, ax+dx, az+dz, low, y, shade);
                face(m, ax+dx, az+dz, low, ax-dx, az-dz, high, y, 0x473E49);
                m.setColorRGBA_I(seed % 3 == 0 ? 0xBAA39A : 0x948488, 255);
                m.addVertex(ax-dx,high,az-dz); m.addVertex(bx-dx,high,bz-dz);
                m.setColorRGBA_I(0x695962, 255);
                m.addVertex(bx+dx,low,bz+dz); m.addVertex(ax+dx,low,az+dz);
            }
        }
    }

    private static void face(Tessellator m, double x, double z, double h, double u, double v, double k,
        double ground, int shade) {
        m.setColorRGBA_I(0xF1641B, 255);
        m.addVertex(x,ground-0.035,z); m.addVertex(u,ground-0.035,v);
        m.setColorRGBA_I(shade, 255);
        m.addVertex(u,k,v); m.addVertex(x,h,z);
    }

    /** 破土、顶升、崩落三个阶段。中柱在第八刻接近抛物线顶点。 */
    private static void pillar(Tessellator m, double age, double height, double fade, double density) {
        double t = clamp(age / 8), sink = clamp((age - 9) / 9);
        double heightNow = height * (2 * t - t * t) * (1 - sink * sink);
        if (heightNow < 0.02) return;
        for (int i = 0; i < N; i++) {
            double radius = 0.47 + 0.62 * clamp(age / 8) + 0.12 * rand(i);
            band(m, i, 0.23, radius, 0.05, 0.05, 0xFFFF8D, 0xFF5314, 0.89 * fade, 0);
        }
        spire(m, 0, 0, 0.43, heightNow * 0.96, 0.0, 0, fade);
        for (int i = 0; i < 5; i++) {
            double angle = TAU * i / 5 + 0.38, s = 0.42 + rand(i + 32) * 0.12;
            spire(m, s * Math.cos(angle), s * Math.sin(angle), 0.18 + 0.06 * rand(i + 72),
                heightNow * (0.24 + 0.36 * rand(i + 26)), angle, i + 1, fade);
        }
        for (int i = 0; i < (int) (24 * density); i++) {
            double a = 2.39996 * i, t1 = clamp((age - rand(i) * 3) / 14);
            if (t1 <= 0 || t1 >= 1) continue;
            double dist = 0.32 + t1 * (0.52 + rand(i + 17) * 0.86);
            double y = 4 * t1 * (1 - t1) * Math.min(height, 0.52 + rand(91 + i) * 1.48);
            block(m, Math.cos(a) * dist, y, Math.sin(a) * dist, 0.03 + rand(i + 313) * 0.08,
                i, fade * (1 - t1 * t1), i % 3 == 0);
        }
    }

    private static void block(Tessellator m, double x, double y, double z, double r,
        int seed, double fade, boolean hot) {
        if (r <= 0) return;
        int color = hot ? 0xFF922E : BASALT[seed % 6];
        int opacity = (int) (255 * fade);
        m.setColorRGBA_I(color, opacity);
        m.addVertex(x-r,y-r,z-r); m.addVertex(x+r,y-r,z-r);
        m.addVertex(x+r,y+r,z-r); m.addVertex(x-r,y+r,z-r);
        m.addVertex(x-r,y-r,z+r); m.addVertex(x+r,y-r,z+r);
        m.addVertex(x+r,y+r,z+r); m.addVertex(x-r,y+r,z+r);
        m.setColorRGBA_I(hot ? 0xE0521B : 0x362536, opacity);
        for (int j = -1; j <= 1; j += 2) {
            double a = x + j * r;
            m.addVertex(a,y-r,z-r); m.addVertex(a,y-r,z+r);
            m.addVertex(a,y+r,z+r); m.addVertex(a,y+r,z-r);
        }
        m.setColorRGBA_I(hot ? 0xFFEFA1 : 0x87797A, opacity);
        m.addVertex(x-r,y+r,z-r); m.addVertex(x+r,y+r,z-r);
        m.addVertex(x+r,y+r,z+r); m.addVertex(x-r,y+r,z+r);
    }

    private static void spire(Tessellator m, double x, double z, double r, double h, double angle,
        int seed, double fade) {
        int alpha = (int) (255 * fade);
        double lean = seed == 0 ? 0 : r * 0.72, tx = x + Math.cos(angle) * lean, tz = z + Math.sin(angle) * lean;
        for (int j = 0; j < 6; j++) {
            double a = angle + TAU * j / 6, b = angle + TAU * (j + 1) / 6;
            double ax = Math.cos(a) * r, az = Math.sin(a) * r, bx = Math.cos(b) * r, bz = Math.sin(b) * r;
            double ya = h * (0.88 + 0.12 * rand(j + 53 * seed));
            double yb = h * (0.88 + 0.12 * rand((j + 1) % 6 + 53 * seed));
            double p = tx + ax * 0.81, q = tz + az * 0.81, u = tx + bx * 0.81, v = tz + bz * 0.81;
            m.setColorRGBA_I(0xB13E17, alpha);
            m.addVertex(x+ax,-0.04,z+az); m.addVertex(x+bx,-0.04,z+bz);
            m.setColorRGBA_I(BASALT[(j + seed) % 6], alpha);
            m.addVertex(u,yb,v); m.addVertex(p,ya,q);
            m.setColorRGBA_I(0x96888A, alpha);
            m.addVertex(p,ya,q); m.addVertex(u,yb,v);
            m.setColorRGBA_I(0x655461, alpha);
            m.addVertex(tx,h,tz); m.addVertex(tx,h,tz);
            // 熔岩裂隙沿着六棱柱的切面延伸。
            m.setColorRGBA_I(0xFF8427, alpha);
            m.addVertex(x+ax*1.02,0,z+az*1.02);
            m.addVertex(x+ax*0.88+bx*0.14,0,z+az*0.88+bz*0.14);
            m.setColorRGBA_I(0xFFBD36, alpha / 2);
            double t = 0.32 + 0.57 * rand(j + seed * 27);
            double ex = (x + ax) * (1-t) + p*t + ax*0.02, ez = (z + az) * (1-t) + q*t + az*0.02;
            m.addVertex(ex+(bx-ax)*0.025,ya*t,ez+(bz-az)*0.025); m.addVertex(ex,ya*t,ez);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return null; }
}
