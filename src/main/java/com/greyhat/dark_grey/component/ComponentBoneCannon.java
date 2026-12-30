package com.greyhat.dark_grey.component;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnLeftClick;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.api.capability.IOnWeaponUsingTick;
import com.greyhat.dark_grey.entity.EntityBoneMarrowProjectile;

import cpw.mods.fml.common.registry.GameRegistry;

public class ComponentBoneCannon
    implements IRPGComponent, IOnWeaponUsingTick, IOnRightClick, IOnLeftClick, IHasTooltip {

    private int loadTicksRequired = 50;
    private int slownessAmplifier = 2; // Level 3 (0-indexed)
    private float projectileDamage = 23.0f;
    private float projectileSpeed = 3.5f;

    public int getLoadTicksRequired() {
        return this.loadTicksRequired;
    }

    @Override
    public String getComponentId() {
        return "骸骨大炮";
    }

    @Override
    public void configure(JsonObject params) {
        if (params.has("loadTicksRequired")) {
            this.loadTicksRequired = params.get("loadTicksRequired")
                .getAsInt();
        }
        if (params.has("slownessAmplifier")) {
            this.slownessAmplifier = params.get("slownessAmplifier")
                .getAsInt();
        }
        if (params.has("projectileDamage")) {
            this.projectileDamage = params.get("projectileDamage")
                .getAsFloat();
        }
        if (params.has("projectileSpeed")) {
            this.projectileSpeed = params.get("projectileSpeed")
                .getAsFloat();
        }
    }

    private static final java.util.UUID WEIGHT = java.util.UUID.fromString("72267393-7adf-4899-a7fe-069eca828dd7");
    public static void updateWeight(EntityPlayer player) {
        net.minecraft.entity.ai.attributes.IAttributeInstance attr =
            player.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed);
        if (attr==null) return;
        ItemStack stack=player.getCurrentEquippedItem();
        boolean cannon=stack!=null && stack.getItem() instanceof com.greyhat.dark_grey.api.IRPGItemContainer
            && "bone_cannon".equals(((com.greyhat.dark_grey.api.IRPGItemContainer)stack.getItem()).getRpgItemId());
        net.minecraft.entity.ai.attributes.AttributeModifier old=attr.getModifier(WEIGHT);
        if (!cannon && old!=null) attr.removeModifier(old);
        if (cannon && old==null) {
            double weight=.45;
            for(IRPGComponent comp : ((com.greyhat.dark_grey.api.IRPGItemContainer)stack.getItem()).getAllComponents()) {
                if(comp instanceof ComponentBoneCannon) {
                    weight=Math.max(0,Math.min(1,.15*(1+((ComponentBoneCannon)comp).slownessAmplifier)));
                    break;
                }
            }
            attr.applyModifier(new net.minecraft.entity.ai.attributes.AttributeModifier(
                WEIGHT,"DarkGrey cannon weight",-weight,2).setSaved(false));
        }
    }

    @Override
    public ItemStack onRightClick(ItemStack weaponStack, World world, EntityPlayer player) {
        NBTTagCompound nbt = weaponStack.getTagCompound();
        boolean isLoaded = nbt != null && nbt.getBoolean("DarkGreyBoneCannonLoaded");

        if (!isLoaded) {
            // Weapon is NOT loaded, start reloading
            player.setItemInUse(
                weaponStack,
                weaponStack.getItem()
                    .getMaxItemUseDuration(weaponStack));
        }

        return weaponStack;
    }

    @Override
    public boolean onLeftClick(ItemStack weaponStack, EntityPlayer player) {
        World world = player.worldObj;
        NBTTagCompound nbt = weaponStack.getTagCompound();
        boolean isLoaded = nbt != null && nbt.getBoolean("DarkGreyBoneCannonLoaded");

        if (isLoaded) {
            // Weapon is loaded, FIRE!

            if (!world.isRemote) {
                // Spawn projectile
                EntityBoneMarrowProjectile projectile = new EntityBoneMarrowProjectile(
                    world,
                    player,
                    projectileDamage,
                    100);

                // Adjust aim vector manually (like EntityArrow)
                projectile.setThrowableHeading(
                    player.getLookVec().xCoord,
                    player.getLookVec().yCoord,
                    player.getLookVec().zCoord,
                    projectileSpeed,
                    0.0f);

                world.spawnEntityInWorld(projectile);

                // Sound
                world.playSoundAtEntity(
                    player,
                    "random.explode",
                    1.0F,
                    1.0F / (world.rand.nextFloat() * 0.4F + 1.2F) + 0.5F);

                // Clear loaded state
                if (nbt != null) {
                    if(com.greyhat.dark_grey.combat.GunGear.spent(player,1)>0)nbt.removeTag("DarkGreyBoneCannonLoaded");
                }
            }

            return true; // Cancel default swing behavior since we fired
        }

        return false;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        // count goes down from maxItemUseDuration
        int maxDuration = stack.getItem()
            .getMaxItemUseDuration(stack);
        int ticksInUse = maxDuration - count;

        NBTTagCompound nbt = stack.getTagCompound();
        boolean isLoaded = nbt != null && nbt.getBoolean("DarkGreyBoneCannonLoaded");

        // Don't reload if already loaded
        if (isLoaded) {
            player.clearItemInUse();
            return;
        }

        if (!player.worldObj.isRemote && ticksInUse >= com.greyhat.dark_grey.combat.GunGear.duration(player,loadTicksRequired)) {
            // Reached reload threshold, try to consume ammo
            boolean hasAmmo = false;
            Item marrowItem = GameRegistry.findItem("dark_grey", "hardened_bone_marrow");

            if (player.capabilities.isCreativeMode) {
                hasAmmo = true;
            } else if (marrowItem != null && player.inventory.consumeInventoryItem(marrowItem)) {
                hasAmmo = true;
            }

            if (hasAmmo) {
                if (!player.worldObj.isRemote) {
                    if (nbt == null) {
                        nbt = new NBTTagCompound();
                        stack.setTagCompound(nbt);
                    }
                    nbt.setBoolean("DarkGreyBoneCannonLoaded", true);
                    player.worldObj.playSoundAtEntity(player, "random.click", 1.0F, 1.2F);
                    player.stopUsingItem();

                    if (player instanceof EntityPlayerMP) {
                        ((EntityPlayerMP) player).inventoryContainer.detectAndSendChanges();
                    }
                }
            } else {
                if (!player.worldObj.isRemote) {
                    // Out of ammo sound
                    player.worldObj.playSoundAtEntity(player, "random.click", 1.0F, 1.5F);
                }
                // Stop using the item
                player.clearItemInUse();
            }
        }
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List tooltipLines, boolean showAdvanced) {
        float baseDmg = projectileDamage;
        NBTTagCompound nbt = stack.getTagCompound();
        boolean isLoaded = nbt != null && nbt.getBoolean("DarkGreyBoneCannonLoaded");

        tooltipLines.add(EnumChatFormatting.GOLD + "伤害：" + (int) baseDmg);
        tooltipLines.add(EnumChatFormatting.AQUA + "弹匣：1");
        tooltipLines.add(EnumChatFormatting.AQUA + "弹药：硬化骨髓");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.YELLOW + "长按右键：装填 (" + (loadTicksRequired / 20.0f) + "秒)");
        tooltipLines.add(EnumChatFormatting.YELLOW + "左键：发射");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.GREEN + "骸骨大炮：");
        tooltipLines.add(EnumChatFormatting.GRAY + "  手持时移动速度降低 " + Math.max(0,Math.min(100,15*(1+slownessAmplifier))) + "%");
        tooltipLines.add(EnumChatFormatting.GRAY + "  射程 128 格，炮弹轻微下坠，命中后在半径 5 格内爆炸");
        tooltipLines.add(EnumChatFormatting.GRAY + "  对所有爆炸范围内的敌人施加一层【骨折】");
        tooltipLines.add("");
        tooltipLines.add(
            EnumChatFormatting.WHITE + "当前弹药："
                + (isLoaded ? (EnumChatFormatting.GREEN + "1 / 1") : (EnumChatFormatting.RED + "空")));
    }
}
