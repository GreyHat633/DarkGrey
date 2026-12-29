package com.greyhat.dark_grey.component;

import static com.greyhat.dark_grey.component.WeaponLore.num;
import static com.greyhat.dark_grey.component.WeaponLore.seconds;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnLeftClick;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.entity.EntityHeliumFlash;

/** 只保存配置。左右键都以玩家为单位计时，替换快捷栏中的镰刀不会重置冷却。 */
public final class ComponentHeliumFlash implements IRPGComponent, IOnLeftClick, IOnRightClick, IHasTooltip {
    public static final String ID = "helium_flash";
    public static final String ANIMATION = "DarkGreyHeliumSwing";
    public static final String SUN_FLASH = "DarkGreyHeliumSunFlash";
    private static final String NEXT = "DarkGreyHeliumNext", READY = "DarkGreyHeliumReady";
    public int swingTicks = 24, animationTicks = 18, dustLength = 12, delayTicks = 10, stepTicks = 2;
    public int boostTicks = 200, cooldownTicks = 500;
    public float dustRadius = 1.15F, dustMultiplier = 2.25F, boostedMultiplier = 3.75F, spreadDegrees = 15;
    public float sunChance = 0.35F, sunDiameter = 3, sunDamage = 350, sunRadius = 3, sunSpeed = 1.15F, sunRange = 30;

    @Override
    public String getComponentId() { return "氦闪"; }

    private static float number(JsonObject params, String key, float fallback, float lo, float hi) {
        return params.has(key) ? HeavyStrikeComponent.clampFinite(params.get(key).getAsFloat(), lo, hi, fallback) : fallback;
    }

    @Override
    public void configure(JsonObject p) {
        swingTicks = Math.round(number(p, "swingTicks", 24, 2, 200));
        animationTicks = Math.round(number(p, "animationTicks", 18, 2, swingTicks));
        dustLength = Math.round(number(p, "dustLength", 12, 1, 16));
        delayTicks = Math.round(number(p, "delayTicks", 10, 1, 60));
        stepTicks = Math.round(number(p, "stepTicks", 2, 1, 10));
        dustRadius = number(p, "dustRadius", 1.15F, 0.25F, 4);
        dustMultiplier = number(p, "dustMultiplier", 2.25F, 0, 50);
        boostedMultiplier = number(p, "boostedMultiplier", 3.75F, 0, 50);
        spreadDegrees = number(p, "spreadDegrees", 15, 0, 70);
        boostTicks = Math.round(number(p, "boostTicks", 200, 1, 2400));
        cooldownTicks = Math.round(number(p, "cooldownTicks", 500, boostTicks, 72000));
        sunChance = number(p, "sunChance", 0.35F, 0, 1);
        sunDiameter = number(p, "sunDiameter", 3, 0.5F, 6);
        sunDamage = number(p, "sunDamage", 350, 0, 10000);
        sunRadius = number(p, "sunRadius", 3, 0.5F, 10);
        sunSpeed = number(p, "sunSpeed", 1.15F, 0.25F, 3);
        sunRange = number(p, "sunRange", 30, 2, 64);
    }

    private static boolean is(ItemStack stack, String id) {
        return stack != null && stack.stackSize > 0 && stack.getItem() instanceof IRPGItemContainer
            && id.equals(((IRPGItemContainer) stack.getItem()).getRpgItemId());
    }

    public static ComponentHeliumFlash held(EntityPlayer p) {
        ItemStack stack = p.getCurrentEquippedItem();
        if (is(stack, ID)) {
            for (IRPGComponent c : ((IRPGItemContainer) stack.getItem()).getAllComponents())
                if (c instanceof ComponentHeliumFlash) return (ComponentHeliumFlash) c;
        }
        return null;
    }

    public static boolean redSun(EntityPlayer p) {
        for (int slot = 0; slot < 9; slot++)
            if (is(p.inventory.mainInventory[slot], "red_sun")) return true;
        return false;
    }

    private static int left(EntityPlayer p, String key, int duration) {
        NBTTagCompound data = p.getEntityData();
        long ticks = data.getLong(key) - p.worldObj.getTotalWorldTime();
        return ticks > 0 && ticks <= duration ? (int) ticks : 0;
    }

    public int cooldown(EntityPlayer p) { return left(p, READY, cooldownTicks); }
    public int boost(EntityPlayer p) { return Math.max(0, cooldown(p) - (cooldownTicks - boostTicks)); }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer p) {
        p.clearItemInUse();
        if (!p.isEntityAlive() || held(p) != this || cooldown(p) > 0) return stack;
        p.getEntityData().setLong(READY, world.getTotalWorldTime() + cooldownTicks);
        if (!world.isRemote) {
            world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "random.orb", 0.75F, 0.75F);
            world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "mob.enderdragon.wings", 0.5F, 1.55F);
        }
        return stack;
    }

    @Override
    public boolean onLeftClick(ItemStack stack, EntityPlayer p) {
        World world = p.worldObj;
        if (world.isRemote || !p.isEntityAlive() || p.isPlayerSleeping() || p.getCurrentEquippedItem() != stack
            || held(p) != this || left(p, NEXT, swingTicks) > 0) return true;
        p.getEntityData().setLong(NEXT, world.getTotalWorldTime() + swingTicks);
        boolean enhanced = boost(p) > 0;
        boolean linked = redSun(p);
        float damage = HeavyStrikeComponent.resolveWeaponAttackDamage(stack)
            * (enhanced ? boostedMultiplier : dustMultiplier);
        world.spawnEntityInWorld(EntityHeliumFlash.dust(p, this, damage, enhanced, linked));
        // 普通、强化共用一次联动判定，与粉尘的条数、段数和命中数无关。
        if (linked && p.getRNG().nextFloat() < sunChance && world.spawnEntityInWorld(EntityHeliumFlash.sun(p, this))) {
            world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "mob.ghast.fireball", 0.55F, 1.35F);
        }
        world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "mob.irongolem.throw", 0.65F, enhanced ? 1.28F : 0.89F);
        return false;
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        WeaponLore lore = new WeaponLore(lines, stack, "沿准星撒出星云粉尘，由近至远逐段引爆");
        lore.key("左键  挥镰，间隔 " + seconds(swingTicks));
        lore.key("右键  强化 " + seconds(boostTicks) + "，冷却 " + seconds(cooldownTicks));
        lore.section("§a爆炸性星云");
        lore.detail("粉尘长 " + dustLength + " 格，" + seconds(delayTicks) + " 后开始引爆");
        lore.detail("每 " + seconds(stepTicks) + " 引爆一段，每段造成 " + lore.damage(dustMultiplier));
        lore.detail("强化时向左右各偏 " + num(spreadDegrees) + "° 追加一条粉尘");
        lore.detail("强化每段造成 " + lore.damage(boostedMultiplier) + "，每条、每段独立结算");
        lore.section("§d红日联动");
        lore.detail("快捷栏有红日时，普通与强化挥镰均有 " + num(sunChance * 100) + "% 概率甩出火球");
        lore.detail("火球直径 " + num(sunDiameter) + " 格，爆炸半径 " + num(sunRadius) + " 格，造成 " + num(sunDamage) + " 点伤害");
        lore.detail("联动时每段粉尘与火球命中均附加一层灼痕");
    }
}
