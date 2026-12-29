package com.greyhat.dark_grey.component;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.CooldownHelper;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IItemUseActionProvider;
import com.greyhat.dark_grey.api.capability.IOnHit;
import com.greyhat.dark_grey.api.capability.IOnPlayerStoppedUsing;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.api.capability.IOnWeaponUsingTick;
import com.greyhat.dark_grey.item.meteor.MeteorDashTracker;
import com.greyhat.dark_grey.item.meteor.MeteorFlightTracker;
import com.greyhat.dark_grey.item.meteor.MeteorLaunchMath;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;

public class ComponentMeteor implements IRPGComponent, IItemUseActionProvider, IOnWeaponUsingTick,
    IOnPlayerStoppedUsing, IOnRightClick, IOnHit, IHasTooltip {

    public static class MeteorConfig {

        public float baseDamage = 335.0f;
        public int tapThresholdTicks = 6;
        public int maxChargeTicks = 40;
        public float minLaunchElevationDeg = 20.0f;
        public float maxLaunchElevationDeg = 70.0f;
        public float launchMinSpeed = 1.0f;
        public float launchMaxSpeed = 3.5f;
        public boolean trajectoryPreview = true;
        public int trajectoryPreviewMaxTicks = 100;
        public float trajectoryRenderSkipNearDistance = 1.0f;

        public float landingRadius = 5.0f;
        public float landingDamageMultiplier = 3.0f;
        public int landingScorchStacks = 3;
        public float landingIgniteMultiplier = 1.0f;
        public boolean cancelMeteorFallDamage = true;

        public float dashDistance = 5.0f;
        public float dashImpactDamageMultiplier = 0.10f;
        public float dashIgniteMultiplier = 1.0f;
        public float dashReboundHorizontal = 0.8f;
        public float dashReboundVertical = 0.4f;
        public float dashStepHeight = 1.0f;

        public float trailWidth = 1.0f;
        public int trailDurationTicks = 60;
        public int trailIntervalTicks = 10;
        public float trailDamage = 40.0f;
        public float trailScorchChance = 0.40f;
        public int trailScorchStacks = 1;
        public float trailIgniteChance = 0.40f;
        public float trailIgniteMultiplier = 1.0f;
    }

    public MeteorConfig config = new MeteorConfig();

    @Override
    public String getComponentId() {
        return "陨星";
    }

    @Override
    public void configure(JsonObject params) {
        if (params.has("baseDamage")) config.baseDamage = params.get("baseDamage")
            .getAsFloat();
        if (params.has("tapThresholdTicks")) config.tapThresholdTicks = params.get("tapThresholdTicks")
            .getAsInt();
        if (params.has("maxChargeTicks")) config.maxChargeTicks = params.get("maxChargeTicks")
            .getAsInt();
        if (params.has("minLaunchElevationDeg")) config.minLaunchElevationDeg = params.get("minLaunchElevationDeg")
            .getAsFloat();
        if (params.has("maxLaunchElevationDeg")) config.maxLaunchElevationDeg = params.get("maxLaunchElevationDeg")
            .getAsFloat();
        if (params.has("launchMinSpeed")) config.launchMinSpeed = params.get("launchMinSpeed")
            .getAsFloat();
        if (params.has("launchMaxSpeed")) config.launchMaxSpeed = params.get("launchMaxSpeed")
            .getAsFloat();
        if (params.has("trajectoryPreview")) config.trajectoryPreview = params.get("trajectoryPreview")
            .getAsBoolean();
        if (params.has("trajectoryPreviewMaxTicks"))
            config.trajectoryPreviewMaxTicks = params.get("trajectoryPreviewMaxTicks")
                .getAsInt();
        if (params.has("trajectoryRenderSkipNearDistance"))
            config.trajectoryRenderSkipNearDistance = params.get("trajectoryRenderSkipNearDistance")
                .getAsFloat();

        if (params.has("landingRadius")) config.landingRadius = params.get("landingRadius")
            .getAsFloat();
        if (params.has("landingDamageMultiplier"))
            config.landingDamageMultiplier = params.get("landingDamageMultiplier")
                .getAsFloat();
        if (params.has("landingScorchStacks")) config.landingScorchStacks = params.get("landingScorchStacks")
            .getAsInt();
        if (params.has("landingIgniteMultiplier"))
            config.landingIgniteMultiplier = params.get("landingIgniteMultiplier")
                .getAsFloat();
        if (params.has("cancelMeteorFallDamage")) config.cancelMeteorFallDamage = params.get("cancelMeteorFallDamage")
            .getAsBoolean();

        if (params.has("dashDistance")) config.dashDistance = params.get("dashDistance")
            .getAsFloat();
        if (params.has("dashImpactDamageMultiplier"))
            config.dashImpactDamageMultiplier = params.get("dashImpactDamageMultiplier")
                .getAsFloat();
        if (params.has("dashIgniteMultiplier")) config.dashIgniteMultiplier = params.get("dashIgniteMultiplier")
            .getAsFloat();
        if (params.has("dashReboundHorizontal")) config.dashReboundHorizontal = params.get("dashReboundHorizontal")
            .getAsFloat();
        if (params.has("dashReboundVertical")) config.dashReboundVertical = params.get("dashReboundVertical")
            .getAsFloat();
        if (params.has("dashStepHeight")) config.dashStepHeight = params.get("dashStepHeight")
            .getAsFloat();

        if (params.has("trailWidth")) config.trailWidth = params.get("trailWidth")
            .getAsFloat();
        if (params.has("trailDurationTicks")) config.trailDurationTicks = params.get("trailDurationTicks")
            .getAsInt();
        if (params.has("trailIntervalTicks")) config.trailIntervalTicks = params.get("trailIntervalTicks")
            .getAsInt();
        if (params.has("trailDamage")) config.trailDamage = params.get("trailDamage")
            .getAsFloat();
        if (params.has("trailScorchChance")) config.trailScorchChance = params.get("trailScorchChance")
            .getAsFloat();
        if (params.has("trailScorchStacks")) config.trailScorchStacks = params.get("trailScorchStacks")
            .getAsInt();
        if (params.has("trailIgniteChance")) config.trailIgniteChance = params.get("trailIgniteChance")
            .getAsFloat();
        if (params.has("trailIgniteMultiplier")) config.trailIgniteMultiplier = params.get("trailIgniteMultiplier")
            .getAsFloat();
    }

    @Override
    public EnumAction getUseAction(ItemStack stack) {
        // Essential: return NONE so ItemSword's block action doesn't trigger
        return EnumAction.none;
    }

    @Override
    public ItemStack onRightClick(ItemStack weaponStack, World world, EntityPlayer player) {
        if (MeteorFlightTracker.INSTANCE.isFlightActive(player)) {
            return weaponStack;
        }

        if (weaponStack.getTagCompound() != null
            && !CooldownHelper.isReady(weaponStack.getTagCompound(), "MeteorCooldownEndMillis", 5000L)) {
            return weaponStack;
        }

        player.setItemInUse(weaponStack, 72000);
        return weaponStack;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        // Dash triggers in onPlayerStoppedUsing for tap <= 6 ticks,
        // Launch triggers in onPlayerStoppedUsing for > 6 ticks.
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (MeteorFlightTracker.INSTANCE.isFlightActive(player)) {
            return;
        }

        if (stack.getTagCompound() != null
            && !CooldownHelper.isReady(stack.getTagCompound(), "MeteorCooldownEndMillis", 5000L)) {
            return;
        }

        int heldTicks = stack.getItem()
            .getMaxItemUseDuration(stack) - timeLeft;
        if (heldTicks < config.tapThresholdTicks) {
            // Dash
            MeteorDashTracker.INSTANCE.startDash(player, this);
        } else {
            // Launch
            float yaw = player.rotationYaw;
            float pitch = player.rotationPitch;
            Vec3 vel = MeteorLaunchMath.computeInitialVelocity(
                yaw,
                pitch,
                heldTicks,
                config.tapThresholdTicks,
                config.maxChargeTicks,
                config.launchMinSpeed,
                config.launchMaxSpeed,
                config.minLaunchElevationDeg,
                config.maxLaunchElevationDeg);

            // Essential fix: Disengage ground friction immediately so air physics (0.91 drag) take effect on tick 0
            player.onGround = false;
            player.posY += 0.05D;
            player.boundingBox.offset(0.0D, 0.05D, 0.0D);

            // Cancel flight mode so projectile physics and gravity take full effect
            if (player.capabilities.isFlying) {
                player.capabilities.isFlying = false;
                if (!world.isRemote && player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                    player.sendPlayerAbilities();
                }
            }

            player.motionX = vel.xCoord;
            player.motionY = vel.yCoord;
            player.motionZ = vel.zCoord;
            player.velocityChanged = true;

            MeteorFlightTracker.INSTANCE.startFlight(player, this);
        }

        if (stack.getTagCompound() == null) {
            stack.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        }
        CooldownHelper.start(stack.getTagCompound(), "MeteorCooldownEndMillis", 200L);
    }

    @Override
    public void onHit(ItemStack weaponStack, EntityLivingBase attacker, EntityLivingBase target, float rawDamage) {
        if (attacker.worldObj.isRemote) return;

        IMarkType type = MarkRegistry.get(ScorchMarkType.ID);
        if (type instanceof ScorchMarkType) {
            ((ScorchMarkType) type).detonate(target, attacker, 1.0f);
        }
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> tooltipLines, boolean advanced) {
        tooltipLines.add(EnumChatFormatting.GOLD + "基础伤害：" + (int) config.baseDamage);
        tooltipLines.add(EnumChatFormatting.RED + "【引燃】" + EnumChatFormatting.GRAY + "：该武器造成的有效直接攻击可以引爆目标身上的灼痕印记。");
        tooltipLines.add("");

        tooltipLines.add(EnumChatFormatting.GREEN + "短按右键（5格火焰冲锋）：");
        tooltipLines.add(
            EnumChatFormatting.GRAY + "  向前冲锋 5 格，撞击敌人造成 "
                + String.format("%.1f", config.baseDamage * config.dashImpactDamageMultiplier)
                + " 点伤害并必定【引燃】");
        tooltipLines.add(EnumChatFormatting.GRAY + "  撞击敌人或障碍物时轻微后跳反弹");
        tooltipLines.add(EnumChatFormatting.GRAY + "  冲锋路径留下持续 3 秒的地面烈焰火海");
        tooltipLines.add(
            EnumChatFormatting.GRAY + "  火海每 0.5 秒造成 " + (int) config.trailDamage + " 点伤害，独立 40% 概率施加灼痕，独立 40% 概率【引燃】");

        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.GREEN + "长按右键（流星抛射轰炸）：");
        tooltipLines.add(EnumChatFormatting.GRAY + "  蓄力抛射自身，实时预览弹道轨迹与落点");
        tooltipLines.add(EnumChatFormatting.GRAY + "  蓄力时间决定抛射初速度，视角仰角决定发射角度（20°~70°）");
        tooltipLines.add(EnumChatFormatting.GRAY + "  落地瞬间引发 5 格大地震撼爆炸，免疫本次摔落伤害");
        tooltipLines.add(
            EnumChatFormatting.GRAY + "  对范围内所有敌人造成 "
                + (int) (config.baseDamage * config.landingDamageMultiplier)
                + " 点巨额伤害");
        tooltipLines.add(EnumChatFormatting.GRAY + "  100% 触发【引燃】并施加 " + config.landingScorchStacks + " 层【灼痕】印记");
    }
}
