package com.greyhat.dark_grey.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraft.nbt.NBTTagCompound;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.ChaosMark;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** The cloud follows its host. Remaining rain stays over the last position if the host dies. */
public final class EntityCorrosiveRain extends Entity implements IEntityAdditionalSpawnData {
    private EntityPlayer caster;
    private int targetId;
    public static final float DAMAGE=5F;
    public int age;
    public EntityCorrosiveRain(World w){super(w);setSize(4,1);noClip=true;ignoreFrustumCheck=true;}
    public EntityCorrosiveRain(EntityPlayer p,EntityLivingBase e){
        this(p.worldObj);caster=p;targetId=e.getEntityId();follow(e);
    }
    private void follow(Entity e){setPosition(e.posX,e.boundingBox.minY+12,e.posZ);}
    public void writeSpawnData(ByteBuf b){b.writeInt(targetId);b.writeByte(age);}
    public void readSpawnData(ByteBuf b){targetId=b.readInt();age=b.readUnsignedByte();}
    protected void entityInit(){}
    protected void writeEntityToNBT(NBTTagCompound n){}
    protected void readEntityFromNBT(NBTTagCompound n){setDead();}
    public static boolean pulse(int age){return age>0 && age<=100 && age%4==0;}
    public static boolean canTarget(EntityPlayer shooter,EntityLivingBase target){
        return com.greyhat.dark_grey.combat.NeutralTargets.canTarget(shooter,target);
    }
    // Vanilla applies an impulse during attackEntityFrom. Preserve only the motion that
    // existed before this rain pulse, including any knockback from another attack.
    static boolean rainHit(EntityLivingBase target,DamageSource source){
        double vx=target.motionX,vy=target.motionY,vz=target.motionZ;
        boolean sync=target.velocityChanged,air=target.isAirBorne;
        World before=target.worldObj;
        try {
            return RPGDamageSources.dealDamageWithoutInvulnerability(target,source,DAMAGE);
        } finally {
            if(target.worldObj==before){
                target.motionX=vx;
                target.motionY=vy;
                target.motionZ=vz;
                target.velocityChanged=sync;
                target.isAirBorne=air;
            }
        }
    }
    @Override public void onUpdate(){
        super.onUpdate();++age;
        Entity host=worldObj.getEntityByID(targetId);
        if(host!=null && host.isEntityAlive())follow(host);
        if(!worldObj.isRemote){
            if(caster==null || caster.worldObj!=worldObj){setDead();return;}
            if(pulse(age)){
                AxisAlignedBB box=AxisAlignedBB.getBoundingBox(posX-2,posY-12,posZ-2.5,posX+2,posY+.001,posZ+2.5);
                DamageSource src=new EntityDamageSourceIndirect("corrosive_rain",this,caster).setProjectile();
                for(Object obj:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,box)){
                    EntityLivingBase t=(EntityLivingBase)obj;
                    if(Math.abs(t.posX-posX)>2 || Math.abs(t.posZ-posZ)>2.5 || !canTarget(caster,t))continue;
                    if(rainHit(t,src) && t.isEntityAlive()){
                        MarkManager.apply(t,"poison",2,caster);
                        ChaosMark.expose(t,caster);
                    }
                }
            }
        }
        if(age>=100)setDead();
    }
}
