package com.greyhat.dark_grey.entity;

import java.util.Arrays;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** 波从原点沿射线跨过每一列方块。碰到高墙、深坑或未加载区块后该方向停止。 */
public final class MantleSurface {
    private final World world;
    private final double x, y, z;
    private final int bx, bz, half, side;
    private final double[] from, heights;

    public MantleSurface(World world, double x, double y, double z, int radius) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        bx = (int) Math.floor(x);
        bz = (int) Math.floor(z);
        half = radius + 1;
        side = half * 2 + 1;
        from = new double[side * side];
        heights = new double[from.length];
        Arrays.fill(from, Double.NaN);
    }

    public static double ground(World world, double x, double feet, double z) {
        return floor(world, x, z, feet - 2, feet + 0.08);
    }

    private static double floor(World world, double x, double z, double low, double high) {
        if (!world.blockExists((int) Math.floor(x), (int) Math.floor(high), (int) Math.floor(z))) return Double.NaN;
        AxisAlignedBB probe = AxisAlignedBB.getBoundingBox(x - 0.025, low - 0.001, z - 0.025,
            x + 0.025, high + 0.12, z + 0.025);
        double top = Double.NEGATIVE_INFINITY;
        for (Object obj : world.func_147461_a(probe)) {
            AxisAlignedBB box = (AxisAlignedBB) obj;
            if (box.minY <= high + 0.001 && box.maxY > top) top = box.maxY;
        }
        return top < low - 0.001 || top > high + 0.001 ? Double.NaN : top;
    }

    private double step(int i, int k, double h) {
        if (Math.abs(i - bx) > half || Math.abs(k - bz) > half) return Double.NaN;
        int key = (i - bx + half) * side + k - bz + half;
        if (from[key] != h) {
            from[key] = h;
            heights[key] = floor(world, i + 0.5, k + 0.5, h - 1, h + 1);
        }
        return heights[key];
    }

    /** 相对圆心的水平坐标。经过网格角点时，不允许从两块障碍物的夹角漏过去。 */
    public double height(double dx, double dz) {
        int i = bx, k = bz;
        int endX = (int) Math.floor(x + dx), endZ = (int) Math.floor(z + dz);
        int sx = dx > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double tx = dx == 0 ? Double.POSITIVE_INFINITY : ((dx > 0 ? i + 1 : i) - x) / dx;
        double tz = dz == 0 ? Double.POSITIVE_INFINITY : ((dz > 0 ? k + 1 : k) - z) / dz;
        double h = y;
        for (int n = 0; n <= half * 2; n++) {
            if (i == endX && k == endZ) return h;
            if (i != endX && k != endZ && Math.abs(tx - tz) < 1.0e-9) {
                if (Double.isNaN(step(i + sx, k, h)) && Double.isNaN(step(i, k + sz, h))) return Double.NaN;
                i += sx; k += sz;
                tx += Math.abs(1 / dx); tz += Math.abs(1 / dz);
            } else if (k == endZ || (i != endX && tx < tz)) {
                i += sx;
                tx += Math.abs(1 / dx);
            } else {
                k += sz;
                tz += Math.abs(1 / dz);
            }
            h = step(i, k, h);
            if (Double.isNaN(h)) return Double.NaN;
        }
        return Double.NaN;
    }
}