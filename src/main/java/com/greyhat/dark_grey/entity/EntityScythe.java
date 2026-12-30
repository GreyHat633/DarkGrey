//
// Decompiled by Procyon v0.6.0
//

package com.greyhat.dark_grey.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import com.greyhat.dark_grey.network.WeaponBurstMessage;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;

public class EntityScythe extends Entity {

    private static final double SWEEP_RADIUS = 5.0D;
    private static final double VERTICAL_REACH = 2.5D;

    private EntityLivingBase owner;

    public EntityScythe(final World worldIn) {
        super(worldIn);
        this.setSize(1.0f, 1.0f);
    }

    public EntityScythe(final World worldIn, final EntityLivingBase owner) {
        super(worldIn);
        this.owner = owner;
        this.dataWatcher.updateObject(20, Integer.valueOf(owner.getEntityId()));
        this.setSize(1.0f, 1.0f);
        this.setPosition(owner.posX, owner.posY + owner.getEyeHeight() / 2.0f, owner.posZ);
    }

    protected void entityInit() {
        this.dataWatcher.addObject(20, Integer.valueOf(-1));
        this.ignoreFrustumCheck = true;
    }

    public EntityLivingBase getSweepOwner() {
        if (this.owner == null && this.worldObj.isRemote) {
            Entity e = this.worldObj.getEntityByID(this.dataWatcher.getWatchableObjectInt(20));
            if (e instanceof EntityLivingBase) this.owner = (EntityLivingBase) e;
        }
        return this.owner;
    }

    public void onUpdate() {
        super.onUpdate();
        if (this.owner != null && !this.owner.isDead) {
            this.setPosition(this.owner.posX, this.owner.posY + this.owner.getEyeHeight() / 2.0f, this.owner.posZ);
        }
        // All motes and blade afterimages are drawn as one local sweep, not particle entities.
        if (!this.worldObj.isRemote) {
            if (this.owner == null || this.owner.isDead || this.owner.worldObj != this.worldObj) {
                this.setDead();
                return;
            }
            if (this.ticksExisted == 10) {
                final AxisAlignedBB aabb = this.boundingBox.expand(SWEEP_RADIUS, VERTICAL_REACH, SWEEP_RADIUS);
                final List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity((Entity) this.owner, aabb);
                final DamageSource source = RPGDamageSources.causeCasterDamage(this.owner);
                final float damage = 35.0f;
                WeaponBurstMessage cuts=null;
                for (final Entity entity : list) {
                    final double deltaX = entity.posX - this.owner.posX;
                    final double deltaZ = entity.posZ - this.owner.posZ;
                    if (entity instanceof EntityLivingBase
                        && CombatTargeting.canDamage(this.owner, (EntityLivingBase) entity, false)
                        && deltaX * deltaX + deltaZ * deltaZ <= SWEEP_RADIUS * SWEEP_RADIUS) {
                        if(entity.attackEntityFrom(source,damage)) {
                            if(cuts==null) cuts=WeaponBurstMessage.contacts(WeaponBurstMessage.SCYTHE_HIT,posX,posY,posZ);
                            cuts.contact(entity.posX,entity.boundingBox.minY+entity.height*.52,entity.posZ,.42+entity.width*.39);
                        }
                    }
                }
                if(cuts!=null) cuts.send(worldObj);
            }
            if (this.ticksExisted >= 20) {
                this.setDead();
            }
        }
    }

    protected void readEntityFromNBT(final NBTTagCompound compound) {
        this.ticksExisted = compound.getInteger("TicksAlive");
        this.setDead();
    }

    protected void writeEntityToNBT(final NBTTagCompound compound) {
        compound.setInteger("TicksAlive", this.ticksExisted);
    }
}
