package com.greyhat.dark_grey.component;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnHeldTick;
import com.greyhat.dark_grey.api.capability.IOnHit;
import com.greyhat.dark_grey.api.capability.IOnPlayerStoppedUsing;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.api.capability.IOnWeaponUsingTick;
import com.greyhat.dark_grey.api.death.AbsoluteDeathService;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ComponentSuspendedClockhand implements IRPGComponent, IOnHeldTick, IOnHit, IOnRightClick,
    IOnPlayerStoppedUsing, IHasTooltip, IOnWeaponUsingTick {

    public static final int MAX_SOUL_VALUE = 8192;
    public static final int HALF_SOUL = MAX_SOUL_VALUE / 2;
    public static final int KILL_REWARD = 8;
    private static final String SOUL_TAG = "SoulValue";

    @Override
    public String getComponentId() {
        return "倒悬";
    }

    @Override
    public void onHeldTick(ItemStack itemStack, World world, EntityPlayer player) {
        if (!itemStack.hasTagCompound()) {
            itemStack.setTagCompound(new NBTTagCompound());
            itemStack.getTagCompound()
                .setInteger(SOUL_TAG, 10);
        } else if (!itemStack.getTagCompound()
            .hasKey(SOUL_TAG)) {
                itemStack.getTagCompound()
                    .setInteger(SOUL_TAG, 10);
            }
    }

    @Override
    public void onHit(ItemStack weaponStack, EntityLivingBase attacker, EntityLivingBase target, float damage) {
        int soul = getSoulValue(weaponStack);
        if (soul <= 0) {
            weaponStack.stackSize = 0;
            if (attacker instanceof EntityPlayer) {
                ((EntityPlayer) attacker).inventory.markDirty();
            }
            attacker.worldObj.playSoundEffect(attacker.posX, attacker.posY, attacker.posZ, "dig.glass", 1.0F, 1.0F);
            return;
        }

        soul -= 1;

        if (target.getHealth() <= 0.0F || target.isDead) {
            soul += KILL_REWARD;
        }

        setSoulValue(weaponStack, soul);
    }

    public static void rewardDelayedKill(ItemStack stack) {
        if (stack != null && stack.stackSize>0 && stack.hasTagCompound()) {
            int before=clampSoul(stack.getTagCompound().getInteger(SOUL_TAG));
            stack.getTagCompound().setInteger(SOUL_TAG,clampSoul(before+KILL_REWARD));
        }
    }

    @Override
    public ItemStack onRightClick(ItemStack weaponStack, World world, EntityPlayer player) {
        int soul=getSoulValue(weaponStack);
        if(soul<MAX_SOUL_VALUE) {
            player.clearItemInUse();
            if(!world.isRemote && soul>=HALF_SOUL && player.isEntityAlive()
                && !com.greyhat.dark_grey.combat.ClockStop.frozen(player)) {
                setSoulValue(weaponStack,soul-HALF_SOUL);
                player.inventory.markDirty();
                com.greyhat.dark_grey.combat.ClockStop.cast(player);
            }
        }
        return weaponStack;
    }

    @Override
    public void onUsingTick(ItemStack weaponStack, EntityPlayer player, int count) {
        int charge = weaponStack.getItem()
            .getMaxItemUseDuration(weaponStack) - count;
        if (getSoulValue(weaponStack) < MAX_SOUL_VALUE) return;
        if (player.worldObj.isRemote) {
            // Short ratchet strokes accelerate and stop immediately on cancellation.
            int interval=charge<40 ? 10 : charge<72 ? 8 : 6;
            if (charge<100 && charge%interval==0)
                player.playSound("dark_grey:clock.wind",.38F,.81F+charge*.0042F);
        } else if (charge==100) {
            player.worldObj.playSoundEffect(player.posX,player.posY,player.posZ,"dark_grey:clock.tower",.79F,1F);
        }
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        // Assume default max use duration is 72000 from ItemRPGWeapon
        int charge = 72000 - timeLeft;

        if (charge >= 100 && getSoulValue(stack) >= MAX_SOUL_VALUE) { // 必须满5秒
            if (!world.isRemote) {
                player
                    .addChatComponentMessage(new ChatComponentText(EnumChatFormatting.DARK_RED + "“对真理的求知即是与造物主的角力”"));

                List<Entity> entities = world
                    .getEntitiesWithinAABBExcludingEntity(player, player.boundingBox.expand(8.0D, 8.0D, 8.0D));
                DamageSource damageSource = RPGDamageSources.causeFoolsHangingDamage(player);
                for (Entity entity : entities) {
                    if (entity instanceof EntityLivingBase) {
                        EntityLivingBase target = (EntityLivingBase) entity;
                        if (CombatTargeting.canDamage(player, target, true)) {
                            if (target instanceof net.minecraft.entity.player.EntityPlayerMP) {
                                AbsoluteDeathService.requestAbsoluteDeath(
                                    (net.minecraft.entity.player.EntityPlayerMP) target,
                                    com.greyhat.dark_grey.api.death.AbsoluteDeathReason.FOOLS_HANGING);
                            } else {
                                target.attackEntityFrom(
                                    new com.greyhat.dark_grey.api.death.AbsoluteDeathSource(
                                        com.greyhat.dark_grey.api.death.AbsoluteDeathReason.FOOLS_HANGING,
                                        player),
                                    Float.MAX_VALUE);
                            }
                        }
                    }
                }

                setSoulValue(stack, 1);
                world.playSoundEffect(player.posX,player.posY,player.posZ,"dark_grey:clock.glass",.82F,1F);
                com.greyhat.dark_grey.network.WeaponBurstMessage.impact(world,
                    com.greyhat.dark_grey.network.WeaponBurstMessage.CLOCK,player.posX,
                    player.boundingBox.minY+1.04,player.posZ,3.25);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings("unchecked")
    public void addTooltipLines(ItemStack itemStack, EntityPlayer player, List tooltipLines, boolean showAdvanced) {
        int soulValue = getSoulValue(itemStack);
        float currentBonusDamage = soulDamage(soulValue);

        tooltipLines.add(EnumChatFormatting.AQUA + "灵魂即倒悬时针的生命与锋芒");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.YELLOW + "攻击：消耗 1 点灵魂");
        tooltipLines.add(EnumChatFormatting.YELLOW + "右键：半罐时停，满罐蓄力愚者的倒悬");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.GREEN + "灵魂刻度：");
        tooltipLines.add(EnumChatFormatting.GRAY + "  每 4 点灵魂提供 1 点基础伤害，最高 2048 点");
        tooltipLines.add(EnumChatFormatting.GRAY + "  击杀目标恢复 8 点灵魂，最高 8192 点");
        tooltipLines.add(EnumChatFormatting.GRAY + "  灵魂归零后再次攻击，倒悬时针必定破碎");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.AQUA + "时停");
        tooltipLines.add(EnumChatFormatting.GRAY + "  4096～8191 点时右键，消耗 4096 灵魂");
        tooltipLines.add(EnumChatFormatting.GRAY + "  暂停半径 20 格内的可攻击单位与飞行投射物 5 秒");
        tooltipLines.add(EnumChatFormatting.GRAY + "  自身可行动，时停结束时统一结算伤害");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.LIGHT_PURPLE + "愚者的倒悬");
        tooltipLines.add(EnumChatFormatting.GRAY + "  灵魂满 8192 点时长按 5 秒，松开释放");
        tooltipLines.add(EnumChatFormatting.GRAY + "  对周围 8 格内合法目标赋予绝对死亡");
        tooltipLines.add(EnumChatFormatting.GRAY + "  释放后灵魂降至 1 点");
        tooltipLines.add(EnumChatFormatting.DARK_RED + "  下一击若未能夺取灵魂，武器将濒临破碎");
        tooltipLines.add("");
        tooltipLines.add(
            EnumChatFormatting.WHITE + "当前灵魂："
                + EnumChatFormatting.AQUA
                + soulValue
                + EnumChatFormatting.GRAY
                + " / "
                + MAX_SOUL_VALUE);
        tooltipLines.add(
            EnumChatFormatting.WHITE + "当前灵魂伤害："
                + EnumChatFormatting.RED
                + "+"
                + String.format("%.1f", currentBonusDamage));
    }

    public static float soulDamage(int value) {
        return clampSoul(value) * .25F;
    }

    private static int clampSoul(int value) { return Math.max(0, Math.min(MAX_SOUL_VALUE, value)); }

    public static int getSoulValue(ItemStack stack) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(SOUL_TAG)) {
            return clampSoul(stack.getTagCompound().getInteger(SOUL_TAG));
        }
        return 10;
    }

    private void setSoulValue(ItemStack stack, int value) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound()
            .setInteger(SOUL_TAG, clampSoul(value));
    }
}
