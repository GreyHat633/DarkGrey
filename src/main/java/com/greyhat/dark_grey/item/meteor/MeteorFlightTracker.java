package com.greyhat.dark_grey.item.meteor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;

import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentMeteor;

import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.MarkRegistry;
import com.greyhat.dark_grey.mark.api.IMarkType;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import com.greyhat.dark_grey.network.MeteorImpactMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

public class MeteorFlightTracker {

    public static final MeteorFlightTracker INSTANCE = new MeteorFlightTracker();

    // Integrated servers share the tracker, dedicated servers do not.
    // Removing a local prediction must never consume the server's landing.
    private final Map<UUID, FlightState> serverFlights = new ConcurrentHashMap<>();
    private final Map<UUID, FlightState> clientFlights = new ConcurrentHashMap<>();
    private Map<UUID, FlightState> flights(EntityPlayer player) {
        return player.worldObj.isRemote ? clientFlights : serverFlights;
    }

    @SubscribeEvent
    public void onWorldUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.world.isRemote) clientFlights.clear();
    }

    public static class FlightState {

        public int ticksInAir = 0;

        public volatile boolean clientLanded = false;
        public long startTime;
        public ComponentMeteor config;

        public FlightState(ComponentMeteor config) {
            this.config = config;
            this.startTime = System.currentTimeMillis();
        }
    }

    /** 与原有客户端落地爆炸同步，只在本地总线投递一次，无网络消息。 */
    public static final class LandingFx extends Event {
        public final EntityPlayer player;
        public final double radius;

        // Forge 1.7 在注册监听器时反射构造空事件。
        public LandingFx() {
            this(null, 0);
        }

        LandingFx(EntityPlayer player, double radius) {
            this.player = player;
            this.radius = radius;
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
        return flights(player).containsKey(player.getUniqueID());
    }

    public void startFlight(EntityPlayer player, ComponentMeteor config) {
        if (player == null) return;
        flights(player).put(player.getUniqueID(), new FlightState(config));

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
            flights(player).remove(player.getUniqueID());
        }
    }

    public void handleClientImpact(EntityPlayer player, double impactX, double impactY, double impactZ) {
        if (player == null || player.worldObj.isRemote) return;
        // The network handler signals an active launch only. World effects run on the server tick.
        FlightState state = serverFlights.get(player.getUniqueID());
        if (state != null) state.clientLanded = true;
    }
    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;

        EntityPlayer player = (EntityPlayer) event.entityLiving;
        FlightState state = flights(player).get(player.getUniqueID());
        if (state == null) return;

        World world = player.worldObj;
        if (++state.ticksInAir > 200 || System.currentTimeMillis() - state.startTime > 10000L
                || !player.isEntityAlive()) {
            flights(player).remove(player.getUniqueID(), state);
            return;
        }
        boolean descending = player.motionY <= .08D || state.ticksInAir >= 4;
        boolean contact = player.onGround || (player.isCollidedVertically && (world.isRemote || state.clientLanded));
        if (state.ticksInAir >= 2 && descending && contact) {
            if (!flights(player).remove(player.getUniqueID(), state)) return;
            if (world.isRemote) {
                triggerClientExplosion(player, state.config);
                DarkGrey.NETWORK.sendToServer(new MeteorImpactMessage(player.posX, player.boundingBox.minY, player.posZ));
            } else {
                triggerServerExplosion(player, player.posX, player.boundingBox.minY, player.posZ, state.config);
            }
            return;
        }

        // Forbid flight mode while in meteor flight
        if (player.capabilities.isFlying) {
            player.capabilities.isFlying = false;
            if (!world.isRemote && player instanceof EntityPlayerMP) {
                player.sendPlayerAbilities();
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
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        FlightState state = flights(player).get(player.getUniqueID());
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

        MinecraftForge.EVENT_BUS.post(new LandingFx(player, config.config.landingRadius));
        // 火星、熔岩裂缝和碎石交由客户端按同一落点成批绘制。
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

        com.greyhat.dark_grey.network.WeaponBurstMessage.landing(player,impactX,groundY,impactZ,r);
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
