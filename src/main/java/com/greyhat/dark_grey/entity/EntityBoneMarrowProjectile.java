package com.greyhat.dark_grey.entity;

import net.minecraft.entity.EntityLivingBase;

import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;

public class EntityBoneMarrowProjectile extends GunProjectile {

    private float damage = 23.0f;
    private int fractureStableDurationTicks = 100;
    private int lifetime = 200;

    public EntityBoneMarrowProjectile(World world) {
        super(world);
    }

    public EntityBoneMarrowProjectile(World world, EntityLivingBase thrower, float damage,
        int fractureStableDurationTicks) {
        super(world, thrower);
        this.damage = damage;
        this.fractureStableDurationTicks = fractureStableDurationTicks;
    }

    public EntityBoneMarrowProjectile(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    protected float getGravityVelocity() {
        return 0.000025F; // About half a block of drop over the full 128-block shot.
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (this.ticksExisted > lifetime) {
            this.setDead();
            return;
        }

        // Stunning particle trail on client side
        if (this.worldObj.isRemote) {
            for (int i = 0; i < 4; i++) {
                double offsetX = (this.rand.nextDouble() - 0.5) * 0.3;
                double offsetY = (this.rand.nextDouble() - 0.5) * 0.3;
                double offsetZ = (this.rand.nextDouble() - 0.5) * 0.3;

                // Bone dust (blockcrack using bone block / quartz block colors)
                this.worldObj.spawnParticle(
                    "iconcrack_352",
                    this.posX + offsetX,
                    this.posY + offsetY,
                    this.posZ + offsetZ,
                    -this.motionX * 0.1,
                    -this.motionY * 0.1,
                    -this.motionZ * 0.1);

                // Magic trail
                this.worldObj
                    .spawnParticle("crit", this.posX + offsetX, this.posY + offsetY, this.posZ + offsetZ, 0, 0, 0);
            }
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) {
        if (!this.worldObj.isRemote) {
            EntityLivingBase thrower = this.getThrower();

            // Explosion radius (5.0 blocks, which matches the visual particles spread)
            double radius = 5.0;
            java.util.List<EntityLivingBase> targets = this.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, this.boundingBox.expand(radius, radius, radius));

            for (EntityLivingBase target : targets) {
                if (target == thrower || target.getDistanceSqToEntity(this) > radius * radius) {
                    continue;
                }

                if (thrower != null && CombatTargeting.canDamage(thrower, target, false)) {
                    DamageSource source = RPGDamageSources.causeArrowDamage(this, thrower);
                    boolean damaged = com.greyhat.dark_grey.api.RPGDamageSources.dealDamageWithoutInvulnerability(target, source, this.damage);
                    if (damaged) {
                        // Apply fracture mark
                        com.greyhat.dark_grey.mark.api.MarkApplyContext ctx = new com.greyhat.dark_grey.mark.api.MarkApplyContext.Builder()
                            .source(thrower)
                            .requestedStacks(1)
                            .worldTime(this.worldObj.getTotalWorldTime())
                            .stableDurationTicks(fractureStableDurationTicks)
                            .build();
                        MarkManager.apply(target, "fracture", ctx);

                        // Impact sound for each target hit
                        this.worldObj
                            .playSoundAtEntity(target, "random.break", 1.0F, 0.8F + this.rand.nextFloat() * 0.4F);
                    }
                }
            }

            // Explode particles and sound on hit
            this.worldObj.playSoundEffect(
                this.posX,
                this.posY,
                this.posZ,
                "random.explode",
                2.0F,
                0.8F + this.rand.nextFloat() * 0.4F);

            com.greyhat.dark_grey.network.WeaponBurstMessage.bone(worldObj, posX, posY, posZ);
            this.setDead();
        }
    }
}
