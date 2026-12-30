package com.greyhat.dark_grey.combat;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import com.greyhat.dark_grey.network.SolarRayCastSyncMessage;
import com.greyhat.dark_grey.network.SolarRayPulseMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class SolarRayCastManager {

    public static final SolarRayCastManager INSTANCE = new SolarRayCastManager();

    private final Map<UUID, SolarRayCastState> activeCasts = new ConcurrentHashMap<>();

    private SolarRayCastManager() {
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public static void init() {}

    public void startCast(EntityLivingBase caster, SolarRayCastState state) {
        if (caster == null || caster.worldObj == null || caster.worldObj.isRemote) return;

        // Cancel previous if any
        cancelByUuid(caster.getUniqueID());

        activeCasts.put(caster.getUniqueID(), state);

        // Apply 80% movement slowdown
        applySpeedModifier(caster, state.movementSlowFraction);

        // Sync start to clients
        syncPhase(state, false);
    }

    public void endCast(EntityLivingBase caster) {
        if (caster == null || caster.worldObj == null || caster.worldObj.isRemote) return;
        cancelByUuid(caster.getUniqueID());
    }

    public boolean isCasting(EntityLivingBase caster) {
        if (caster == null) return false;
        return activeCasts.containsKey(caster.getUniqueID());
    }

    public SolarRayCastState getState(EntityLivingBase caster) {
        if (caster == null) return null;
        return activeCasts.get(caster.getUniqueID());
    }

    private void applySpeedModifier(EntityLivingBase caster, float slowFraction) {
        IAttributeInstance attr = caster.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (attr != null) {
            attr.removeModifier(
                new AttributeModifier(SolarRayCastState.MOVEMENT_SLOW_UUID, "Solar Ray Cast Slow", 0.0, 2));
            AttributeModifier mod = new AttributeModifier(
                SolarRayCastState.MOVEMENT_SLOW_UUID,
                "Solar Ray Cast Slow",
                -slowFraction,
                2);
            mod.setSaved(false);
            attr.applyModifier(mod);
        }
    }

    private void removeSpeedModifier(EntityLivingBase caster) {
        if (caster == null) return;
        IAttributeInstance attr = caster.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (attr != null) {
            attr.removeModifier(
                new AttributeModifier(SolarRayCastState.MOVEMENT_SLOW_UUID, "Solar Ray Cast Slow", 0.0, 2));
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Iterator<Map.Entry<UUID, SolarRayCastState>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, SolarRayCastState> entry = it.next();
            SolarRayCastState state = entry.getValue();
            EntityLivingBase caster = state.caster;

            if (caster == null || caster.worldObj == null
                || caster.worldObj != state.castStartWorld
                || caster.dimension != state.castStartDimension
                || caster.isDead
                || !caster.isEntityAlive()) {
                endCastInternal(state);
                it.remove();
                continue;
            }

            // Check if player is still holding and using the weapon
            if (caster instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) caster;
                ItemStack held = player.getCurrentEquippedItem();
                if (held == null || !(held.getItem() instanceof IRPGItemContainer)) {
                    endCastInternal(state);
                    it.remove();
                    continue;
                }
                IRPGItemContainer container = (IRPGItemContainer) held.getItem();
                if (!"solar_ray".equals(container.getRpgItemId())) {
                    endCastInternal(state);
                    it.remove();
                    continue;
                }
                if (!player.isUsingItem()) {
                    endCastInternal(state);
                    it.remove();
                    continue;
                }
            }

            state.currentTicks++;

            // Phase transitions
            SolarRayCastState.Phase oldPhase = state.currentPhase;
            if (state.currentTicks < state.initialChargeTicks) {
                state.currentPhase = SolarRayCastState.Phase.PREPARING;
            } else if (state.currentTicks < state.aggregationStartTicks) {
                state.currentPhase = SolarRayCastState.Phase.ARRAY_ACTIVE;
            } else if (state.currentTicks < state.aggregationStartTicks + state.aggregationDurationTicks) {
                state.currentPhase = SolarRayCastState.Phase.AGGREGATING;
            } else if (state.currentTicks < state.getMaxTotalTicks()) {
                state.currentPhase = SolarRayCastState.Phase.FUSED;
            } else {
                // Max duration reached (20s / 400t)
                endCastInternal(state);
                it.remove();
                continue;
            }

            if (oldPhase != state.currentPhase) {
                syncPhase(state, false);
            }

            // Pulse execution
            if (state.currentPhase == SolarRayCastState.Phase.ARRAY_ACTIVE
                || state.currentPhase == SolarRayCastState.Phase.AGGREGATING) {
                int activeTicks = state.currentTicks - state.initialChargeTicks;
                if (activeTicks > 0 && activeTicks % state.pulseIntervalTicks == 0) {
                    pulseSmallArrays(state);
                }
            } else if (state.currentPhase == SolarRayCastState.Phase.FUSED) {
                int fusedTicks = state.currentTicks - (state.aggregationStartTicks + state.aggregationDurationTicks);
                if (fusedTicks > 0 && fusedTicks % state.pulseIntervalTicks == 0) {
                    pulseFusedLaser(state);
                }
            }
        }
    }

    private void pulseSmallArrays(SolarRayCastState state) {
        EntityLivingBase caster = state.caster;
        World world = caster.worldObj;

        float yaw = caster.rotationYaw;
        float pitch = caster.rotationPitch;

        Vec3 look = caster.getLook(1.0F);
        Vec3 forward = Vec3.createVectorHelper(look.xCoord, look.yCoord, look.zCoord)
            .normalize();
        Vec3 right = Vec3.createVectorHelper(-forward.zCoord, 0, forward.xCoord)
            .normalize();

        double eyeY = caster.posY + caster.getEyeHeight();
        Vec3 anchor = Vec3.createVectorHelper(caster.posX, eyeY, caster.posZ);

        double s = state.circleSpacing;
        double[] baseOffsets = new double[] { -1.5 * s, -0.5 * s, 0.5 * s, 1.5 * s };

        double progress = 0.0;
        if (state.currentPhase == SolarRayCastState.Phase.AGGREGATING) {
            int aggTicks = state.currentTicks - state.aggregationStartTicks;
            progress = MathHelper.clamp_double((double) aggTicks / (double) state.aggregationDurationTicks, 0.0, 1.0);
            progress = progress * progress * (3.0 - 2.0 * progress);
        }

        // 1. Determine true line-of-sight distance from player's eyes
        Vec3 centerRawEnd = Vec3.createVectorHelper(
            anchor.xCoord + forward.xCoord * state.beamRange,
            anchor.yCoord + forward.yCoord * state.beamRange,
            anchor.zCoord + forward.zCoord * state.beamRange);

        // clone anchor because rayTraceBlocks might do unexpected things in some mods, though vanilla is safe
        Vec3 rayStart = Vec3.createVectorHelper(anchor.xCoord, anchor.yCoord, anchor.zCoord);
        MovingObjectPosition centerMop = world.func_147447_a(rayStart, centerRawEnd, false, true, false);
        Vec3 trueEnd = centerMop != null ? centerMop.hitVec : centerRawEnd;
        double actualRange = anchor.distanceTo(trueEnd);

        float[] beamLengths = new float[4];
        Vec3[] beamStarts = new Vec3[4];
        Vec3[] beamEnds = new Vec3[4];

        double forwardOffset = 1.5;

        for (int i = 0; i < 4; i++) {
            double curRight = baseOffsets[i] * (1.0 - progress);

            Vec3 start = Vec3.createVectorHelper(
                anchor.xCoord + forward.xCoord * forwardOffset + right.xCoord * curRight,
                anchor.yCoord + forward.yCoord * forwardOffset + right.yCoord * curRight,
                anchor.zCoord + forward.zCoord * forwardOffset + right.zCoord * curRight);

            double len = Math.max(0.0, actualRange - forwardOffset);

            Vec3 end = Vec3.createVectorHelper(
                start.xCoord + forward.xCoord * len,
                start.yCoord + forward.yCoord * len,
                start.zCoord + forward.zCoord * len);

            beamLengths[i] = (float) len;
            beamStarts[i] = start;
            beamEnds[i] = end;
        }

        // Broad-phase AABB covering all beams
        double minX = anchor.xCoord;
        double minY = anchor.yCoord;
        double minZ = anchor.zCoord;
        double maxX = anchor.xCoord;
        double maxY = anchor.yCoord;
        double maxZ = anchor.zCoord;

        for (int i = 0; i < 4; i++) {
            minX = Math.min(minX, Math.min(beamStarts[i].xCoord, beamEnds[i].xCoord));
            minY = Math.min(minY, Math.min(beamStarts[i].yCoord, beamEnds[i].yCoord));
            minZ = Math.min(minZ, Math.min(beamStarts[i].zCoord, beamEnds[i].zCoord));
            maxX = Math.max(maxX, Math.max(beamStarts[i].xCoord, beamEnds[i].xCoord));
            maxY = Math.max(maxY, Math.max(beamStarts[i].yCoord, beamEnds[i].yCoord));
            maxZ = Math.max(maxZ, Math.max(beamStarts[i].zCoord, beamEnds[i].zCoord));
        }

        AxisAlignedBB broadAABB = AxisAlignedBB
            .getBoundingBox(minX - 2.0, minY - 2.0, minZ - 2.0, maxX + 2.0, maxY + 2.0, maxZ + 2.0);

        @SuppressWarnings("unchecked")
        java.util.List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class, broadAABB);

        Map<EntityLivingBase, Integer> hitCounts = new HashMap<>();

        for (EntityLivingBase target : candidates) {
            if (target == caster || !CombatTargeting.canDamage(caster, target, false)) {
                continue;
            }

            int count = 0;
            for (int i = 0; i < 4; i++) {
                if (isEntityHitByBeam(target, beamStarts[i], beamEnds[i], state.smallBeamRadius)) {
                    count++;
                }
            }

            if (count > 0) {
                hitCounts.put(target, count);
            }
        }

        // Execute merged single direct attack per target
        for (Map.Entry<EntityLivingBase, Integer> entry : hitCounts.entrySet()) {
            EntityLivingBase target = entry.getKey();
            int beamCount = MathHelper.clamp_int(entry.getValue(), 1, 4);

            float damageMultiplier = state.smallDamageMultiplier + state.extraBeamDamageMultiplier * (beamCount - 1);
            float directDamage = state.weaponDamage * damageMultiplier;

            boolean hit = com.greyhat.dark_grey.api.RPGDamageSources.dealDamageWithoutInvulnerability(target,
                RPGDamageSources.causeSolarRayDamage(caster, state.scorchDetonationMultiplier),
                directDamage);

            if (hit) {
                // 1. Ignite pre-existing scorch
                if (MarkManager.has(target, ScorchMarkType.ID)) {
                    IMarkType markType = MarkRegistry.get(ScorchMarkType.ID);
                    if (markType instanceof ScorchMarkType) {
                        ((ScorchMarkType) markType).detonate(target, caster, state.scorchDetonationMultiplier);
                    }
                }

                // 2. Roll 60% chance for new scorch stack
                if (world.rand.nextFloat() < state.smallScorchChance) {
                    MarkManager.apply(target, ScorchMarkType.ID, 1, caster);
                }
            }
        }

        // Send pulse message to clients for impact particle visuals
        DarkGrey.NETWORK.sendToAllAround(
            new SolarRayPulseMessage(caster.getEntityId(), false, beamLengths),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                caster.dimension,
                caster.posX,
                caster.posY,
                caster.posZ,
                64.0));
    }

    private void pulseFusedLaser(SolarRayCastState state) {
        EntityLivingBase caster = state.caster;
        World world = caster.worldObj;

        Vec3 look = caster.getLook(1.0F);
        Vec3 forward = Vec3.createVectorHelper(look.xCoord, look.yCoord, look.zCoord)
            .normalize();

        double eyeY = caster.posY + caster.getEyeHeight();
        Vec3 anchor = Vec3.createVectorHelper(caster.posX, eyeY, caster.posZ);

        double forwardOffset = 1.5;
        Vec3 start = Vec3.createVectorHelper(
            anchor.xCoord + forward.xCoord * forwardOffset,
            anchor.yCoord + forward.yCoord * forwardOffset,
            anchor.zCoord + forward.zCoord * forwardOffset);

        Vec3 centerRawEnd = Vec3.createVectorHelper(
            anchor.xCoord + forward.xCoord * state.beamRange,
            anchor.yCoord + forward.yCoord * state.beamRange,
            anchor.zCoord + forward.zCoord * state.beamRange);

        Vec3 rayStart = Vec3.createVectorHelper(anchor.xCoord, anchor.yCoord, anchor.zCoord);
        MovingObjectPosition mop = world.func_147447_a(rayStart, centerRawEnd, false, true, false);
        Vec3 trueEnd = mop != null ? mop.hitVec : centerRawEnd;

        double actualRange = anchor.distanceTo(trueEnd);
        double len = Math.max(0.0, actualRange - forwardOffset);

        Vec3 end = Vec3.createVectorHelper(
            start.xCoord + forward.xCoord * len,
            start.yCoord + forward.yCoord * len,
            start.zCoord + forward.zCoord * len);

        float[] beamLengths = new float[] { (float) len, (float) len, (float) len, (float) len };

        double minX = Math.min(start.xCoord, end.xCoord) - 3.0;
        double minY = Math.min(start.yCoord, end.yCoord) - 3.0;
        double minZ = Math.min(start.zCoord, end.zCoord) - 3.0;
        double maxX = Math.max(start.xCoord, end.xCoord) + 3.0;
        double maxY = Math.max(start.yCoord, end.yCoord) + 3.0;
        double maxZ = Math.max(start.zCoord, end.zCoord) + 3.0;

        AxisAlignedBB broadAABB = AxisAlignedBB.getBoundingBox(minX, minY, minZ, maxX, maxY, maxZ);

        @SuppressWarnings("unchecked")
        java.util.List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class, broadAABB);

        for (EntityLivingBase target : candidates) {
            if (target == caster || !CombatTargeting.canDamage(caster, target, false)) {
                continue;
            }

            if (isEntityHitByBeam(target, start, end, state.largeBeamRadius)) {
                float directDamage = state.weaponDamage * state.largeDamageMultiplier;

                boolean hit = com.greyhat.dark_grey.api.RPGDamageSources.dealDamageWithoutInvulnerability(target,
                    RPGDamageSources.causeSolarRayDamage(caster, state.scorchDetonationMultiplier),
                    directDamage);

                if (hit) {
                    // 1. Ignite pre-existing scorch
                    if (MarkManager.has(target, ScorchMarkType.ID)) {
                        IMarkType markType = MarkRegistry.get(ScorchMarkType.ID);
                        if (markType instanceof ScorchMarkType) {
                            ((ScorchMarkType) markType).detonate(target, caster, state.scorchDetonationMultiplier);
                        }
                    }

                    // 2. Guaranteed 100% scorch stack
                    MarkManager.apply(target, ScorchMarkType.ID, 1, caster);
                }
            }
        }

        // Send pulse message to clients
        DarkGrey.NETWORK.sendToAllAround(
            new SolarRayPulseMessage(caster.getEntityId(), true, beamLengths),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                caster.dimension,
                caster.posX,
                caster.posY,
                caster.posZ,
                64.0));
    }

    private boolean isEntityHitByBeam(EntityLivingBase target, Vec3 start, Vec3 end, double beamRadius) {
        AxisAlignedBB box = target.boundingBox;
        double targetRadius = target.width / 2.0;

        double midX = (box.minX + box.maxX) / 2.0;
        double midY = (box.minY + box.maxY) / 2.0;
        double midZ = (box.minZ + box.maxZ) / 2.0;

        double vx = end.xCoord - start.xCoord;
        double vy = end.yCoord - start.yCoord;
        double vz = end.zCoord - start.zCoord;

        double lenSq = vx * vx + vy * vy + vz * vz;
        if (lenSq < 1e-6) {
            return false;
        }

        double u = ((midX - start.xCoord) * vx + (midY - start.yCoord) * vy + (midZ - start.zCoord) * vz) / lenSq;
        u = MathHelper.clamp_double(u, 0.0, 1.0);

        double projX = start.xCoord + u * vx;
        double projY = start.yCoord + u * vy;
        double projZ = start.zCoord + u * vz;

        // Closest point on box
        double cx = MathHelper.clamp_double(projX, box.minX, box.maxX);
        double cy = MathHelper.clamp_double(projY, box.minY, box.maxY);
        double cz = MathHelper.clamp_double(projZ, box.minZ, box.maxZ);

        double dx = projX - cx;
        double dy = projY - cy;
        double dz = projZ - cz;

        double distSq = dx * dx + dy * dy + dz * dz;
        return distSq <= beamRadius * beamRadius;
    }

    private void syncPhase(SolarRayCastState state, boolean isEnd) {
        if (state.caster == null || state.caster.worldObj == null) return;

        DarkGrey.NETWORK.sendToAllAround(
            new SolarRayCastSyncMessage(
                state.caster.getEntityId(),
                state.currentPhase.getId(),
                state.currentTicks,
                isEnd),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                state.castStartDimension,
                state.caster.posX,
                state.caster.posY,
                state.caster.posZ,
                64.0));
    }

    private void endCastInternal(SolarRayCastState state) {
        removeSpeedModifier(state.caster);
        if (state.caster instanceof EntityPlayer && state.caster.worldObj != null) {
            ((EntityPlayer) state.caster).clearItemInUse();
        }
        syncPhase(state, true);
    }

    private void cancelByUuid(UUID casterUuid) {
        Iterator<Map.Entry<UUID, SolarRayCastState>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            SolarRayCastState state = it.next()
                .getValue();
            if (casterUuid.equals(state.casterUuid)) {
                endCastInternal(state);
                it.remove();
            }
        }
    }

    private void cancelWorld(World world) {
        Iterator<Map.Entry<UUID, SolarRayCastState>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            SolarRayCastState state = it.next()
                .getValue();
            if (state.castStartWorld == world || (state.caster != null && state.caster.worldObj == world)) {
                endCastInternal(state);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving != null && !event.entityLiving.worldObj.isRemote) {
            cancelByUuid(event.entityLiving.getUniqueID());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.original != null) cancelByUuid(event.original.getUniqueID());
        if (event.entityPlayer != null) cancelByUuid(event.entityPlayer.getUniqueID());
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        if (event.player != null) cancelByUuid(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        if (event.player != null) cancelByUuid(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world != null) cancelWorld(event.world);
    }
}
