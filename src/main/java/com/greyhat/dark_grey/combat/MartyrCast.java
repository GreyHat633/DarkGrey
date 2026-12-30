package com.greyhat.dark_grey.combat;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.api.death.AbsoluteDeathReason;
import com.greyhat.dark_grey.api.death.AbsoluteDeathService;
import com.greyhat.dark_grey.api.death.AbsoluteDeathSource;
import com.greyhat.dark_grey.entity.EntityMartyrCloud;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 两侧固定水平位置，允许正常下落。只有服务端能决定是否引爆。 */
public final class MartyrCast {
    private static final Map<EntityPlayer, MartyrCast> CLIENT = new IdentityHashMap<>();
    private static final Map<EntityPlayer, MartyrCast> SERVER = new IdentityHashMap<>();
    private static final ArrayDeque<Blast> PENDING = new ArrayDeque<>();

    private final World world;
    private final ItemStack stack;
    private final int slot;
    private final double x, z;
    private double anchorFeet;
    private final long start;
    private final int duration;
    private final float multiplier, cap, radius;
    private long lastBeep = -1;

    private MartyrCast(EntityPlayer p, ItemStack stack, int duration, float multiplier, float cap, float radius) {
        this.world = p.worldObj;
        this.stack = stack;
        this.slot = p.inventory.currentItem;
        this.duration = duration;
        this.multiplier = multiplier;
        this.cap = cap;
        this.radius = radius;
        start = world.getTotalWorldTime();
        x = p.posX;
        anchorFeet = p.boundingBox.minY;
        z = p.posZ;
    }

    private static Map<EntityPlayer, MartyrCast> casts(World world) {
        return world.isRemote ? CLIENT : SERVER;
    }

    public static void begin(EntityPlayer p, ItemStack held, int ticks, float multiplier, float cap, float radius) {
        if (!p.isEntityAlive() || p.isPlayerSleeping() || p.isRiding() || p.getCurrentEquippedItem() != held) {
            p.clearItemInUse();
            cancel(p);
            return;
        }
        Map<EntityPlayer, MartyrCast> active = casts(p.worldObj);
        MartyrCast cast = active.get(p);
        if (cast != null && cast.valid(p)) return;
        cast = new MartyrCast(p, held, ticks, multiplier, cap, radius);
        active.put(p, cast);
        com.greyhat.dark_grey.network.WeaponBurstMessage.warning(p,radius,ticks);
        cast.anchor(p);
    }

    public static void cancel(EntityPlayer p) {
        MartyrCast old=casts(p.worldObj).remove(p);
        if (old!=null && !p.worldObj.isRemote && old.world==p.worldObj)
            com.greyhat.dark_grey.network.WeaponBurstMessage.warning(p,old.radius,0);
    }

    /** 供护甲结算和显示共用。不同玩家、客户端和本地服务器的施法互不干扰。 */
    public static boolean isCharging(Object subject) {
        if (!(subject instanceof EntityPlayer)) return false;
        EntityPlayer p = (EntityPlayer) subject;
        if (p.worldObj == null) return false;
        MartyrCast cast = casts(p.worldObj).get(p);
        return cast != null && cast.valid(p);
    }

    /** 一些装备会设置生存玩家的无伤标记。创造模式的原版规则仍然有效。 */
    public static boolean keepImmunity(boolean disabled, Object subject) {
        return disabled && (!isCharging(subject) || ((EntityPlayer) subject).capabilities.isCreativeMode);
    }

    /**
     * 仅在原版已判定命中、处理难度和受击间隔后调用。跳过受伤事件、装备、附魔、
     * 抗性和吸收生命，直接从红心扣除一次。后续击退、归因、死亡判定仍走原版。
     */
    public static boolean applyDirectHit(Object subject, Object cause, float amount) {
        if (!(subject instanceof EntityPlayerMP) || !isCharging(subject)) return false;
        EntityPlayerMP p = (EntityPlayerMP) subject;
        if (p.worldObj.isRemote || !(amount > 0)) return true;
        DamageSource source = (DamageSource) cause;
        float before = p.getHealth();
        float loss = Math.min(Float.MAX_VALUE, amount * 1.5F);
        p.addExhaustion(source.getHungerDamage());
        p.setHealth(Math.max(0, before - loss));
        p.func_110142_aN().func_94547_a(source, before, loss);
        return true;
    }

