package com.greyhat.dark_grey.component;

import static com.greyhat.dark_grey.component.WeaponLore.num;
import static com.greyhat.dark_grey.component.WeaponLore.seconds;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnHit;
import com.greyhat.dark_grey.api.capability.IOnLeftClick;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.combat.KingdomCombat;
import com.greyhat.dark_grey.mark.type.AshScarMarkType;

/** Shared configuration only. Each player owns a separate combat window. */
public final class ComponentAshKingdom implements IRPGComponent, IOnLeftClick, IOnHit, IOnRightClick, IHasTooltip {

    public float waveMultiplier = 1, waveLength = 5, waveWidth = 3, waveRange = 20, waveSpeed = 1.6F;
    public int chargeTicks = 100;
    public float chargedLength = 15, chargedWidth = 9, chargedRange = 30, chargedMultiplier = 12.5F;
    public int resistanceLevels = 3, resistanceTicks = 200, guardTicks = 10, guardCooldownTicks = 160;
    public int comboHits = 15, comboGapTicks = 40, riftWindowTicks = 80, dashCooldownTicks = 8, swingTicks = 6;
    public float dashRange = 8, dashMultiplier = 2.35F, burstMultiplier = 20;

    @Override
    public String getComponentId() {
        return "灰与黑之国";
    }

    private static float value(JsonObject json, String key, float fallback, float min, float max) {
        if (!json.has(key)) return fallback;
        return HeavyStrikeComponent.clampFinite(json.get(key).getAsFloat(), min, max, fallback);
    }

    @Override
    public void configure(JsonObject json) {
        waveMultiplier = value(json, "waveMultiplier", 1, 0, 100);
        waveLength = value(json, "waveLength", 5, 1, 12);
        waveWidth = value(json, "waveWidth", 3, 0.5F, 8);
        waveRange = value(json, "waveRange", 20, 1, 48);
        waveSpeed = value(json, "waveSpeed", 1.6F, 0.5F, 4);
        chargeTicks = Math.round(value(json, "chargeTicks", 100, 10, 600));
        chargedLength = value(json, "chargedLength", 15, 1, 24);
        chargedWidth = value(json, "chargedWidth", 9, 0.5F, 16);
        chargedRange = value(json, "chargedRange", 30, 1, 48);
        chargedMultiplier = value(json, "chargedMultiplier", 12.5F, 0, 100);
        resistanceLevels = Math.round(value(json, "resistanceLevels", 3, 1, 5));
        resistanceTicks = Math.round(value(json, "resistanceTicks", 200, 1, 2400));
        guardTicks = Math.round(value(json, "guardTicks", 10, 1, 80));
        guardCooldownTicks = Math.round(value(json, "guardCooldownTicks", 160, 1, 2400));
        comboHits = Math.round(value(json, "comboHits", 15, 1, 100));
        comboGapTicks = Math.round(value(json, "comboGapTicks", 40, 1, 400));
        riftWindowTicks = Math.round(value(json, "riftWindowTicks", 80, 1, 400));
        dashRange = value(json, "dashRange", 8, 1, 24);
        dashMultiplier = value(json, "dashMultiplier", 2.35F, 0, 100);
        dashCooldownTicks = Math.round(value(json, "dashCooldownTicks", 8, 4, 100));
        swingTicks = Math.round(value(json, "swingTicks", 6, 1, 40));
        burstMultiplier = value(json, "burstMultiplier", 20, 0, 100);
    }

    @Override
    public boolean onLeftClick(ItemStack stack, EntityPlayer player) {
        // 返回 true 会同时取消原版近战，不能只拦截剑气。
        return !player.worldObj.isRemote && !KingdomCombat.swing(player, stack, this);
    }

    @Override
    public void onHit(ItemStack stack, EntityLivingBase attacker, EntityLivingBase target, float damage) {
        if (!attacker.worldObj.isRemote && attacker instanceof EntityPlayer) {
            KingdomCombat.meleeHit((EntityPlayer) attacker, target);
        }
    }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.clearItemInUse();
        if (!world.isRemote) KingdomCombat.use(player, stack, this);
        return stack;
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        WeaponLore lore = new WeaponLore(lines, stack, "挥剑释放星弧，成功格挡或连续挥剑可开启撕裂");
        lore.key("轻点左键  星弧    长按左键  坍缩");
        lore.key("右键  格挡投射物或发动无限大撕裂");
        lore.section("§a星弧与坍缩");
        lore.detail("每 " + seconds(swingTicks) + " 挥剑一次，星弧造成 " + lore.damage(waveMultiplier));
        lore.detail(num(waveLength) + "×" + num(waveWidth) + " 格，射程 " + num(waveRange)
            + " 格，命中叠抗性，最多 " + resistanceLevels + " 层，持续 " + seconds(resistanceTicks));
        lore.detail("蓄力 " + seconds(chargeTicks) + " 后松开发射，提前松开取消");
        lore.detail("坍缩 " + num(chargedLength) + "×" + num(chargedWidth) + " 格，射程 " + num(chargedRange)
            + " 格，造成 " + lore.damage(waveMultiplier * chargedMultiplier));
        lore.section("§d格挡与无限大撕裂");
        lore.detail("格挡 " + seconds(guardTicks) + "，落空冷却 " + seconds(guardCooldownTicks) + "，冷却期间禁用撕裂");
        lore.detail("格挡成功或连挥 " + comboHits + " 次开启撕裂，持续 " + seconds(riftWindowTicks) + "，期间禁用左键");
        lore.detail("空挥计数，间隔超过 " + seconds(comboGapTicks) + " 重置，格挡冷却时暂停");
        lore.detail("冲刺 " + num(dashRange) + " 格，造成 " + lore.damage(dashMultiplier) + "，间隔 " + seconds(dashCooldownTicks));
        lore.detail("每次命中叠一层灰之剑痕，满 " + AshScarMarkType.MAX + " 层清空");
        lore.detail("引爆追加 " + lore.damage(burstMultiplier) + "，每轮每个目标最多两次");
    }
}
