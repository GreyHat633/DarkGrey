package com.greyhat.dark_grey.entity;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentHeliumFlash;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** 同一次挥镰共享计时，每条粉尘的每段爆炸独立判定。红日火球单独碰撞。 */
public final class EntityHeliumFlash extends Entity implements IEntityAdditionalSpawnData {
    public static final int FADE = 12;
    private static final int IMPACT = 20;
    private final Set<Integer> hitThisBlast = new HashSet<>();
    private EntityPlayer owner;
    public boolean solar, enhanced, scorch;
    public int delay, step, length, lanes;
    public final double[] dx = new double[3], dy = new double[3], dz = new double[3], reach = new double[3];
    public double ox, oy, oz;
    public float diameter, speed, radius;
    private float damage;

    public EntityHeliumFlash(World world) {
        super(world);
        noClip = true;
        ignoreFrustumCheck = true;
        renderDistanceWeight = 12;
        setSize(0.25F, 0.25F);
    }

    private EntityHeliumFlash(EntityPlayer player, ComponentHeliumFlash skill, boolean ball, boolean boost) {
        this(player.worldObj);
        owner = player;
        solar = ball;
        enhanced = boost;
        delay = skill.delayTicks;
        step = skill.stepTicks;
        length = skill.dustLength;
        diameter = skill.sunDiameter;
        speed = skill.sunSpeed;
        radius = ball ? skill.sunRadius : skill.dustRadius;
        ox = player.posX;
        oy = player.posY + player.getEyeHeight();
        oz = player.posZ;
        lanes = boost ? 3 : 1;
        Vec3 look = player.getLookVec();
        double yaw = Math.toRadians(player.rotationYaw);
        double horizontal = Math.hypot(look.xCoord, look.zCoord);
        double rx = horizontal > 1.0E-5 ? look.zCoord / horizontal : Math.cos(yaw);
        double rz = horizontal > 1.0E-5 ? -look.xCoord / horizontal : Math.sin(yaw);
        for (int i = 0; i < lanes; i++) {
            double a = Math.toRadians(skill.spreadDegrees * (i == 0 ? 0 : i == 1 ? -1 : 1));
            dx[i] = look.xCoord * Math.cos(a) + rx * Math.sin(a);
            dy[i] = look.yCoord * Math.cos(a);
            dz[i] = look.zCoord * Math.cos(a) + rz * Math.sin(a);
            reach[i] = ball ? skill.sunRange : length;
            if (!ball) {
                MovingObjectPosition wall = trace(i, 0, length);
                if (wall != null) reach[i] = Math.max(0, distance(wall.hitVec) - 0.04);
            }
        }
        if (ball) setSize(diameter, diameter);
        place(0);
    }

    public static EntityHeliumFlash dust(EntityPlayer player, ComponentHeliumFlash skill, float damage,
        boolean boost, boolean linked) {
        EntityHeliumFlash effect = new EntityHeliumFlash(player, skill, false, boost);
        effect.damage = damage;
        effect.scorch = linked;
        return effect;
    }

    public static EntityHeliumFlash sun(EntityPlayer player, ComponentHeliumFlash skill) {
        EntityHeliumFlash ball = new EntityHeliumFlash(player, skill, true, false);
        ball.damage = skill.sunDamage;
        ball.scorch = true;
        return ball;
    }

    private double distance(Vec3 hit) {
        double x = hit.xCoord - ox, y = hit.yCoord - oy, z = hit.zCoord - oz;
        return Math.sqrt(x * x + y * y + z * z);
    }

    private Vec3 point(int lane, double d) {
        return Vec3.createVectorHelper(ox + dx[lane] * d, oy + dy[lane] * d, oz + dz[lane] * d);
    }

    private MovingObjectPosition trace(int lane, double from, double to) {
        return worldObj.func_147447_a(point(lane, from), point(lane, to), false, true, false);
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(IMPACT, -1F);
    }

    public float impactDistance() { return dataWatcher.getWatchableObjectFloat(IMPACT); }
    public int nodes(int lane) { return (int) Math.ceil(reach[lane]); }

