package com.greyhat.dark_grey.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public class EntityFlamegoldBurningField extends Entity implements IEntityAdditionalSpawnData {

    public float fieldRadius = 4.0F;
    public int fieldDurationTicks = 200;
    public int pulseIntervalTicks = 10;
    public float pulseDamage = 30.0F;
    public float scorchApplyChance = 0.25F;
    public int scorchStacks = 1;
    public float fieldHeight = 4.0F;
    public boolean respectHorizontalWalls = false;

    private EntityLivingBase thrower;

    public EntityFlamegoldBurningField(World world) {
        super(world);
        this.setSize(8.0F, 4.0F); // Initial broad phase, refreshed later
    }

    public void setThrower(EntityLivingBase thrower) {
        this.thrower = thrower;
    }

    public EntityLivingBase getThrower() {
        return this.thrower;
    }

    public void refreshBoundingBox() {
        this.setSize(fieldRadius * 2.0F, fieldHeight);
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        FlamegoldRules.updateField(this);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        FlamegoldRules.readNBT(this, tag);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        FlamegoldRules.writeNBT(this, tag);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        FlamegoldRules.writeSpawn(this, buffer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        FlamegoldRules.readSpawn(this, buffer);
    }
}
