package com.greyhat.dark_grey.entity;

import net.minecraft.entity.EntityLivingBase;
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

    @Override
    public void onUpdate() {
        if (worldObj.isRemote && homingTarget == null) {
            net.minecraft.entity.Entity target = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(21));
            if (target instanceof EntityLivingBase) homingTarget = (EntityLivingBase)target;
        }
        if (ticksExisted >= 100 || (!worldObj.isRemote && homingTarget == null)) {
            setDead();
            return;
        }
        if (homingTarget != null) {
            if (!homingTarget.isEntityAlive() || homingTarget.worldObj != worldObj
                || (!worldObj.isRemote && !CombatTargeting.canDamage(getThrower(), homingTarget, false))) {
                if (!worldObj.isRemote) {
                    setDead();
                    return;
                }
            } else {
                steer(ticksExisted == 0);
            }
        }
        super.onUpdate();
        if (worldObj.isRemote && (ticksExisted & 1) == 0) {
            worldObj.spawnParticle("fireworksSpark", posX, posY, posZ, -.03*motionX, -.03*motionY, -.03*motionZ);
        }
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
