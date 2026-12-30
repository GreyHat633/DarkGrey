package com.greyhat.dark_grey.entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentMantleCollapse;
import com.greyhat.dark_grey.util.SplashRecursionGuard;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** 一道独立的震波，或一次短命的纯视觉岩柱。服务端只让波前触发伤害。 */
public final class EntityMantleWave extends Entity implements IEntityAdditionalSpawnData {
    private static final String PREV = "DarkGreyLiftPrevious", LAST = "DarkGreyLiftLatest",
        BLOCK = "DarkGreyLiftImmuneUntil";
    public static final int PILLAR_TICKS = 18;
    private EntityPlayer owner;
    private final Set<UUID> hit = new HashSet<>();
    private float damage;
    private int window, immunity, strengthTicks;
    public int radius, travel;
    public double x0, y0, z0;
    public boolean pillar;
    public float rise;
    public MantleSurface terrain;

    public EntityMantleWave(World world) {
        super(world);
        noClip = true;
        setSize(0.25F, 0.25F);
        ignoreFrustumCheck = true;
        renderDistanceWeight = 10;
    }

    private void origin(double x, double y, double z) {
        x0 = x; y0 = y; z0 = z;
        setPosition(x, y, z);
        lastTickPosX = x; lastTickPosY = y; lastTickPosZ = z;
        if (!pillar) terrain = new MantleSurface(worldObj, x, y, z, radius);
    }

    public static void emit(EntityPlayer p, ComponentMantleCollapse skill, float damage) {
        World w = p.worldObj;
        if (w.isRemote) return;
        double ground = MantleSurface.ground(w, p.posX, p.boundingBox.minY, p.posZ);
        // 站在方块边缘或非完整碰撞箱上时，脚心下可能是空的；以实际支撑玩家的脚底为准。
        if (!Double.isFinite(ground) && p.onGround) ground=p.boundingBox.minY;
        if (!Double.isFinite(ground)) return;
        EntityMantleWave wave = new EntityMantleWave(w);
        wave.owner = p;
        wave.radius = skill.radius;
        wave.travel = (int) Math.ceil(skill.radius * 20.0 / skill.speed);
        wave.window = skill.window;
        wave.immunity = skill.immunity;
        wave.strengthTicks = skill.strengthTicks;
        wave.damage = damage;
        wave.origin(p.posX, ground, p.posZ);
        // 不将判定波放入实体列表，避免生成拦截、实体清理与渲染剔除中断被动技能。
        WAVES.computeIfAbsent(w,key -> new java.util.ArrayList<>()).add(wave);
        WeaponBurstMessage.mantle(w,wave.x0,wave.y0,wave.z0,wave.radius,wave.travel);
        w.playSoundEffect(p.posX, ground, p.posZ, "dig.stone", 0.72F, 0.58F);
        w.playSoundEffect(p.posX, ground, p.posZ, "random.explode", 0.38F, 0.53F);
    }

    private static final java.util.Map<World,java.util.List<EntityMantleWave>> WAVES =
        new java.util.IdentityHashMap<>();

    public static void register() {
        Waves handler=new Waves();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(handler);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(handler);
    }

    public static final class Waves {
        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void tick(cpw.mods.fml.common.gameevent.TickEvent.WorldTickEvent e) {
            if (e.world.isRemote || e.phase!=cpw.mods.fml.common.gameevent.TickEvent.Phase.END) return;
            ComponentMantleCollapse.tickWaves(e.world);
            java.util.List<EntityMantleWave> list=WAVES.get(e.world);
            if (list==null) return;
            for (int i=list.size()-1;i>=0;i--) {
                EntityMantleWave wave=list.get(i);
                if (!wave.owner.isEntityAlive() || wave.owner.worldObj!=e.world ||
                    !e.world.playerEntities.contains(wave.owner)) {
                    list.remove(i);
                    continue;
                }
                wave.ticksExisted++;
                wave.sweep();
                if (wave.ticksExisted>=wave.travel) list.remove(i);
            }
            if (list.isEmpty()) WAVES.remove(e.world);
        }

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void unload(net.minecraftforge.event.world.WorldEvent.Unload e) {
            if (!e.world.isRemote) WAVES.remove(e.world);
        }
    }

