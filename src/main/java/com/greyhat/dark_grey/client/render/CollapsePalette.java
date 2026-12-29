package com.greyhat.dark_grey.client.render;

/** 坍缩的剑刃、手持星雾和进度条共用同一条蓝紫到赤金的色带。 */
final class CollapsePalette {
    private static final CollapsePalette[] STEPS = new CollapsePalette[101];
    static {
        for (int i = 0; i < STEPS.length; i++) STEPS[i] = new CollapsePalette(i);
    }

    static CollapsePalette at(double progress) {
        return STEPS[(int) Math.round(100 * Math.max(0, Math.min(1, progress)))];
    }

    final double amount;
    final int[] edge;
    final int cloud, halo, upper, lower, rim, outer, accent, label;
    final int sword, veil, stream, glint, spark;

    private CollapsePalette(int percent) {
        amount = percent / 100.0;
        edge = new int[] {
            color(0x4032D2, 0x620DAC, 0x740017),
            color(0xA049EB, 0xC421D8, 0xC00721),
            color(0x1465FA, 0xBE39FF, 0xFF1723),
            color(0x65DCFF, 0xFF79DC, 0xFF513C),
            color(0xE5F9FF, 0xFFE0F9, 0xFFCEAA)
        };
        cloud = color(0xB0D7FF, 0xFF65EA, 0xFF261C);
        halo = color(0x5688FF, 0xCC32FF, 0xFF1247);
        upper = color(0x5DEBFF, 0xFF86F1, 0xFF813E);
        lower = color(0xCA73FF, 0xDF1CC7, 0xFF1546);
        rim = color(0x73CAFF, 0xF749EA, 0xFF3321);
        outer = color(0x8034EC, 0xA0109B, 0xA10014);
        accent = color(0xFFB4EF, 0xFFE3FB, 0xFFDC99);
        label = color(0x74D9FF, 0xF48AFF, 0xFF6555);
        sword = color(0xADCFFF, 0xFB76F7, 0xFF4832);
        veil = color(0x9454FF, 0xC10FF3, 0xFF0725);
        stream = color(0x54CFFF, 0xFF78EE, 0xFF5524);
        glint = color(0xDFAAFF, 0xFFE3FF, 0xFFD299);
        spark = color(0x96EFFF, 0xFF6ADC, 0xFF3829);
    }

    private int color(int blue, int violet, int red) {
        int from = amount < 0.5 ? blue : violet;
        int to = amount < 0.5 ? violet : red;
        double t = amount < 0.5 ? amount * 2 : amount * 2 - 1;
        int rgb = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = (from >> shift) & 255, b = (to >> shift) & 255;
            rgb |= (int) Math.round(a + (b - a) * t) << shift;
        }
        return rgb;
    }
}
