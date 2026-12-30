package com.greyhat.dark_grey.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import cpw.mods.fml.common.registry.IThrowableEntity;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public final class EntityEmberArrow extends Entity implements IThrowableEntity, IEntityAdditionalSpawnData {
    private static final double STEP = .5 / 20;
    private EntityPlayer owner;
    private float damage;
    private int flight;

    public boolean isInRangeToRenderDist(double sq){return sq<64*64;}
    public EntityEmberArrow(World w) { super(w); setSize(.2F,.2F); }
    public EntityEmberArrow(EntityPlayer p, float damage) {
        this(p.worldObj);
        this.owner = p;
        this.damage = damage;
        setPosition(p.posX,p.posY+p.getEyeHeight()-.10,p.posZ);
        Vec3 look=p.getLookVec();
        motionX=look.xCoord*STEP; motionY=look.yCoord*STEP; motionZ=look.zCoord*STEP;
    }
    public Entity getThrower() { return owner; }
    public void setThrower(Entity e) { if(e instanceof EntityPlayer) owner=(EntityPlayer)e; }
    protected void entityInit() {}
    protected void writeEntityToNBT(NBTTagCompound tag) {}
    protected void readEntityFromNBT(NBTTagCompound tag) { setDead(); }
    public void writeSpawnData(ByteBuf b) {
        b.writeInt(flight); b.writeDouble(motionX); b.writeDouble(motionY); b.writeDouble(motionZ);
    }
    public void readSpawnData(ByteBuf b) {
        flight=b.readInt(); motionX=b.readDouble(); motionY=b.readDouble(); motionZ=b.readDouble();
    }

    @Override public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (!worldObj.isRemote && (owner==null || !owner.isEntityAlive() || owner.worldObj!=worldObj)) {
            setDead(); return;
        }
        if (motionX==0 && motionY==0 && motionZ==0) return;
        // Gravity bends the trajectory, while arc length stays exactly 0.025 per moving tick.
        motionY-=.0000075;
        double k=STEP/Math.sqrt(motionX*motionX+motionY*motionY+motionZ*motionZ);
        motionX*=k; motionY*=k; motionZ*=k;
        Vec3 next=Vec3.createVectorHelper(posX+motionX,posY+motionY,posZ+motionZ);
        MovingObjectPosition wall=worldObj.isRemote ? null :
            worldObj.func_147447_a(Vec3.createVectorHelper(posX,posY,posZ),next,false,true,false);
        if (wall!=null) next=wall.hitVec;
        setPosition(next.xCoord,next.yCoord,next.zCoord);
        ++flight;
        if (!worldObj.isRemote) {
            if (wall!=null || flight%20==0) burst();
            if (wall!=null || flight>=600) setDead();
        } else if (flight>620) setDead();
    }

    private void burst() {
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(posX-1.5,posY-1.5,posZ-1.5,posX+1.5,posY+1.5,posZ+1.5);
        DamageSource src=RPGDamageSources.causeArrowDamage(this,owner).setExplosion();
        for (Object o:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,box)) {
            EntityLivingBase e=(EntityLivingBase)o;
            if (e.isEntityAlive() && CombatTargeting.canDamage(owner,e,false)
                && RPGDamageSources.dealIndependentProjectileDamage(e,src,damage) && e.isEntityAlive())
                MarkManager.apply(e,ScorchMarkType.ID,1,owner);
        }
        worldObj.setEntityState(this,(byte)17);
        worldObj.playSoundEffect(posX,posY,posZ,"random.explode",.36F,1.28F);
    }

    @Override public void handleHealthUpdate(byte state) {
        if (state!=17) { super.handleHealthUpdate(state); return; }
        for (int i=0;i<22;i++) {
            double h=1-(i+.5)/11, r=Math.sqrt(1-h*h), a=i*2.4+flight;
            double x=r*Math.cos(a), z=r*Math.sin(a);
            worldObj.spawnParticle(i%3==0?"fireworksSpark":"flame",posX+.19*x,posY+.19*h,posZ+.19*z,
                x*.17,h*.17,z*.17);
        }
        worldObj.spawnParticle("largeexplode",posX,posY,posZ,1.15,0,0);
    }
}
