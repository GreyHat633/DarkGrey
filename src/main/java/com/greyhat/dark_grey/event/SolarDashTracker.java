package com.greyhat.dark_grey.event;

import java.util.Map;

import com.google.common.collect.MapMaker;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

/** Short-lived server/client state for the current SolarFlare dash only. */
public final class SolarDashTracker {

    private static final SolarDashTracker INSTANCE = new SolarDashTracker();

    // Entity.equals 只比较实体编号。单人存档的客户端和内置服会共用编号，
    // weakKeys 按对象身份区分两端，同时允许已离线的玩家被回收。
    private static final Map<EntityPlayer, Boolean> HIT_PLAYERS = new MapMaker().weakKeys().makeMap();
    // getItemInUse() is client-only in Forge 1.7.10. Track the original stack by identity.
    private static final Map<EntityPlayer, net.minecraft.item.ItemStack> HELD = new MapMaker().weakKeys().makeMap();
    private static void remember(EntityPlayer player) {
        net.minecraft.item.ItemStack stack = player.getHeldItem();
        if (stack != null && !HELD.containsKey(player)) HELD.put(player, stack);
    }
    private static final Map<EntityPlayer, Float> STEPS = new MapMaker().weakKeys().makeMap();
    private static final Map<EntityPlayer, net.minecraft.util.Vec3> CENTRES = new MapMaker().weakKeys().makeMap();

    /** 保存本次冲刺实际经过的位置，避免用预计速度提前判伤。 */
    public static synchronized net.minecraft.util.Vec3 sample(EntityPlayer p,net.minecraft.util.Vec3 now) {
        return CENTRES.put(p,now);
    }

    private SolarDashTracker() {}

    public static synchronized void beginStep(EntityPlayer player) {
        remember(player);
        if (!STEPS.containsKey(player)) STEPS.put(player, player.stepHeight);
        player.stepHeight = Math.max(1.0F,player.stepHeight);
    }

    private static void restoreStep(EntityPlayer player) {
        Float previous = STEPS.remove(player);
        if (previous != null && player.stepHeight == 1.0F) player.stepHeight = previous;
    }

    @SubscribeEvent
    public void onTick(cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent event) {
        if (event.phase != cpw.mods.fml.common.gameevent.TickEvent.Phase.END) return;
        EntityPlayer p = event.player;
        synchronized (SolarDashTracker.class) {
            if (!STEPS.containsKey(p) && !HIT_PLAYERS.containsKey(p) && !HELD.containsKey(p)) return;
            if (!p.isUsingItem() || p.getHeldItem() != HELD.get(p)) clear(p);
        }
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static synchronized void clear(EntityPlayer player) {
        if (player != null) {
            HELD.remove(player); HIT_PLAYERS.remove(player); CENTRES.remove(player); restoreStep(player);
        }
    }

    public static synchronized boolean hasHit(EntityPlayer player) {
        return player != null && Boolean.TRUE.equals(HIT_PLAYERS.get(player));
    }

    public static synchronized void markHit(EntityPlayer player) {
        if (player != null) {
            remember(player); HIT_PLAYERS.put(player, Boolean.TRUE); CENTRES.remove(player); restoreStep(player);
        }
    }

    private static void clearLifecycle(EntityPlayer player) { clear(player); }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer) {
            clearLifecycle((EntityPlayer) event.entityLiving);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        clearLifecycle(event.original);
        clearLifecycle(event.entityPlayer);
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        clearLifecycle(event.player);
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
        clearLifecycle(event.player);
    }
}
