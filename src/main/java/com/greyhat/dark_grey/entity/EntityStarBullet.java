package com.greyhat.dark_grey.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import com.greyhat.dark_grey.combat.SupernovaOrbit;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;

public class EntityStarBullet extends EntityThrowable {

    private float customDamage;
    private boolean isHeavyStrike;
    private EntityLivingBase homingTarget;
    private static final double SEARCH_RADIUS = 12;
    private static final int SEARCH_INTERVAL = 5;
    private int nextSearch;
    private boolean redirected;

    public EntityStarBullet(World world) {
        super(world);
        this.customDamage = 1.0f;
        this.isHeavyStrike = false;
    }

    public EntityStarBullet(World world, EntityLivingBase shooter, EntityLivingBase target, float damage,
        boolean isHeavyStrike) {
        super(world, shooter);
        this.homingTarget = target;
        this.dataWatcher.updateObject(21, Integer.valueOf(target.getEntityId()));
        this.customDamage = damage;
        this.isHeavyStrike = isHeavyStrike;
        this.dataWatcher.updateObject(20, Byte.valueOf((byte) (isHeavyStrike ? 1 : 0)));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(20, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(21, Integer.valueOf(-1));
        this.dataWatcher.addObject(22, Byte.valueOf((byte) 0));
    }

    public int palette() {
        return dataWatcher.getWatchableObjectByte(20) != 0 ? 2 : dataWatcher.getWatchableObjectByte(22);
    }

    public void launchFromOrbit(EntityLivingBase shooter, int side) {
        dataWatcher.updateObject(22, Byte.valueOf((byte)side));
        double a = SupernovaOrbit.angle(worldObj.getTotalWorldTime(), shooter.getEntityId(), 0) + side*Math.PI;
        double r = SupernovaOrbit.radius(a);
        double y = shooter.boundingBox.minY + (shooter.isSneaking() ? 1.40 : 1.73);
        Vec3 eye = Vec3.createVectorHelper(shooter.posX, shooter.posY+shooter.getEyeHeight(), shooter.posZ);
        Vec3 origin = Vec3.createVectorHelper(shooter.posX+r*Math.cos(a), y+SupernovaOrbit.lift(a),
            shooter.posZ+r*Math.sin(a));
        // An orbit outside a wall must not let the shot spawn on the other side.
        if (worldObj.func_147447_a(eye, origin, false, true, false) != null) {
            origin = Vec3.createVectorHelper(shooter.posX, shooter.posY+shooter.getEyeHeight(), shooter.posZ);
        }
        setPosition(origin.xCoord,origin.yCoord,origin.zCoord);
        steer(true);
    }

    private void steer(boolean launch) {
        EntityLivingBase e = homingTarget;
        double x = e.posX-posX, y = e.boundingBox.minY+e.height*.5-posY, z = e.posZ-posZ;
        double distance = Math.sqrt(x*x+y*y+z*z);
        x += SupernovaOrbit.lead(e.posX-e.lastTickPosX, distance);
        y += SupernovaOrbit.lead(e.posY-e.lastTickPosY, distance);
        z += SupernovaOrbit.lead(e.posZ-e.lastTickPosZ, distance);
        double length = Math.sqrt(x*x+y*y+z*z);
        if (length < 1e-6) {
            motionX = motionZ = 0;
            motionY = .01;
            return;
        }
        // Turn softly at range. Stop blending close up so fast strafing cannot trap a star in a circle.
        double blend = launch || distance < 3.6 ? 1 : .54;
        double speed = SupernovaOrbit.SPEED;
        double vx = motionX*(1-blend) + x/length*speed*blend;
        double vy = motionY*(1-blend) + y/length*speed*blend;
        double vz = motionZ*(1-blend) + z/length*speed*blend;
        double scale = speed / Math.max(.0001, Math.sqrt(vx*vx+vy*vy+vz*vz));
        motionX = vx*scale;
        motionY = vy*scale;
        motionZ = vz*scale;
    }

    // 转火沿用地震波的敌我和 NPC 阵营规则。只对更近的候选做视线检测。
    private EntityLivingBase findEnemy(EntityPlayer owner) {
        EntityLivingBase best = null;
        double limit = SEARCH_RADIUS * SEARCH_RADIUS;
        for (Object obj : worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
            boundingBox.expand(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            EntityLivingBase candidate = (EntityLivingBase) obj;
            double dx = candidate.posX - posX, dz = candidate.posZ - posZ;
            double cy = candidate.boundingBox.minY + candidate.height * .5;
            double dy = cy - posY;
            double d2 = dx*dx + dy*dy + dz*dz;
            if (d2 > limit || !candidate.canBeCollidedWith() || !EntityMantleWave.enemy(owner, candidate)) continue;
            if (worldObj.func_147447_a(Vec3.createVectorHelper(posX, posY, posZ),
                Vec3.createVectorHelper(candidate.posX, cy, candidate.posZ), false, true, false) != null) continue;
            limit = d2;
            best = candidate;
        }
        return best;
    }

    private void track(EntityPlayer owner) {
        if (homingTarget != null && homingTarget.worldObj == worldObj && homingTarget.isEntityAlive()
            && (redirected ? EntityMantleWave.enemy(owner, homingTarget)
                : CombatTargeting.canDamage(owner, homingTarget, false))) return;
        // 原目标失效当帧立刻转火，之后每 5 tick 搜索一次，不延长整枚星弹的寿命。
        if (homingTarget == null && ticksExisted < nextSearch) return;
        redirected = true;
        nextSearch = ticksExisted + SEARCH_INTERVAL;
        homingTarget = findEnemy(owner);
        dataWatcher.updateObject(21, Integer.valueOf(homingTarget == null ? -1 : homingTarget.getEntityId()));
    }

    @Override
    public void onUpdate() {
        if (ticksExisted >= SupernovaOrbit.LIFETIME) {
            setDead();
            return;
        }
        if (worldObj.isRemote) {
            // 每次切换目标都读取原有的同步槽。客户端不自行搜敌。
            int id = dataWatcher.getWatchableObjectInt(21);
            if (id < 0) homingTarget = null;
            else if (homingTarget == null || homingTarget.getEntityId() != id) {
                Entity target = worldObj.getEntityByID(id);
                homingTarget = target instanceof EntityLivingBase ? (EntityLivingBase) target : null;
            }
        } else {
            EntityLivingBase owner = getThrower();
            if (!(owner instanceof EntityPlayer) || !owner.isEntityAlive() || owner.worldObj != worldObj) {
                setDead();
                return;
            }
            track((EntityPlayer) owner);
        }
        if (homingTarget != null && homingTarget.isEntityAlive() && homingTarget.worldObj == worldObj) {
            steer(ticksExisted == 0);
        } else {
            // 暂时没有目标时抵消原版投掷物的空气阻力，沿最后的方向直飞。
            double speed = Math.sqrt(motionX*motionX + motionY*motionY + motionZ*motionZ);
            if (speed > .00001) {
                double scale = SupernovaOrbit.SPEED / speed;
                motionX *= scale;
                motionY *= scale;
                motionZ *= scale;
            }
        }
        super.onUpdate();
    }

    @Override
    protected float getGravityVelocity() {
        return 0.0F; // No gravity for stars
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) {
        if (!this.worldObj.isRemote) {
            if (mop.entityHit != null) {
                EntityLivingBase shooter = this.getThrower();
                if (mop.entityHit == shooter || !mop.entityHit.isEntityAlive()) return;
                if (redirected && mop.entityHit instanceof EntityLivingBase && (!(shooter instanceof EntityPlayer)
                    || !EntityMantleWave.enemy((EntityPlayer) shooter, (EntityLivingBase) mop.entityHit))) return;
                if (mop.entityHit instanceof EntityLivingBase && shooter != null
                    && CombatTargeting.canDamage(shooter, (EntityLivingBase) mop.entityHit, false)) {
                    EntityLivingBase target = (EntityLivingBase) mop.entityHit;
                    DamageSource source = RPGDamageSources.causeArrowDamage(this, shooter);
                    double originalMotionX = target.motionX;
                    double originalMotionY = target.motionY;
                    double originalMotionZ = target.motionZ;
                    boolean originalIsAirBorne = target.isAirBorne;
                    boolean originalVelocityChanged = target.velocityChanged;
                    try {
                        RPGDamageSources.dealDamageWithoutInvulnerability(target, source, this.customDamage);
                    } finally {
                        target.motionX = originalMotionX;
                        target.motionY = originalMotionY;
                        target.motionZ = originalMotionZ;
                        target.isAirBorne = originalIsAirBorne;
                        target.velocityChanged = originalVelocityChanged;
                    }
                }
            }

            // Explosion particles
            if (this.isHeavyStrike) {
                this.worldObj.setEntityState(this, (byte) 18);
            } else {
                this.worldObj.setEntityState(this, (byte) 17);
            }
            this.setDead();
        }
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 17) {
            for (int i = 0; i < 8; ++i) {
                this.worldObj.spawnParticle(
                    "fireworksSpark",
                    this.posX,
                    this.posY,
                    this.posZ,
                    this.rand.nextGaussian() * 0.1,
                    this.rand.nextGaussian() * 0.1,
                    this.rand.nextGaussian() * 0.1);
            }
            return;
        } else if (state == 18) {
            this.worldObj.spawnParticle("hugeexplosion", this.posX, this.posY, this.posZ, 1.0, 1.0, 1.0);
            for (int i = 0; i < 15; ++i) {
                this.worldObj.spawnParticle(
                    "flame",
                    this.posX + (this.rand.nextDouble() - 0.5) * 2.0,
                    this.posY + (this.rand.nextDouble() - 0.5) * 2.0,
                    this.posZ + (this.rand.nextDouble() - 0.5) * 2.0,
                    this.rand.nextGaussian() * 0.2,
                    this.rand.nextGaussian() * 0.2,
                    this.rand.nextGaussian() * 0.2);
            }
            return;
        }
        super.handleHealthUpdate(state);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setFloat("CustomDamage", this.customDamage);
        nbt.setBoolean("IsHeavyStrike", this.isHeavyStrike);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.customDamage = nbt.getFloat("CustomDamage");
        this.isHeavyStrike = nbt.getBoolean("IsHeavyStrike");
        this.dataWatcher.updateObject(20, Byte.valueOf((byte) (this.isHeavyStrike ? 1 : 0)));
        if (!this.worldObj.isRemote) {
            // The fixed homing target cannot be reconstructed safely after a chunk reload.
            this.setDead();
        }
    }
}
