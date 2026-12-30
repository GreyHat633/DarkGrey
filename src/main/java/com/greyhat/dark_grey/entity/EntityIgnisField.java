package com.greyhat.dark_grey.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.world.World;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** One tracked, stationary field. The client simulates its own short list of falling stars. */
public final class EntityIgnisField extends Entity implements IEntityAdditionalSpawnData {
    public static final int RAIN_TICKS=24, METEOR_TICKS=96;
    // Both sides use the same launch slots. Never discard an in-flight drop at a phase boundary.
    static boolean launchAt(int tick){
        return tick>=100 && tick<1200 && tick%(tick<500?2:4)==0;
    }
    public int age;
    private EntityPlayer caster;
    private ItemStack staff;
    private boolean released;
    public final List<Fall> rain=new ArrayList<>();
    public EntityIgnisField(World w){super(w); setSize(.1F,.1F); ignoreFrustumCheck=true; noClip=true;}
    public EntityIgnisField(EntityPlayer p,ItemStack item){
        this(p.worldObj);caster=p;staff=item;dataWatcher.updateObject(20,p.getEntityId());setPosition(p.posX,p.boundingBox.minY,p.posZ);
    }
    protected void entityInit(){dataWatcher.addObject(18,-1);dataWatcher.addObject(19,0);dataWatcher.addObject(20,-1);}
    protected void writeEntityToNBT(NBTTagCompound n){}
    protected void readEntityFromNBT(NBTTagCompound n){setDead();}
    public void writeSpawnData(ByteBuf b){b.writeInt(age);}
    public void readSpawnData(ByteBuf b){age=b.readInt();}
    public boolean isInRangeToRenderDist(double sq){return sq<160*160;}
    private boolean inside(EntityLivingBase t,double r) {
        double x=t.posX-posX,z=t.posZ-posZ;
        return x*x+z*z<=r*r && t.boundingBox.maxY>=posY-5 && t.boundingBox.minY<=posY+70;
    }
    private EntityLivingBase acquire(double r,boolean beam){
        EntityLivingBase best=null;double min=Double.MAX_VALUE;
        AxisAlignedBB area=AxisAlignedBB.getBoundingBox(posX-r,posY-5,posZ-r,posX+r,posY+70,posZ+r);
        for(Object o:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,area)){
            EntityLivingBase t=(EntityLivingBase)o;
            if(!inside(t,r) || !EntityMantleWave.enemy(caster,t))continue;
            if(beam)strike(t,50000,7);
            else {double d=t.getDistanceSq(posX,posY,posZ);if(d<min){min=d;best=t;}}
        }
        return best;
    }
    private void strike(EntityLivingBase t,float damage,int scorch){
        if(RelicCombat.protectedNow(t))return;
        RelicCombat.fixed(t,caster,"ignis",damage);
        if(t.isEntityAlive())MarkManager.apply(t,ScorchMarkType.ID,scorch,caster);
    }

    @Override public void onUpdate(){
        super.onUpdate();
        ++age;
        if(!worldObj.isRemote) {
            if(!released){
                if(caster==null || caster.worldObj!=worldObj || !caster.isEntityAlive()
                    || !caster.isUsingItem() || caster.getHeldItem()!=staff){setDead();return;}
                if(age>=1200) {
                    released=true;
                    staff=null;
                    dataWatcher.updateObject(18,-1);
                    caster.clearItemInUse();
                    caster.getEntityData().setLong("GreyIgnisReady",worldObj.getTotalWorldTime()+1);
                    worldObj.playSoundEffect(posX,posY,posZ,"mob.enderdragon.growl",.46F,.72F);
                } else {
                    caster.motionX=caster.motionZ=0;
                    if(caster.motionY>0) caster.motionY=0;
                    if(caster.getDistanceSq(posX,posY,posZ)>.0004)caster.setPositionAndUpdate(posX,posY,posZ);
                    if(age==1 || age%10==0)caster.addPotionEffect(new PotionEffect(Potion.resistance.id,12,1,true));
                }
            }
            if(age==100 || age==500)worldObj.playSoundEffect(posX,posY,posZ,"portal.travel",.34F,age==100?1.45F:.85F);
            if(launchAt(age)) {
                EntityLivingBase t=acquire(age<500?35:45,false);
                dataWatcher.updateObject(18,t==null?-1:t.getEntityId());
                if(t!=null)rain.add(new Fall(t,age));
            }
            if(age==1300){
                acquire(35,true);
                worldObj.playSoundEffect(posX,posY,posZ,"ambient.weather.thunder",1.5F,.74F);
                worldObj.playSoundEffect(posX,posY,posZ,"random.explode",1.8F,.58F);
            }
            if(age%20==0)dataWatcher.updateObject(19,age);
        } else {
            int server=dataWatcher.getWatchableObjectInt(19);
            if(server>0 && Math.abs(age-server)>22)age=server;
            if(server>=1200 && !released){
                released=true;age=server;
                com.greyhat.dark_grey.DarkGrey.proxy.ignisReleased(dataWatcher.getWatchableObjectInt(20),server);
            }
            if(launchAt(age)){
                Entity e=worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(18));
                if(e instanceof EntityLivingBase)rain.add(new Fall((EntityLivingBase)e,age));
            }
        }
        // Finish already-launched meteors on their original flight paths. No new cast after 60s.
        for(int i=rain.size()-1;i>=0;i--)if(rain.get(i).step())rain.remove(i);
        if(age>=1330)setDead();
    }

    public final class Fall {
        public final boolean meteor;
        private EntityLivingBase target;
        private double aimX,aimY,aimZ;
        public int impactAge=-1;
        public double floorY;
        public int fadeTicks(){return meteor?14:8;}
        private void aimAt(EntityLivingBase t){
            aimX=t.posX;aimZ=t.posZ;floorY=t.boundingBox.minY;
            aimY=floorY+t.height*.55;
        }
        public double x,y,z,lx,ly,lz;
        public int ticks;
        // Local flight history only. 12 samples in a ring, no particles or trail packets on the server.
        public final double[] tail;
        Fall(EntityLivingBase t,int time) {
            meteor=time>=500;target=t;aimAt(t);
            tail=meteor && worldObj.isRemote?new double[36]:null;
            double a=time*2.39996,d=(meteor?42:32)*(.32+.64*Math.abs(Math.cos(time*.43)));
            x=posX+Math.cos(a)*d;z=posZ+Math.sin(a)*d;y=posY+70;
        }
        boolean step(){
            if(impactAge>=0){
                // Keep the last interpolation interval, then draw the impact without a second hit.
                if(++impactAge==1){
                    for(int j=0;j<(meteor?12:4);j++){
                        double a=j*2.4;
                        worldObj.spawnParticle(j%4==0?"smoke":"flame",x,y,z,Math.cos(a)*.18,.07+j%4*.07,Math.sin(a)*.18);
                    }
                }
                return impactAge>fadeTicks();
            }
            if(target!=null && (!target.isEntityAlive() || target.worldObj!=worldObj)){
                // A faster hit may have killed the target. Finish this visual at the last known point.
                if(!worldObj.isRemote)return true;
                target=null;
            }
            if(target!=null)aimAt(target);
            lx=x;ly=y;lz=z;
            if(tail!=null){
                int i=ticks%12*3;
                tail[i]=x;tail[i+1]=y;tail[i+2]=z;
            }
            int span=meteor?METEOR_TICKS:RAIN_TICKS;
            // Begin high above the column and accelerate, always reaching the target on the final tick.
            double progress=ticks/(double)span,next=(ticks+1.)/span;
            double f=meteor?(next-progress)*(.42+.58*(progress+next))/((1-progress)*(1+.58*progress)):1.0/(span-ticks);
            if(ticks+1==span)f=1;
            x+=(aimX-x)*f;y+=(aimY-y)*f;z+=(aimZ-z)*f;
            ++ticks;
            boolean blocked=false;
            if(!meteor) {
                MovingObjectPosition wall=worldObj.func_147447_a(Vec3.createVectorHelper(lx,ly,lz),
                    Vec3.createVectorHelper(x,y,z),false,true,false);
                if(wall!=null){x=wall.hitVec.xCoord;y=wall.hitVec.yCoord;z=wall.hitVec.zCoord;floorY=y;blocked=true;}
            }
            if(!blocked && ticks<span)return false;
            if(worldObj.isRemote) {
                impactAge=0;
                return false;
            } else if(!blocked && inside(target,meteor?45:35) && EntityMantleWave.enemy(caster,target)){
                strike(target,meteor?500:200,1);
                if(age%12==11)worldObj.playSoundEffect(x,y,z,meteor?"random.explode":"fire.ignite",.42F,meteor?.85F:1.2F);
            }
            return true;
        }
    }
}
