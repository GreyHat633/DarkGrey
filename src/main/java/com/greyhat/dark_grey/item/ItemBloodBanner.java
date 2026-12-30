package com.greyhat.dark_grey.item;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 只有一件胸部物品，护腿槽由穿戴条件保留，不生成占位物。 */
public final class ItemBloodBanner extends ItemArmor {
    public ItemBloodBanner() {
        super(EnumHelper.addArmorMaterial("DARK_GREY_BLOOD_BANNER", 1, new int[4], 0), 0, 1);
        setMaxStackSize(1);
        setMaxDamage(0);
        setUnlocalizedName("dark_grey:blood_banner");
        setTextureName("dark_grey:blood_banner");
        setCreativeTab(com.greyhat.dark_grey.DarkGrey.creativeTab);
    }

    public static boolean isCape(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && stack.getItem() instanceof ItemBloodBanner;
    }

    @Override
    public boolean isValidArmor(ItemStack stack, int type, Entity wearer) {
        return type == 1 && wearer instanceof EntityPlayer && ((EntityPlayer) wearer).getCurrentArmor(1) == null;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!isValidArmor(stack, 1, player) || player.getCurrentArmor(2) != null) return stack;
        return super.onItemRightClick(stack, world, player);
    }

    @SideOnly(Side.CLIENT)
    @Override @SuppressWarnings({"rawtypes", "unchecked"})
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add("§c血色战旗随风舒展。");
        lines.add("§7穿在胸甲栏，需先卸下护腿。");
        lines.add("§7披风占用胸甲和护腿两栏，脱下即解锁。");
    }
}
