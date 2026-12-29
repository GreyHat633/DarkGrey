package com.greyhat.dark_grey.item;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.component.ComponentHeliumFlash;

public class ItemRPGScythe extends ItemRPGWeapon {

    public ItemRPGScythe(String itemId, Item.ToolMaterial material, List<IRPGComponent> components) {
        super(itemId, material, components);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity target) {
        if (!player.worldObj.isRemote && ComponentHeliumFlash.ID.equals(getRpgItemId())) {
            ComponentHeliumFlash skill = ComponentHeliumFlash.held(player);
            if (skill != null) return skill.onLeftClick(stack, player);
        }
        return super.onLeftClickEntity(stack, player, target);
    }

    @Override
    public boolean onEntitySwing(EntityLivingBase wielder, ItemStack stack) {
        if (wielder.worldObj.isRemote && wielder instanceof EntityPlayer
            && ComponentHeliumFlash.ID.equals(getRpgItemId())) {
            wielder.getEntityData().setLong(ComponentHeliumFlash.ANIMATION, wielder.ticksExisted + 1L);
        }
        return super.onEntitySwing(wielder, stack);
    }
}
