package com.greyhat.dark_grey.component;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.CooldownHelper;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IBlocksVanillaEntityAttack;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.combat.HydrothermalVentManager;

import java.util.List;
import net.minecraft.util.EnumChatFormatting;
import com.greyhat.dark_grey.api.capability.IHasTooltip;

public class ComponentHydrothermalVent implements IRPGComponent, IOnRightClick, IBlocksVanillaEntityAttack, IHasTooltip {

    @Override
    public String getComponentId() {
        return "热液喷口";
    }

    @Override
    public void configure(JsonObject params) {
        // No params needed based on instructions, though it could take CD/Damage.
    }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            if (HydrothermalVentManager.isActive(player)) {
                int remainingTicks = HydrothermalVentManager.getRemainingTicks(player);
                double remainingSeconds = remainingTicks / 20.0;
                player.addChatMessage(new net.minecraft.util.ChatComponentText(net.minecraft.util.EnumChatFormatting.YELLOW + String.format("【热液喷口】正在使用中，剩余约 %.1f 秒。", remainingSeconds)));
                return stack;
            }

            NBTTagCompound persisted = HydrothermalVentManager.getPersistedNBT(player);
            long remainingMillis = CooldownHelper.getRemainingMillis(persisted, HydrothermalVentManager.COOLDOWN_KEY, HydrothermalVentManager.COOLDOWN_MILLIS);
            if (remainingMillis > 0) {
                double remainingSeconds = remainingMillis / 1000.0;
                player.addChatMessage(new net.minecraft.util.ChatComponentText(net.minecraft.util.EnumChatFormatting.RED + String.format("【热液喷口】技能冷却中，还需等待 %.1f 秒。", remainingSeconds)));
                return stack; // on cooldown
            }

            HydrothermalVentManager.activate(player, stack);
            world.playSoundAtEntity(player, "random.fizz", 1.0F, 1.0F);
            return stack;
        }
        return stack;
    }

    @Override
    public boolean blocksVanillaEntityAttack(ItemStack heldStack, EntityPlayer player) {
        return true;
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List tooltipLines, boolean showAdvanced) {
        tooltipLines.add(EnumChatFormatting.GOLD + "基础伤害：80");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.YELLOW + "特性：持有时无法进行普通攻击");
        tooltipLines.add(EnumChatFormatting.YELLOW + "右键单击：激活热液喷发状态");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.GREEN + "热液喷发状态 (持续 10 秒)：");
        tooltipLines.add(EnumChatFormatting.GRAY + "  水平移动每 2.0 格会留下一个预警圈");
        tooltipLines.add(EnumChatFormatting.GRAY + "  激活期间：无视生物碰撞与挤压，自由穿透实体");
        tooltipLines.add(EnumChatFormatting.GRAY + "  预警圈在 0.5 秒后爆发水柱");
        tooltipLines.add(EnumChatFormatting.GRAY + "  水柱最高 8 格，受上方方块阻挡");
        tooltipLines.add(EnumChatFormatting.GRAY + "  冷却时间：状态结束后 5 秒");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.LIGHT_PURPLE + "水柱命中效果：");
        tooltipLines.add(EnumChatFormatting.GRAY + "  造成 80 点伤害");
        tooltipLines.add(EnumChatFormatting.GRAY + "  将目标击飞 6~15 格高度");
        tooltipLines.add(EnumChatFormatting.GRAY + "  施加 1 层[灼痕]");
        tooltipLines.add(EnumChatFormatting.GRAY + "  100% 引爆目标已有的[灼痕]");
    }
}
