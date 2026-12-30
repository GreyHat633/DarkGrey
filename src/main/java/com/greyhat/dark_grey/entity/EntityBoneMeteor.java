package com.greyhat.dark_grey.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;

public class EntityBoneMeteor extends EntityThrowable {

    private float impactDamage;
    private double impactBoxSize;
    private String fractureMarkId;
    private int fractureStacks;

    private float customGravity = 0.04F;
    private int lifetimeTicks = 200;

    private boolean impacted = false;

    public EntityBoneMeteor(World world) {
        super(world);
    }

    public EntityBoneMeteor(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public EntityBoneMeteor(World world, EntityLivingBase thrower, float fallSpeed, float gravity, int lifetime,
        double impactBox, float damage, String markId, int markStacks) {
        super(world, thrower);
        this.customGravity = gravity;
        this.lifetimeTicks = lifetime;
        this.impactBoxSize = impactBox;
        this.impactDamage = damage;
        this.fractureMarkId = markId;
        this.fractureStacks = markStacks;

        this.motionX = 0;
        this.motionY = -fallSpeed;
        this.motionZ = 0;
    }

    @Override
    protected float getGravityVelocity() {
        return this.customGravity;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (!this.worldObj.isRemote) {
            if (this.ticksExisted > this.lifetimeTicks) {
                this.setDead();
            }
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) {
        if (this.worldObj.isRemote) return;
        if (this.impacted) {
            return;
        }
        this.impacted = true;

        EntityLivingBase caster = this.getThrower();

        double halfSize = this.impactBoxSize / 2.0;
        // Render at the actual surface, keeping the original damage box centered on the projectile.
        com.greyhat.dark_grey.network.WeaponBurstMessage.impact(worldObj,
            com.greyhat.dark_grey.network.WeaponBurstMessage.METEOR,
            posX, mop.hitVec == null ? posY : mop.hitVec.yCoord, posZ, halfSize);
        AxisAlignedBB aabb = AxisAlignedBB.getBoundingBox(
            this.posX - halfSize,
            this.posY - halfSize,
            this.posZ - halfSize,
            this.posX + halfSize,
            this.posY + halfSize,
            this.posZ + halfSize);

        for (Object obj : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, aabb)) {
            EntityLivingBase target = (EntityLivingBase) obj;
            if (CombatTargeting.canDamage(caster, target, false)) {
                DamageSource ds = RPGDamageSources.causeBoneMeteorDamage(this, caster);
                boolean damaged = RPGDamageSources.dealIndependentProjectileDamage(target, ds, this.impactDamage);
                if (damaged) {
                    MarkManager.apply(target, this.fractureMarkId, this.fractureStacks, caster);
                }
            }
        }

        this.setDead();
    }
}
