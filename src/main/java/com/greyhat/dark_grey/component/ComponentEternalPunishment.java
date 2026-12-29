package com.greyhat.dark_grey.component;

import static com.greyhat.dark_grey.component.WeaponLore.num;
import static com.greyhat.dark_grey.component.WeaponLore.seconds;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnPlayerStoppedUsing;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.api.capability.IOnWeaponUsingTick;
import com.greyhat.dark_grey.combat.PenanceCast;

/** 组件只保存配置，每次施法在服务端单独记录施法者与攻击力快照。 */
public final class ComponentEternalPunishment implements IRPGComponent, IOnRightClick, IOnPlayerStoppedUsing,
    IOnWeaponUsingTick, IHasTooltip {

    private int chargeTicks = 30;
    private float riseHeight = 5;
    private float range = 12;
    private int diveTicks = 5;
    private float impactRadius = 2;
    private float impactMultiplier = 5.5F;
    private float spikeRadius = 5;
    private float spikeMultiplier = 1.25F;
    private int spikeTicks = 20;
    private int cooldownTicks = 100;

    @Override
    public String getComponentId() {
        return "永罚";
    }

    private static float value(JsonObject json, String key, float fallback, float min, float max) {
        if (!json.has(key)) return fallback;
        return HeavyStrikeComponent.clampFinite(json.get(key).getAsFloat(), min, max, fallback);
    }

    @Override
    public void configure(JsonObject json) {
        chargeTicks = Math.round(value(json, "chargeTicks", 30, 1, 200));
        riseHeight = value(json, "riseHeight", 5, 0.5F, 12);
        range = value(json, "range", 12, 1, 24);
        diveTicks = Math.round(value(json, "diveTicks", 5, 1, 20));
        impactRadius = value(json, "impactRadius", 2, 0.25F, 10);
        impactMultiplier = value(json, "impactMultiplier", 5.5F, 0, 100);
        spikeRadius = value(json, "spikeRadius", 5, 0.5F, 10);
        spikeMultiplier = value(json, "spikeMultiplier", 1.25F, 0, 100);
        spikeTicks = Math.round(value(json, "spikeTicks", 20, 1, 100));
        cooldownTicks = Math.round(value(json, "cooldownTicks", 100, 1, 1200));
    }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            PenanceCast.begin(player, stack, chargeTicks, riseHeight, range, diveTicks, impactRadius, impactMultiplier,
                spikeRadius, spikeMultiplier, spikeTicks, cooldownTicks);
        }
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int left) {
        if (!world.isRemote) PenanceCast.release(player, stack);
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (!player.worldObj.isRemote || !player.isUsingItem()) return;
        int t = stack.getMaxItemUseDuration() - count;
        if (t < 0 || t >= chargeTicks + PenanceCast.HOVER_TICKS) return;
        // 雾留在脚边，细小的金屑沿外圈上浮，给准星让出空间。
        double angle = 0.42 * t;
        double x = Math.cos(angle), z = Math.sin(angle);
        double feet = player.boundingBox.minY;
        if (t % 2 == 0) {
            DarkGrey.proxy.spawnPenanceParticle(player.worldObj, player.posX + x * 0.58, feet + 0.12,
                player.posZ + z * 0.58, -z * 0.027, 0.065, x * 0.027, false);
        }
        if (t % 3 == 0) {
            DarkGrey.proxy.spawnPenanceParticle(player.worldObj, player.posX - x * 0.74, feet + 0.24,
                player.posZ - z * 0.74, z * 0.035, 0.22, -x * 0.035, true);
        }
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        WeaponLore lore = new WeaponLore(lines, stack, "从空中俯冲，在落点唤出一圈金刺");
        lore.key("长按右键  升空并瞄准金色圆环");
        lore.key("松开右键或倒计时结束  裁决之坠");
        lore.section("§a升空瞄准");
        lore.detail(seconds(chargeTicks) + " 内升高 " + num(riseHeight) + " 格，最远瞄准 " + num(range) + " 格");
        lore.detail("蓄满后最多悬停 " + seconds(PenanceCast.HOVER_TICKS) + "，期间可继续瞄准");
        lore.detail("圆环标示金刺范围，开始俯冲时确定落点");
        lore.section("§d裁决之坠");
        lore.detail("坠击半径 " + num(impactRadius) + " 格，造成 " + lore.damage(impactMultiplier));
        lore.detail("金刺半径 " + num(spikeRadius) + " 格，造成 " + lore.damage(spikeMultiplier));
        lore.detail("金刺持续 " + seconds(spikeTicks) + "，每个目标只受一次金刺伤害");
        lore.detail("冷却 " + seconds(cooldownTicks));
    }
}