    private void place(double d) {
        setPosition(ox + dx[0] * d, oy + dy[0] * d - (solar ? diameter * 0.5 : 0), oz + dz[0] * d);
    }

    private static double closest(double v, double low, double high) {
        return Math.max(low, Math.min(v, high));
    }

    private boolean touches(EntityLivingBase target, Vec3 center, double r) {
        AxisAlignedBB b = target.boundingBox;
        double x = closest(center.xCoord, b.minX, b.maxX);
        double y = closest(center.yCoord, b.minY, b.maxY);
        double z = closest(center.zCoord, b.minZ, b.maxZ);
        double a = x - center.xCoord, h = y - center.yCoord, c = z - center.zCoord;
        if (a * a + h * h + c * c > r * r) return false;
        return worldObj.func_147447_a(Vec3.createVectorHelper(center.xCoord, center.yCoord, center.zCoord),
            Vec3.createVectorHelper(x, y, z), false, true, false) == null;
    }

    private boolean valid(EntityLivingBase target) {
        return target != owner && target.isEntityAlive() && CombatTargeting.canDamage(owner, target, false);
    }

    private java.util.List<?> candidates(Vec3 a, Vec3 b, Vec3 c) {
        double r = radius + 0.001;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            Math.min(a.xCoord, Math.min(b.xCoord, c.xCoord)) - r,
            Math.min(a.yCoord, Math.min(b.yCoord, c.yCoord)) - r,
            Math.min(a.zCoord, Math.min(b.zCoord, c.zCoord)) - r,
            Math.max(a.xCoord, Math.max(b.xCoord, c.xCoord)) + r,
            Math.max(a.yCoord, Math.max(b.yCoord, c.yCoord)) + r,
            Math.max(a.zCoord, Math.max(b.zCoord, c.zCoord)) + r);
        return worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
    }

    private void explode(Vec3 center, java.util.List<?> nearby) {
        if (nearby.isEmpty()) return;
        // 只在单次爆炸内去重。同一刻的另外两条粉尘也可以各自命中一次。
        hitThisBlast.clear();
        DamageSource ds = solar ? RPGDamageSources.causeRedSunFireballDamage(this, owner).setExplosion()
            : new EntityDamageSourceIndirect("helium_dust", this, owner).setExplosion();
        for (Object o : nearby) {
            EntityLivingBase target = (EntityLivingBase) o;
            if (!valid(target) || !touches(target, center, radius) || !hitThisBlast.add(target.getEntityId())) continue;
            if (RPGDamageSources.dealDamageWithoutInvulnerability(target, ds, damage) && scorch)
                MarkManager.apply(target, ScorchMarkType.ID, 1, owner);
        }
    }

    private void dustTick() {
        int elapsed = ticksExisted - delay;
        if (elapsed >= (length - 1) * step + FADE) { setDead(); return; }
        if (worldObj.isRemote || elapsed < 0 || elapsed % step != 0) return;
        int index = elapsed / step;
        // 左中右在同一刻引爆，只取一次候选集。每段独立验证球形距离、遮挡、存活与印记。
        Vec3 a = node(0, index), b = node(1, index), c = node(2, index);
        Vec3 first = a != null ? a : b != null ? b : c;
        if (first == null) return;
        java.util.List<?> nearby = candidates(first, b == null ? first : b, c == null ? first : c);
        if (a != null) explode(a, nearby);
        if (b != null) explode(b, nearby);
        if (c != null) explode(c, nearby);
        worldObj.playSoundEffect(first.xCoord, first.yCoord, first.zCoord, "random.explode",
            enhanced ? 0.43F : 0.32F, 1.58F - 0.65F * index / length);
    }

    private Vec3 node(int lane, int index) {
        return lane >= lanes || index >= nodes(lane) ? null : point(lane, Math.min(index + 1, reach[lane]));
    }

    private void sunTick() {
        float stopped = impactDistance();
        if (stopped >= 0) {
            place(stopped);
            if (ticksExisted >= Math.ceil(stopped / speed) + FADE) setDead();
            return;
        }
        double from = Math.max(0, (ticksExisted - 1) * speed);
        double end = Math.min(reach[0], ticksExisted * speed);
        if (worldObj.isRemote) { place(end); return; }
        boolean impacted = end >= reach[0];
        MovingObjectPosition wall = trace(0, from, end);
        if (wall != null) {
            end = Math.max(from, distance(wall.hitVec) - 0.04);
            impacted = true;
        }
        double r = diameter * 0.5;
        Vec3 start = point(0, from);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(start.xCoord - r, start.yCoord - r, start.zCoord - r,
            start.xCoord + r, start.yCoord + r, start.zCoord + r)
            .addCoord(dx[0] * (end - from), dy[0] * (end - from), dz[0] * (end - from));
        // 在本刻运动线段上采样，优先选择最先接触的目标，避免高速穿过小型生物。
        int samples = Math.max(1, (int) Math.ceil((end - from) / 0.18));
        java.util.List<?> nearby = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
        outer: for (int k = 0; k <= samples && !nearby.isEmpty(); k++) {
            double d = from + (end - from) * k / samples;
            Vec3 at = point(0, d);
            for (Object o : nearby) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (valid(e) && touches(e, at, r)) { end = d; impacted = true; break outer; }
            }
        }
        place(end);
        if (impacted) {
            dataWatcher.updateObject(IMPACT, (float) end);
            Vec3 center = point(0, end);
            explode(center, candidates(center, center, center));
            worldObj.playSoundEffect(posX, posY + r, posZ, "random.explode", 1.25F, 0.65F);
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted > 280 || (!worldObj.isRemote
            && (owner == null || owner.worldObj != worldObj || !owner.isEntityAlive()))) {
            setDead();
            return;
        }
        if (solar) sunTick();
        else dustTick();
    }

    @Override
    public void writeSpawnData(ByteBuf out) {
        out.writeInt(ticksExisted).writeBoolean(solar).writeBoolean(enhanced).writeBoolean(scorch);
        out.writeDouble(ox).writeDouble(oy).writeDouble(oz).writeFloat(diameter).writeFloat(speed).writeFloat(radius);
        out.writeInt(delay).writeInt(step).writeInt(length).writeFloat(impactDistance());
        for (int i = 0; i < lanes; i++) out.writeDouble(dx[i]).writeDouble(dy[i]).writeDouble(dz[i]).writeDouble(reach[i]);
        if (solar) out.writeInt(owner == null ? -1 : owner.getEntityId());
    }

    @Override
    public void readSpawnData(ByteBuf in) {
        ticksExisted = in.readInt();
        solar = in.readBoolean(); enhanced = in.readBoolean(); scorch = in.readBoolean();
        ox = in.readDouble(); oy = in.readDouble(); oz = in.readDouble();
        diameter = in.readFloat(); speed = in.readFloat(); radius = in.readFloat();
        delay = in.readInt(); step = in.readInt(); length = in.readInt();
        dataWatcher.updateObject(IMPACT, in.readFloat());
        lanes = enhanced ? 3 : 1;
        for (int i = 0; i < lanes; i++) {
            dx[i] = in.readDouble(); dy[i] = in.readDouble(); dz[i] = in.readDouble(); reach[i] = in.readDouble();
        }
        if (solar) {
            setSize(diameter, diameter);
            // 只在新火球同步到射手客户端时提示，不对旁观玩家或中途加载的旧火球提示。
            if (in.readableBytes() >= 4) {
                Entity shooter = worldObj.getEntityByID(in.readInt());
                if (worldObj.isRemote && ticksExisted <= 4 && shooter instanceof EntityPlayer) {
                    shooter.getEntityData().setLong(ComponentHeliumFlash.SUN_FLASH, shooter.ticksExisted + 14L);
                }
            }
        }
        place(solar ? impactDistance() >= 0 ? impactDistance() : Math.min(reach[0], speed * ticksExisted) : 0);
        lastTickPosX = posX; lastTickPosY = posY; lastTickPosZ = posZ;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) { return false; }
    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) { setDead(); }
    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
