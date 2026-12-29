package com.greyhat.dark_grey.client.render;

import java.util.Arrays;

import com.greyhat.dark_grey.entity.EntityMartyrCloud;

/** 本地体素网格。只提取与空气相邻的面，绝不读写世界方块。 */
final class MartyrCloudMesh {
    // 云体保持正方体像素。两层留空用于边界检查和消散。
    static final int X = 56, Y = 32, SLICE = X * X;
    static final double RADIUS = 25.0, UNIT = 30.0 / (Y - 2);
    private static final int[] FIRE = {
        0, 0x451718, 0x832018, 0xBE2612, 0xE0390A, 0xFF600C, 0xFF8C0F, 0xFFC022, 0xFFE762, 0xFFF7B0
    };
    private static final int[] ASH = {
        0, 0x21191B, 0x40201D, 0x732518, 0xAB3017, 0xD34315, 0xF76A12, 0xFFA513, 0xFFCE45, 0xFFF09B
    };
    private final int[] colors = new int[FIRE.length];

    private final byte[] voxels = new byte[SLICE * Y];
    final int[] surface = new int[voxels.length];
    final byte[] faces = new byte[voxels.length];
    int count;
    private int cached = -1;

    static double clamp(double t) { return Math.min(1, Math.max(0, t)); }

    static double ease(double t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    static double random(int n) {
        int h = (n ^ 0x6A09E667) * 0x45d9f3b;
        h = (h ^ (h >>> 16)) * 0x45d9f3b;
        return ((h ^ (h >>> 16)) & 65535) / 65535.0;
    }

    static double scale(double age) {
        return UNIT * (0.055 + 0.945 * (1 - Math.pow(1 - clamp(age / 54), 3)));
    }

    static int x(int i) { return i % X - X / 2; }
    static int y(int i) { return i / SLICE; }
    static int z(int i) { return i % SLICE / X - X / 2; }

    int color(int i) { return colors[voxels[i]]; }

    static double capHeight(double tick) {
        return 8 + 10 * ease(tick / 46) + 2 * ease((tick - 40) / 32);
    }

    static double capRadius(double tick) {
        return 7 + 10.5 * ease((tick - 2) / 44);
    }

    private void cool(int tick) {
        int weight = (int) (256 * ease((tick - 36) / 78.0));
        for (int i = 1; i < colors.length; i++) {
            int rgb = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int hot = (FIRE[i] >> shift) & 255, cold = (ASH[i] >> shift) & 255;
                rgb |= (hot + ((cold - hot) * weight >> 8)) << shift;
            }
            colors[i] = rgb;
        }
    }

    private void puff(double x, double y, double z, double r, double h, int shade) {
        x += X * 0.5;
        z += X * 0.5;
        int xmin = Math.max(1, (int) (x - r)), xmax = Math.min(X - 2, (int) (x + r));
        int zmin = Math.max(1, (int) (z - r)), zmax = Math.min(X - 2, (int) (z + r));
        int ymin = Math.max(0, (int) (y - h)), ymax = Math.min(Y - 3, (int) (y + h));
        for (int b = ymin; b <= ymax; b++) {
            double dy = (b + 0.5 - y) / h;
            for (int c = zmin; c <= zmax; c++) {
                double dz = (c + 0.5 - z) / r;
                for (int a = xmin; a <= xmax; a++) {
                    double dx = (a + 0.5 - x) / r;
                    if (dx * dx + dy * dy + dz * dz > 1) continue;
                    int i = b * SLICE + c * X + a;
                    // 大片明暗色阶配少量固定像素杂色，避免每帧闪烁。
                    int level = shade + (int) Math.round(1.7 * dy - 0.8 * dx + 0.55 * dz + random(i) - 0.5);
                    voxels[i] = (byte) Math.max(1, Math.min(9, level));
                }
            }
        }
    }

