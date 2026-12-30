package com.greyhat.dark_grey.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.mark.type.DepthMark;
import com.greyhat.dark_grey.combat.RelicCombat;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import io.netty.buffer.ByteBuf;

public final class EntityCastAnchor extends Entity implements IEntityAdditionalSpawnData,IThrowableEntity {
    private EntityPlayer owner;
    private double reach;
    private float damage;
    private boolean landed;
    public EntityCastAnchor(World w){super(w);setSize(.48F,.48F);}
    public EntityCastAnchor(EntityPlayer p,double charge,float power){
        this(p.worldObj);owner=p;
        reach=range(charge);damage=(float)(power*(.5+7*charge));
        setPosition(p.posX,p.posY+p.getEyeHeight()-.15,p.posZ);
        Vec3 d=p.getLookVec();motionX=d.xCoord*2.25;motionY=d.yCoord*2.25;motionZ=d.zCoord*2.25;
    }
    public Entity getThrower(){return owner;}
    public void setThrower(Entity p){if(p instanceof EntityPlayer)owner=(EntityPlayer)p;}
    protected void entityInit(){dataWatcher.addObject(18,(byte)0);}
    public boolean hooked(){return dataWatcher.getWatchableObjectByte(18)!=0;}
    protected void writeEntityToNBT(NBTTagCompound tag){}
    protected void readEntityFromNBT(NBTTagCompound tag){setDead();}
    public void writeSpawnData(ByteBuf b){b.writeDouble(reach);}
    public void readSpawnData(ByteBuf b){reach=b.readDouble();}
    @Override public void onUpdate(){
        super.onUpdate();
        if(worldObj.isRemote){
            if(dataWatcher.getWatchableObjectByte(18)==0 && reach>0) {
                double q=Math.min(1,reach/2.25);
                setPosition(posX+motionX*q,posY+motionY*q,posZ+motionZ*q);
                reach-=2.25*q;
            }
            return;
        }
        if(owner==null || owner.worldObj!=worldObj || !owner.isEntityAlive() || ticksExisted>55){setDead();return;}
        if(!landed)fly();
        if(landed && ticksExisted>=20)pull();
    }
    public static double range(double charge){return 8+32*Math.min(1,Math.max(0,charge));}

    public static final class Aim {
        public final Vec3 point;
        public final boolean hooked;
        Aim(Vec3 end,Vec3 contact){hooked=contact!=null;point=hooked?contact:end;}
    }
    public static Aim preview(EntityPlayer p,int ticks){
        double distance=range(ticks/160.);
        Vec3 start=Vec3.createVectorHelper(p.posX,p.boundingBox.minY+1.62-.15,p.posZ);
        Vec3 aim=p.getLookVec();
        Vec3 end=start.addVector(aim.xCoord*distance,aim.yCoord*distance,aim.zCoord*distance);
        Vec3 contact=intercept(p,start,end);
        return new Aim(end,contact);
    }
    // Both the aiming ring and the flying anchor stop at the same first contact.
    private static Vec3 intercept(EntityPlayer owner,Vec3 start,Vec3 end){
        World world=owner.worldObj;
        MovingObjectPosition wall=RelicCombat.blockHit(world,start,end);
        Vec3 point=wall!=null?wall.hitVec:null;
        if(point!=null)end=point;
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(Math.min(start.xCoord,end.xCoord),
            Math.min(start.yCoord,end.yCoord),Math.min(start.zCoord,end.zCoord),
            Math.max(start.xCoord,end.xCoord),Math.max(start.yCoord,end.yCoord),Math.max(start.zCoord,end.zCoord))
            .expand(.64,.64,.64);
        for(Object o:world.getEntitiesWithinAABB(EntityLivingBase.class,box)){
            EntityLivingBase e=(EntityLivingBase)o;
            if(!e.isEntityAlive() || !CombatTargeting.canDamage(owner,e,false))continue;
            AxisAlignedBB bounds=e.boundingBox.expand(.24,.24,.24);
            if(bounds.isVecInside(start))return start;
            MovingObjectPosition hit=bounds.calculateIntercept(start,end);
            if(hit!=null){point=hit.hitVec;end=point;}
        }
        return point;
    }
    private void fly(){
        double step=Math.min(2.25,reach);
        Vec3 start=Vec3.createVectorHelper(posX,posY,posZ);
        Vec3 end=start.addVector(motionX*step/2.25,motionY*step/2.25,motionZ*step/2.25);
        Vec3 contact=intercept(owner,start,end);
        boolean stop=contact!=null || reach<=2.25;
        if(contact!=null)end=contact;
        setPosition(end.xCoord,end.yCoord,end.zCoord);reach-=step;
        if(!stop)return;
        // A range-limit impact can still burst, but only actual contact can pull the caster.
        landed=contact!=null;
        motionX=motionY=motionZ=0;velocityChanged=true;
        dataWatcher.updateObject(18,(byte)1);
        EntityRelicWave.visual(owner,EntityRelicWave.IMPACT,posX,posY,posZ);
        worldObj.playSoundEffect(posX,posY,posZ,"random.anvil_land",.6F,.77F);
        DamageSource source=new EntityDamageSourceIndirect("ocean_anchor",this,owner).setProjectile();
        for(Object o:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,boundingBox.expand(4,4,4))){
            EntityLivingBase e=(EntityLivingBase)o;
            if(!e.isEntityAlive() || !CombatTargeting.canDamage(owner,e,false))continue;
            double dx=e.posX-posX,dz=e.posZ-posZ;
            double dy=Math.max(0,Math.max(e.boundingBox.minY-posY,posY-e.boundingBox.maxY));
            if(dx*dx+dy*dy+dz*dz<=16 && RPGDamageSources.dealIndependentProjectileDamage(e,source,damage))
                DepthMark.give(e,DepthMark.PRESSURE,4,owner);
        }
        if(!landed)setDead();
    }
    private void pull(){
        double dx=posX-owner.posX,dy=posY-owner.boundingBox.minY-.75,dz=posZ-owner.posZ;
        double dist=Math.sqrt(dx*dx+dy*dy+dz*dz);
        owner.fallDistance=0;
        if(dist<.4){setDead();return;}
        double scale=Math.min(1,2.4/dist),x=owner.posX,y=owner.posY,z=owner.posZ;
        owner.motionX=owner.motionY=owner.motionZ=0;
        owner.moveEntity(dx*scale,dy*scale,dz*scale);
        owner.setPositionAndUpdate(owner.posX,owner.posY,owner.posZ);
        owner.fallDistance=0;
        owner.getEntityData().setLong(RelicCombat.PULL,worldObj.getTotalWorldTime()+200);
        if(owner.getDistanceSq(x+dx*scale,y+dy*scale,z+dz*scale)>.0001 || scale==1)setDead();
    }
}
