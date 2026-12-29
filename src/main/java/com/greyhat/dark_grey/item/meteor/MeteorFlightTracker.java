package com.greyhat.dark_grey.item.meteor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentMeteor;
import com.greyhat.dark_grey.item.ItemRPGWeapon;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import com.greyhat.dark_grey.network.MeteorImpactMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

public class MeteorFlightTracker {

    public static final MeteorFlightTracker INSTANCE = new MeteorFlightTracker();

    private final Map<UUID, FlightState> activeFlights = new ConcurrentHashMap<>();

    public static class FlightState {

        public int ticksInAir = 0;
        public boolean hasAscended = false;
        public boolean clientLanded = false;
        public long startTime;
        public ComponentMeteor config;

        public FlightState(ComponentMeteor config) {
            this.config = config;
            this.startTime = System.currentTimeMillis();
        }
    }

    private MeteorFlightTracker() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public boolean isFlightActive(EntityPlayer player) {
        if (player == null) return false;
        return activeFlights.containsKey(player.getUniqueID());
    }

    public void startFlight(EntityPlayer player, ComponentMeteor config) {
        if (player == null) return;
        activeFlights.put(player.getUniqueID(), new FlightState(config));

        // Disable creative flying on launch so projectile velocity and gravity take full effect
        if (player.capabilities.isFlying) {
            player.capabilities.isFlying = false;
            if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) {
                player.sendPlayerAbilities();
            }
        }
    }

    public void clearFlight(EntityPlayer player) {
        if (player != null) {
            activeFlights.remove(player.getUniqueID());
        }
    }

    public void handleClientImpact(EntityPlayer player, double impactX, double impactY, double impactZ) {
        if (player == null || player.worldObj.isRemote) return;
        FlightState state = activeFlights.remove(player.getUniqueID());
        ComponentMeteor config = state != null ? state.config : findMeteorComponent(player);
        triggerServerExplosion(player, impactX, impactY, impactZ, config);
    }

    private ComponentMeteor findMeteorComponent(EntityPlayer player) {
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack != null && stack.getItem() instanceof ItemRPGWeapon) {
            ItemRPGWeapon weapon = (ItemRPGWeapon) stack.getItem();
            for (IRPGComponent comp : weapon.getAllComponents()) {
                if (comp instanceof ComponentMeteor) {
                    return (ComponentMeteor) comp;
                }
            }
        }
        return new ComponentMeteor();
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;

        EntityPlayer player = (EntityPlayer) event.entityLiving;
        FlightState state = activeFlights.get(player.getUniqueID());
        if (state == null) return;

        World world = player.worldObj;
        state.ticksInAir++;

        // Forbid flight mode while in meteor flight
        if (player.capabilities.isFlying) {
            player.capabilities.isFlying = false;
            if (!world.isRemote && player instanceof EntityPlayerMP) {
                player.sendPlayerAbilities();
            }
        }

        // 1. Ascend phase tracking: must leave ground or pass initial launch ticks
        if (!state.hasAscended) {
            if (!player.onGround || player.motionY > 0.05D || state.ticksInAir >= 2) {
                state.hasAscended = true;
            }
        }

        // Client-side visual tracking and impact trigger
        if (world.isRemote) {
            double speedSq = player.motionX * player.motionX + player.motionY * player.motionY
                + player.motionZ * player.motionZ;
            if (speedSq > 0.04D) {
                // Flying trail behind player
                for (int i = 0; i < 3; i++) {
                    double rx = player.posX - player.motionX * 0.4D + (world.rand.nextDouble() - 0.5D) * 0.35D;
                    double ry = player.boundingBox.minY + 0.4D
                        - player.motionY * 0.4D
                        + (world.rand.nextDouble() - 0.5D) * 0.35D;
                    double rz = player.posZ - player.motionZ * 0.4D + (world.rand.nextDouble() - 0.5D) * 0.35D;

                    com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(
                        world,
                        "smoke",
                        rx,
                        ry,
                        rz,
                        -player.motionX * 0.25D,
                        -player.motionY * 0.25D + 0.05D,
                        -player.motionZ * 0.25D);
                    com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(
                        world,
                        "flame",
                        rx,
                        ry,
                        rz,
                        -player.motionX * 0.15D,
                        -player.motionY * 0.15D,
                        -player.motionZ * 0.15D);
                    if (world.rand.nextInt(3) == 0) {
                        com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(world, "lava", rx, ry, rz, 0, 0, 0);
                    }
                }
            }

            // Check true landing on client: must have ascended, must be descending/touching ground
            // IMPORTANT: Do NOT remove from activeFlights here! Shared singleton in single-player.
            // Only mark clientLanded to stop particles, and send network packet for server to handle.
            boolean isFallingOrDescend = player.motionY <= 0.08D || state.ticksInAir >= 4;
            boolean isTouchingGround = player.onGround || player.isCollidedVertically;

            if (!state.clientLanded && state.hasAscended
                && isFallingOrDescend
                && isTouchingGround
                && state.ticksInAir >= 2) {
                state.clientLanded = true;
                triggerClientExplosion(player, state.config);
                DarkGrey.NETWORK
                    .sendToServer(new MeteorImpactMessage(player.posX, player.boundingBox.minY, player.posZ));
            }
            return;
        }

        // Server-side fallback timeout
        if (state.ticksInAir > 200 || System.currentTimeMillis() - state.startTime > 10000L) {
            activeFlights.remove(player.getUniqueID());
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        FlightState state = activeFlights.get(player.getUniqueID());
        if (state != null) {
            if (state.config != null && state.config.config.cancelMeteorFallDamage) {
                event.distance = 0.0f;
                event.setCanceled(true);
            }
        }
    }

    /**
     * Client-side impact visual effects: Bone Meteor style seismic shockwave + core explosion + flying debris
     */
    private void triggerClientExplosion(EntityPlayer player, ComponentMeteor config) {
        World world = player.worldObj;
        double groundY = player.boundingBox.minY;
        double px = player.posX;
        double pz = player.posZ;

        // 1. Core massive explosions
        com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(world, "hugeexplosion", px, groundY + 0.5D, pz, 0, 0, 0);
        com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(world, "largeexplode", px, groundY + 1.0D, pz, 0, 0.1, 0);

        // 2. Bone Meteor style seismic shockwave (36 petals expanding outwards)
        for (int i = 0; i < 36; i++) {
            double angle = i * 10 * Math.PI / 180.0;
            double speed = 0.35D;
            double mx = Math.cos(angle) * speed;
            double mz = Math.sin(angle) * speed;

            // Outward expanding cloud blast
            com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(
                world,
                "cloud",
                px + Math.cos(angle) * 1.5,
                groundY + 0.1D,
                pz + Math.sin(angle) * 1.5,
                mx,
                0.02D,
                mz);
            // Outer rim explosion bursts
            com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(
                world,
                "largeexplode",
                px + Math.cos(angle) * 3.2,
                groundY + 0.2D,
                pz + Math.sin(angle) * 3.2,
                0,
                0,
                0);
            // Fiery ground wave
            com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(
                world,
                "flame",
                px + Math.cos(angle) * 2.0,
                groundY + 0.1D,
                pz + Math.sin(angle) * 2.0,
                mx * 0.6D,
                0.12D,
                mz * 0.6D);
            if (i % 3 == 0) {
                com.greyhat.dark_grey.DarkGrey.proxy.spawnParticle(
                    world,
                    "lava",
                    px + Math.cos(angle) * 2.5,
                    groundY + 0.2D,
                    pz + Math.sin(angle) * 2.5,
                    mx * 0.3D,
                    0.2D,
                    mz * 0.3D);
            }
        }

        // 3. Ejected rock and bone debris
        for (int i = 0; i < 25; i++) {
            double mx = world.rand.nextGaussian() * 0.18D;
            double my = 0.15D + world.rand.nextDouble() * 0.25D;
            double mz = world.rand.nextGaussian() * 0.18D;
            com.greyhat.dark_grey.DarkGrey.proxy
                .spawnParticle(world, "blockcrack_1_0", px, groundY + 0.2D, pz, mx, my, mz);
            com.greyhat.dark_grey.DarkGrey.proxy
                .spawnParticle(world, "iconcrack_352", px, groundY + 0.2D, pz, mx * 0.8, my, mz * 0.8);
        }

        // 4. Sounds
        world.playSound(px, groundY, pz, "random.explode", 3.0F, 0.8F, false);
        world.playSound(px, groundY, pz, "mob.ghast.fireball", 2.0F, 0.6F, false);
    }

    /**
     * Server-side authoritative landing calculation with 100% reliable damage and scorch mark application
     */
    private void triggerServerExplosion(EntityPlayer player, double impactX, double impactY, double impactZ,
        ComponentMeteor config) {
        World world = player.worldObj;
        double r = config.config.landingRadius;
        double groundY = impactY;

        // Sounds broadcast
        world.playSoundEffect(impactX, groundY, impactZ, "random.explode", 3.5F, 0.75F);
        world.playSoundEffect(impactX, groundY, impactZ, "mob.ghast.fireball", 2.0F, 0.6F);

        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(impactX - r, groundY - r - 1.0D, impactZ - r, impactX + r, groundY + r + 2.0D, impactZ + r);
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> list = world.getEntitiesWithinAABB(EntityLivingBase.class, box);

        float damage = config.config.baseDamage * config.config.landingDamageMultiplier;

        IMarkType scorchTypeObj = MarkRegistry.get(ScorchMarkType.ID);
        ScorchMarkType scorchType = scorchTypeObj instanceof ScorchMarkType ? (ScorchMarkType) scorchTypeObj : null;

        for (EntityLivingBase target : list) {
            if (target == player) continue;
            if (target == null) continue;

            if (!CombatTargeting.canDamage(player, target, false)) continue;

            double nearestX = Math.max(target.boundingBox.minX, Math.min(impactX, target.boundingBox.maxX));
            double nearestY = Math.max(target.boundingBox.minY, Math.min(groundY, target.boundingBox.maxY));
            double nearestZ = Math.max(target.boundingBox.minZ, Math.min(impactZ, target.boundingBox.maxZ));

            double dx = nearestX - impactX;
            double dy = nearestY - groundY;
            double dz = nearestZ - impactZ;

            if (dx * dx + dy * dy + dz * dz > (r + 1.0D) * (r + 1.0D)) {
                continue;
            }

            // 1. Guaranteed burst damage through RPGDamageSources
            DamageSource source = DamageSource.causePlayerDamage(player)
                .setExplosion();
            RPGDamageSources.dealDamageWithoutInvulnerability(target, source, damage);

            // 2. Detonate existing scorch stacks (100% ignite rate)
            if (scorchType != null) {
                scorchType.detonate(target, player, config.config.landingIgniteMultiplier);
            }

            // 3. Apply new landing scorch stack using standard MarkManager API
            MarkManager.apply(target, ScorchMarkType.ID, config.config.landingScorchStacks, player);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer) {
            clearFlight((EntityPlayer) event.entityLiving);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        clearFlight(event.player);
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        clearFlight(event.player);
    }
}
