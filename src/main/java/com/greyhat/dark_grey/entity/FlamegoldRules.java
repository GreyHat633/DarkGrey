package com.greyhat.dark_grey.entity;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.api.MarkApplyContext;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import io.netty.buffer.ByteBuf;

/** Pure geometry and timing rules shared by the flamegold field and its deterministic checks. */
public final class FlamegoldRules {

    private FlamegoldRules() {}

    public static boolean isPulseTick(int ageTicks, int intervalTicks) {
        return ageTicks > 0 && intervalTicks > 0 && ageTicks % intervalTicks == 0;
    }

    public static boolean isExpiredAfterPulse(int ageTicks, int durationTicks) {
        return durationTicks > 0 && ageTicks >= durationTicks;
    }

    /** Circle-vs-AABB narrow phase on the horizontal XZ plane. */
    public static boolean intersectsCircleAabb(double centerX, double centerZ, double radius,
        double minX, double maxX, double minZ, double maxZ) {
        double closestX = clamp(centerX, minX, maxX);
        double closestZ = clamp(centerZ, minZ, maxZ);
        double dx = closestX - centerX;
        double dz = closestZ - centerZ;
        return dx * dx + dz * dz <= radius * radius;
    }

    public static boolean shouldApplyScorch(float roll, float chance) {
        return chance > 0.0F && roll >= 0.0F && roll < chance;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public static void updateField(EntityFlamegoldBurningField f) {
        if (f.worldObj.isRemote) {
            spawnParticles(f);
        } else {
            if (isPulseTick(f.ticksExisted, f.pulseIntervalTicks)) pulseDamage(f);
            if (f.ticksExisted >= f.fieldDurationTicks) f.setDead();
        }
    }

    public static void spawnParticles(EntityFlamegoldBurningField f) {
        for (int i = 0; i < 8; i++) {
            double a = ((f.ticksExisted * 0.05D) + (i * Math.PI * 0.25D)) % (Math.PI * 2.0D);
            DarkGrey.proxy.spawnParticle(f.worldObj, (i % 2 == 0) ? "flame" : "crit",
                f.posX + Math.cos(a) * f.fieldRadius, f.posY + 0.1D, f.posZ + Math.sin(a) * f.fieldRadius,
                -Math.sin(a) * 0.03D, 0.02D, Math.cos(a) * 0.03D);
        }
        if (isPulseTick(f.ticksExisted, f.pulseIntervalTicks)) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2.0D / 24.0D, s = (f.fieldRadius / (double) f.pulseIntervalTicks) * 0.9D;
                DarkGrey.proxy.spawnParticle(f.worldObj, "flame", f.posX, f.posY + 0.1D, f.posZ, Math.cos(a) * s, 0.02D, Math.sin(a) * s);
            }
        }
    }

    public static void pulseDamage(EntityFlamegoldBurningField f) {
        AxisAlignedBB b = AxisAlignedBB.getBoundingBox(
            f.posX - f.fieldRadius, f.posY, f.posZ - f.fieldRadius,
            f.posX + f.fieldRadius, f.posY + f.fieldHeight, f.posZ + f.fieldRadius);
        List<EntityLivingBase> list = f.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, b);
        EntityLivingBase owner = f.getThrower();
        for (EntityLivingBase e : list) applyDamage(f, e, owner);
    }

    public static void applyDamage(EntityFlamegoldBurningField f, EntityLivingBase e, EntityLivingBase o) {
        if (e == null || e.isDead || o == null || !CombatTargeting.canDamage(o, e, false)) return;
        if (!intersectsCircleAabb(f.posX, f.posZ, f.fieldRadius, e.boundingBox.minX, e.boundingBox.maxX, e.boundingBox.minZ, e.boundingBox.maxZ)) return;
        
        if (e.posY > f.posY + f.fieldHeight || e.posY + e.height < f.posY) return;
        
        hurtTarget(f, e, o);
    }

    public static void hurtTarget(EntityFlamegoldBurningField f, EntityLivingBase e, EntityLivingBase o) {
        DamageSource s;
        if (o != null) {
            s = new net.minecraft.util.EntityDamageSourceIndirect("flamegold_burning_field", f, o).setFireDamage().setMagicDamage();
        } else {
            s = new net.minecraft.util.DamageSource("flamegold_burning_field").setFireDamage().setMagicDamage();
        }
        
        boolean success = com.greyhat.dark_grey.api.RPGDamageSources.dealDamageWithoutInvulnerability(e, s, f.pulseDamage);
        
        if (success && shouldApplyScorch(f.worldObj.rand.nextFloat(), f.scorchApplyChance)) {
            MarkManager.apply(e, ScorchMarkType.ID, f.scorchStacks, o != null ? o : e);
        }
    }

    public static void readNBT(EntityFlamegoldBurningField f, NBTTagCompound n) {
        if (n.hasKey("FieldRadius")) f.fieldRadius = n.getFloat("FieldRadius");
        if (n.hasKey("FieldDurationTicks")) f.fieldDurationTicks = n.getInteger("FieldDurationTicks");
        if (n.hasKey("PulseIntervalTicks")) f.pulseIntervalTicks = n.getInteger("PulseIntervalTicks");
        if (n.hasKey("PulseDamage")) f.pulseDamage = n.getFloat("PulseDamage");
        if (n.hasKey("ScorchApplyChance")) f.scorchApplyChance = n.getFloat("ScorchApplyChance");
        if (n.hasKey("ScorchStacks")) f.scorchStacks = n.getInteger("ScorchStacks");
        if (n.hasKey("FieldHeight")) f.fieldHeight = n.getFloat("FieldHeight");
        if (n.hasKey("RespectHorizontalWalls")) f.respectHorizontalWalls = n.getBoolean("RespectHorizontalWalls");
        if (n.hasKey("OwnerUUIDMost") && n.hasKey("OwnerUUIDLeast")) {
            java.util.UUID uuid = new java.util.UUID(n.getLong("OwnerUUIDMost"), n.getLong("OwnerUUIDLeast"));
            f.setThrower(f.worldObj.func_152378_a(uuid));
        }
    }

    public static void writeNBT(EntityFlamegoldBurningField f, NBTTagCompound n) {
        n.setFloat("FieldRadius", f.fieldRadius);
        n.setInteger("FieldDurationTicks", f.fieldDurationTicks);
        n.setInteger("PulseIntervalTicks", f.pulseIntervalTicks);
        n.setFloat("PulseDamage", f.pulseDamage);
        n.setFloat("ScorchApplyChance", f.scorchApplyChance);
        n.setInteger("ScorchStacks", f.scorchStacks);
        n.setFloat("FieldHeight", f.fieldHeight);
        n.setBoolean("RespectHorizontalWalls", f.respectHorizontalWalls);
        if (f.getThrower() != null) {
            n.setLong("OwnerUUIDMost", f.getThrower().getUniqueID().getMostSignificantBits());
            n.setLong("OwnerUUIDLeast", f.getThrower().getUniqueID().getLeastSignificantBits());
        }
    }

    public static void writeSpawn(EntityFlamegoldBurningField f, ByteBuf b) {
        b.writeFloat(f.fieldRadius);
        b.writeInt(f.fieldDurationTicks);
        b.writeInt(f.pulseIntervalTicks);
        b.writeFloat(f.fieldHeight);
        int throwerId = f.getThrower() != null ? f.getThrower().getEntityId() : -1;
        b.writeInt(throwerId);
    }

    public static void readSpawn(EntityFlamegoldBurningField f, ByteBuf b) {
        f.fieldRadius = b.readFloat();
        f.fieldDurationTicks = b.readInt();
        f.pulseIntervalTicks = b.readInt();
        f.fieldHeight = b.readFloat();
        int throwerId = b.readInt();
        if (throwerId != -1) {
            Entity entity = f.worldObj.getEntityByID(throwerId);
            if (entity instanceof EntityLivingBase) f.setThrower((EntityLivingBase) entity);
        }
    }
}
