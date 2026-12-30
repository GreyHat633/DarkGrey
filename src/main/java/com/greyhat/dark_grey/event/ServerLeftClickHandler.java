package com.greyhat.dark_grey.event;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.capability.IOnLeftClick;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Moves client-requested left-click component actions from the Netty thread to
 * the authoritative server player tick.
 */
public final class ServerLeftClickHandler {

    private static final ConcurrentMap<UUID, Boolean> REQUESTS = new ConcurrentHashMap<>();

    // 与原物品左键请求分开。相同 tick 的重复联动最多处理一次，弱键不会保留已离线的玩家。
    private static final ConcurrentMap<EntityPlayerMP, Boolean> SUN = new com.google.common.collect.MapMaker()
        .weakKeys().makeMap();

    public static void requestSun(EntityPlayerMP player) {
        if (player != null) SUN.put(player, Boolean.TRUE);
    }

    public static void request(EntityPlayerMP player) {
        if (player != null) {
            REQUESTS.put(player.getUniqueID(), Boolean.TRUE);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.worldObj.isRemote) {
            return;
        }
        if (SUN.remove(event.player) != null) {
            com.greyhat.dark_grey.component.ComponentUndergroundSun.launchAlongside(event.player);
        }
        if (REQUESTS.remove(event.player.getUniqueID()) == null || !event.player.isEntityAlive()) {
            return;
        }

        ItemStack heldStack = event.player.getCurrentEquippedItem();
        if (heldStack == null || !(heldStack.getItem() instanceof IRPGItemContainer)) {
            return;
        }

        if (heldStack.getItem() instanceof com.greyhat.dark_grey.item.ItemDepthGun) {
            ((com.greyhat.dark_grey.item.ItemDepthGun)heldStack.getItem()).trigger(heldStack,event.player);
            return;
        }
        if (heldStack.getItem() instanceof com.greyhat.dark_grey.item.ItemDepthRelic) {
            ((com.greyhat.dark_grey.item.ItemDepthRelic)heldStack.getItem()).swing(heldStack,event.player);
            return;
        }
        IRPGItemContainer container = (IRPGItemContainer) heldStack.getItem();
        for (IRPGComponent component : container.getAllComponents()) {
            if (component instanceof IOnLeftClick) {
                ((IOnLeftClick) component).onLeftClick(heldStack, event.player);
            }
        }
    }

    /**
     * Cancel vanilla entity attack when holding a gun-type RPG item with ammo.
     * This prevents melee-punching entities when the player has a loaded gun.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttackEntity(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (event.entityPlayer.worldObj.isRemote) return;
        ItemStack heldStack = event.entityPlayer.getCurrentEquippedItem();
        if (heldStack == null || !(heldStack.getItem() instanceof IRPGItemContainer)) return;

        IRPGItemContainer container = (IRPGItemContainer) heldStack.getItem();
        for (IRPGComponent component : container.getAllComponents()) {
            if (component instanceof IOnLeftClick) {
                boolean handled = ((IOnLeftClick) component).onLeftClick(heldStack, event.entityPlayer);
                if (handled) {
                    event.setCanceled(true);
                    return;
                }
            }
            if (component instanceof com.greyhat.dark_grey.api.capability.IBlocksVanillaEntityAttack) {
                boolean blocks = ((com.greyhat.dark_grey.api.capability.IBlocksVanillaEntityAttack) component)
                    .blocksVanillaEntityAttack(heldStack, event.entityPlayer);
                if (blocks) {
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }
}
