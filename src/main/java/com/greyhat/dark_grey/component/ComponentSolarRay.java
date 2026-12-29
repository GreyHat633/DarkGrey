package com.greyhat.dark_grey.component;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.RPGItemDataManager;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IItemUseActionProvider;
import com.greyhat.dark_grey.api.capability.IOnPlayerStoppedUsing;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.api.capability.IOnWeaponUsingTick;
import com.greyhat.dark_grey.api.capability.IScorchIgniter;
import com.greyhat.dark_grey.combat.SolarRayCastManager;
import com.greyhat.dark_grey.combat.SolarRayCastState;

public class ComponentSolarRay implements IRPGComponent, IOnRightClick, IOnWeaponUsingTick, IOnPlayerStoppedUsing,
    IHasTooltip, IScorchIgniter, IItemUseActionProvider {

    private int initialChargeTicks = 40;
    private int aggregationStartTicks = 100;
    private int aggregationDurationTicks = 100;
    private int fusionDurationTicks = 200;
    private int pulseIntervalTicks = 16;

    private float smallDamageMultiplier = 1.0f;
    private float extraBeamDamageMultiplier = 0.25f;
    private float smallScorchChance = 0.60f;

    private float largeDamageMultiplier = 3.0f;
    private float scorchDetonationMultiplier = 0.85f;

    private float movementSlowFraction = 0.80f;
    private float fusedViewSlowFraction = 0.80f;

    private double beamRange = 32.0;
    private double smallBeamRadius = 0.25;
    private double largeBeamRadius = 1.0;
    private double circleSpacing = 1.15;

    @Override
    public String getComponentId() {
        return "日耀";
    }

    @Override
    public void configure(JsonObject params) {
        if (params == null) return;

        if (params.has("initialChargeTicks")) {
            initialChargeTicks = MathHelper.clamp_int(
                params.get("initialChargeTicks")
                    .getAsInt(),
                1,
                1200);
        }
        if (params.has("aggregationStartTicks")) {
            aggregationStartTicks = MathHelper.clamp_int(
                params.get("aggregationStartTicks")
                    .getAsInt(),
                1,
                1200);
        }
        if (params.has("aggregationDurationTicks")) {
            aggregationDurationTicks = MathHelper.clamp_int(
                params.get("aggregationDurationTicks")
                    .getAsInt(),
                1,
                1200);
        }
        if (params.has("fusionDurationTicks")) {
            fusionDurationTicks = MathHelper.clamp_int(
                params.get("fusionDurationTicks")
                    .getAsInt(),
                1,
                1200);
        }
        if (params.has("pulseIntervalTicks")) {
            pulseIntervalTicks = MathHelper.clamp_int(
                params.get("pulseIntervalTicks")
                    .getAsInt(),
                1,
                200);
        }

        if (params.has("smallDamageMultiplier")) {
            smallDamageMultiplier = Math.max(
                0.0f,
                params.get("smallDamageMultiplier")
                    .getAsFloat());
        }
        if (params.has("extraBeamDamageMultiplier")) {
            extraBeamDamageMultiplier = Math.max(
                0.0f,
                params.get("extraBeamDamageMultiplier")
                    .getAsFloat());
        }
        if (params.has("smallScorchChance")) {
            smallScorchChance = MathHelper.clamp_float(
                params.get("smallScorchChance")
                    .getAsFloat(),
                0.0f,
                1.0f);
        }

        if (params.has("largeDamageMultiplier")) {
            largeDamageMultiplier = Math.max(
                0.0f,
                params.get("largeDamageMultiplier")
                    .getAsFloat());
        }
        if (params.has("scorchDetonationMultiplier")) {
            scorchDetonationMultiplier = Math.max(
                0.0f,
                params.get("scorchDetonationMultiplier")
                    .getAsFloat());
        }

        if (params.has("movementSlowFraction")) {
            movementSlowFraction = MathHelper.clamp_float(
                params.get("movementSlowFraction")
                    .getAsFloat(),
                0.0f,
                0.99f);
        }
        if (params.has("fusedViewSlowFraction")) {
            fusedViewSlowFraction = MathHelper.clamp_float(
                params.get("fusedViewSlowFraction")
                    .getAsFloat(),
                0.0f,
                0.99f);
        }

        if (params.has("beamRange")) {
            beamRange = Math.max(
                1.0,
                params.get("beamRange")
                    .getAsDouble());
        }
        if (params.has("smallBeamRadius")) {
            smallBeamRadius = Math.max(
                0.05,
                params.get("smallBeamRadius")
                    .getAsDouble());
        }
        if (params.has("largeBeamRadius")) {
            largeBeamRadius = Math.max(
                0.1,
                params.get("largeBeamRadius")
                    .getAsDouble());
        }
        if (params.has("circleSpacing")) {
            circleSpacing = Math.max(
                0.1,
                params.get("circleSpacing")
                    .getAsDouble());
        }
    }

    @Override
    public ItemStack onRightClick(ItemStack weaponStack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            SolarRayCastState state = new SolarRayCastState(player, weaponStack);
            state.initialChargeTicks = this.initialChargeTicks;
            state.aggregationStartTicks = this.aggregationStartTicks;
            state.aggregationDurationTicks = this.aggregationDurationTicks;
            state.fusionDurationTicks = this.fusionDurationTicks;
            state.pulseIntervalTicks = this.pulseIntervalTicks;
            state.smallDamageMultiplier = this.smallDamageMultiplier;
            state.extraBeamDamageMultiplier = this.extraBeamDamageMultiplier;
            state.smallScorchChance = this.smallScorchChance;
            state.largeDamageMultiplier = this.largeDamageMultiplier;
            state.scorchDetonationMultiplier = this.scorchDetonationMultiplier;
            state.movementSlowFraction = this.movementSlowFraction;
            state.fusedViewSlowFraction = this.fusedViewSlowFraction;
            state.beamRange = this.beamRange;
            state.smallBeamRadius = this.smallBeamRadius;
            state.largeBeamRadius = this.largeBeamRadius;
            state.circleSpacing = this.circleSpacing;

            float baseDamage = 100.0f;
            if (weaponStack.getItem() instanceof IRPGItemContainer) {
                String id = ((IRPGItemContainer) weaponStack.getItem()).getRpgItemId();
                RPGItemDataManager.ItemConfig config = RPGItemDataManager.getInstance()
                    .getConfig(id);
                if (config != null && config.damage > 0) {
                    baseDamage = config.damage;
                }
            }
            state.weaponDamage = baseDamage;

            SolarRayCastManager.INSTANCE.startCast(player, state);
        }
        return weaponStack;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        // Channeling is active
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (!world.isRemote) {
            SolarRayCastManager.INSTANCE.endCast(player);
        }
    }

    @Override
    public EnumAction getUseAction(ItemStack stack) {
        return EnumAction.none;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void addTooltipLines(ItemStack weaponStack, EntityPlayer player, List tooltipLines, boolean showAdvanced) {
        tooltipLines.add(EnumChatFormatting.GOLD + "长按右键：日耀射线");
        tooltipLines.add(EnumChatFormatting.GRAY + "持续施法 2 秒后，在身旁展开四座日耀法阵。");
        tooltipLines.add(EnumChatFormatting.GRAY + "法阵每 0.8 秒向准心方向齐射一次。");
        tooltipLines.add(EnumChatFormatting.GRAY + "同一目标受到多条射线照射时，伤害提高：");
        tooltipLines.add(EnumChatFormatting.YELLOW + "  100% / 125% / 150% / 175%");
        tooltipLines.add(
            EnumChatFormatting.GRAY + "每次有效齐射有 "
                + EnumChatFormatting.GOLD
                + "60%"
                + EnumChatFormatting.GRAY
                + " 概率施加 1 层【灼痕】。");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.GRAY + "持续施法 5 秒后，四座法阵开始逐渐聚合；");
        tooltipLines.add(EnumChatFormatting.GRAY + "达到 10 秒时融合为巨型日耀法阵。");
        tooltipLines.add(EnumChatFormatting.GRAY + "巨型法阵持续最多 10 秒，");
        tooltipLines.add(
            EnumChatFormatting.GRAY + "每 0.8 秒造成 "
                + EnumChatFormatting.RED
                + "300%"
                + EnumChatFormatting.GRAY
                + " 攻击力伤害，并施加 1 层【灼痕】。");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.DARK_GRAY + "施法期间移动速度降低 80%。");
        tooltipLines.add(EnumChatFormatting.DARK_GRAY + "融合状态下视角转动速度降低 80%。");
        tooltipLines.add("");
        tooltipLines
            .add(EnumChatFormatting.LIGHT_PURPLE + "[引燃] " + EnumChatFormatting.GRAY + "该武器造成的有效直接攻击可以引爆目标身上的灼痕印记。");
        tooltipLines.add(EnumChatFormatting.GRAY + "灼痕倍率：" + EnumChatFormatting.GOLD + "85%");
    }
}
