package com.greyhat.dark_grey.item.meteor;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.component.ComponentMeteor;
import com.greyhat.dark_grey.entity.EntityMeteorFireTrail;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

/**
 * Tracks meteor dash state. IMPORTANT: In single-player / integrated server,
 * client and server share the same INSTANCE and the same activeDashes map.
 * Therefore ALL state mutation (removal, trail spawning, damage) MUST happen
 * on the server side only (!world.isRemote). The client side may only
 * read state for particle rendering.
 */
public class MeteorDashTracker {

    public static final MeteorDashTracker INSTANCE = new MeteorDashTracker();

    private final Map<EntityPlayer, DashState> activeDashes = Collections.synchronizedMap(new WeakHashMap<>());

    public static class DashState {

        public final ComponentMeteor config;
        public final double startX, startY, startZ;
        public final double dirX, dirZ;
        /** Pre-calculated exact destination for fire trail (not affected by server position lag). */
        public final double expectedEndX, expectedEndZ;
        public final double dashSpeed;
        public final int maxTicks;
        public int ticksElapsed = 0;
        public double totalTraveled = 0.0;
        public double lastPosX, lastPosZ;
        public final float originalStepHeight;
        public boolean finished = false;

        public DashState(EntityPlayer player, ComponentMeteor config) {
            this.config = config;
            this.startX = player.posX;
            this.startY = player.boundingBox.minY;
            this.startZ = player.posZ;
            this.lastPosX = player.posX;
            this.lastPosZ = player.posZ;
            this.originalStepHeight = player.stepHeight;

            float yaw = player.rotationYaw;
            double radYaw = Math.toRadians(yaw);
            this.dirX = -Math.sin(radYaw);
            this.dirZ = Math.cos(radYaw);

            // Pre-calculate exact destination for fire trail (direction × dashDistance).
            this.expectedEndX = this.startX + this.dirX * config.config.dashDistance;
            this.expectedEndZ = this.startZ + this.dirZ * config.config.dashDistance;

            // High speed for an "instantly launched" feel.
            // 5 blocks / 1.5 blocks/tick = ~3.33 ticks -> 4 ticks to complete distance.
            this.dashSpeed = 1.5D;
            this.maxTicks = (int) Math.ceil(config.config.dashDistance / this.dashSpeed) + 1;
        }
    }

    private MeteorDashTracker() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public boolean isDashing(EntityPlayer player) {
        if (player == null) return false;
        return activeDashes.containsKey(player);
    }

    public void startDash(EntityPlayer player, ComponentMeteor config) {
        if (player == null) return;
        World world = player.worldObj;

        DashState state = new DashState(player, config);
        activeDashes.put(player, state);

        player.stepHeight = config.config.dashStepHeight;

        world.playSoundAtEntity(player, "mob.wither.shoot", 1.0F, 1.2F);
        world.playSoundAtEntity(player, "random.fizz", 1.0F, 0.8F);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        DashState state = activeDashes.get(player);
        if (state == null || state.finished) return;

        World world = player.worldObj;

        // === BOTH SIDES: track progress, update velocity, check collisions. ===
        state.ticksElapsed++;

        double dx = player.posX - state.lastPosX;
        double dz = player.posZ - state.lastPosZ;
        state.totalTraveled += Math.sqrt(dx * dx + dz * dz);
        state.lastPosX = player.posX;
        state.lastPosZ = player.posZ;

        player.stepHeight = state.config.config.dashStepHeight;
        // Block WASD input and force dash velocity.
        player.moveForward = 0.0F;
        player.moveStrafing = 0.0F;
        player.motionX = state.dirX * state.dashSpeed;
        player.motionZ = state.dirZ * state.dashSpeed;

        // Entity collision
        AxisAlignedBB contactBox = player.boundingBox.addCoord(player.motionX, 0.0D, player.motionZ)
            .expand(0.55D, 0.3D, 0.55D);
        EntityLivingBase target = findNearestDashTarget(world, player, contactBox, state.dirX, state.dirZ);

        if (target != null) {
            if (!world.isRemote) {
                float totalDamage = state.config.config.baseDamage * state.config.config.dashImpactDamageMultiplier;
                DamageSource source = DamageSource.causePlayerDamage(player)
                    .setMagicDamage();

                int originalHurtTime = target.hurtResistantTime;
                target.hurtResistantTime = 0;
                try {
                    target.attackEntityFrom(source, totalDamage);
                } finally {
                    if (target.hurtResistantTime == 0) {
                        target.hurtResistantTime = originalHurtTime;
                    }
                }

                IMarkType type = MarkRegistry.get(ScorchMarkType.ID);
                if (type instanceof ScorchMarkType) {
                    ((ScorchMarkType) type).detonate(target, player, state.config.config.dashIgniteMultiplier);
                }

                player.motionX = -state.dirX * state.config.config.dashReboundHorizontal;
                player.motionY = state.config.config.dashReboundVertical;
                player.motionZ = -state.dirZ * state.config.config.dashReboundHorizontal;
                player.velocityChanged = true;

                target.addVelocity(state.dirX * 1.2, 0.3, state.dirZ * 1.2);

                world.playSoundAtEntity(target, "random.explode", 1.0F, 1.2F);
                world.playSoundAtEntity(target, "mob.wither.shoot", 1.0F, 0.8F);
            }
            finishDash(player, state);
            return;
        }

        // Wall collision
        if (state.ticksElapsed >= 2 && player.isCollidedHorizontally
            && hasUnsteppableForwardObstacle(world, player, state.dirX, state.dirZ)) {

            if (!world.isRemote) {
                player.motionX = -state.dirX * state.config.config.dashReboundHorizontal;
                player.motionY = state.config.config.dashReboundVertical;
                player.motionZ = -state.dirZ * state.config.config.dashReboundHorizontal;
                player.velocityChanged = true;

                world.playSoundAtEntity(player, "random.anvil_land", 1.2F, 0.8F);
                world.playSoundAtEntity(player, "mob.wither.shoot", 1.0F, 0.5F);
            }

            finishDash(player, state);
            return;
        }

        // Distance / time limit
        if (state.totalTraveled >= state.config.config.dashDistance || state.ticksElapsed >= state.maxTicks) {
            finishDash(player, state);
        }
    }

