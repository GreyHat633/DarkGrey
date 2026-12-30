package com.greyhat.dark_grey.combat;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.network.ShatteredBoneStaffCastEndMessage;
import com.greyhat.dark_grey.network.ShatteredBoneStaffCastStartMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class ShatteredBoneStaffCastManager {

    public static final ShatteredBoneStaffCastManager INSTANCE = new ShatteredBoneStaffCastManager();

    private final Map<UUID, ShatteredBoneStaffCastState> activeCasts = new ConcurrentHashMap<>();

    private ShatteredBoneStaffCastManager() {
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    // 单人模式两个逻辑端各自持有定身点。开始蓄力即生效，不依赖法阵渲染和药水。
    private static final Map<EntityPlayer, Hold> CLIENT_HOLDS = new java.util.WeakHashMap<>();
    private static final Map<EntityPlayer, Hold> SERVER_HOLDS = new java.util.WeakHashMap<>();
    private static final class Hold {
        final double x, z;
        final int dimension, slot;
        final net.minecraft.item.ItemStack stack;
        double feet;
        Hold(EntityPlayer p, net.minecraft.item.ItemStack item) {
            x=p.posX; z=p.posZ; feet=p.boundingBox.minY;
            dimension=p.dimension; slot=p.inventory.currentItem; stack=item;
        }
        void anchor(EntityPlayer p) {
            p.motionX=p.motionZ=0;
            p.moveForward=p.moveStrafing=0;
            if (p.motionY>0) p.motionY=0;
            feet=Math.min(feet,p.boundingBox.minY);
            if (p.posX!=x || p.posZ!=z || p.boundingBox.minY>feet+1e-6)
                p.setPosition(x,feet+p.posY-p.boundingBox.minY,z);
        }
    }
    private static Map<EntityPlayer,Hold> holds(EntityPlayer p) {
        return p.worldObj.isRemote ? CLIENT_HOLDS : SERVER_HOLDS;
    }
    public static void lock(EntityPlayer p, net.minecraft.item.ItemStack stack) {
        if (!p.isEntityAlive() || p.isRiding() || p.isPlayerSleeping()) {
            p.clearItemInUse();
            return;
        }
        Hold h = new Hold(p,stack);
        holds(p).put(p,h);
        h.anchor(p);
    }
    public static void unlock(EntityPlayer p) { holds(p).remove(p); }
    public static boolean locked(EntityPlayer p) { return holds(p).containsKey(p); }

    @SubscribeEvent
    public void holdTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer p=event.player;
        Hold h=holds(p).get(p);
        if(h==null) return;
        double dx=p.posX-h.x,dz=p.posZ-h.z;
        if (!p.isUsingItem() || !p.isEntityAlive() || p.dimension!=h.dimension || p.isRiding()
            || p.isPlayerSleeping() || p.inventory.currentItem!=h.slot || p.getCurrentEquippedItem()!=h.stack
            || dx*dx+dz*dz>16 || p.boundingBox.minY>h.feet+4) {
            unlock(p);
            if(p.getCurrentEquippedItem()==h.stack && p.isUsingItem()) p.clearItemInUse();
            if(!p.worldObj.isRemote) endCast(p);
            return;
        }
        h.anchor(p);
    }

    public void startCast(EntityLivingBase caster, ShatteredBoneStaffCastState state) {
        if (caster.worldObj.isRemote) return;

        activeCasts.put(caster.getUniqueID(), state);

        long currentTime = caster.worldObj.getTotalWorldTime();
        DarkGrey.NETWORK.sendToAllAround(
            new ShatteredBoneStaffCastStartMessage(
                caster.getEntityId(),
                state.anchorX,
                state.anchorY,
                state.anchorZ,
                state.radius,
                currentTime,
                currentTime + state.maxTicks),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                caster.dimension,
                state.anchorX,
                state.anchorY,
                state.anchorZ,
                64.0));
    }

    public void endCast(EntityLivingBase caster) {
        if (caster.worldObj.isRemote) return;
        cancelByUuid(caster.getUniqueID());
    }

    public boolean isCasting(EntityLivingBase caster) {
        return activeCasts.containsKey(caster.getUniqueID());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Iterator<Map.Entry<UUID, ShatteredBoneStaffCastState>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ShatteredBoneStaffCastState> entry = it.next();
            ShatteredBoneStaffCastState state = entry.getValue();

            EntityLivingBase caster = state.caster;
            if (caster.worldObj == null || caster.worldObj != state.castStartWorld
                || caster.dimension != state.castStartDimension
                || caster.isDead
                || !caster.isEntityAlive()) {
                endCastInternal(state);
                it.remove();
                continue;
            }

            // Check teleport or large movement cancel
            double distSq = caster.getDistanceSq(state.anchorX, Math.max(caster.posY,state.anchorY), state.anchorZ);
            if (distSq > state.teleportCancelThresholdSq) {
                endCastInternal(state);
                it.remove();
                continue;
            }

            if (state.lockCasterPosition) {
                // Lock X and Z to prevent horizontal movement completely
                caster.setPosition(state.anchorX, caster.posY, state.anchorZ);
                caster.motionX = 0;
                caster.motionZ = 0;

                if (caster instanceof EntityPlayer) {
                    EntityPlayer player = (EntityPlayer) caster;

                    // If they were flying initially, but now they aren't, they cancelled flight.
                    // Cancel the spell!
                    if (state.wasFlying && !player.capabilities.isFlying) {
                        endCastInternal(state);
                        it.remove();
                        continue;
                    }

                    if (player.capabilities.isFlying) {
                        // Lock Y to prevent flying up/down via space/shift
                        caster.setPosition(state.anchorX, state.anchorY, state.anchorZ);
                        caster.motionY = 0;
                    } else {
                        // Allow falling, but prevent upward motion
                        if (caster.motionY > 0) caster.motionY = 0;
                    }
                } else if (caster.motionY > 0) {
                    caster.motionY = 0;
                }
            }

            state.currentTicks++;
            if (state.currentTicks >= state.maxTicks) {
                endCastInternal(state);
                it.remove();
                continue;
            }

            if (state.currentTicks % state.pulseIntervalTicks == 0) {
                pulseDamage(state);
            }
        }
    }

    private void pulseDamage(ShatteredBoneStaffCastState state) {
        EntityLivingBase caster = state.caster;
        AxisAlignedBB aabb = AxisAlignedBB.getBoundingBox(
            state.anchorX - state.radius,
            state.anchorY - 2.5,
            state.anchorZ - state.radius,
            state.anchorX + state.radius,
            state.anchorY + 2.5,
            state.anchorZ + state.radius);

        for (Object obj : caster.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, aabb)) {
            EntityLivingBase target = (EntityLivingBase) obj;
            if (target == caster || !CombatTargeting.canDamage(caster, target, false)) {
                continue;
            }

            // Check radius exactly (cylinder)
            double dx = target.posX - state.anchorX;
            double dz = target.posZ - state.anchorZ;
            if (dx * dx + dz * dz > state.radius * state.radius) {
                continue;
            }

            target.addPotionEffect(
                new PotionEffect(Potion.moveSlowdown.id, state.slownessRefreshTicks, state.slownessAmplifier));

            // Bypass hurt resistant time for this pulse
            int oldHurtResistantTime = target.hurtResistantTime;
            target.hurtResistantTime = 0;

            // Store motion to cancel knockback
            double mx = target.motionX;
            double my = target.motionY;
            double mz = target.motionZ;

            boolean hit = target
                .attackEntityFrom(ShatteredBoneDamageSources.causeShatteredBoneStaffDamage(caster), state.damage);
            target.hurtResistantTime = oldHurtResistantTime;

            if (hit) {
                // Restore motion to effectively cancel knockback
                target.motionX = mx;
                target.motionY = my;
                target.motionZ = mz;
                target.isAirBorne = false;

                Integer currentHits = state.hitCounts.get(target.getEntityId());
                int hits = (currentHits == null ? 0 : currentHits) + 1;
                if (hits >= state.hitsPerFracture) {
                    MarkManager.apply(target, state.fractureMarkId, state.fractureStacksPerTrigger, caster);
                    hits = 0; // Reset counter for this target
                }
                state.hitCounts.put(target.getEntityId(), hits);
            }
        }
    }

    private void endCastInternal(ShatteredBoneStaffCastState state) {
        if (state.caster instanceof EntityPlayer && state.caster.worldObj != null) {
            ((EntityPlayer) state.caster).clearItemInUse();
        }
        DarkGrey.NETWORK.sendToAllAround(
            new ShatteredBoneStaffCastEndMessage(state.caster.getEntityId()),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                state.castStartDimension,
                state.anchorX,
                state.anchorY,
                state.anchorZ,
                64.0));
    }

    // Ensure manager initializes by loading class
    public static void init() {}

    private void cancelByUuid(java.util.UUID casterUuid) {
        Iterator<Map.Entry<UUID, ShatteredBoneStaffCastState>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            ShatteredBoneStaffCastState state = it.next()
                .getValue();
            if (casterUuid.equals(state.casterUuid)) {
                endCastInternal(state);
                it.remove();
            }
        }
    }

    private void cancelWorld(WorldEvent.Unload event) {
        Iterator<Map.Entry<UUID, ShatteredBoneStaffCastState>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            ShatteredBoneStaffCastState state = it.next()
                .getValue();
            if (state.castStartWorld == event.world || state.caster.worldObj == event.world) {
                endCastInternal(state);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!event.entityLiving.worldObj.isRemote) {
            cancelByUuid(event.entityLiving.getUniqueID());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        cancelByUuid(event.original.getUniqueID());
        cancelByUuid(event.entityPlayer.getUniqueID());
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        cancelByUuid(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        cancelByUuid(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        cancelWorld(event);
    }
}