    public static EntityMantleWave visual(World w,WeaponBurstMessage m) {
        EntityMantleWave wave=new EntityMantleWave(w);
        wave.radius=(int)m.data[0];
        wave.travel=(int)m.data[1];
        wave.origin(m.x,m.y,m.z);
        return wave;
    }
    public static boolean enemy(EntityPlayer owner, EntityLivingBase e) {
        if (!e.isEntityAlive() || !CombatTargeting.canDamage(owner, e, false)) return false;
        if (e instanceof EntityPlayer) return true;
        if (e instanceof EntityVillager || owner.isOnSameTeam(e)) return false;
        if (e instanceof EntityTameable && ((EntityTameable) e).getOwner() == owner) return false;
        return e instanceof IMob || (e instanceof EntityLiving && ((EntityLiving) e).getAttackTarget() == owner)
            || (e instanceof EntityCreature && ((EntityCreature) e).getEntityToAttack() == owner)
            || NpcFaction.hostile(e, owner);
    }

    /** CustomNPC+ 的敌对关系按玩家声望计算，未锁定目标的 NPC 也可能是敌人。 */
    private static final class NpcFaction {
        private static final Field FACTION;
        private static final Method AGGRESSIVE;

        static {
            // 只解析一次可选模组的接口，声望则在波前到达时按当前玩家查询。
            Field faction = null;
            Method aggressive = null;
            try {
                Class<?> npc = Class.forName("noppes.npcs.entity.EntityNPCInterface", false,
                    EntityMantleWave.class.getClassLoader());
                faction = npc.getField("faction");
                aggressive = faction.getType().getMethod("isAggressiveToPlayer", EntityPlayer.class);
            } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
                // 没有安装或接口不兼容时，保留原有的怪物和攻击目标判定。
            }
            FACTION = faction;
            AGGRESSIVE = aggressive;
        }

