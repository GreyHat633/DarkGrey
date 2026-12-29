package com.greyhat.dark_grey.combat;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class SolarRayCastState {

    public enum Phase {

        PREPARING((byte) 0),
        ARRAY_ACTIVE((byte) 1),
        AGGREGATING((byte) 2),
        FUSED((byte) 3);

        private final byte id;

        Phase(byte id) {
            this.id = id;
        }

        public byte getId() {
            return id;
        }

        public static Phase fromId(byte id) {
            for (Phase p : values()) {
                if (p.id == id) return p;
            }
            return PREPARING;
        }
    }

    public static final UUID MOVEMENT_SLOW_UUID = UUID.fromString("7a4c6e80-d123-4567-89ab-cdef01234567");

    public final UUID casterUuid;
    public final EntityLivingBase caster;
    public final int castStartDimension;
    public final World castStartWorld;
    public final long castStartWorldTime;
    public final ItemStack initialStack;

    public int currentTicks = 0;
    public Phase currentPhase = Phase.PREPARING;
    public AttributeModifier activeModifier = null;

    // Configured parameters snapshot
    public int initialChargeTicks = 40;
    public int aggregationStartTicks = 100;
    public int aggregationDurationTicks = 100;
    public int fusionDurationTicks = 200;
    public int pulseIntervalTicks = 16;

    public float smallDamageMultiplier = 1.0f;
    public float extraBeamDamageMultiplier = 0.25f;
    public float smallScorchChance = 0.60f;

    public float largeDamageMultiplier = 3.0f;
    public float scorchDetonationMultiplier = 0.85f;

    public float movementSlowFraction = 0.80f;
    public float fusedViewSlowFraction = 0.80f;

    public double beamRange = 32.0;
    public double smallBeamRadius = 0.25;
    public double largeBeamRadius = 1.0;
    public double circleSpacing = 1.15;

    public float weaponDamage = 100.0f;

    public SolarRayCastState(EntityLivingBase caster, ItemStack initialStack) {
        this.casterUuid = caster.getUniqueID();
        this.caster = caster;
        this.castStartDimension = caster.dimension;
        this.castStartWorld = caster.worldObj;
        this.castStartWorldTime = caster.worldObj != null ? caster.worldObj.getTotalWorldTime() : 0L;
        this.initialStack = initialStack != null ? initialStack.copy() : null;
    }

    public int getMaxTotalTicks() {
        return aggregationStartTicks + aggregationDurationTicks + fusionDurationTicks; // 100 + 100 + 200 = 400
    }

    public boolean isFused() {
        return currentPhase == Phase.FUSED;
    }
}