    void build(int tick) {
        if (tick == cached) return;
        cached = tick;
        count = 0;
        Arrays.fill(voxels, (byte) 0);
        if (tick < 0 || tick >= EntityMartyrCloud.LIFETIME) return;
        cool(tick);
        double rise = ease(tick / 60.0);
        double age = tick * 0.055;
        double cap = capHeight(tick);
        double radius = capRadius(tick);

        // 地脚尘团和上升的细腰云柱。
        for (int i = 0; i < 22; i++) {
            double a = 2 * Math.PI * i / 22;
            double r = 3.6 + random(i) * 2.8 + 3.7 * rise;
            puff(r * Math.cos(a), 0.75, r * Math.sin(a), 2.9 + random(i + 5), 1.7 + random(i), 3);
        }
        // 按高度补足云团，腰部收窄，靠近伞底时外翻。亮色火舌沿云柱向上卷动。
        for (int i = 0; i <= 27; i++) {
            double t = i / 27.0;
            double a = 11 * t - age;
            double h = 1.2 + t * (cap - 2);
            double r = 3.7 + 3.7 * Math.pow(1 - t, 6) + 7.5 * Math.pow(t, 4)
                + 0.62 * Math.sin(20 * t - 1.7 * age);
            double dx = 0.8 * Math.cos(a), dz = 0.8 * Math.sin(a);
            puff(dx, h, dz, r, 3.1, t > 0.72 ? 7 : 5);
            for (int k = 0; k < 3; k++) {
                double theta = a + k * 2.0944;
                puff(dx + 0.86 * r * Math.cos(theta), h, dz + 0.86 * r * Math.sin(theta),
                    1.35 + 0.75 * random(i * 3 + k), 2.35, k == 0 ? 8 : 3 + k);
            }
        }
        // 分离的扁平环，避免上、下两层云黏成一团。
        double ring = 9.0 + 8.5 * ease(tick / 30.0);
        for (int i = 0; i < 38; i++) {
            double a = Math.PI * i / 19;
            double r = ring + 0.44 * Math.cos(5 * a + age);
            puff(r * Math.cos(a), 2.0 + 0.34 * cap + 0.35 * Math.sin(6 * a + age),
                r * Math.sin(a), 2.2 + random(i + 116), 0.96 + 0.55 * random(i), 7);
        }
        // 云底保留一圈炽黄内光，伞沿的深红烟团向外翻卷。
        puff(0, cap - 1, 0, radius + 2, 3.5, 3);
        puff(0, cap - 3.5, 0, radius - 1.0, 3.0, 9);
        puff(0, cap + 2, 0, radius * 0.88, 6.4, 5);
        for (int row = 0; row < 2; row++) {
            int n = row == 0 ? 19 : 13;
            for (int i = 0; i < n; i++) {
                int seed = 98 * row + i + 50;
                double a = 2 * Math.PI * (i + 0.45 * row) / n;
                double roll = a * 5 + age;
                double d = radius * (row == 0 ? 1 : 0.61) + 0.7 * Math.cos(roll);
                double y = cap + (row == 0 ? 0.1 : 3.1) + random(seed) * 1.9 + Math.sin(roll);
                double r = 4.55 + random(seed + 73) * 1.7;
                puff(d * Math.cos(a), y, d * Math.sin(a), r, r * 0.82, row == 0 ? 4 : 6);
            }
        }
        // 后段分簇消散。表面只保留六个相邻格中未被遮挡的方向。
        double dissolve = ease((tick - 82) / 38.0);
        if (dissolve > 0) {
            for (int i = 0; i < voxels.length; i++) {
                if (voxels[i] == 0) continue;
                int group = (x(i) >> 1) + 37 * (z(i) >> 1) + 1093 * (y(i) >> 1);
                if (random(group) * 0.84 + random(i) * 0.16 < dissolve) voxels[i] = 0;
            }
        }
        for (int i = 0; i < voxels.length; i++) {
            if (voxels[i] == 0) continue;
            int mask = (voxels[i - 1] == 0 ? 1 : 0) | (voxels[i + 1] == 0 ? 2 : 0)
                | (voxels[i - X] == 0 ? 4 : 0) | (voxels[i + X] == 0 ? 8 : 0)
                | (i < SLICE || voxels[i - SLICE] == 0 ? 16 : 0) | (voxels[i + SLICE] == 0 ? 32 : 0);
            if (mask != 0) {
                surface[count] = i;
                faces[count++] = (byte) mask;
            }
        }
    }
}
