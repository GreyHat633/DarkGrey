package com.greyhat.dark_grey.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/** 直接检查当前装备，不保留角色或锁定状态。三条路径都在搬动物品前拒绝冲突。 */
public final class BannerSlots {
    private BannerSlots() {}

    public static boolean locked(Object value) {
        if (!(value instanceof Slot)) return false;
        Slot slot = (Slot) value;
        if (!(slot.inventory instanceof InventoryPlayer)) return false;
        InventoryPlayer inventory = (InventoryPlayer) slot.inventory;
        return slot.getSlotIndex() == inventory.mainInventory.length + 1
            && ItemBloodBanner.isCape(inventory.armorInventory[2]);
    }

    public static boolean conflict(Object value, Object wearer) {
        if (!(value instanceof ItemStack) || !(wearer instanceof EntityPlayer)) return false;
        ItemStack stack = (ItemStack) value;
        EntityPlayer player = (EntityPlayer) wearer;
        if (ItemBloodBanner.isCape(stack)) return player.getCurrentArmor(1) != null;
        return stack.getItem() instanceof ItemArmor && ((ItemArmor) stack.getItem()).armorType == 2
            && ItemBloodBanner.isCape(player.getCurrentArmor(2));
    }

    public static boolean blockShift(Object value, Object player, int index) {
        if (!(value instanceof ContainerPlayer) || index < 9) return false;
        ContainerPlayer container = (ContainerPlayer) value;
        if (index >= container.inventorySlots.size()) return false;
        Slot source = container.getSlot(index);
        return source != null && conflict(source.getStack(), player);
    }
}
