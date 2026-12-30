package com.greyhat.dark_grey.component;

import static com.greyhat.dark_grey.component.WeaponLore.num;
import static com.greyhat.dark_grey.component.WeaponLore.seconds;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnHeldTick;
import com.greyhat.dark_grey.api.capability.IOnLeftClick;
import com.greyhat.dark_grey.entity.EntityMantleWave;

/** 组件只保存配置。持有计时、挥锤冷却与力量层数都属于玩家。 */
public final class ComponentMantleCollapse implements IRPGComponent, IOnHeldTick, IOnLeftClick, IHasTooltip {
    public static final String ID = "mantle_collapse";
    public static final String ANIMATION = "DarkGreyMantleSwing";
    private static final String READY = "DarkGreyMantleReady", UNTIL = "DarkGreyMantlePowerEnd", POWER = "DarkGreyMantlePower";
    public int swingTicks = 30, interval = 40, radius = 10, strengthTicks = 200, window = 200, immunity = 400;
    public float speed = 2, multiplier = 1;

    @Override
    public String getComponentId() { return "地幔崩坏"; }

    private static float value(JsonObject cfg, String key, float def, float min, float max) {
        return cfg.has(key) ? HeavyStrikeComponent.clampFinite(cfg.get(key).getAsFloat(), min, max, def) : def;
    }

    @Override
    public void configure(JsonObject cfg) {
        swingTicks = Math.round(value(cfg, "swingTicks", 30, 6, 100));
        interval = Math.round(value(cfg, "intervalTicks", 40, 20, 400));
        radius = Math.round(value(cfg, "radius", 10, 1, 16));
        speed = value(cfg, "speed", 2, 1, 10);
        multiplier = value(cfg, "multiplier", 1, 0.01F, 20);
        strengthTicks = Math.round(value(cfg, "strengthTicks", 200, 20, 1200));
        window = Math.round(value(cfg, "launchWindowTicks", 200, 20, 1200));
        immunity = Math.round(value(cfg, "immunityTicks", 400, 20, 2400));
    }

    public static ComponentMantleCollapse held(EntityPlayer p) {
        ItemStack stack = p.getCurrentEquippedItem();
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof IRPGItemContainer)) return null;
        IRPGItemContainer item = (IRPGItemContainer) stack.getItem();
        if (ID.equals(item.getRpgItemId())) {
            for (IRPGComponent c : item.getAllComponents())
                if (c instanceof ComponentMantleCollapse) return (ComponentMantleCollapse) c;
        }
        return null;
    }

    @Override
    public boolean onLeftClick(ItemStack stack, EntityPlayer p) {
        if (p.worldObj.isRemote || p.getCurrentEquippedItem() != stack || !p.isEntityAlive() || held(p) != this)
            return true;
        NBTTagCompound data = p.getEntityData();
        long now = p.worldObj.getTotalWorldTime(), wait = data.getLong(READY) - now;
        if (wait > 0 && wait <= swingTicks) return true;
        data.setLong(READY, now + swingTicks);
        p.worldObj.playSoundEffect(p.posX, p.posY + 1, p.posZ, "mob.irongolem.throw", 0.65F, 0.66F);
        return false;
    }

    @Override
    public void onHeldTick(ItemStack stack, World world, EntityPlayer p) {
        if (world.isRemote || !p.isEntityAlive() || p.isPlayerSleeping() || stack != p.getCurrentEquippedItem()) return;
        // 短时间续上缓慢，切走后自然结束，不清除其他来源的长效或更高级药水。
        PotionEffect slow = p.getActivePotionEffect(Potion.moveSlowdown);
        if (slow == null || slow.getAmplifier() < 3 || (slow.getAmplifier() == 3 && slow.getDuration() <= 2))
            p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 6, 3));
    }

    // Driven once per WorldTick.END. PlayerTick can arrive in bursts or skip a tick on a server.
    private static final java.util.Map<EntityPlayer,Integer> HOLD =
        new com.google.common.collect.MapMaker().weakKeys().makeMap();

    public static void tickWaves(World world) {
        if (world.isRemote) return;
        for (Object candidate : world.playerEntities) {
            if (!(candidate instanceof EntityPlayer)) continue;
            EntityPlayer p = (EntityPlayer)candidate;
            ComponentMantleCollapse skill = p.worldObj == world && p.isEntityAlive() && !p.isPlayerSleeping()
                ? held(p) : null;
            if (skill == null) {
                if (!HOLD.isEmpty()) HOLD.remove(p);
                continue;
            }
            Integer previous = HOLD.get(p);
            int count = previous == null ? 1 : previous + 1;
            if (count < skill.interval) {
                HOLD.put(p,count);
                continue;
            }
            HOLD.remove(p);
            skill.releaseWave(p,p.getCurrentEquippedItem());
        }
    }

    private void releaseWave(EntityPlayer p, ItemStack stack) {
            float base = HeavyStrikeComponent.resolveWeaponAttackDamage(stack);
            // 部分装备模组会覆盖物品的 AttributeModifiers。此时仍按地幔崩坏配置结算。
            if (!(base>0 && Float.isFinite(base))) {
                com.greyhat.dark_grey.api.RPGItemDataManager.ItemConfig cfg =
                    com.greyhat.dark_grey.api.RPGItemDataManager.getInstance().getConfig(ID);
                base = cfg!=null ? cfg.damage : 300;
            }
            float damage = base * multiplier;
            if (damage > 0 && Float.isFinite(damage)) EntityMantleWave.emit(p, this, damage);
    }

    public static void reward(EntityPlayer owner, int duration) {
        NBTTagCompound data = owner.getEntityData();
        long now = owner.worldObj.getTotalWorldTime(), left = data.getLong(UNTIL) - now;
        int level = left > 0 && left <= duration ? (int) Math.min(4L, data.getLong(POWER) + 1L) : 1;
        data.setLong(POWER, level);
        data.setLong(UNTIL, now + duration);
        PotionEffect existing = owner.getActivePotionEffect(Potion.damageBoost);
        if (existing == null || existing.getAmplifier() < level - 1
            || (existing.getAmplifier() == level - 1 && existing.getDuration() < duration)) {
            owner.addPotionEffect(new PotionEffect(Potion.damageBoost.id, duration, level - 1));
        }
    }

    @Override
    public void addTooltipLines(ItemStack stack, EntityPlayer p, List<String> lines, boolean advanced) {
        WeaponLore lore = new WeaponLore(lines, stack, "震波沿地面扩散，岩柱将敌人顶向空中");
        lore.key("左键  挥锤，间隔 " + seconds(swingTicks));
        lore.key("手持  获得缓慢 IV，每 " + seconds(interval) + " 自动释放地震波");
        lore.section("§a地震波");
        lore.detail("每秒扩散 " + num(speed) + " 格，最大半径 " + radius + " 格，遇高墙或深坑停止");
        lore.detail("命中地面与低空敌人，造成 " + lore.damage(multiplier));
        lore.detail("每道波对同一目标只命中一次，击飞高度为 3 格");
        lore.section("§d岩柱与力量");
        lore.detail("每击飞一个目标获得一级力量，最高 IV");
        lore.detail("持续 " + seconds(strengthTicks) + "，再次击飞刷新时间");
        lore.detail("同一目标 " + seconds(window) + " 内被击飞三次后，免疫击飞 " + seconds(immunity));
        lore.detail("免疫击飞期间仍会受到震波伤害");
    }
}
