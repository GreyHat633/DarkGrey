package com.greyhat.dark_grey.api.capability;

import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

/**
 * Capability interface to allow components to override the item's use action (e.g. BLOCK, BOW, NONE).
 */
public interface IItemUseActionProvider {

    /**
     * Returns the overridden action for this item.
     * 
     * @param stack The current ItemStack.
     * @return The EnumAction to use, or null to fall back to default behavior.
     */
    EnumAction getUseAction(ItemStack stack);
}
