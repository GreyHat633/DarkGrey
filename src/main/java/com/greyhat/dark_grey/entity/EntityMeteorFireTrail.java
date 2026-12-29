package com.greyhat.dark_grey.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentMeteor;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public class EntityMeteorFireTrail extends Entity implements IEntityAdditionalSpawnData {

    private EntityPlayer owner;
    private double startX;
    private double startY;
    private double startZ;
    private double endX;
    private double endY;
    private double endZ;

    private float trailWidth = 1.0F;
    private int trailDurationTicks = 60;
    private int trailIntervalTicks = 10;
    private float trailDamage = 40.0F;
    private float trailScorchChance = 0.40F;
    private int trailScorchStacks = 1;
    private float trailIgniteChance = 0.40F;
    private float trailIgniteMultiplier = 1.0F;

    private int ticksAlive = 0;

    public EntityMeteorFireTrail(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.ignoreFrustumCheck = true;
        this.noClip = true;
    }

    public EntityMeteorFireTrail(World world, EntityPlayer owner, double startX, double startY, double startZ,
        double endX, double endY, double endZ, ComponentMeteor config) {
        this(world);
        this.owner = owner;
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.endX = endX;
        this.endY = endY;
        this.endZ = endZ;

        if (config != null) {
            this.trailWidth = config.config.trailWidth;
            this.trailDurationTicks = config.config.trailDurationTicks;
            this.trailIntervalTicks = config.config.trailIntervalTicks;
            this.trailDamage = config.config.trailDamage;
            this.trailScorchChance = config.config.trailScorchChance;
            this.trailScorchStacks = config.config.trailScorchStacks;
            this.trailIgniteChance = config.config.trailIgniteChance;
            this.trailIgniteMultiplier = config.config.trailIgniteMultiplier;
        }

        this.setPosition((startX + endX) * 0.5D, Math.min(startY, endY), (startZ + endZ) * 0.5D);
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();

        ticksAlive++;
        if (ticksAlive > trailDurationTicks) {
            this.setDead();
            return;
        }

        if (worldObj.isRemote) {
            // Render ground flames and lava along the entire line (reduced to ~2 per tick)
            int particleCount = 2;
            for (int i = 0; i < particleCount; i++) {
                double t = rand.nextDouble();
                double px = startX + (endX - startX) * t + (rand.nextDouble() - 0.5D) * trailWidth;
                double py = startY + (endY - startY) * t + rand.nextDouble() * 0.25D;
                double pz = startZ + (endZ - startZ) * t + (rand.nextDouble() - 0.5D) * trailWidth;

                com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(worldObj, "flame", px, py, pz, 0.0D, 0.03D, 0.0D);
                if (rand.nextInt(8) == 0) {
                    com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(worldObj, "lava", px, py, pz, 0.0D, 0.0D, 0.0D);
                }
                if (rand.nextInt(10) == 0) {
                    com.greyhat.dark_grey.DarkGrey.proxy
                        .spawnParticle(worldObj, "smoke", px, py + 0.1D, pz, 0.0D, 0.02D, 0.0D);
                }
            }
            return;
        }

        if (ticksAlive % trailIntervalTicks == 0) {
            pulseDamage();
        }
    }

    private void pulseDamage() {
        double minX = Math.min(startX, endX) - trailWidth * 0.5D;
        double maxX = Math.max(startX, endX) + trailWidth * 0.5D;
        double minY = Math.min(startY, endY) - 0.5D;
        double maxY = Math.max(startY, endY) + 1.5D;
        double minZ = Math.min(startZ, endZ) - trailWidth * 0.5D;
        double maxZ = Math.max(startZ, endZ) + trailWidth * 0.5D;

        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
        @SuppressWarnings("unchecked")
        List<Entity> entities = worldObj.getEntitiesWithinAABBExcludingEntity(owner, box);

        IMarkType scorchTypeObj = MarkRegistry.get(ScorchMarkType.ID);
        ScorchMarkType scorchType = scorchTypeObj instanceof ScorchMarkType ? (ScorchMarkType) scorchTypeObj : null;

        for (Entity e : entities) {
            if (!(e instanceof EntityLivingBase)) continue;
            EntityLivingBase target = (EntityLivingBase) e;

            if (owner != null && !CombatTargeting.canDamage(owner, target, false)) continue;

            DamageSource source = owner != null ? DamageSource.causePlayerDamage(owner)
                .setFireDamage() : DamageSource.onFire;

            RPGDamageSources.dealDamageWithoutInvulnerability(target, source, trailDamage);

            boolean applyIgnite = rand.nextDouble() < trailIgniteChance;
            boolean applyScorch = rand.nextDouble() < trailScorchChance;

            if (scorchType != null) {
                if (applyIgnite) {
                    scorchType.detonate(target, owner, trailIgniteMultiplier);
                }
                if (applyScorch) {
                    MarkManager.apply(target, ScorchMarkType.ID, trailScorchStacks, owner);
                }
            }
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeDouble(startX);
        buffer.writeDouble(startY);
        buffer.writeDouble(startZ);
        buffer.writeDouble(endX);
        buffer.writeDouble(endY);
        buffer.writeDouble(endZ);
        buffer.writeFloat(trailWidth);
        buffer.writeInt(trailDurationTicks);
    }

    @Override
    public void readSpawnData(ByteBuf additionalData) {
        this.startX = additionalData.readDouble();
        this.startY = additionalData.readDouble();
        this.startZ = additionalData.readDouble();
        this.endX = additionalData.readDouble();
        this.endY = additionalData.readDouble();
        this.endZ = additionalData.readDouble();
        this.trailWidth = additionalData.readFloat();
        this.trailDurationTicks = additionalData.readInt();
        this.setPosition((startX + endX) * 0.5D, Math.min(startY, endY), (startZ + endZ) * 0.5D);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        ticksAlive = nbt.getInteger("TicksAlive");
        startX = nbt.getDouble("StartX");
        startY = nbt.getDouble("StartY");
        startZ = nbt.getDouble("StartZ");
        endX = nbt.getDouble("EndX");
        endY = nbt.getDouble("EndY");
        endZ = nbt.getDouble("EndZ");
        trailWidth = nbt.getFloat("TrailWidth");
        trailDurationTicks = nbt.getInteger("TrailDurationTicks");
        trailIntervalTicks = nbt.getInteger("TrailIntervalTicks");
        trailDamage = nbt.getFloat("TrailDamage");
        trailScorchChance = nbt.getFloat("TrailScorchChance");
        trailScorchStacks = nbt.getInteger("TrailScorchStacks");
        trailIgniteChance = nbt.getFloat("TrailIgniteChance");
        trailIgniteMultiplier = nbt.getFloat("TrailIgniteMultiplier");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        nbt.setInteger("TicksAlive", ticksAlive);
        nbt.setDouble("StartX", startX);
        nbt.setDouble("StartY", startY);
        nbt.setDouble("StartZ", startZ);
        nbt.setDouble("EndX", endX);
        nbt.setDouble("EndY", endY);
        nbt.setDouble("EndZ", endZ);
        nbt.setFloat("TrailWidth", trailWidth);
        nbt.setInteger("TrailDurationTicks", trailDurationTicks);
        nbt.setInteger("TrailIntervalTicks", trailIntervalTicks);
        nbt.setFloat("TrailDamage", trailDamage);
        nbt.setFloat("TrailScorchChance", trailScorchChance);
        nbt.setInteger("TrailScorchStacks", trailScorchStacks);
        nbt.setFloat("TrailIgniteChance", trailIgniteChance);
        nbt.setFloat("TrailIgniteMultiplier", trailIgniteMultiplier);
    }
}
