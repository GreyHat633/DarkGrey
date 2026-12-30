package com.greyhat.dark_grey.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.*;
import net.minecraft.world.World;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.type.ChaosMark;

public final class EntityFissionFlask extends EntityThrowable {
    public EntityFissionFlask(World w){super(w);}
    public EntityFissionFlask(EntityPlayer p){super(p.worldObj,p);}
    @Override public void onUpdate(){super.onUpdate();if(ticksExisted>180)setDead();}
    @Override protected void onImpact(MovingObjectPosition hit) {
        if(worldObj.isRemote || isDead || hit.entityHit==getThrower() && hit.entityHit!=null)return;
        if(!(getThrower() instanceof EntityPlayer)){setDead();return;}
        EntityPlayer p=(EntityPlayer)getThrower();
        if(hit.hitVec!=null)setPosition(hit.hitVec.xCoord,hit.hitVec.yCoord,hit.hitVec.zCoord);
        DamageSource src=new EntityDamageSourceIndirect("fission_flask",this,p).setProjectile();
        for(Object obj:worldObj.getEntitiesWithinAABB(EntityLivingBase.class,boundingBox.expand(5,5,5))){
            EntityLivingBase t=(EntityLivingBase)obj;
            if(t.getDistanceSqToEntity(this)>25 || !com.greyhat.dark_grey.combat.NeutralTargets.canTarget(p,t))continue;
            if(RPGDamageSources.dealIndependentProjectileDamage(t,src,45))ChaosMark.expose(t,p);
        }
        worldObj.playSoundEffect(posX,posY,posZ,"random.glass",.8F,.77F);
        EntityRelicWave.visual(p,8,posX,posY,posZ);
        setDead();
    }
}
