package com.greyhat.dark_grey.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.util.SplashRecursionGuard;

/** 一次坠击仅生成一个短命场地。中心冲击与整片尖刺各自最多命中同一目标一次。 */
public final class EntityPenanceThorns extends Entity {

    private final Set<UUID> struck = new HashSet<>();
    private EntityPlayer owner;
    private float damage;
    private boolean impacted;

    public EntityPenanceThorns(World world) {
        super(world);
        setSize(0.25F, 0.25F);
        noClip = true;
        ignoreFrustumCheck = true;
    }

    public EntityPenanceThorns(World world, EntityPlayer owner, double x, double y, double z, float radius,
        float damage, int ticks) {
        this(world);
        this.owner = owner;
        this.damage = damage;
        dataWatcher.updateObject(16, Float.valueOf(radius));
        dataWatcher.updateObject(17, Integer.valueOf(ticks));
        setPosition(x, y, z);
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(16, Float.valueOf(5.0F));
        dataWatcher.addObject(17, Integer.valueOf(20));
    }

    public float radius() {
        return dataWatcher.getWatchableObjectFloat(16);
    }

    public int lifetime() {
        return dataWatcher.getWatchableObjectInt(17);
    }

    private boolean active() {
        return !isDead && owner != null && owner.isEntityAlive() && owner.worldObj == worldObj
            && worldObj.playerEntities.contains(owner);
    }

    public void impact(float radius, float amount) {
        if (worldObj.isRemote || impacted || !active()) return;
        impacted = true;
        hit(radius, amount, true);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            if (ticksExisted >= 1 && ticksExisted <= Math.min(3, lifetime())) burst(ticksExisted);
            return;
        }
        if (!active() || ticksExisted > lifetime()) {
            setDead();
            return;
        }
        hit(radius(), damage, false);
        if (ticksExisted >= lifetime()) setDead();
    }

    /** 三圈随金刺依次破土，只在每圈初次出现时发出半圈交错的薄雾和少许金屑。 */
    private void burst(int ring) {
        int count = ring * 8;
        double radius = radius() * (ring - 0.38) / 3.0;
        for (int i = 0; i < count; i += 2) {
            double angle = Math.PI * 2 * (i + ring * 0.31) / count;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double x = posX + dx * radius, z = posZ + dz * radius;
            DarkGrey.proxy.spawnPenanceParticle(worldObj, x, posY + 0.13, z, dx * 0.054, 0.034, dz * 0.054, false);
            if (i % 4 == 0) {
                DarkGrey.proxy.spawnPenanceParticle(worldObj, x, posY + 0.23, z, dx * 0.032,
                    0.14 + rand.nextDouble() * 0.07, dz * 0.032, true);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void hit(float radius, float amount, boolean slam) {
        if (amount <= 0 || SplashRecursionGuard.isProcessingSplash()) return;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(posX - radius, posY - 0.5, posZ - radius,
            posX + radius, posY + 2.4, posZ + radius);
        List<EntityLivingBase> nearby = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        DamageSource source = new EntityDamageSourceIndirect("player", this, owner);
        for (EntityLivingBase target : nearby) {
            if (!active()) return;
            if (!target.isEntityAlive() || !CombatTargeting.canDamage(owner, target, false)) continue;
            UUID id = target.getUniqueID();
            if (!slam && struck.contains(id)) continue;
            AxisAlignedBB b = target.boundingBox;
            double dx = Math.max(0, Math.max(b.minX - posX, posX - b.maxX));
            double dz = Math.max(0, Math.max(b.minZ - posZ, posZ - b.maxZ));
            if (dx * dx + dz * dz > radius * radius) continue;
            // 避免隔着实墙触发；判定取目标躯干而不是眼睛。
            Vec3 start = Vec3.createVectorHelper(posX, posY + 0.6, posZ);
            Vec3 end = Vec3.createVectorHelper(target.posX, Math.min(posY + 1.8, (b.minY + b.maxY) * 0.5),
                target.posZ);
            if (worldObj.func_147447_a(start, end, false, true, false) != null) continue;
            if (!slam) struck.add(id);
            SplashRecursionGuard.setProcessingSplash(true);
            try {
                // 两段独立进入正常伤害事件，保留护甲、保护插件及原有受伤无敌帧。
                RPGDamageSources.dealIndependentProjectileDamage(target, source, amount);
            } finally {
                SplashRecursionGuard.setProcessingSplash(false);
            }
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        // 短时技能不能在区块重载后再次结算。
        setDead();
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