    private boolean hasUnsteppableForwardObstacle(World world, EntityPlayer player, double dirX, double dirZ) {
        double probeDistance = 0.45;
        double probeX = dirX * probeDistance;
        double probeZ = dirZ * probeDistance;
        AxisAlignedBB probeBox = player.boundingBox.addCoord(probeX, 0.0, probeZ)
            .contract(0.05, 0.05, 0.05);

        if (world.func_147461_a(probeBox)
            .isEmpty()) return false;

        double stepClearance = Math.max(1.0D, player.stepHeight) + 0.05D;
        AxisAlignedBB steppedProbeBox = AxisAlignedBB.getBoundingBox(
            probeBox.minX,
            probeBox.minY + stepClearance,
            probeBox.minZ,
            probeBox.maxX,
            probeBox.maxY + stepClearance,
            probeBox.maxZ);
        return !world.func_147461_a(steppedProbeBox)
            .isEmpty();
    }

    private EntityLivingBase findNearestDashTarget(World world, EntityPlayer player, AxisAlignedBB searchBox,
        double dirX, double dirZ) {
        @SuppressWarnings("unchecked")
        List<Entity> entities = world.getEntitiesWithinAABBExcludingEntity(player, searchBox);
        EntityLivingBase nearestTarget = null;
        double nearestProjection = Double.MAX_VALUE;

        for (Entity entity : entities) {
            if (!(entity instanceof EntityLivingBase)) continue;
            EntityLivingBase candidate = (EntityLivingBase) entity;
            if (!CombatTargeting.canDamage(player, candidate, false)) continue;

            double targetCenterX = (candidate.boundingBox.minX + candidate.boundingBox.maxX) * 0.5;
            double targetCenterZ = (candidate.boundingBox.minZ + candidate.boundingBox.maxZ) * 0.5;
            double projection = (targetCenterX - player.posX) * dirX + (targetCenterZ - player.posZ) * dirZ;

            if (projection < -0.30 || projection >= nearestProjection) continue;

            nearestTarget = candidate;
            nearestProjection = projection;
        }
        return nearestTarget;
    }

    /**
     * End the dash, spawn the fire trail entity (on server), restore step height.
     */
    private void finishDash(EntityPlayer player, DashState state) {
        state.finished = true;
        activeDashes.remove(player);
        player.stepHeight = 0.5F;

        if (!player.worldObj.isRemote) {
            // Use pre-calculated end position so the fire trail is always exactly dashDistance long.
            double endX = state.expectedEndX;
            double endY = state.startY;
            double endZ = state.expectedEndZ;

            EntityMeteorFireTrail fireTrail = new EntityMeteorFireTrail(
                player.worldObj,
                player,
                state.startX,
                state.startY,
                state.startZ,
                endX,
                endY,
                endZ,
                state.config);
            player.worldObj.spawnEntityInWorld(fireTrail);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.entityLiving;
            DashState state = activeDashes.remove(player);
            if (state != null) {
                player.stepHeight = 0.5F;
            }
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        DashState state = activeDashes.remove(event.player);
        if (state != null) {
            event.player.stepHeight = 0.5F;
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        DashState state = activeDashes.remove(event.player);
        if (state != null) {
            event.player.stepHeight = 0.5F;
        }
    }
}
