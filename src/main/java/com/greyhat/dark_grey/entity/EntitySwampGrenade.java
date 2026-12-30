package com.greyhat.dark_grey.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraft.nbt.NBTTagCompound;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

public final class EntitySwampGrenade extends Entity {
    private EntityPlayer owner;
    private double dx,dz,rolled;
    private boolean rolling;
    public EntitySwampGrenade(World w){super(w);setSize(.36F,.36F);}
    public EntitySwampGrenade(EntityPlayer p){
        this(p.worldObj);owner=p;
        double a=Math.toRadians(p.rotationYaw);
        dx=-Math.sin(a);dz=Math.cos(a);
        setPosition(p.posX,p.boundingBox.minY+1.32,p.posZ);
    }
    protected void entityInit(){}
    protected void writeEntityToNBT(NBTTagCompound n){}
    protected void readEntityFromNBT(NBTTagCompound n){setDead();}
    public static float damage(double d){return (float)(750-52.5*(Math.min(15,Math.max(1,d))-1));}
    public static int poison(double d){return d<=8?8:4;}

    public static void scatter(EntityPlayer p){
        World w=p.worldObj;Vec3 aim=p.getLookVec();
        Vec3 start=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        Vec3 end=start.addVector(aim.xCoord*15,aim.yCoord*15,aim.zCoord*15);
        WeaponBurstMessage.tracer(w,start,end,3);
        DamageSource src=new EntityDamageSource("mire_shot",p).setProjectile();
        for(Object o:w.getEntitiesWithinAABB(EntityLivingBase.class,p.boundingBox.expand(15,15,15))){
            EntityLivingBase t=(EntityLivingBase)o;
            if(!EntityMantleWave.enemy(p,t))continue;
            double d=p.getDistanceToEntity(t);
            if(d>15)continue;
            Vec3 mid=Vec3.createVectorHelper(t.posX,t.boundingBox.minY+t.height*.5,t.posZ);
            Vec3 v=Vec3.createVectorHelper(mid.xCoord-start.xCoord,mid.yCoord-start.yCoord,mid.zCoord-start.zCoord);
            if(!t.boundingBox.isVecInside(start) && v.dotProduct(aim)<v.lengthVector()*.70710678)continue;
            if(com.greyhat.dark_grey.combat.RelicCombat.blockHit(w,start,mid)!=null)continue;
            if(RPGDamageSources.dealDamageWithoutInvulnerability(t,src,damage(d)) && t.isEntityAlive())
                MarkManager.apply(t,"poison",poison(d),p);
        }
    }
    @Override public void onUpdate(){
        super.onUpdate();
        if(worldObj.isRemote)return;
        if(owner==null || owner.worldObj!=worldObj || ticksExisted>400){setDead();return;}
        double step=ticksExisted<=6?.5:rolling?Math.min(.15,25-rolled):0;
        double drop=ticksExisted<=6?-.221:Math.max(-1.25,motionY-.08);
        motionY=drop;
        moveEntity(dx*step,drop,dz*step);
        if(isCollidedHorizontally){explode();return;}
        if(ticksExisted<6)return;
        if(rolling)rolled+=step;
        if(onGround)rolling=true;
        if(!rolling)return;
        if(rolled>=25-1e-6){explode();return;}
        for(Object obj:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,boundingBox.expand(3,3,3))){
            if(near((EntityLivingBase)obj)){explode();return;}
        }
    }
    private boolean near(EntityLivingBase e){
        double x=e.posX-posX,z=e.posZ-posZ;
        return x*x+z*z<=9 && EntityMantleWave.enemy(owner,e);
    }
    private void explode(){
        DamageSource src=new EntityDamageSourceIndirect("mire_grenade",this,owner).setProjectile();
        for(Object obj:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,boundingBox.expand(3,3,3))){
            EntityLivingBase t=(EntityLivingBase)obj;
            if(near(t) && RPGDamageSources.dealDamageWithoutInvulnerability(t,src,650) && t.isEntityAlive())
                MarkManager.apply(t,"poison",12,owner);
        }
        worldObj.playSoundEffect(posX,posY,posZ,"random.explode",.68F,.81F);
        EntityRelicWave.visual(owner,9,posX,posY,posZ);setDead();
    }
}
