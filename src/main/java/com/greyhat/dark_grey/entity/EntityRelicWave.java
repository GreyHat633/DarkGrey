package com.greyhat.dark_grey.entity;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraft.nbt.NBTTagCompound;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.mark.type.DepthMark;
import com.greyhat.dark_grey.item.ItemDepthRelic;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** One short-lived carrier per cast. All orbiting souls and slashes are local meshes. */
public final class EntityRelicWave extends Entity implements IEntityAdditionalSpawnData {
    public static final int CURSE=0, CURSE_FULL=1, AWAKEN=2, DASH=3, SWEEP=4, REVERSE=5, PAGE=6, IMPACT=7;
    public int kind,age;
    public double heading;
    private EntityPlayer caster;
    private float power;
    private Set<Integer> hit;

    public EntityRelicWave(World w){super(w);setSize(.2F,.2F);ignoreFrustumCheck=true;noClip=true;}
    private EntityRelicWave(EntityPlayer p,int kind,double x,double y,double z) {
        this(p.worldObj);this.kind=kind;caster=p;heading=Math.toRadians(p.rotationYaw);setPosition(x,y,z);
    }
    public static boolean visual(EntityPlayer p,int k,double x,double y,double z){
        return p.worldObj.spawnEntityInWorld(new EntityRelicWave(p,k,x,y,z));
    }
    public static void sweep(EntityPlayer p,boolean reverse,float power){
        EntityRelicWave e=new EntityRelicWave(p,reverse?REVERSE:SWEEP,p.posX,p.boundingBox.minY+.94,p.posZ);
        e.power=power;e.hit=new HashSet<>();p.worldObj.spawnEntityInWorld(e);
    }
    public static boolean dash(EntityPlayer p,float power){
        EntityRelicWave e=new EntityRelicWave(p,DASH,p.posX,p.boundingBox.minY+.94,p.posZ);
        e.power=power;return p.worldObj.spawnEntityInWorld(e);
    }
    protected void entityInit(){}
    protected void writeEntityToNBT(NBTTagCompound tag){}
    protected void readEntityFromNBT(NBTTagCompound tag){setDead();}
    public void writeSpawnData(ByteBuf b){b.writeByte(kind);b.writeByte(age);b.writeDouble(heading);}
    public void readSpawnData(ByteBuf b){kind=b.readUnsignedByte();age=b.readUnsignedByte();heading=b.readDouble();}
    @Override public boolean isInRangeToRenderDist(double d){return d<(kind==PAGE?144*144:80*80);}
    public int life(){return kind==SWEEP||kind==REVERSE?19:kind==PAGE?24:20;}
    public static double angle(int kind,double t){
        double f=Math.min(1,Math.max(0,(t-10)/6));
        return (kind==REVERSE?-1:1)*Math.PI*(f-.75);
    }

    @Override public void onUpdate(){
        super.onUpdate();
        if(++age>=life()){setDead();return;}
        if(worldObj.isRemote)return;
        if(caster==null || caster.worldObj!=worldObj || !caster.isEntityAlive()){setDead();return;}
        if((kind==CURSE || kind==CURSE_FULL) && age==4){
            worldObj.playSoundEffect(posX,posY,posZ,"mob.ghast.moan",.48F,.62F);
            affect(25,5);
        } else if(kind==DASH && age<=5){
            caster.moveEntity(-Math.sin(heading)*.6,0,Math.cos(heading)*.6);
            caster.setPositionAndUpdate(caster.posX,caster.posY,caster.posZ);
            setPosition(caster.posX,caster.boundingBox.minY+.94,caster.posZ);
            if(age==5){affect(15,5);worldObj.playSoundAtEntity(caster,"mob.wither.shoot",.48F,1.62F);}
        } else if((kind==SWEEP || kind==REVERSE) && age<=16){
            if(age<=10)setPosition(caster.posX,caster.boundingBox.minY+.94,caster.posZ);
            if(age==10)worldObj.playSoundAtEntity(caster,"random.bow",.8F,.54F);
            if(age>10)affect(4,2);
        }
    }

    private void affect(double r,double h) {
        AxisAlignedBB area=AxisAlignedBB.getBoundingBox(posX-r,posY-h,posZ-r,posX+r,posY+h,posZ+r);
        for(Object o:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,area)){
            EntityLivingBase e=(EntityLivingBase)o;
            double dx=e.posX-posX,dz=e.posZ-posZ;
            if(dx*dx+dz*dz>r*r || !e.isEntityAlive())continue;
            if(kind==CURSE || kind==CURSE_FULL){
                if(EntityMantleWave.enemy(caster,e))
                    DepthMark.give(e,kind==CURSE?DepthMark.SEAL:DepthMark.PRESSURE,kind==CURSE?1:4,caster);
                continue;
            }
            if(!CombatTargeting.canDamage(caster,e,false))continue;
            if(kind!=DASH){
                double mid=heading+angle(kind,age-.5);
                double diff=MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(-dx,dz)-mid));
                if(Math.abs(diff)>15.0001 || !hit.add(e.getEntityId()))continue;
            }
            float before=e.getHealth();
            DamageSource src=new EntityDamageSourceIndirect("depth_wave",this,caster).setProjectile();
            if(!RPGDamageSources.dealIndependentProjectileDamage(e,src,kind==DASH?power*3.75F:power))continue;
            if(kind==DASH){
                ItemDepthRelic.drain(caster,before,e.getHealth());
                DepthMark.rend(e,caster,power*2);
            }
            DepthMark.give(e,DepthMark.PRESSURE,1,caster);
        }
    }
}