        static boolean hostile(EntityLivingBase target, EntityPlayer player) {
            if (AGGRESSIVE == null || !FACTION.getDeclaringClass().isInstance(target)) return false;
            try {
                Object faction = FACTION.get(target);
                return faction != null && Boolean.TRUE.equals(AGGRESSIVE.invoke(faction, player));
            } catch (ReflectiveOperationException | LinkageError ignored) {
                return false;
            }
        }
    }

    // Vanilla compares the next hit against lastDamage while the target is protected.
    // A separate wave must not overwrite that threshold for an existing hit.
    private static final Field PREVIOUS_HIT = findPreviousHit();
    private static Field findPreviousHit() {
        for (String name : new String[]{"lastDamage", "field_110153_bc"}) {
            try {
                Field field=EntityLivingBase.class.getDeclaredField(name);
                if (field.getType()!=Float.TYPE) continue;
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException | SecurityException ignored) {}
        }
        return null;
    }

    private static boolean waveHit(EntityLivingBase e,DamageSource source,float damage) {
        float before=Float.NaN;
        if (PREVIOUS_HIT!=null && e.hurtResistantTime>e.maxHurtResistantTime/2) {
            try { before=PREVIOUS_HIT.getFloat(e); } catch (IllegalAccessException ignored) {}
        }
        try {
            return RPGDamageSources.dealDamageWithoutInvulnerability(e,source,damage);
        } finally {
            if (Float.isFinite(before)) {
                try { PREVIOUS_HIT.setFloat(e,before); } catch (IllegalAccessException ignored) {}
            }
        }
    }

    private void sweep() {
        if (SplashRecursionGuard.isProcessingSplash()) return;
        double outer = radius * Math.min(1, ticksExisted / (double) travel);
        double inner = Math.max(0, outer - radius / (double) travel - 0.16);
        double bound = outer + 0.05;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x0 - bound, y0 - radius - 1, z0 - bound,
            x0 + bound, y0 + radius + 3, z0 + bound);
        DamageSource source = null;
        boolean sounded = false;
        WeaponBurstMessage pillars = null;
        for (Object obj : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            EntityLivingBase e = (EntityLivingBase) obj;
            double dx = e.posX - x0, dz = e.posZ - z0, d2 = dx * dx + dz * dz;
            if (d2 > outer * outer + 1.0e-6 || d2 < inner * inner || hit.contains(e.getUniqueID()) || !enemy(owner, e)) continue;
            double ground = terrain.height(dx, dz);
            double feet = e.boundingBox.minY;
            if (!Double.isFinite(ground) || feet < ground - 0.35 || feet > ground + 1.5) continue;
            hit.add(e.getUniqueID());
            if (source == null) source = new EntityDamageSourceIndirect("mantle_wave", this, owner);
            double vx = e.motionX, vy = e.motionY, vz = e.motionZ;
            boolean landed;
            SplashRecursionGuard.setProcessingSplash(true);
            try {
                landed = waveHit(e,source,damage);
            } finally {
                SplashRecursionGuard.setProcessingSplash(false);
            }
            if (!landed || e.isDead || e.worldObj != worldObj) continue;
            // 抵消原版受击的随机击退，免疫时也不能被这道波额外抬起。
            e.motionX = vx; e.motionY = vy; e.motionZ = vz;
            e.velocityChanged = true;
            float rise = launch(e, ground);
            if (rise <= 0) continue;
            if (pillars == null) pillars = WeaponBurstMessage.pillars(x0, y0, z0);
            if (pillars.pillar(e.posX, ground, e.posZ, rise)) {
                pillars.send(worldObj);
                pillars = null;
            }
            if (!sounded) {
                worldObj.playSoundEffect(e.posX, ground, e.posZ, "dig.stone", 0.85F, 0.78F);
                sounded = true;
            }
        }
        if (pillars != null) pillars.send(worldObj);
    }

    private float launch(EntityLivingBase target, double ground) {
        NBTTagCompound data = target.getEntityData();
        long now = worldObj.getTotalWorldTime(), left = data.getLong(BLOCK) - now;
        if (left > 0 && left <= immunity) return 0;
        // 低顶时只升至可用高度。完全无净空则不消耗次数，也不给力量。
        AxisAlignedBB body = target.boundingBox;
        double room = 3;
        AxisAlignedBB above = AxisAlignedBB.getBoundingBox(body.minX, body.maxY, body.minZ,
            body.maxX, body.maxY + 3, body.maxZ);
        for (Object v : worldObj.func_147461_a(above))
            room = Math.min(room, ((AxisAlignedBB) v).minY - body.maxY);
        if (room < 0.05) return 0;
        // 按原版竖直运动 v(n+1) = (v(n) - 0.08) * 0.98，八刻上升约三格。
        target.motionY = 0.684757;
        target.fallDistance = 0;
        target.onGround = false;
        target.velocityChanged = true;
        long first = now - data.getLong(PREV), last = now - data.getLong(LAST);
        if (data.hasKey(PREV) && first >= 0 && first <= window && last >= 0 && last <= first) {
            data.setLong(BLOCK, now + immunity);
            data.removeTag(PREV);
            data.removeTag(LAST);
        } else {
            if (data.hasKey(LAST) && last >= 0 && last <= window) data.setLong(PREV, data.getLong(LAST));
            else data.removeTag(PREV);
            data.setLong(LAST, now);
        }
        ComponentMantleCollapse.reward(owner, strengthTicks);
        return (float) (room + Math.max(0, body.minY - ground));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted > (pillar ? PILLAR_TICKS : travel + 5) || ticksExisted > 325
            || (!worldObj.isRemote && (owner == null || !owner.isEntityAlive() || owner.worldObj != worldObj
                || !worldObj.playerEntities.contains(owner)))) {
            setDead();
            return;
        }
        if (!worldObj.isRemote && !pillar && ticksExisted <= travel) sweep();
    }

    @Override
    public void writeSpawnData(ByteBuf out) {
        out.writeBoolean(pillar).writeInt(ticksExisted).writeDouble(x0).writeDouble(y0).writeDouble(z0)
            .writeInt(radius).writeInt(travel).writeFloat(rise);
    }

    @Override
    public void readSpawnData(ByteBuf in) {
        pillar = in.readBoolean(); ticksExisted = in.readInt();
        double x = in.readDouble(), y = in.readDouble(), z = in.readDouble();
        radius = Math.min(16, Math.max(1, in.readInt()));
        travel = Math.min(320, Math.max(1, in.readInt()));
        rise = in.readFloat();
        origin(x, y, z);
    }

    @Override
    protected void entityInit() {}
    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) { return false; }
    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) { setDead(); }
    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