    /**
     * 只接管殉道者本人已确定的死亡。此处生命已归零，不能使用要求存活的 isCharging。
     * 在装备掉落前冻结最大生命和蓄力进度，跳过会取消死亡并回血的免死回调。
     */
    public static boolean claimDeath(Object subject, Object cause) {
        if (!(subject instanceof EntityPlayerMP)) return false;
        EntityPlayerMP p = (EntityPlayerMP) subject;
        if (p.worldObj.isRemote || p.getHealth() > 0) return false;
        if (cause instanceof AbsoluteDeathSource
            && ((AbsoluteDeathSource) cause).getReason() == AbsoluteDeathReason.NUCLEAR_MARTYR) return true;
        MartyrCast cast = SERVER.remove(p);
        if (cast!=null && cast.world==p.worldObj) com.greyhat.dark_grey.network.WeaponBurstMessage.warning(p,cast.radius,0);
        if (cast == null || p.worldObj != cast.world || p.inventory.currentItem != cast.slot
            || p.getCurrentEquippedItem() != cast.stack || !p.isUsingItem()) return false;
        float power = cast.progress();
        if (power > 0) PENDING.addLast(new Blast(p, cast, power));
        return true;
    }

    public static MartyrCast preview(EntityPlayer p) {
        return p == null ? null : CLIENT.get(p);
    }

    public int remaining() {
        return (int) Math.max(0, duration - Math.max(0L, world.getTotalWorldTime() - start));
    }

    public float radius() { return radius; }
    public float progress() { return (duration - remaining()) / (float) duration; }

    private boolean valid(EntityPlayer p) {
        if (p.worldObj != world || !p.isEntityAlive() || p.isRiding() || p.isPlayerSleeping()
            || !p.isUsingItem() || p.inventory.currentItem != slot || p.getCurrentEquippedItem() != stack
            || stack.stackSize <= 0) return false;
        // 检查横向传送和异常向上位移。自然下落不计入偏移阈值。
        double dx = p.posX - x, dy = Math.max(0, p.boundingBox.minY - anchorFeet), dz = p.posZ - z;
        return dx * dx + dy * dy + dz * dz < 16;
    }

    private void anchor(EntityPlayer p) {
        p.motionX = p.motionZ = 0;
        // 只拦截上跳。下落速度、重力、碰撞和摔落距离均交给原版处理。
        if (p.motionY > 0) p.motionY = 0;
        anchorFeet = Math.min(anchorFeet, p.boundingBox.minY);
        if (p.posX != x || p.posZ != z || p.boundingBox.minY > anchorFeet + 1.0E-6) {
            p.setPosition(x, anchorFeet + (p.posY - p.boundingBox.minY), z);
        }
    }

    public static final class BlastDamage extends EntityDamageSource {
        private BlastDamage(EntityPlayerMP owner) {
            super("nuclear_martyr", owner);
            setDamageBypassesArmor();
            setDamageIsAbsolute();
            setExplosion();
        }
    }

    private static double distance(double point, double low, double high) {
        return Math.max(0, Math.max(low - point, point - high));
    }

