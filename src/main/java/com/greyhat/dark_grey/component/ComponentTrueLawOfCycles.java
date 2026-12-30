package com.greyhat.dark_grey.component;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnBowShoot;
import com.greyhat.dark_grey.api.capability.IOnBowUsingTick;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.combat.CycleRain;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

public final class ComponentTrueLawOfCycles
    implements IRPGComponent, IOnRightClick, IOnBowUsingTick, IOnBowShoot, IHasTooltip {
    private static final int DEFAULT_CHARGE = 200;
    private static final float DEFAULT_RADIUS = 25;
    private int requiredCharge = DEFAULT_CHARGE, seconds = 5;
    private float damage = 1500, radius = DEFAULT_RADIUS;

    @Override
    public String getComponentId() { return "圆环之理"; }

    private static float value(JsonObject params, String key, float fallback, float min, float max) {
        return params.has(key) ? HeavyStrikeComponent.clampFinite(params.get(key).getAsFloat(), min, max, fallback)
            : fallback;
    }

    @Override
    public void configure(JsonObject params) {
        requiredCharge = Math.round(value(params, "charge", DEFAULT_CHARGE, 20, 1200));
        damage = value(params, "rainDamage", 1500, 0, 10000);
        radius = value(params, "rainRadius", DEFAULT_RADIUS, 1, 32);
        seconds = Math.round(value(params, "rainSeconds", 5, 1, 15));
    }

    public int requiredChargeTicks() { return requiredCharge; }

    private static int ammunition(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof IRPGItemContainer
                && "arrow_of_light".equals(((IRPGItemContainer)stack.getItem()).getRpgItemId())) return i;
        }
        return -1;
    }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (CycleRain.busy(player)) {
            player.clearItemInUse();
            return stack;
        }
        if (player.onGround || (!player.capabilities.isCreativeMode && ammunition(player)<0)) {
            if (!world.isRemote) player.addChatMessage(new ChatComponentText(player.onGround ?
                "§c展翅吧，人类。" : "§c需要 [光之矢] 才能释放圆环之理！"));
            player.clearItemInUse();
            return stack;
        }
        if (!world.isRemote) {
            WeaponBurstMessage.cycle(player,0,requiredCharge);
            world.playSoundAtEntity(player,"portal.portal",.20F,1.32F);
        }
        return stack;
    }

    @Override
    public void onBowUsingTick(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        int charge = stack.getMaxItemUseDuration()-timeLeft;
        if (player.onGround || CycleRain.busy(player)) {
            if (!world.isRemote) WeaponBurstMessage.cycle(player,-1,requiredCharge);
            player.clearItemInUse();
            return;
        }
        if (charge>=requiredCharge) {
            // 先结束使用，避免玩家继续按住右键或同刻松手重复触发。
            player.clearItemInUse();
            release(world,player,true);
            return;
        }
        if (!world.isRemote && charge>0 && charge%20==0)
            WeaponBurstMessage.cycle(player,charge,requiredCharge);
    }

    @Override
    public boolean onBowShoot(ItemStack stack, World world, EntityPlayer player, int charge) {
        // 正好在最后一刻松手时，服务端照样选择随机落点。
        release(world,player,charge>=requiredCharge);
        return true;
    }

    private void release(World world,EntityPlayer player,boolean random) {
        if (!world.isRemote) WeaponBurstMessage.cycle(player,-1,requiredCharge);
        if (player.onGround || !player.isEntityAlive() || CycleRain.busy(player)) return;
        if (world.isRemote) {
            CycleRain.localLock(player,8);

            return;
        }
        int slot=ammunition(player);
        if (!player.capabilities.isCreativeMode && slot<0) {
            player.addChatMessage(new ChatComponentText("§c需要 [光之矢] 才能释放圆环之理！"));
            return;
        }
        boolean fired=random ? CycleRain.releaseRandom(player,damage,radius,seconds)
                             : CycleRain.launch(player,damage,radius,seconds);
        if (!fired) return;
        if (!player.capabilities.isCreativeMode) player.inventory.decrStackSize(slot,1);
        world.playSoundAtEntity(player,"dig.glass",.28F,random ? .93F : 1.32F);
    }
    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        tooltip.add("§d✨ 圆环之理 §7| §d万物起源的永恒循环");
        tooltip.add("  §7▶ §e条件§7: 必须滞空时才能展开圆环");
        tooltip.add("  §7▶ §e消耗§7: 每次释放消耗 1 支光之矢，落地打断");
        tooltip.add("  §7▶ §a提前松开§7: 朝准星射出定位箭，命中处降下光雨");
        tooltip.add("  §7▶ §d按满 " + WeaponLore.seconds(requiredCharge) + "§7: 自动在自身半径 50 格内随机降雨");
        tooltip.add("  §7▶ §d光雨§7: 落点半径 " + WeaponLore.num(radius) + " 格，高 " + CycleRain.RAIN_HEIGHT + " 格，持续 " + seconds + " 秒");
        tooltip.add("  §7▶ §4伤害§7: 每秒 " + WeaponLore.num(damage) + " 点，最多 " + WeaponLore.num(damage*seconds) + " 点");
        tooltip.add("  §7▶ 定位箭最远 64 格，射空时在自身半径 50 格内随机降雨");
        tooltip.add("  §7▶ 定位箭飞行及光雨期间无法再次蓄力");
    }
}
