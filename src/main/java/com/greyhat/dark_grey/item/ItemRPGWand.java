package com.greyhat.dark_grey.item;

import java.util.List;

import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

import com.greyhat.dark_grey.api.IRPGComponent;

/**
 * Wand class. Currently inherits identical mechanics from ItemRPGWeapon,
 * but allows for specialized "wand-only" logic or components in the future.
 */
public class ItemRPGWand extends ItemRPGWeapon {

    public ItemRPGWand(String id, ToolMaterial material, List<IRPGComponent> components) {
        super(id, material, components);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        // 法杖容器沿用剑的父类，殉道蓄力不能触发原版右键格挡减伤。
        return "nuclear_martyr".equals(getRpgItemId()) ? EnumAction.none : super.getItemUseAction(stack);
    }

}
