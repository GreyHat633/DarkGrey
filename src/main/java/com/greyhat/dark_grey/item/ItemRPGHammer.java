package com.greyhat.dark_grey.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.IRPGComponent;

/** 兼容旧配表中的大锤类型。 */
public final class ItemRPGHammer extends ItemRPGWeapon {
    public ItemRPGHammer(String id, Item.ToolMaterial material, List<IRPGComponent> components) {
        super(id, material, components);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }
}
