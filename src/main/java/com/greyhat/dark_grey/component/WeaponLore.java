package com.greyhat.dark_grey.component;

import java.math.BigDecimal;
import java.util.List;

import net.minecraft.item.ItemStack;

/** 沿用地底太阳的金色伤害、青色概述、黄色操作和分色技能说明。 */
final class WeaponLore {
    private final List<String> lines;
    private final float base;

    WeaponLore(List<String> lines, ItemStack stack, String summary) {
        this(lines, HeavyStrikeComponent.resolveWeaponAttackDamage(stack), "基础伤害", summary);
    }

    WeaponLore(List<String> lines, float base, String label, String summary) {
        this.lines = lines;
        this.base = base;
        lines.add("§6" + label + "  " + num(base));
        lines.add("§b" + summary);
        lines.add("");
    }

    static String num(double value) {
        return BigDecimal.valueOf(Math.round(value * 100), 2).stripTrailingZeros().toPlainString();
    }

    static String seconds(int ticks) {
        return num(ticks / 20.0) + " 秒";
    }

    String damage(float multiplier) {
        return num(base * multiplier) + " 点（" + num(multiplier * 100) + "%）";
    }

    void key(String text) { lines.add("§e" + text); }
    void section(String title) { lines.add(""); lines.add(title); }
    void detail(String text) { lines.add("§7  " + text); }
}
