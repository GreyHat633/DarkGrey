package com.greyhat.dark_grey.component;

import static com.greyhat.dark_grey.component.WeaponLore.num;
import static com.greyhat.dark_grey.component.WeaponLore.seconds;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnPlayerStoppedUsing;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.combat.MartyrCast;

public final class ComponentNuclearMartyr implements IRPGComponent, IOnRightClick, IOnPlayerStoppedUsing, IHasTooltip {
    private int chargeTicks = 100;
    private float healthMultiplier = 20;
    private float damageCap = 10000;
    private float blastRadius = 25;

    @Override
    public String getComponentId() { return "核子殉道者"; }

    private static float value(JsonObject params, String key, float fallback, float max) {
        if (!params.has(key)) return fallback;
        return HeavyStrikeComponent.clampFinite(params.get(key).getAsFloat(), 1, max, fallback);
    }

    @Override
    public void configure(JsonObject params) {
        chargeTicks = Math.round(value(params, "chargeTicks", 100, 600));
        healthMultiplier = value(params, "healthMultiplier", 20, 100);
        damageCap = value(params, "damageCap", 10000, 10000);
        blastRadius = value(params, "blastRadius", 25, 25);
    }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        MartyrCast.begin(player, stack, chargeTicks, healthMultiplier, damageCap, blastRadius);
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int remaining) {
        MartyrCast.cancel(player);
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        float full = player == null ? damageCap : Math.min(damageCap, player.getMaxHealth() * healthMultiplier);
        WeaponLore lore = new WeaponLore(lines, full, player == null ? "伤害上限" : "当前满蓄伤害",
            "以自身最大生命值引爆核火，爆炸不破坏地形");
        lore.key("长按右键  原地蓄力 " + seconds(chargeTicks) + "，提前松开取消");
        lines.add("§c蓄满自动引爆，施法者绝对死亡，创造模式也不例外");
        lore.section("§a蓄力代价");
        lore.detail("无法移动或跳跃，在空中仍会下落");
        lore.detail("护甲归零，来袭伤害的 150% 直接扣除当前生命");
        lore.detail("护盾、抗性、金心和免死失效，最大生命加成保留");
        lore.section("§d殉爆");
        lore.detail("球形半径 " + num(blastRadius) + " 格，固定伤害无视护甲和抗性");
        lore.detail("满蓄伤害为最大生命 × " + num(healthMultiplier) + "，上限 " + num(damageCap) + " 点");
        lore.detail("蓄力中死亡也会引爆，伤害与蘑菇云大小按进度缩放");
    }
}
