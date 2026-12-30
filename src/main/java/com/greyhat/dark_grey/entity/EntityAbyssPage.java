package com.greyhat.dark_grey.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.combat.GunRange;
import com.greyhat.dark_grey.combat.NeutralTargets;
import com.greyhat.dark_grey.mark.type.DepthMark;
import cpw.mods.fml.common.registry.IThrowableEntity;

public final class EntityAbyssPage extends Entity implements IThrowableEntity {
    private EntityPlayer owner;
    public static final int RANGE=128;
    private EntityLivingBase target;
    private Vec3 destination;
    private double remaining;
    @Override public boolean isInRangeToRenderDist(double sq){return sq<144*144;}
    public EntityAbyssPage(World w){ super(w);setSize(.32F,.32F);noClip=true; }
    public EntityAbyssPage(EntityPlayer p,EntityLivingBase target,int index) {
        this(p.worldObj); owner=p;this.target=target;
        Vec3 eye=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        Vec3 d=p.getLookVec().normalize();
        destination=target==null?eye.addVector(d.xCoord*RANGE,d.yCoord*RANGE,d.zCoord*RANGE):center(target);
        double a=index*Math.PI*.5, yaw=Math.toRadians(p.rotationYaw),side=index<0?0:Math.cos(a)*.82;
        Vec3 muzzle=eye.addVector(side*Math.cos(yaw),index<0?0:.6*Math.sin(a),side*Math.sin(yaw));
        if(index>=0 && RelicCombat.blockHit(worldObj,eye,muzzle)!=null)muzzle=eye;
        setPosition(muzzle.xCoord,muzzle.yCoord,muzzle.zCoord);
        remaining=RANGE+muzzle.distanceTo(eye);
        steer(.32);
    }
    public Entity getThrower(){return owner;}
    public void setThrower(Entity t){if(t instanceof EntityPlayer)owner=(EntityPlayer)t;}
    protected void entityInit(){}
    protected void readEntityFromNBT(NBTTagCompound n){setDead();}
    protected void writeEntityToNBT(NBTTagCompound n){}
    private static Vec3 center(EntityLivingBase target){
        AxisAlignedBB box=target.boundingBox;
        return Vec3.createVectorHelper(target.posX,(box.minY+box.maxY)*.5,target.posZ);
    }
    /** Acquire once for the entire cast. A true reticle hit always outranks cone assistance. */
    public static EntityLivingBase acquire(EntityPlayer p){
        Vec3 eye=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        Vec3 d=p.getLookVec().normalize();
        Vec3 end=eye.addVector(d.xCoord*RANGE,d.yCoord*RANGE,d.zCoord*RANGE);
        MovingObjectPosition wall=GunRange.wall(p.worldObj,eye,end);
        if(wall!=null)end=wall.hitVec;
        double span=eye.distanceTo(end);
        double first=Double.POSITIVE_INFINITY,score=Math.cos(Math.toRadians(6)),near=Double.POSITIVE_INFINITY;
        EntityLivingBase direct=null,assist=null;
        for(Object obj:GunRange.candidates(p.worldObj,p.boundingBox,d.xCoord*span,d.yCoord*span,d.zCoord*span,
                1+span*.106)){
            EntityLivingBase e=(EntityLivingBase)obj;
            if(e.worldObj!=p.worldObj || !NeutralTargets.canTarget(p,e))continue;
            AxisAlignedBB b=e.boundingBox;
            boolean inside=b.isVecInside(eye);
            MovingObjectPosition hit=inside?null:b.calculateIntercept(eye,end);
            if(hit!=null){
                double dist=eye.squareDistanceTo(hit.hitVec);
                if(dist<first){direct=e;first=dist;}
                continue;
            }
            if(direct!=null || inside)continue;
            Vec3 c=center(e);
            double dist=eye.squareDistanceTo(c);
            if(dist<.0001 || dist>RANGE*RANGE)continue;
            double align=((c.xCoord-eye.xCoord)*d.xCoord+(c.yCoord-eye.yCoord)*d.yCoord+
                (c.zCoord-eye.zCoord)*d.zCoord)/Math.sqrt(dist);
            if(align<score || (align==score && dist>=near))continue;
            if(GunRange.wall(p.worldObj,eye,c)!=null)continue;
            score=align;near=dist;assist=e;
        }
        return direct!=null?direct:assist;
    }

