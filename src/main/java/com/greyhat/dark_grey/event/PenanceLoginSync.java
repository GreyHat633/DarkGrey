package com.greyhat.dark_grey.event;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** 单人读档完成后补发本地新增武器的实时槽位。绝不创建物品或向背包写入旧快照。 */
public final class PenanceLoginSync {

    private EntityPlayerMP pending;
    private int remaining;
    private int initialSlot;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.playerNetServerHandler == null || !player.playerNetServerHandler.netManager.isLocalChannel()) {
            return;
        }
        pending = player;
        remaining = 8;
        initialSlot = findSword(player);
        DarkGrey.LOG.info("[Penance] login: sword slot = {} (1-based, 0 = absent)", initialSlot + 1);
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (pending == null || event.player != pending || event.phase != TickEvent.Phase.END || --remaining > 0) return;
        EntityPlayerMP player = pending;
        pending = null;
        if (!player.isEntityAlive() || player.playerNetServerHandler == null) return;
        Item penance = GameRegistry.findItem(DarkGrey.MODID, "eternal_punishment");
        Item kingdom = GameRegistry.findItem(DarkGrey.MODID, "ash_and_black");
        Item martyr = GameRegistry.findItem(DarkGrey.MODID, "nuclear_martyr");
        ItemStack[] items = player.inventory.mainInventory;
        boolean hasPenance = false;
        for (int i = 0; i < items.length; ++i) {
            ItemStack stack = items[i];
            if (stack == null || stack.stackSize <= 0 || stack.getItem() == null) continue;
            if (stack.getItem() != penance && stack.getItem() != kingdom && stack.getItem() != martyr) continue;
            if (stack.getItem() == penance) hasPenance = true;
            Slot slot = player.inventoryContainer.getSlotFromInventory(player.inventory, i);
            if (slot != null) {
                player.sendSlotContents(player.inventoryContainer, slot.slotNumber, stack);
                DarkGrey.LOG.info("[DarkGrey] Resent live weapon slot {} after login.", i + 1);
            }
        }
        if (initialSlot >= 0 && !hasPenance) {
            DarkGrey.LOG.warn("[Penance] Sword left the inventory after login.");
        }
    }

    private static int findSword(EntityPlayerMP player) {
        Item sword = GameRegistry.findItem(DarkGrey.MODID, "eternal_punishment");
        if (sword == null) return -1;
        ItemStack[] items = player.inventory.mainInventory;
        for (int i = 0; i < items.length; ++i) {
            if (items[i] != null && items[i].stackSize > 0 && items[i].getItem() == sword) return i;
        }
        return -1;
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (pending == event.player) pending = null;
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (pending != null && pending.getUniqueID().equals(event.player.getUniqueID())) pending = null;
    }
}
