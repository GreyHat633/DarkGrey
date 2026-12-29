package com.greyhat.dark_grey.entity;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.combat.KingdomCombat;
import com.greyhat.dark_grey.component.ComponentAshKingdom;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** The tracked origin stays fixed. The crest advances along a normalized view vector. */
public final class EntityKingdomArc extends Entity implements IEntityAdditionalSpawnData {

    public static final int TRAIL_TICKS = 16;
    public static final int FADE_TICKS = 8;
    // 坍缩主刃按原时长淡出，保留原点供客户端渲染最后一簇星尘。
    public static final int DUST_TICKS = 30;
    public static final int FLASH_TICKS = 6;
    public static final int LANES = 24;
    public boolean trail, impact, charged;
    public double fx, fy, fz, span, depth, range, speed;
    private EntityPlayer owner;
    private ComponentAshKingdom skill;
    private float damage;
    private boolean rewarded;
    private final Set<Integer> hits = new HashSet<>();

    public EntityKingdomArc(World world) {
        super(world);
        setSize(0.2F, 0.2F);
        noClip = true;
        ignoreFrustumCheck = true;
        renderDistanceWeight = 6;
    }

    public static EntityKingdomArc wave(EntityPlayer player, ComponentAshKingdom skill, float amount) {
        return wave(player, skill, amount, false);
    }

    public static EntityKingdomArc wave(EntityPlayer player, ComponentAshKingdom skill, float amount, boolean charged) {
        EntityKingdomArc arc = new EntityKingdomArc(player.worldObj);
        arc.charged = charged;
        Vec3 dir = player.getLookVec().normalize();
        arc.fx = dir.xCoord;
        arc.fy = dir.yCoord;
        arc.fz = dir.zCoord;
        arc.span = charged ? skill.chargedLength : skill.waveLength;
        arc.depth = charged ? skill.chargedWidth : skill.waveWidth;
        arc.range = charged ? skill.chargedRange : skill.waveRange;
        arc.speed = charged ? skill.waveSpeed * 0.5 : skill.waveSpeed;
        arc.owner = player;
        arc.skill = skill;
        arc.damage = charged ? amount * skill.chargedMultiplier : amount;
        arc.setPosition(player.posX, player.boundingBox.minY + player.height * 0.64, player.posZ);
        return arc;
    }

    public static EntityKingdomArc trail(EntityPlayer p, Vec3 from, double dx, double dz, double distance) {
        EntityKingdomArc arc = new EntityKingdomArc(p.worldObj);
        arc.trail = true;
        arc.fx = dx;
        arc.fz = dz;
        arc.range = distance;
        arc.setPosition(from.xCoord, from.yCoord, from.zCoord);
        return arc;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(16, Float.valueOf(-1F));
    }

    public boolean isWave() { return !trail && !impact; }

    public double reach() {
        float stop = dataWatcher.getWatchableObjectFloat(16);
        return stop >= 0 ? Math.min(range, stop) : range;
    }

    public double fadeProgress(double age) {
        if (speed <= 0) return 0;
        return Math.max(0, Math.min(1, (age - reach() / speed) / FADE_TICKS));
    }

    private void stopAt(double distance) {
        if (dataWatcher.getWatchableObjectFloat(16) < 0) {
            dataWatcher.updateObject(16, Float.valueOf((float) Math.max(0, distance)));
        }
    }

    public void dissolve() {
        if (isWave()) stopAt(Math.min(range, ticksExisted * speed));
    }

    @Override
    public void writeSpawnData(ByteBuf out) {
        out.writeBoolean(trail).writeBoolean(impact).writeBoolean(charged).writeFloat((float) fx).writeFloat((float) fy).writeFloat((float) fz);
        out.writeFloat((float) span).writeFloat((float) depth).writeFloat((float) range).writeFloat((float) speed);
        out.writeInt(ticksExisted);
    }

    @Override
    public void readSpawnData(ByteBuf in) {
        trail = in.readBoolean();
        impact = in.readBoolean();
        charged = in.readBoolean();
        fx = in.readFloat();
        fy = in.readFloat();
        fz = in.readFloat();
        span = in.readFloat();
        depth = in.readFloat();
        range = in.readFloat();
        speed = in.readFloat();
        ticksExisted = in.readInt();
    }

    // The same swing can hit in melee, then cross several targets. It earns only one stack.
    public void rewardHit(EntityLivingBase victim) {
        if (!rewarded && owner != null && owner.worldObj == worldObj && !worldObj.isRemote) {
            rewarded = true;
            KingdomCombat.grantResistance(owner, skill);
            double offset = Math.min(0.6, victim.width * 0.5 + 0.08);
            double x = victim.posX - fx * offset, y = victim.boundingBox.minY + victim.height * 0.58;
            double z = victim.posZ - fz * offset;
            WeaponBurstMessage.hit(worldObj, x, y, z, fx, fy, fz, charged);
            worldObj.playSoundEffect(x, y, z, "mob.irongolem.hit", 0.56F, 1.32F);
            worldObj.playSoundEffect(x, y, z, "random.anvil_land", 0.17F, 1.92F);
        }
    }

