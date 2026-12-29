package com.greyhat.dark_grey.api.capability;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * A capability interface for RPG components that need to block the vanilla entity attack logic.
 * If a component implements this, it can signal that the left click shouldn't trigger vanilla attacks.
 */
public interface IBlocksVanillaEntityAttack {

    /**
     * @param heldStack The ItemStack currently held by the player
     * @param player    The player performing the attack
     * @return true if the vanilla attack should be canceled, false otherwise
     */
    boolean blocksVanillaEntityAttack(ItemStack heldStack, EntityPlayer player);
}
