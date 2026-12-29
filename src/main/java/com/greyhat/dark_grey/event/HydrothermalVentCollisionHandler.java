package com.greyhat.dark_grey.event;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

import com.greyhat.dark_grey.combat.HydrothermalVentManager;

public class HydrothermalVentCollisionHandler {

    private static final Map<Entity, Float> OVERRIDDEN_ENTITIES  = new WeakHashMap<>();

    private HydrothermalVentCollisionHandler() {}

    /**
     * Called during PlayerTickEvent (Phase.START and Phase.END) on the server.
     */
    public static void handlePlayerTick(EntityPlayer player, boolean isPhaseStart) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;

        if (isPhaseStart) {
            if (HydrothermalVentManager.isActive(player)) {
                // 1. Ensure active player's own entityCollisionReduction is 1.0F
                if (!OVERRIDDEN_ENTITIES.containsKey(player)) {
                    OVERRIDDEN_ENTITIES.put(player, player.entityCollisionReduction);
                }
                player.entityCollisionReduction = 1.0F;

                // 2. Scan nearby entities that might collide with player during this tick
                AxisAlignedBB queryAABB = player.boundingBox.expand(1.0, 0.5, 1.0);
                @SuppressWarnings("unchecked")
                List<EntityLivingBase> nearby = player.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, queryAABB);
                if (nearby != null && !nearby.isEmpty()) {
                    for (EntityLivingBase mob : nearby) {
                        if (mob != player && mob.isEntityAlive() && mob.canBePushed()) {
                            if (!OVERRIDDEN_ENTITIES.containsKey(mob)) {
                                OVERRIDDEN_ENTITIES.put(mob, mob.entityCollisionReduction);
                            }
                            mob.entityCollisionReduction = 1.0F;
                        }
                    }
                }
            }
        } else {
            // Phase.END: clean up entities that have left the range of all active players
            cleanupOutOfRangeEntities();
        }
    }

    /**
     * Called on LivingUpdateEvent as a non-canceling pre-collision hook for living entities.
     */
    public static void handleLivingUpdate(EntityLivingBase entity) {
        if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) return;

        if (entity instanceof EntityPlayer) {
            // Players are primarily handled in handlePlayerTick
            return;
        }

        if (!HydrothermalVentManager.hasActiveStates()) {
            return;
        }

        if (entity.isEntityAlive() && entity.canBePushed()) {
            if (isNearAnyActivePlayer(entity)) {
                if (!OVERRIDDEN_ENTITIES.containsKey(entity)) {
                    OVERRIDDEN_ENTITIES.put(entity, entity.entityCollisionReduction);
                }
                entity.entityCollisionReduction = 1.0F;
            }
        }
    }

    /**
     * Checks if an entity is within the proximity of any active player.
     */
    public static boolean isNearAnyActivePlayer(Entity entity) {
        if (entity == null || entity.worldObj == null) return false;

        Map<EntityPlayer, ?> activeStates = HydrothermalVentManager.getActiveStates();
        if (activeStates == null || activeStates.isEmpty()) return false;

        for (EntityPlayer activePlayer : activeStates.keySet()) {
            if (activePlayer != null && activePlayer.isEntityAlive()
                && activePlayer.worldObj == entity.worldObj
                && activePlayer.dimension == entity.dimension) {
                AxisAlignedBB scanBox = activePlayer.boundingBox.expand(1.0, 0.5, 1.0);
                if (scanBox.intersectsWith(entity.boundingBox)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Cleans up entities that are no longer within range of any active player.
     */
    public static void cleanupOutOfRangeEntities() {
        if (OVERRIDDEN_ENTITIES.isEmpty()) return;

        List<Entity> toRemove = new ArrayList<>();
        for (Map.Entry<Entity, Float> entry : OVERRIDDEN_ENTITIES.entrySet()) {
            Entity entity = entry.getKey();
            Float originalReduction = entry.getValue();

            if (entity == null || entity.isDead) {
                toRemove.add(entity);
                continue;
            }

            if (entity instanceof EntityPlayer && HydrothermalVentManager.isActive((EntityPlayer) entity)) {
                // Still an active player, keep 1.0F
                continue;
            }

            // If it's a mob or an inactive player, check if it's still near an active player
            if (!isNearAnyActivePlayer(entity)) {
                if (originalReduction != null) {
                    entity.entityCollisionReduction = originalReduction;
                }
                toRemove.add(entity);
            }
        }

        for (Entity entity : toRemove) {
            OVERRIDDEN_ENTITIES.remove(entity);
        }
    }

    /**
     * Called when a player's hydrothermal vent active state is cleared.
     */
    public static void onPlayerCleared(EntityPlayer player) {
        if (player != null) {
            Float originalReduction = OVERRIDDEN_ENTITIES.remove(player);
            if (originalReduction != null) {
                player.entityCollisionReduction = originalReduction;
            }
        }
        cleanupOutOfRangeEntities();
    }

    /**
     * Restores all overridden entities to their original reduction values.
     */
    public static void restoreAll() {
        for (Map.Entry<Entity, Float> entry : OVERRIDDEN_ENTITIES.entrySet()) {
            Entity entity = entry.getKey();
            Float originalReduction = entry.getValue();
            if (entity != null && originalReduction != null) {
                entity.entityCollisionReduction = originalReduction;
            }
        }
        OVERRIDDEN_ENTITIES.clear();
    }
}