    /** Offset from the tip at a lateral fraction in [-1, 1]. Used by both client and server. */
    public double setback(double u) {
        return depth * u * u;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (trail || impact) {
            if (ticksExisted >= (impact ? FLASH_TICKS : TRAIL_TICKS)) setDead();
            return;
        }
        int linger = charged ? DUST_TICKS : FADE_TICKS;
        if (speed <= 0 || ticksExisted > Math.ceil(reach() / speed) + linger + 1) {
            setDead();
            return;
        }
        if (worldObj.isRemote) return;
        if (owner == null || !owner.isEntityAlive() || owner.worldObj != worldObj) {
            setDead();
            return;
        }
        // 消散期间只渲染，不再运行碰撞和伤害。
        if (dataWatcher.getWatchableObjectFloat(16) >= 0) return;
        double previous = Math.max(0, ticksExisted - 1) * speed;
        double next = Math.min(range, previous + speed);
        if (previous >= range) return;
        Vec3 start = point(previous, 0, 0);
        Vec3 end = point(next, 0, 0);
        AxisAlignedBB sweep = AxisAlignedBB.getBoundingBox(start.xCoord, start.yCoord, start.zCoord,
            start.xCoord, start.yCoord, start.zCoord).addCoord(end.xCoord - start.xCoord,
            end.yCoord - start.yCoord, end.zCoord - start.zCoord);
        if (!KingdomCombat.loaded(worldObj, sweep)) {
            stopAt(previous);
            return;
        }
        MovingObjectPosition wall = worldObj.func_147447_a(point(previous, 0, 0), end, false, true, false);
        if (wall != null) next = Math.min(next, previous + start.distanceTo(wall.hitVec));
        double radius = span * 0.5 + 0.5;
        AxisAlignedBB area = sweep.addCoord(-fx * depth, -fy * depth, -fz * depth).expand(radius, 0.5, radius);
        for (Object obj : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (isDead || dataWatcher.getWatchableObjectFloat(16) >= 0) break;
            EntityLivingBase mob = (EntityLivingBase) obj;
            if (!mob.isEntityAlive() || hits.contains(mob.getEntityId())
                || !CombatTargeting.canDamage(owner, mob, false) || !crosses(mob, previous, next)) continue;
            hits.add(mob.getEntityId());
            if (RPGDamageSources.dealIndependentProjectileDamage(mob,
                RPGDamageSources.causeArrowDamage(this, owner), damage)) rewardHit(mob);
        }
        if (wall != null || next >= range) stopAt(next);
    }

    private Vec3 point(double along, double offsetX, double offsetZ) {
        return Vec3.createVectorHelper(posX + along * fx + offsetX, posY + along * fy, posZ + along * fz + offsetZ);
    }

    private boolean crosses(EntityLivingBase mob, double previous, double next) {
        double horizontal = Math.sqrt(fx * fx + fz * fz);
        double sideX = horizontal > 1.0E-8 ? fz / horizontal : 1;
        double sideZ = horizontal > 1.0E-8 ? -fx / horizontal : 0;
        // 巨型弧使用更密的横向采样，避免目标穿过相邻判定线之间的空隙。
        int lanes = charged ? Math.max(LANES, (int) Math.ceil(span * 5)) : LANES;
        if ((lanes & 1) != 0) lanes++;
        double step = span / lanes;
        AxisAlignedBB body = mob.boundingBox.expand(step * 0.55, 0.23, step * 0.55);
        // 把目标碰撞箱投影至弧刃横轴，仅测试可能相交的采样线。两侧各留一条避免浮点误差。
        double lateral = ((body.minX + body.maxX) * 0.5 - posX) * sideX
            + ((body.minZ + body.maxZ) * 0.5 - posZ) * sideZ;
        double half = ((body.maxX - body.minX) * Math.abs(sideX)
            + (body.maxZ - body.minZ) * Math.abs(sideZ)) * 0.5;
        int first = Math.max(0, (int) Math.floor((lateral - half) / step + lanes * 0.5));
        int last = Math.min(lanes, (int) Math.ceil((lateral + half) / step + lanes * 0.5));
        for (int i = first; i <= last; i++) {
            double u = 2.0 * i / lanes - 1;
            double lag = setback(u);
            if (next < lag) continue;
            double x = u * span * 0.5 * sideX, z = u * span * 0.5 * sideZ;
            Vec3 a = point(Math.max(0, previous - lag), x, z);
            Vec3 b = point(next - lag, x, z);
            if (!body.isVecInside(a) && !body.isVecInside(b) && body.calculateIntercept(a, b) == null) continue;
            Vec3 center = Vec3.createVectorHelper(mob.posX, mob.boundingBox.minY + mob.height * 0.5, mob.posZ);
            return worldObj.func_147447_a(point(0, 0, 0), center, false, true, false) == null;
        }
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) { return false; }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) { setDead(); }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
