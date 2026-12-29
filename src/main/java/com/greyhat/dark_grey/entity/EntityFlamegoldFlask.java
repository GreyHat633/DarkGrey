package com.greyhat.dark_grey.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.api.MarkApplyContext;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public class EntityFlamegoldFlask extends EntityThrowable implements IEntityAdditionalSpawnData {

    public float fieldRadius = 4.0F;
    public int fieldDurationTicks = 200;
    public int pulseIntervalTicks = 10;
    public float pulseDamage = 30.0F;
    public float scorchApplyChance = 0.25F;
    public int scorchStacks = 1;
    public float fieldHeight = 4.0F;
    public boolean respectHorizontalWalls = false;

    public float projectileGravity = 0.03F;
    public int projectileLifetimeTicks = 200;

    private int ageTicks;
    private boolean impacted;

    public void refreshBoundingBox() { this.setSize(0.25F, 0.25F); }

    public EntityFlamegoldFlask(World world) {
        super(world);
        this.setSize(0.25F, 0.25F);
    }

    public EntityFlamegoldFlask(World world, EntityLivingBase thrower) {
        super(world, thrower);
        this.setSize(0.25F, 0.25F);
    }

    @Override
    protected float getGravityVelocity() {
        return this.projectileGravity;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.isDead) return;
        this.ageTicks++;
        if (this.ageTicks >= this.projectileLifetimeTicks) {
            this.setDead();
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) {
        if (this.impacted) return;
        this.impacted = true;

        if (this.worldObj.isRemote) {
            spawnImpactParticles();
            return;
        }

        double impactX = this.posX;
        double impactY = this.posY;
        double impactZ = this.posZ;
        if (mop != null && mop.hitVec != null) {
            impactX = mop.hitVec.xCoord;
            impactY = mop.hitVec.yCoord;
            impactZ = mop.hitVec.zCoord;
        }

        if (mop != null && mop.entityHit != null) {
            double groundY = resolveGroundY(impactX, impactY, impactZ);
            if (!Double.isNaN(groundY)) {
                impactY = groundY;
            }
        }

        EntityFlamegoldBurningField field = new EntityFlamegoldBurningField(this.worldObj);
        field.fieldRadius = this.fieldRadius;
        field.fieldDurationTicks = this.fieldDurationTicks;
        field.pulseIntervalTicks = this.pulseIntervalTicks;
        field.pulseDamage = this.pulseDamage;
        field.scorchApplyChance = this.scorchApplyChance;
        field.scorchStacks = this.scorchStacks;
        field.fieldHeight = this.fieldHeight;
        field.respectHorizontalWalls = this.respectHorizontalWalls;
        field.setThrower(this.getThrower());
        field.refreshBoundingBox();
        field.setPosition(impactX, impactY, impactZ);

        this.worldObj.spawnEntityInWorld(field);
        this.worldObj.playSoundEffect(impactX, impactY, impactZ, "random.glass", 0.8F, 1.35F);
        this.setDead();
    }

    private double resolveGroundY(double x, double impactY, double z) {
        if (impactY <= 0.0D) return impactY;
        Vec3 start = Vec3.createVectorHelper(x, impactY + 0.5D, z);
        Vec3 end = Vec3.createVectorHelper(x, 0.0D, z);
        MovingObjectPosition ground = this.worldObj.rayTraceBlocks(start, end);
        if (ground != null && ground.hitVec != null
            && ground.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            return ground.hitVec.yCoord;
        }
        return impactY;
    }

    private void spawnImpactParticles() {
        for (int i = 0; i < 18; i++) {
            double angle = this.rand.nextDouble() * Math.PI * 2.0D;
            double radius = 0.15D + this.rand.nextDouble() * 0.55D;
            double px = this.posX + Math.cos(angle) * radius;
            double pz = this.posZ + Math.sin(angle) * radius;
            double py = this.posY + this.rand.nextDouble() * 0.35D;
            DarkGrey.proxy.spawnParticle(
                this.worldObj,
                i % 3 == 0 ? "lava" : "flame",
                px,
                py,
                pz,
                Math.cos(angle) * 0.08D,
                0.08D + this.rand.nextDouble() * 0.12D,
                Math.sin(angle) * 0.08D);
        }
        for (int i = 0; i < 6; i++) {
            DarkGrey.proxy.spawnParticle(
                this.worldObj,
                "crit",
                this.posX,
                this.posY + 0.1D,
                this.posZ,
                (this.rand.nextDouble() - 0.5D) * 0.35D,
                0.15D + this.rand.nextDouble() * 0.2D,
                (this.rand.nextDouble() - 0.5D) * 0.35D);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat("FieldRadius", this.fieldRadius);
        compound.setInteger("FieldDurationTicks", this.fieldDurationTicks);
        compound.setInteger("PulseIntervalTicks", this.pulseIntervalTicks);
        compound.setFloat("PulseDamage", this.pulseDamage);
        compound.setFloat("ScorchApplyChance", this.scorchApplyChance);
        compound.setInteger("ScorchStacks", this.scorchStacks);
        compound.setFloat("FieldHeight", this.fieldHeight);
        compound.setBoolean("RespectHorizontalWalls", this.respectHorizontalWalls);
        compound.setFloat("ProjectileGravity", this.projectileGravity);
        compound.setInteger("ProjectileLifetimeTicks", this.projectileLifetimeTicks);
        compound.setInteger("AgeTicks", this.ageTicks);
        compound.setBoolean("Impacted", this.impacted);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey("FieldRadius")) this.fieldRadius = compound.getFloat("FieldRadius");
        if (compound.hasKey("FieldDurationTicks")) this.fieldDurationTicks = compound.getInteger("FieldDurationTicks");
        if (compound.hasKey("PulseIntervalTicks")) this.pulseIntervalTicks = compound.getInteger("PulseIntervalTicks");
        if (compound.hasKey("PulseDamage")) this.pulseDamage = compound.getFloat("PulseDamage");
        if (compound.hasKey("ScorchApplyChance")) this.scorchApplyChance = compound.getFloat("ScorchApplyChance");
        if (compound.hasKey("ScorchStacks")) this.scorchStacks = compound.getInteger("ScorchStacks");
        if (compound.hasKey("FieldHeight")) this.fieldHeight = compound.getFloat("FieldHeight");
        if (compound.hasKey("RespectHorizontalWalls")) {
            this.respectHorizontalWalls = compound.getBoolean("RespectHorizontalWalls");
        }
        if (compound.hasKey("ProjectileGravity")) this.projectileGravity = compound.getFloat("ProjectileGravity");
        if (compound.hasKey("ProjectileLifetimeTicks")) {
            this.projectileLifetimeTicks = compound.getInteger("ProjectileLifetimeTicks");
        }
        if (compound.hasKey("AgeTicks")) this.ageTicks = compound.getInteger("AgeTicks");
        if (compound.hasKey("Impacted")) this.impacted = compound.getBoolean("Impacted");
        if (this.impacted) this.setDead();
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeFloat(this.fieldRadius);
        buffer.writeFloat(this.fieldHeight);
        buffer.writeInt(this.pulseIntervalTicks);
        ByteBufUtils.writeUTF8String(buffer, "flamegold");
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        this.fieldRadius = buffer.readFloat();
        this.fieldHeight = buffer.readFloat();
        this.pulseIntervalTicks = buffer.readInt();
        ByteBufUtils.readUTF8String(buffer);
    }
}
