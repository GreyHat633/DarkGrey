package com.greyhat.dark_grey.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.combat.GunRange;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.*;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** 0 = Afterglow, 1 = heat vent, 2 = full cannon. No terrain is modified. */
public final class EntityDepthBeam extends Entity implements IEntityAdditionalSpawnData {
    public int ownerId,kind,age;
    public double dx,dy,dz;
    private float damage;
    public EntityDepthBeam(World w){super(w);setSize(.3F,.3F);ignoreFrustumCheck=true;noClip=true;}
    public EntityDepthBeam(EntityPlayer p,int k,float amount){
        this(p.worldObj);ownerId=p.getEntityId();kind=k;damage=amount;
        aim(p);worldObj.playSoundAtEntity(p,k==2?"mob.wither.spawn":"fireworks.largeBlast",k==2?.65F:.45F,k==1?1.7F:.85F);
    }
    public int life(){return kind==0?101:kind==1?7:15;}
    public double radius(){return kind==0?2:kind==1?1:8;}
    public double length(){return GunRange.LONG;}
    public boolean isInRangeToRenderDist(double sq){return sq<144*144;}
    protected void entityInit(){}
    protected void writeEntityToNBT(NBTTagCompound n){}
    protected void readEntityFromNBT(NBTTagCompound n){setDead();}
    public void writeSpawnData(ByteBuf b){b.writeInt(ownerId);b.writeByte(kind);b.writeByte(age);b.writeDouble(dx);b.writeDouble(dy);b.writeDouble(dz);}
    public void readSpawnData(ByteBuf b){ownerId=b.readInt();kind=b.readUnsignedByte();age=b.readUnsignedByte();dx=b.readDouble();dy=b.readDouble();dz=b.readDouble();}
    private void aim(EntityPlayer p){
        setPosition(p.posX,p.posY-p.yOffset+p.getEyeHeight()-.1,p.posZ);
        if(worldObj.isRemote)setPosition(p.posX,p.boundingBox.minY+1.52-(p.isSneaking()?.1:0),p.posZ);
        Vec3 d=p.getLookVec();dx=d.xCoord;dy=d.yCoord;dz=d.zCoord;
    }
    @Override public void onUpdate(){
        super.onUpdate();
        if(age>=life()){setDead();return;}
        Entity e=worldObj.getEntityByID(ownerId);
        if(e instanceof EntityPlayer && e.isEntityAlive()){
            EntityPlayer p=(EntityPlayer)e;
            if(kind==0)aim(p);
            if(!worldObj.isRemote && (age==0 || kind==0 && age%4==0))pulse(p);
        }else if(!worldObj.isRemote){setDead();return;}
        ++age;
    }
    static boolean inside(double x,double y,double z,double dx,double dy,double dz,double r,double len){
        double d=x*dx+y*dy+z*dz;
        return d>=0 && d<=len && x*x+y*y+z*z-d*d<=r*r+.000001;
    }
    private void pulse(EntityPlayer p){
        double r=radius(),len=length();
        Iterable<?> candidates=GunRange.candidates(worldObj,boundingBox,dx*len,dy*len,dz*len,r);
        DamageSource src=new EntityDamageSourceIndirect("depth_beam",this,p).setProjectile();
        for(Object o:candidates){
            EntityLivingBase t=(EntityLivingBase)o;
            if(!t.isEntityAlive() || !CombatTargeting.canDamage(p,t,false))continue;
            if(!inside(t.posX-posX,t.boundingBox.minY+t.height*.5-posY,t.posZ-posZ,dx,dy,dz,r,len))continue;
            if(!RPGDamageSources.dealDamageWithoutInvulnerability(t,src,age==0?damage:27.5F) || !t.isEntityAlive())continue;
            if(kind==1)MarkManager.apply(t,ScorchMarkType.ID,6,p);
            if(kind==2 && !MarkManager.has(t,ChaosMark.BREAK))DepthMark.give(t,ChaosMark.CHAOS,5,p);
        }
    }
}
