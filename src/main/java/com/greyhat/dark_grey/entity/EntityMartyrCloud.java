package com.greyhat.dark_grey.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** 同步爆心、蓄力比例及动画年龄。玩家死亡、重生后特效仍可独立播放。 */
public final class EntityMartyrCloud extends Entity implements IEntityAdditionalSpawnData {
    public static final int LIFETIME = 120;
    private float power = 1;

    public EntityMartyrCloud(World world) {
        super(world);
        noClip = true;
        ignoreFrustumCheck = true;
        renderDistanceWeight = 12;
        setSize(0.25F, 0.25F);
    }

    public EntityMartyrCloud(World world, double x, double feet, double z, float power) {
        this(world);
        this.power = Math.max(0, Math.min(1, power));
        setPosition(x, feet, z);
    }

    public float power() { return power; }

    @Override
    public void onUpdate() {
        // 静止的视觉锚点保留追踪和晚加入同步。世界负责推进年龄，无需水流、火焰和传送门检测。
        if (worldObj.isRemote) super.onUpdate();
        if (ticksExisted >= LIFETIME) setDead();
    }

    @Override
    public void writeSpawnData(ByteBuf out) { out.writeInt(ticksExisted).writeFloat(power); }

    @Override
    public void readSpawnData(ByteBuf in) {
        ticksExisted = in.readInt();
        power = Math.max(0, Math.min(1, in.readFloat()));
    }

    @Override
    protected void entityInit() {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) { return false; }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) { setDead(); }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
