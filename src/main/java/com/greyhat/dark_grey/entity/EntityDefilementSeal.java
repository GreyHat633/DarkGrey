package com.greyhat.dark_grey.entity;

import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.item.ItemDepthRelic;
import cpw.mods.fml.common.registry.IThrowableEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;

/** Slow physical paper charm. Acquire once, then steer and test only the swept segment. */
public final class EntityDefilementSeal extends Entity implements IThrowableEntity {
    private EntityPlayer owner;
    private EntityLivingBase target;
    private ItemStack source;
    private int age;
    public EntityDefilementSeal(World w){super(w);setSize(.24F,.24F);noClip=true;}
    public EntityDefilementSeal(EntityPlayer p,ItemStack s){
        this(p.worldObj);owner=p;source=s;
        setPosition(p.posX,p.posY+p.getEyeHeight()-.16,p.posZ);
        Vec3 v=p.getLookVec();
        motionX=v.xCoord*.1;motionY=v.yCoord*.1;motionZ=v.zCoord*.1;
        target=EntityAbyssPage.aimed(p,p,20,.8660254);
    }
    public Entity getThrower(){return owner;}
    public void setThrower(Entity e){if(e instanceof EntityPlayer)owner=(EntityPlayer)e;}
    protected void entityInit(){}
    protected void writeEntityToNBT(NBTTagCompound tag){}
    protected void readEntityFromNBT(NBTTagCompound tag){setDead();}
    private void steer(){
        if(target==null)return;
        if(!target.isEntityAlive() || target.worldObj!=worldObj){target=null;return;}
        double x=target.posX-posX,y=(target.boundingBox.minY+target.boundingBox.maxY)*.5-posY,z=target.posZ-posZ;
        double d=Math.sqrt(x*x+y*y+z*z);
        if(d<.001)return;
        x=motionX*.84+x*.016/d;y=motionY*.84+y*.016/d;z=motionZ*.84+z*.016/d;
        double k=.1/Math.sqrt(x*x+y*y+z*z);
        motionX=x*k;motionY=y*k;motionZ=z*k;
    }
    public void onUpdate(){
        super.onUpdate();
        if(worldObj.isRemote){setPosition(posX+motionX,posY+motionY,posZ+motionZ);return;}
        if(owner==null || !owner.isEntityAlive() || owner.worldObj!=worldObj){setDead();return;}
        steer();
        Vec3 start=Vec3.createVectorHelper(posX,posY,posZ),end=start.addVector(motionX,motionY,motionZ);
        MovingObjectPosition wall=RelicCombat.blockHit(worldObj,start,end);
        if(wall!=null)end=wall.hitVec;
        EntityLivingBase hit=null;
        AxisAlignedBB box=boundingBox.addCoord(motionX,motionY,motionZ).expand(.2,.2,.2);
        for(Object o:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,box)){
            EntityLivingBase e=(EntityLivingBase)o;
            if(!EntityMantleWave.enemy(owner,e))continue;
            AxisAlignedBB bounds=e.boundingBox.expand(.12,.12,.12);
            if(bounds.isVecInside(start)){hit=e;end=start;break;}
            MovingObjectPosition touch=bounds.calculateIntercept(start,end);
            if(touch!=null){hit=e;end=touch.hitVec;}
        }
        setPosition(end.xCoord,end.yCoord,end.zCoord);
        if(hit!=null){
            DamageSource damage=new EntityDamageSourceIndirect("indirectMagic",this,owner).setProjectile();
            if(RPGDamageSources.dealDamageWithoutInvulnerability(hit,damage,75F)){
                for(ItemStack stack:owner.inventory.mainInventory)if(stack==source && stack!=null){
                    ItemDepthRelic.gainFilth(stack);break;
                }
            }
        }
        if(hit!=null || wall!=null || ++age>=200)setDead();
    }
}
