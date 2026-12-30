package com.greyhat.dark_grey.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.api.MarkApplyContext;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;

public class EntityHydrothermalVent extends Entity {

    private EntityPlayer ownerCache;
    private UUID ownerUUID;
    private int heightCache = -1;

    public EntityHydrothermalVent(World world) {
        super(world);
        this.setSize(1.5F, 1.0F);
        this.ignoreFrustumCheck = true; // The visible plume reaches far above the collision box.
    }

    public void setOwner(EntityPlayer player) {
        this.ownerCache = player;
        this.ownerUUID = player.getUniqueID();
    }

    private EntityPlayer getOwner() {
        if (this.ownerCache == null && this.ownerUUID != null) {
            this.ownerCache = this.worldObj.func_152378_a(this.ownerUUID);
        }
        return this.ownerCache;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(16, (byte) 8); // heightCache default 8
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (!this.worldObj.isRemote && this.ticksExisted == 1) {
            this.dataWatcher.updateObject(16, (byte) getWaterHeight());
        }

        EntityPlayer currentOwner = getOwner();
        if (currentOwner == null && !this.worldObj.isRemote) {
            this.setDead();
            return;
        }

        if (this.worldObj.isRemote) {
            // The jet, foam and droplets share the renderer's batch. Only soft steam needs particles.
            if (ticksExisted >= 10 && ticksExisted < 17 && worldObj.getClosestPlayerToEntity(this, 32) != null) {
                int h = getWaterHeight();
                if (h > 0) {
                    double angle = ticksExisted * 2.4 + getEntityId();
                    for (int i = 0; i < 2; i++, angle += Math.PI) {
                        double dx = Math.cos(angle), dz = Math.sin(angle);
                        worldObj.spawnParticle("cloud", posX + dx * .42, posY + .12, posZ + dz * .42,
                            dx * .09, .055, dz * .09);
                        if (ticksExisted >= 12) worldObj.spawnParticle("cloud",
                            posX + dx * .54, posY + h - .3, posZ + dz * .54, dx * .06, .04, dz * .06);
                    }
                }
            }
        } else {
            if (this.ticksExisted == 10) {
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "liquid.splash", 3.0F, 0.8F + this.rand.nextFloat() * 0.4F);
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.explode", 0.5F, 1.2F);
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.fizz", 2.0F, 0.5F);
                applyDamage();
            }
            if (this.ticksExisted >= 20) {
                this.setDead();
            }
        }
    }

    private void applyDamage() {
        EntityPlayer currentOwner = getOwner();
        if (currentOwner == null) return;

        int h = getWaterHeight();
        double r = 1.0;

        AxisAlignedBB broadAABB = AxisAlignedBB
            .getBoundingBox(this.posX - r, this.posY - 0.1, this.posZ - r, this.posX + r, this.posY + h, this.posZ + r);

        @SuppressWarnings("unchecked")
        List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, broadAABB);
        for (Entity e : list) {
            if (e instanceof EntityLivingBase) {
                EntityLivingBase target = (EntityLivingBase) e;
                if (CombatTargeting.canDamage(currentOwner, target, false)) {
                    // XZ Distance from center to entity's AABB
                    double dx = Math
                        .max(0, Math.max(this.posX - target.boundingBox.maxX, target.boundingBox.minX - this.posX));
                    double dz = Math
                        .max(0, Math.max(this.posZ - target.boundingBox.maxZ, target.boundingBox.minZ - this.posZ));

                    if (dx * dx + dz * dz <= r * r) {
                        int oldScorch = MarkManager.getStacks(target, "scorch");

                        DamageSource src = RPGDamageSources.causeHydrothermalVentDamage(currentOwner);
                        if (com.greyhat.dark_grey.api.RPGDamageSources.dealDamageWithoutInvulnerability(target, src, 80.0F)) {
                            // 100% detonate old scorch
                            if (oldScorch > 0) {
                                IMarkType markType = MarkRegistry.get("scorch");
                                if (markType instanceof ScorchMarkType) {
                                    ((ScorchMarkType) markType).detonate(target, currentOwner, 1.0F);
                                }
                            }

                            // Apply +1 scorch
                            MarkManager.apply(
                                target,
                                "scorch",
                                new MarkApplyContext.Builder().requestedStacks(1)
                                    .source(currentOwner)
                                    .stableDurationTicks(30)
                                    .build()); // 30 is default stable duration for scorch

                            // Knock up 6-15 blocks
                            double knockupHeight = 6.0 + this.rand.nextDouble() * 9.0;
                            double knockupMotion = Math.sqrt(2.0 * 0.08 * knockupHeight); // Approx motionY using g=0.08
                            target.motionY = knockupMotion;
                            target.velocityChanged = true;
                        }
                    }
                }
            }
        }
    }

    public int getWaterHeight() {
        if (this.worldObj.isRemote) {
            return this.dataWatcher.getWatchableObjectByte(16);
        }
        if (this.heightCache != -1) return this.heightCache;

        int startX = MathHelper.floor_double(this.posX - 1.0);
        int endX = MathHelper.floor_double(this.posX + 1.0);
        int startZ = MathHelper.floor_double(this.posZ - 1.0);
        int endZ = MathHelper.floor_double(this.posZ + 1.0);
        int startY = MathHelper.floor_double(this.posY);

        int maxH = 8;
        double actualMaxH = maxH;

        for (int y = startY + 1; y <= startY + maxH; y++) {
            for (int x = startX; x <= endX; x++) {
                for (int z = startZ; z <= endZ; z++) {
                    net.minecraft.block.Block block = this.worldObj.getBlock(x, y, z);
                    if (block.getMaterial()
                        .isSolid()) {
                        AxisAlignedBB bb = block.getCollisionBoundingBoxFromPool(this.worldObj, x, y, z);
                        if (bb != null) {
                            double circleDistSq = getSqDistToAABB(this.posX, this.posZ, bb);
                            if (circleDistSq <= 1.0 * 1.0) {
                                double interceptHeight = bb.minY - this.posY;
                                if (interceptHeight < actualMaxH) {
                                    actualMaxH = interceptHeight;
                                }
                            }
                        }
                    }
                }
            }
        }

        this.heightCache = (int) Math.ceil(Math.max(0, actualMaxH));
        return this.heightCache;
    }

    private double getSqDistToAABB(double cx, double cz, AxisAlignedBB bb) {
        double dx = Math.max(0, Math.max(cx - bb.maxX, bb.minX - cx));
        double dz = Math.max(0, Math.max(cz - bb.maxZ, bb.minZ - cz));
        return dx * dx + dz * dz;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        if (nbt.hasKey("OwnerUUIDMost", 4) && nbt.hasKey("OwnerUUIDLeast", 4)) {
            this.ownerUUID = new UUID(nbt.getLong("OwnerUUIDMost"), nbt.getLong("OwnerUUIDLeast"));
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        if (this.ownerUUID != null) {
            nbt.setLong("OwnerUUIDMost", this.ownerUUID.getMostSignificantBits());
            nbt.setLong("OwnerUUIDLeast", this.ownerUUID.getLeastSignificantBits());
        }
    }
}