    // Defilement seals keep their separate 20-block target policy.
    static EntityLivingBase aimed(EntityPlayer p,Entity origin,double range,double minDot){
        EntityLivingBase best=null;
        Vec3 aim=p.getLookVec(), eye=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        Vec3 end=eye.addVector(aim.xCoord*range,aim.yCoord*range,aim.zCoord*range);
        double bestScore=-Double.MAX_VALUE, near=Double.MAX_VALUE;
        for(Object o:p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,origin.boundingBox.expand(range,range,range))) {
            EntityLivingBase e=(EntityLivingBase)o;
            if(e.getDistanceSqToEntity(origin)>range*range || !EntityMantleWave.enemy(p,e))continue;
            AxisAlignedBB b=e.boundingBox;
            MovingObjectPosition hit=b.calculateIntercept(eye,end);
            double x=e.posX-eye.xCoord,y=(b.minY+b.maxY)*.5-eye.yCoord,z=e.posZ-eye.zCoord;
            double d=x*x+y*y+z*z;
            double score=(x*aim.xCoord+y*aim.yCoord+z*aim.zCoord)/Math.sqrt(Math.max(.000001,d));
            // A direct hit beats an off-axis target, even when the latter is nearer.
            if(b.isVecInside(eye)){score=2;d=0;}
            else if(hit!=null){score=2;d=eye.squareDistanceTo(hit.hitVec);}
            if(score<minDot)continue;
            if(score>bestScore || (score==bestScore && d<near)){
                bestScore=score;near=d;best=e;
            }
        }
        return best;
    }
    private double steer(double speed){
        double x=destination.xCoord-posX,y=destination.yCoord-posY,z=destination.zCoord-posZ;
        double distance=Math.sqrt(x*x+y*y+z*z);
        double step=Math.min(distance,Math.min(speed,remaining));
        double scale=distance>1e-8?step/distance:0;
        motionX=x*scale;motionY=y*scale;motionZ=z*scale;
        return distance;
    }
    @Override public void onUpdate() {
        super.onUpdate();
        if(worldObj.isRemote){
            setPosition(posX+motionX,posY+motionY,posZ+motionZ);
            return;
        }
        if(owner==null || !owner.isEntityAlive() || owner.worldObj!=worldObj || destination==null){setDead();return;}
        // If a volley kills the target, the remaining pages finish at its last position.
        if(target!=null){
            if(target.worldObj==worldObj && NeutralTargets.canTarget(owner,target))destination=center(target);
            else target=null;
        }
        double speed=Math.min(1.35,.32+ticksExisted*.1);
        double distance=steer(speed);
        Vec3 here=Vec3.createVectorHelper(posX,posY,posZ);
        Vec3 next=here.addVector(motionX,motionY,motionZ);
        MovingObjectPosition wall=RelicCombat.blockHit(worldObj,here,next);
        if(wall!=null)next=wall.hitVec;
        setPosition(next.xCoord,next.yCoord,next.zCoord);
        remaining-=Math.min(speed,distance);
        if(wall!=null || distance<=speed || remaining<=1e-6 || ticksExisted>=120){
            AxisAlignedBB area=AxisAlignedBB.getBoundingBox(posX-25,posY-5,posZ-25,posX+25,posY+5,posZ+25);
            for(Object o:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,area)) {
                EntityLivingBase e=(EntityLivingBase)o;
                double dx=e.posX-posX,dz=e.posZ-posZ;
                if(dx*dx+dz*dz>625 || !NeutralTargets.canTarget(owner,e) || RelicCombat.protectedNow(e))continue;
                RelicCombat.fixed(e,owner,"abyss_pages",2000);
                DepthMark.give(e,DepthMark.PRESSURE,1,owner);
            }
            EntityRelicWave.visual(owner,EntityRelicWave.PAGE,posX,posY,posZ);
            setDead();return;
        }
    }
}
