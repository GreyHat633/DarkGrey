package com.greyhat.dark_grey.combat;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.greyhat.dark_grey.api.CooldownHelper;
import com.greyhat.dark_grey.entity.EntityHydrothermalVent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class HydrothermalVentManager {

    private static final Map<EntityPlayer, HydrothermalVentActiveState> ACTIVE_STATES = new WeakHashMap<>();
    private static final HydrothermalVentManager INSTANCE = new HydrothermalVentManager();
    public static final String COOLDOWN_KEY = "HydrothermalVent_CDEnd";
    public static final long COOLDOWN_MILLIS = 100 * 50L; // 100 ticks
    public static final double SPACING = 2.0;

    private HydrothermalVentManager() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static void activate(EntityPlayer player, ItemStack stack) {
        if (!player.worldObj.isRemote) {
            ACTIVE_STATES.put(player, new HydrothermalVentActiveState(player, stack));
            com.greyhat.dark_grey.DarkGrey.LOG.info("HydrothermalVentActiveState created for " + player.getCommandSenderName());
        }
    }

    public static boolean isActive(EntityPlayer player) {
        return player != null && ACTIVE_STATES.containsKey(player);
    }

    public static int getRemainingTicks(EntityPlayer player) {
        if (player != null) {
            HydrothermalVentActiveState state = ACTIVE_STATES.get(player);
            if (state != null) {
                return state.getRemainingTicks();
            }
        }
        return 0;
    }

    public static boolean hasActiveStates() {
        return !ACTIVE_STATES.isEmpty();
    }

    public static Map<EntityPlayer, HydrothermalVentActiveState> getActiveStates() {
        return ACTIVE_STATES;
    }

    public static synchronized void clear(EntityPlayer player) {
        if (player != null) {
            if (ACTIVE_STATES.remove(player) != null) {
                com.greyhat.dark_grey.DarkGrey.LOG.info("HydrothermalVentActiveState cleared for " + player.getCommandSenderName());
            }
            com.greyhat.dark_grey.event.HydrothermalVentCollisionHandler.onPlayerCleared(player);
        }
        if (ACTIVE_STATES.isEmpty()) {
            com.greyhat.dark_grey.event.HydrothermalVentCollisionHandler.restoreAll();
        }
    }

    public static void applyCooldown(EntityPlayer player) {
        NBTTagCompound persisted = getPersistedNBT(player);
        CooldownHelper.start(persisted, COOLDOWN_KEY, COOLDOWN_MILLIS);
    }

    public static NBTTagCompound getPersistedNBT(EntityPlayer player) {
        NBTTagCompound entityData = player.getEntityData();
        if (!entityData.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.player.worldObj.isRemote) return;

        EntityPlayer player = event.player;

        if (event.phase == TickEvent.Phase.START) {
            com.greyhat.dark_grey.event.HydrothermalVentCollisionHandler.handlePlayerTick(player, true);
            return;
        }

        // Phase.END
        com.greyhat.dark_grey.event.HydrothermalVentCollisionHandler.handlePlayerTick(player, false);

        HydrothermalVentActiveState state = ACTIVE_STATES.get(player);
        if (state != null) {
            if (!player.isEntityAlive()) {
                applyCooldown(player);
                clear(player);
                return;
            }

            if (state.getRemainingTicks() == 200) {
                com.greyhat.dark_grey.DarkGrey.LOG.info("HydrothermalVentActiveState entered PlayerTick for " + player.getCommandSenderName());
            }

            state.decrementTicks();

            double dx = player.posX - state.getLastSpawnX();
            double dz = player.posZ - state.getLastSpawnZ();
            double distance = Math.sqrt(dx * dx + dz * dz);

            // Teleport or discontinuity detection
            if (distance > 10.0) {
                state.updateLastSpawn(player.posX, player.posZ);
                state.setAccumulatedDistance(0);
            } else if (distance > 0) {
                double total = state.getAccumulatedDistance() + distance;
                double currentAcc = state.getAccumulatedDistance();

                int spawns = (int) (total / SPACING) - (int) (currentAcc / SPACING);

                for (int i = 1; i <= spawns; i++) {
                    double targetDist = ((int) (currentAcc / SPACING) + i) * SPACING;
                    double fraction = (targetDist - currentAcc) / distance;

                    double spawnX = state.getLastSpawnX() + dx * fraction;
                    double spawnZ = state.getLastSpawnZ() + dz * fraction;

                    spawnVentAt(player, spawnX, spawnZ);
                }

                state.setAccumulatedDistance(total % SPACING);
                state.updateLastSpawn(player.posX, player.posZ);
            }

            if (state.getRemainingTicks() <= 0) {
                applyCooldown(player);
                clear(player);
            }
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent event) {
        if (event.entityLiving.worldObj.isRemote) return;
        com.greyhat.dark_grey.event.HydrothermalVentCollisionHandler.handleLivingUpdate(event.entityLiving);
    }

    private void spawnVentAt(EntityPlayer player, double x, double z) {
        World world = player.worldObj;

        double searchY = player.posY;
        double groundY = -Double.MAX_VALUE;

        int startX = MathHelper.floor_double(x);
        int startZ = MathHelper.floor_double(z);
        int startY = MathHelper.floor_double(searchY + 1.0);
        int endY = MathHelper.floor_double(searchY - 3.0);

        for (int y = startY; y >= endY; y--) {
            net.minecraft.block.Block block = world.getBlock(startX, y, startZ);
            if (block.getMaterial()
                .isSolid()) {
                AxisAlignedBB bb = block.getCollisionBoundingBoxFromPool(world, startX, y, startZ);
                if (bb != null) {
                    groundY = bb.maxY;
                    break;
                }
            }
        }

        if (groundY != -Double.MAX_VALUE) {
            EntityHydrothermalVent vent = new EntityHydrothermalVent(world);
            vent.setPosition(x, groundY, z);
            vent.setOwner(player);
            world.spawnEntityInWorld(vent);
            com.greyhat.dark_grey.DarkGrey.LOG.info("Spawned Hydrothermal Vent at " + x + ", " + groundY + ", " + z);
        } else {
            com.greyhat.dark_grey.DarkGrey.LOG.warn("Failed to find ground for Hydrothermal Vent at " + x + ", " + z + " (searchY: " + searchY + ")");
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.entityLiving;
            if (isActive(player)) {
                applyCooldown(player);
                clear(player);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (isActive(event.original)) {
            clear(event.original);
        }
        if (isActive(event.entityPlayer)) {
            clear(event.entityPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        if (isActive(event.player)) {
            applyCooldown(event.player);
            clear(event.player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        if (isActive(event.player)) {
            applyCooldown(event.player);
            clear(event.player);
        }
    }
}
