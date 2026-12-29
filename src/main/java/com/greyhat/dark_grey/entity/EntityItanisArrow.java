package com.greyhat.dark_grey.entity;

import java.util.HashSet;

import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.RPGDamageSources;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class EntityItanisArrow extends EntityThrowable {

    public enum ArrowState {

        HOVERING(0),
        LAUNCHED(1),
        PIERCING(2);

        private final int id;

        ArrowState(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static ArrowState fromId(int id) {
            for (ArrowState state : values()) {
                if (state.id == id) return state;
            }
            return LAUNCHED;
        }
    }

    private static final int DW_STATE = 20;
    private static final int DW_SLOT = 21;
    private static final int DW_TARGET = 22;
    private static final int DW_OWNER = 23;
    private static final int DW_TOTAL = 24;

    private float customDamage = 300.0F;
    private int formationSlot = -1; // main shot -1, bonus -2, floating battery 0..9
    private ItanisGuidance guidance;

    public ItanisGuidance guidance() {
        if (guidance == null) guidance = new ItanisGuidance();
        return guidance;
    }

    public void shareGuidance(ItanisGuidance other) {
        guidance = other;
    }

    boolean alreadyHit(EntityLivingBase e) {
        return hitEntityIds.contains(e.getEntityId());
    }
    private int formationTotal = 1;
    private long formationId = 0L;
    private int hoverRemainTicks = 100; // Retention time after stopping bow use
    private boolean isOwnerUsingBow = true;
    private final Set<Integer> hitEntityIds = new HashSet<>();
    private int launchedTicks = 0;
    private double targetRange = 32.0D;

    public EntityItanisArrow(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
    }

    public EntityItanisArrow(World world, EntityLivingBase shooter, float damage, ArrowState state) {
        super(world, shooter);
        this.setSize(0.5F, 0.5F);
        this.customDamage = damage;
        this.setState(state);
        if (state == ArrowState.HOVERING) motionX = motionY = motionZ = 0;
        this.dataWatcher.updateObject(DW_OWNER, shooter.getEntityId());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_STATE, (byte) ArrowState.LAUNCHED.getId());
        this.dataWatcher.addObject(DW_SLOT, (byte) -1);
        this.dataWatcher.addObject(DW_TARGET, 0);
        this.dataWatcher.addObject(DW_OWNER, 0);
        this.dataWatcher.addObject(DW_TOTAL, (byte)1);
    }

    public ArrowState getArrowState() {
        return ArrowState.fromId(this.dataWatcher.getWatchableObjectByte(DW_STATE));
    }

    public void setState(ArrowState state) {
        this.dataWatcher.updateObject(DW_STATE, (byte) state.getId());
    }

    public int getFormationSlot() {
        return this.dataWatcher.getWatchableObjectByte(DW_SLOT);
    }

    public void setFormationSlot(int slot) {
        this.formationSlot = slot;
        this.dataWatcher.updateObject(DW_SLOT, (byte) slot);
    }

    @Override
    public EntityLivingBase getThrower() {
        EntityLivingBase thrower = super.getThrower();
        if (thrower == null && this.worldObj.isRemote) {
            int ownerId = this.dataWatcher.getWatchableObjectInt(DW_OWNER);
            if (ownerId != 0) {
                Entity entity = this.worldObj.getEntityByID(ownerId);
                if (entity instanceof EntityLivingBase) {
                    return (EntityLivingBase) entity;
                }
            }
        }
        return thrower;
    }

    public int getTargetEntityId() {
        return this.dataWatcher.getWatchableObjectInt(DW_TARGET);
    }

    public void setTargetEntityId(int targetId) {
        this.dataWatcher.updateObject(DW_TARGET, targetId);
    }

    public float getCustomDamage() {
        return customDamage;
    }

    public void setCustomDamage(float customDamage) {
        this.customDamage = customDamage;
    }

    public void setFormationTotal(int total) {
        this.formationTotal = Math.min(10, Math.max(1, total));
        dataWatcher.updateObject(DW_TOTAL, (byte)formationTotal);
    }

    public int getFormationTotal() {
        return dataWatcher.getWatchableObjectByte(DW_TOTAL);
    }

    public static double formationSide(int slot, int total) {
        return total > 1 ? Math.min(1,2.0*Math.max(0,slot)/(total-1)-1) : 0;
    }

    public void setFormationId(long formationId) {
        this.formationId = formationId;
    }

    public long getFormationId() {
        return formationId;
    }

    public void setOwnerUsingBow(boolean using) {
        this.isOwnerUsingBow = using;
    }

    public void setTargetRange(double range) {
        this.targetRange = Math.max(1.0D, Math.min(128.0D, range));
    }

    public void setHoverRemainTicks(int ticks) {
        this.hoverRemainTicks = Math.max(1, ticks);
    }

    @Override
    protected float getGravityVelocity() {
        return 0.0F; // No gravity for Itanis magic arrows
    }

    @Override
    public void onUpdate() {
        ArrowState state = getArrowState();

        if (!this.worldObj.isRemote) {
            if (this.getThrower() == null) {
                this.setDead();
                return;
            }
            if (state == ArrowState.HOVERING) {
                // Hovering arrows live until hoverRemainTicks depletes or owner disconnects. Failsafe 1200 ticks.
                if (this.ticksExisted > 1200) {
                    this.setDead();
                    return;
                }
            } else {
                // Launched arrows live for 200 ticks max
                this.launchedTicks++;
                if (this.launchedTicks > 200) {
                    this.setDead();
                    return;
                }
            }
        }

        if (state == ArrowState.HOVERING) {
            updateHoveringState();
        } else if (state == ArrowState.LAUNCHED || state == ArrowState.PIERCING) {
            updateHomingState(state);
            super.onUpdate();
        }

        if (this.worldObj.isRemote) {
            recordFlight(state);
        }
    }

    private void updateHoveringState() {
        EntityLivingBase owner = getThrower();
        if (owner == null || owner.isDead || owner.worldObj != this.worldObj) {
            if (!this.worldObj.isRemote) {
                this.setDead();
            }
            return;
        }

        if (!this.worldObj.isRemote) {
            boolean isOwnerCharging = false;
            if (owner instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) owner;
                ItemStack held = player.getCurrentEquippedItem();
                if (player.isUsingItem() && held != null && held.getItem() instanceof IRPGItemContainer) {
                    IRPGItemContainer container = (IRPGItemContainer) held.getItem();
                    if ("itanis".equals(container.getRpgItemId())) {
                        isOwnerCharging = isOwnerUsingBow && held.hasTagCompound() && held.getTagCompound().getBoolean("ItanisChargeMode");
                    }
                }
            }

            // If player is NOT charging, decrement retention time and search for targets
            if (!isOwnerCharging) {
                this.hoverRemainTicks--;
                if (this.hoverRemainTicks <= 0) {
                    this.setDead();
                    return;
                }

                // Target search every 4 ticks
                if (this.ticksExisted % 4 == 0) {
                    EntityLivingBase target = guidance().select(this, owner, targetRange, true);
                    if (target != null) {
                        setTargetEntityId(target.getEntityId());
                        setState(ArrowState.LAUNCHED);
                        steer(target, false, true);
                        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.bow", 0.8F, 1.5F);
                        return;
                    }
                }
            }

            // Calculate formation slot position relative to owner
            double yaw = Math.toRadians(owner.rotationYaw);
            double side = formationSide(formationSlot, formationTotal);
            double back = .56 + .35 * side * side;
            double targetX = owner.posX - Math.cos(yaw) * side * 2.05 + Math.sin(yaw) * back;
            double targetY = owner.posY + owner.getEyeHeight() + 1.72 - .91 * side * side;
            double targetZ = owner.posZ - Math.sin(yaw) * side * 2.05 - Math.cos(yaw) * back;
            this.posX += (targetX - this.posX) * 0.3D;
            this.posY += (targetY - this.posY) * 0.3D;
            this.posZ += (targetZ - this.posZ) * 0.3D;
            this.setPosition(this.posX, this.posY, this.posZ);
        }

        // Always sync rotation to match owner on BOTH client and server for hovering arrows
        // This prevents visual flipping when network syncs vanilla atan2 rotation
        this.rotationYaw = owner.rotationYaw;
        this.rotationPitch = owner.rotationPitch;
        this.prevRotationYaw = owner.prevRotationYaw;
        this.prevRotationPitch = owner.prevRotationPitch;
    }

    private void updateHomingState(ArrowState state) {
        if (this.worldObj.isRemote) return;

        EntityLivingBase owner = getThrower();
        if (owner == null) return;
        int id = getTargetEntityId();
        Entity locked = id == 0 ? null : worldObj.getEntityByID(id);
        EntityLivingBase target = locked instanceof EntityLivingBase ? (EntityLivingBase) locked : null;
        if (target != null && (!ItanisGuidance.valid(this, owner, target,
            boundingBox.expand(targetRange, targetRange, targetRange))
            || (launchedTicks % 3 == 0 && !ItanisGuidance.clear(this, target)))) target = null;
        if (target == null && (id != 0 || launchedTicks % 4 == 1)) {
            target = guidance().select(this, owner, targetRange, launchedTicks == 1);
        }
        int next = target == null ? 0 : target.getEntityId();
        if (next != id) setTargetEntityId(next);
        if (target != null) steer(target, state == ArrowState.PIERCING, false);
    }

    private void steer(EntityLivingBase target, boolean piercing, boolean launch) {
        double speed = piercing ? 3.5 : 3;
        double dx = target.posX - posX, dy = target.boundingBox.minY + target.height * .5 - posY;
        double dz = target.posZ - posZ;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        // Limit prediction on sudden acceleration, knockback or teleportation.
        double vx = target.posX - target.lastTickPosX, vy = target.posY - target.lastTickPosY;
        double vz = target.posZ - target.lastTickPosZ;
        if (vx * vx + vy * vy + vz * vz < 1) {
            double lead = Math.min(2.5, Math.max(0, d / speed - .8));
            dx += vx * lead;
            dy += vy * lead;
            dz += vz * lead;
        }
        Vec3 goal = Vec3.createVectorHelper(dx, dy, dz).normalize();
        if (goal.lengthVector() < .01) return;
        Vec3 dir = Vec3.createVectorHelper(motionX, motionY, motionZ).normalize();
        double dot = goal.dotProduct(dir);
        double turn = piercing ? .05 : dot < .65 ? .26 : d <= 4 ? 1 : .52;
        if (launch || dir.lengthVector() < .01) turn = 1;
        Vec3 result = Vec3.createVectorHelper(dir.xCoord + (goal.xCoord - dir.xCoord) * turn,
            dir.yCoord + (goal.yCoord - dir.yCoord) * turn,
            dir.zCoord + (goal.zCoord - dir.zCoord) * turn).normalize();
        motionX = result.xCoord * speed;
        motionY = result.yCoord * speed;
        motionZ = result.zCoord * speed;
        if (launch || dot < .95) velocityChanged = true;
    }
    @Override
    protected void onImpact(MovingObjectPosition mop) {
        if (this.worldObj.isRemote) return;

        ArrowState state = getArrowState();
        if (state == ArrowState.HOVERING) return;

        EntityLivingBase owner = getThrower();

        if (state == ArrowState.PIERCING) {
            if (mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
                Entity hit = mop.entityHit;
                if (hit instanceof EntityLivingBase && !hitEntityIds.contains(hit.getEntityId())) {
                    EntityLivingBase living = (EntityLivingBase) hit;
                    if (owner != null && CombatTargeting.canDamage(owner, living, false)) {
                        hitEntityIds.add(hit.getEntityId());
                        DamageSource source = RPGDamageSources.causeArrowDamage(this, owner);
                        boolean damaged = RPGDamageSources
                            .dealIndependentProjectileDamage(living, source, customDamage);
                        if (!damaged) {
                            return;
                        }

                        this.worldObj.playSoundEffect(
                            living.posX,
                            living.posY,
                            living.posZ,
                            "random.successful_hit",
                            1.0F,
                            1.2F);
                        if (this.worldObj instanceof net.minecraft.world.WorldServer) {
                            ((net.minecraft.world.WorldServer) this.worldObj).func_147487_a(
                                "crit",
                                living.posX,
                                living.posY + living.height * 0.5D,
                                living.posZ,
                                12,
                                0.3,
                                0.3,
                                0.3,
                                0.2);
                        }
                    }
                }
                // Piercing arrow does NOT die on hitting entities
                return;
            } else if (mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                // Piercing arrow stops when hitting blocks
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.break", 1.0F, 1.5F);
                this.setDead();
            }
        } else {
            // LAUNCHED state (Normal main & extra arrows, launch floating arrows)
            if (mop.entityHit != null && mop.entityHit instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) mop.entityHit;
                if (owner != null && CombatTargeting.canDamage(owner, living, false)) {
                    DamageSource source = RPGDamageSources.causeArrowDamage(this, owner);
                    RPGDamageSources.dealIndependentProjectileDamage(living, source, customDamage);
                }
            }
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.pop", 0.8F, 1.4F);
            this.setDead();
        }
    }

    // Only a client allocates the trail. Discard discontinuities after position corrections.
    @SideOnly(Side.CLIENT) public double[] trail;
    @SideOnly(Side.CLIENT) public int samples;

    @SideOnly(Side.CLIENT)
    private void recordFlight(ArrowState state) {
        if (state == ArrowState.HOVERING) { samples = 0; return; }
        if (trail == null) trail = new double[21];
        if (getDistanceSq(lastTickPosX, lastTickPosY, lastTickPosZ) > 36) { samples = 0; return; }
        if (samples > 0 && getDistanceSq(trail[0], trail[1], trail[2]) > 81) samples = 0;
        System.arraycopy(trail, 0, trail, 3, Math.min(6, samples) * 3);
        trail[0] = lastTickPosX;
        trail[1] = lastTickPosY;
        trail[2] = lastTickPosZ;
        samples = Math.min(7, samples + 1);
    }
    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("ArrowState", getArrowState().getId());
        nbt.setFloat("CustomDamage", customDamage);
        nbt.setInteger("FormationSlot", formationSlot);
        nbt.setInteger("FormationTotal", formationTotal);
        nbt.setLong("FormationId", formationId);
        nbt.setInteger("HoverRemainTicks", hoverRemainTicks);
        nbt.setDouble("TargetRange", targetRange);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setState(ArrowState.fromId(nbt.getInteger("ArrowState")));
        this.customDamage = nbt.getFloat("CustomDamage");
        setFormationSlot(nbt.getInteger("FormationSlot"));
        setFormationTotal(nbt.getInteger("FormationTotal"));
        this.formationId = nbt.getLong("FormationId");
        this.hoverRemainTicks = nbt.getInteger("HoverRemainTicks");
        if (nbt.hasKey("TargetRange")) {
            this.setTargetRange(nbt.getDouble("TargetRange"));
        }
    }
}
