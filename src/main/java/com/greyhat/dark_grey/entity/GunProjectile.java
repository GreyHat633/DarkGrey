package com.greyhat.dark_grey.entity;

import com.greyhat.dark_grey.combat.GunRange;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Clamp before vanilla performs the swept collision check, including the final partial tick. */
abstract class GunProjectile extends EntityThrowable {
    private double flown;
    GunProjectile(World w){super(w);}
    GunProjectile(World w,EntityLivingBase owner){super(w,owner);}
    GunProjectile(World w,double x,double y,double z){super(w,x,y,z);}

    protected double range(){return GunRange.LONG;}

    @Override public void onUpdate(){
        if(worldObj.isRemote){super.onUpdate();return;}
        double left=range()-flown;
        if(!(left>0)){setDead();return;}
        double step=Math.sqrt(motionX*motionX+motionY*motionY+motionZ*motionZ);
        boolean end=step>=left;
        if(end){
            double k=left/step;
            motionX*=k; motionY*=k; motionZ*=k;
        }
        flown+=Math.min(step,left);
        super.onUpdate();
        if(end)setDead();
    }
    @Override public void writeEntityToNBT(NBTTagCompound tag){
        super.writeEntityToNBT(tag);
        tag.setDouble("GreyGunTravel",flown);
    }
    @Override public void readEntityFromNBT(NBTTagCompound tag){
        super.readEntityFromNBT(tag);
        flown=Math.max(0,tag.getDouble("GreyGunTravel"));
    }
    @Override public boolean isInRangeToRenderDist(double sq){return sq<144*144;}
}