    static boolean touches(AxisAlignedBB box, double x, double y, double z, double radius) {
        double dx = distance(x, box.minX, box.maxX);
        double dy = distance(y, box.minY, box.maxY);
        double dz = distance(z, box.minZ, box.maxZ);
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    // 死亡事件结束后，装备和位置可能发生变化，结算使用触发时的快照。
    private static final class Blast {
        final EntityPlayerMP player;
        final MartyrCast cast;
        final double x, feet, y, z;
        final float power, damage;

        Blast(EntityPlayerMP player, MartyrCast cast, float power) {
            this.player = player;
            this.cast = cast;
            this.power = power;
            x = player.posX;
            feet = player.boundingBox.minY;
            y = feet + player.height * 0.5;
            z = player.posZ;
            damage = Math.min(cast.cap, player.getMaxHealth() * cast.multiplier) * power;
        }
    }

    private void detonate(Blast blast) {
        EntityPlayerMP p = blast.player;
        double x = blast.x, y = blast.y, z = blast.z;
        world.spawnEntityInWorld(new EntityMartyrCloud(world, x, blast.feet, z, blast.power));
        world.playSoundEffect(x, y, z, "random.explode", 4.0F * blast.power, 0.57F);
        world.playSoundEffect(x, y, z, "ambient.weather.thunder", 3.0F * blast.power, 0.66F);
        double r = radius + 0.001;
        AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r);
        BlastDamage source = new BlastDamage(p);
        for (Object other : world.getEntitiesWithinAABB(EntityLivingBase.class, bounds)) {
            EntityLivingBase target = (EntityLivingBase) other;
            if (target == p || !target.isEntityAlive() || !CombatTargeting.canDamage(p, target, false)
                || !touches(target.boundingBox, x, y, z, radius)) continue;
            RPGDamageSources.dealDamageWithoutInvulnerability(target, source, blast.damage);
        }
    }

    public static void register() {
        Events events = new Events();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    public static final class Events {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void tick(TickEvent.PlayerTickEvent event) {
            EntityPlayer p = event.player;
            MartyrCast cast = casts(p.worldObj).get(p);
            if (cast == null) return;
            if (!cast.valid(p)) {
                cancel(p);
                if (p.getCurrentEquippedItem() == cast.stack && p.isUsingItem()) p.clearItemInUse();
                return;
            }
            cast.anchor(p);
            if (event.phase != TickEvent.Phase.END || p.worldObj.isRemote || !(p instanceof EntityPlayerMP)) return;
            int left = cast.remaining();
            if(left>0 && left<cast.duration && left%20==0)
                com.greyhat.dark_grey.network.WeaponBurstMessage.warning(p,cast.radius,left);
            if (left == 0) {
                // 从蓄力表移除后再请求绝对死亡，避免再次触发死亡引爆或自身易伤。
                cancel(p);
                p.clearItemInUse();
                EntityPlayerMP caster = (EntityPlayerMP) p;
                AbsoluteDeathService.requestAbsoluteDeath(caster, AbsoluteDeathReason.NUCLEAR_MARTYR);
                cast.detonate(new Blast(caster, cast, 1));
            } else if (left % (left <= 20 ? 5 : 20) == 0 && cast.lastBeep != left) {
                cast.lastBeep = left;
                cast.world.playSoundEffect(cast.x, cast.anchorFeet + 1, cast.z, "note.pling", 0.65F, 0.65F + cast.progress());
            }
        }

        @SubscribeEvent
        public void finishDeaths(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            // 等待原版死亡流程完成。连锁死亡进入下一批，避免递归。
            for (int count = PENDING.size(); count > 0; count--) {
                Blast blast = PENDING.pollFirst();
                if (blast == null) break;
                if (!blast.player.isEntityAlive() && blast.player.worldObj == blast.cast.world) {
                    blast.cast.detonate(blast);
                }
            }
        }

        @SubscribeEvent
        public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
            cancel(event.player);
            if (!event.player.worldObj.isRemote) PENDING.removeIf(blast -> blast.player == event.player);
        }

        @SubscribeEvent
        public void changed(PlayerEvent.PlayerChangedDimensionEvent event) { cancel(event.player); }

        @SubscribeEvent
        public void unload(WorldEvent.Unload event) {
            casts(event.world).values().removeIf(cast -> cast.world == event.world);
            if (!event.world.isRemote) PENDING.removeIf(blast -> blast.cast.world == event.world);
        }
    }
}
