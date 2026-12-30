package com.greyhat.dark_grey.component;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnPlayerStoppedUsing;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.api.capability.IOnWeaponUsingTick;
import com.greyhat.dark_grey.api.capability.IScorchDetonateBonus;
import com.greyhat.dark_grey.entity.EntityPhantomStrike;
import com.greyhat.dark_grey.event.SolarDashTracker;

public class ComponentSolarFlare implements IRPGComponent, IOnWeaponUsingTick, IOnPlayerStoppedUsing, IOnRightClick,
    IHasTooltip, IScorchDetonateBonus {

    static final int ARM_TICKS = 40;

    private float scorchDetonateBonus = 1.0f;

    @Override
    public String getComponentId() {
        return "耀斑";
    }

    @Override
    public void configure(JsonObject params) {
        if (params.has("scorchDetonateBonus")) {
            scorchDetonateBonus = params.get("scorchDetonateBonus")
                .getAsFloat();
        }
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> tooltipLines, boolean advanced) {
        tooltipLines.add("§6基础伤害：" + (int) 150);
        tooltipLines.add("");
        tooltipLines.add("§a[冲锋技能] (长按右键2秒)");
        tooltipLines.add("§7向视线方向快速冲刺，推开路径上的敌人并造成伤害");
        tooltipLines.add("§7撞击敌人时自动触发残影贯穿，造成额外 §c600% §7伤害");
        tooltipLines.add("§8(撞击墙壁会中断冲锋)");
    }

    @Override
    public ItemStack onRightClick(ItemStack weaponStack, World world, EntityPlayer player) {
        SolarDashTracker.clear(player);
        return weaponStack;
    }

    @Override
    public void onUsingTick(ItemStack weaponStack, EntityPlayer player, int count) {
        // If we have already hit something, do not apply dash velocity, just let the player hold the item and rebound.
        if (SolarDashTracker.hasHit(player)) {
            return;
        }

        int dashTick = weaponStack.getItem()
            .getMaxItemUseDuration(weaponStack) - count;

        SolarDashTracker.beginStep(player);
        player.moveForward = 0.0F;
        player.moveStrafing = 0.0F;

        Vec3 look = player.getLookVec();
        double progress = Math.min(1.0, dashTick / 100.0);

        // To prevent speed resetting to 0, we take the MAX of their current speed and the charge speed
        double currentHorizontalSpeed = Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
        double chargeSpeed = Math.max(currentHorizontalSpeed, 1.5 * progress);

        player.motionX = look.xCoord * chargeSpeed;
        player.motionZ = look.zCoord * chargeSpeed;

        // 满两秒后按时间判定。低头、贴身减速不再使已启动的冲锋失效。
        if(dashTick<ARM_TICKS) return;
        World world=player.worldObj;
        EntityLivingBase target=contact(world,player,look);
        if(target!=null) {
            if(!world.isRemote) impact(world,player,look,target);
            return;
        }
        // isCollidedHorizontally can remain true from a previous movement packet,
        // or be set by a side/step collision. Require a short dash grace period and
        // confirm that the player's body box is actually blocked in the current
        // forward direction before consuming the skill and playing rebound effects.
        if (player.isCollidedHorizontally
            && hasUnsteppableForwardObstacle(world, player, look)) {
            SolarDashTracker.markHit(player);

            player.motionX = -look.xCoord * 0.8;
            player.motionY = 0.4;
            player.motionZ = -look.zCoord * 0.8;

            if (!world.isRemote) {
                player.velocityChanged=true;
                com.greyhat.dark_grey.network.WeaponBurstMessage.impact(world,
                    com.greyhat.dark_grey.network.WeaponBurstMessage.FLARE,player.posX+look.xCoord*.36,
                    player.boundingBox.minY+.91,player.posZ+look.zCoord*.36,.88);
            }
            player.playSound("random.anvil_land", 1.0F, 0.8F);
            player.playSound("mob.wither.shoot", 1.0F, 0.5F);
        }
    }

    private void impact(World world,EntityPlayer player,Vec3 look,EntityLivingBase target) {
        // Capture exact movement direction BEFORE recoil
        Vec3 dashDir = Vec3.createVectorHelper(player.motionX, player.motionY, player.motionZ)
            .normalize();

        if(dashDir.lengthVector()<.001) dashDir=look;

        // Get raw damage
        float rawDamage = 150.0F;

        // Deal 600% damage
        float totalDamage = rawDamage * 6.0F;
        DamageSource source = DamageSource.causePlayerDamage(player)
            .setMagicDamage();
        if (!com.greyhat.dark_grey.api.RPGDamageSources.dealIndependentProjectileDamage(target, source, totalDamage)) {
            // A protection rule or invulnerability rejected the hit.
            // Keep moving and do not fabricate recoil, sounds or marks.
            return;
        }
        com.greyhat.dark_grey.mark.api.IMarkType type = com.greyhat.dark_grey.mark.MarkRegistry
            .get(com.greyhat.dark_grey.mark.type.ScorchMarkType.ID);
        if (type instanceof com.greyhat.dark_grey.mark.type.ScorchMarkType) {
            ((com.greyhat.dark_grey.mark.type.ScorchMarkType) type)
                .detonate(target, player, 1.0f + getScorchDetonateBonus());
        }

        SolarDashTracker.markHit(player);

        // Recoil (bounce back)
        player.motionX = -look.xCoord * 0.8;
        player.motionY = 0.4;
        player.motionZ = -look.zCoord * 0.8;
        player.velocityChanged = true;

        // Broadcast from the stationary impact target. Binding the sound to
        // the recoiling player made the source jump away before clients
        // received it, which could make a valid entity hit sound silent.
        com.greyhat.dark_grey.network.WeaponBurstMessage.impact(world,
            com.greyhat.dark_grey.network.WeaponBurstMessage.FLARE,target.posX,
            target.boundingBox.minY+target.height*.53,target.posZ,1.48);
        world.playSoundAtEntity(target, "random.explode", 1.2F, 0.9F);
        world.playSoundAtEntity(target, "mob.wither.shoot", 1.0F, 0.5F);

        if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            com.greyhat.dark_grey.DarkGrey.NETWORK.sendTo(
                new com.greyhat.dark_grey.network.SolarFlareImpactMessage(
                    player.motionX,
                    player.motionY,
                    player.motionZ),
                (net.minecraft.entity.player.EntityPlayerMP) player);
        }

        // Knockback target
        target.addVelocity(look.xCoord * 1.5, 0.5, look.zCoord * 1.5);

        // Spawn Phantom Strike on server to actually deal damage
        EntityPhantomStrike phantom = new EntityPhantomStrike(world, player, totalDamage, dashDir);
        // The collision target already received the immediate 600% impact above.
        // Keep the phantom's piercing damage for enemies behind it without double-hitting this target.
        phantom.excludeInitialTarget(target);
        world.spawnEntityInWorld(phantom);
    }

    private boolean hasUnsteppableForwardObstacle(World world, EntityPlayer player, Vec3 look) {
        double horizontalLength = Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord);
        if (horizontalLength < 1.0E-4) {
            return false;
        }

        double probeDistance = 0.45;
        double probeX = look.xCoord / horizontalLength * probeDistance;
        double probeZ = look.zCoord / horizontalLength * probeDistance;
        AxisAlignedBB probeBox = player.boundingBox.addCoord(probeX, 0.0, probeZ)
            .contract(0.05, 0.05, 0.05);
        if (world.func_147461_a(probeBox)
            .isEmpty()) {
            return false;
        }

        // A one-block obstacle is intentionally traversable during the dash. Only
        // treat it as a wall when the same forward body box is still blocked after
        // lifting it by the configured one-block step height. Blocks without a
        // collision box (vanilla tall grass, flowers, etc.) fail the first check.
        double stepClearance = Math.max(1.0D, player.stepHeight) + 0.05D;
        AxisAlignedBB steppedProbeBox = AxisAlignedBB.getBoundingBox(
            probeBox.minX,
            probeBox.minY + stepClearance,
            probeBox.minZ,
            probeBox.maxX,
            probeBox.maxY + stepClearance,
            probeBox.maxZ);
        return !world.func_147461_a(steppedProbeBox)
            .isEmpty();
    }

    // 以玩家半径扩张敌方碰撞箱，取已经行进的线段最早接触点。
    // 第一帧只有当前身体，没有预判距离。超过正常位移的瞬移不连线。
    private EntityLivingBase contact(World world,EntityPlayer player,Vec3 look) {
        AxisAlignedBB b=player.boundingBox;
        double hx=(b.maxX-b.minX)*.5, hy=(b.maxY-b.minY)*.5, hz=(b.maxZ-b.minZ)*.5;
        Vec3 end=Vec3.createVectorHelper(b.minX+hx,b.minY+hy,b.minZ+hz);
        Vec3 start=SolarDashTracker.sample(player,end);
        if(start==null || start.squareDistanceTo(end)>36) start=end;
        AxisAlignedBB swept=b.addCoord(start.xCoord-end.xCoord,start.yCoord-end.yCoord,start.zCoord-end.zCoord)
            .expand(.041,.021,.041);
        double best=Double.POSITIVE_INFINITY;
        EntityLivingBase nearest=null;
        for(Object obj:world.getEntitiesWithinAABBExcludingEntity(player,swept)) {
            if(!(obj instanceof EntityLivingBase)) continue;
            EntityLivingBase mob=(EntityLivingBase)obj;
            if(!mob.isEntityAlive() || !com.greyhat.dark_grey.api.CombatTargeting.canDamage(player,mob,false)) continue;
            double d=firstContact(start,end,look,mob.boundingBox,hx,hy,hz);
            if(d<best && player.canEntityBeSeen(mob)) {
                best=d;
                nearest=mob;
            }
        }
        return nearest;
    }

    static double firstContact(Vec3 start,Vec3 end,Vec3 look,AxisAlignedBB target,double hx,double hy,double hz) {
        AxisAlignedBB expanded=target.expand(hx+.04,hy+.02,hz+.04);
        if(expanded.isVecInside(start)) {
            double dx=(target.maxX+target.minX)*.5-start.xCoord;
            double dz=(target.maxZ+target.minZ)*.5-start.zCoord;
            double heading=Math.hypot(look.xCoord,look.zCoord);
            if(heading<.001 || dx*look.xCoord+dz*look.zCoord>=-.10*heading) return 0;
            return Double.POSITIVE_INFINITY;
        }
        net.minecraft.util.MovingObjectPosition hit=expanded.calculateIntercept(start,end);
        if(hit!=null && hit.hitVec!=null) return start.squareDistanceTo(hit.hitVec);
        return expanded.isVecInside(end)?start.squareDistanceTo(end):Double.POSITIVE_INFINITY;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        try {
            // 松手包可能先于下一次使用回调，补查最后一次真实移动。
            if(!world.isRemote && player.isEntityAlive() && !SolarDashTracker.hasHit(player)
                && stack.getItem().getMaxItemUseDuration(stack)-timeLeft>=ARM_TICKS) {
                Vec3 look=player.getLookVec();
                EntityLivingBase target=contact(world,player,look);
                if(target!=null) impact(world,player,look,target);
            }
        } finally {
            SolarDashTracker.clear(player);
        }
    }
    @Override
    public float getScorchDetonateBonus() {
        return scorchDetonateBonus;
    }

}
