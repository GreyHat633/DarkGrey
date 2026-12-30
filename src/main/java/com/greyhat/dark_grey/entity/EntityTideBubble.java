package com.greyhat.dark_grey.entity;

import com.greyhat.dark_grey.block.BlockTideBloom;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.api.MarkApplyContext;
import com.greyhat.dark_grey.mark.type.DepthMark;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;

/** Only the projectile moves. The server owns collision, damage and the mark. */
public final class EntityTideBubble extends Entity implements IEntityAdditionalSpawnData {
    public static final float DAMAGE = 5F;
    private static final double SPEED = .24;
    private static final int LIFETIME = 50;
    private EntityLivingBase locked;
    private int targetId;
    private boolean spine;
    public boolean isSpine(){return spine;}
    public static EntityTideBubble spine(World w,double x,double y,double z,EntityLivingBase t){
        EntityTideBubble bolt=new EntityTideBubble(w,x,y,z,t);
        bolt.spine=true;
        double k=.68/Math.max(.01,Math.sqrt(distanceSq(t,x,y,z)));
        bolt.motionX=(t.posX-x)*k;bolt.motionY=(center(t)-y)*k;bolt.motionZ=(t.posZ-z)*k;
        return bolt;
    }

    public EntityTideBubble(World w) {
        super(w);
        setSize(.28F,.28F);
        noClip=true;
    }
    public EntityTideBubble(World w,double x,double y,double z,EntityLivingBase t) {
        this(w);
        setPosition(x,y,z);
        locked=t;
        targetId=t.getEntityId();
    }
    public static boolean eligible(EntityLivingBase t) {
        if (t==null || !t.isEntityAlive()) return false;
        if (t instanceof EntityPlayer) {
            EntityPlayer p=(EntityPlayer)t;
            if (p.capabilities.disableDamage || p.capabilities.isCreativeMode) return false;
        } else if (!(t instanceof IMob)) return false;
        return t.isInsideOfMaterial(Material.water);
    }
    private static double center(EntityLivingBase t) {
        return (t.boundingBox.minY+t.boundingBox.maxY)*.5;
    }
    public static double distanceSq(EntityLivingBase t,double x,double y,double z) {
        double dx=t.posX-x,dy=center(t)-y,dz=t.posZ-z;
        return dx*dx+dy*dy+dz*dz;
    }
    @Override protected void entityInit() {}
    @Override protected void writeEntityToNBT(NBTTagCompound n) {}
    @Override protected void readEntityFromNBT(NBTTagCompound n) { setDead(); }
    @Override public void writeSpawnData(ByteBuf b) { b.writeInt(targetId);
        if(spine)b.writeDouble(motionX).writeDouble(motionY).writeDouble(motionZ); }
    @Override public void readSpawnData(ByteBuf b) { targetId=b.readInt();
        if(b.readableBytes()==24){spine=true;motionX=b.readDouble();motionY=b.readDouble();motionZ=b.readDouble();} }

    private void pop() {
        if (!worldObj.isRemote) worldObj.setEntityState(this,(byte)17);
        setDead();
    }

    @SideOnly(Side.CLIENT) @Override public void handleHealthUpdate(byte state) {
        if (state!=17) { super.handleHealthUpdate(state); return; }
        for (int i=0;i<10;i++) {
            double a=Math.PI*.2*i;
            worldObj.spawnParticle("bubble",posX+.1*Math.sin(a),posY,posZ+.1*Math.cos(a),
                .09*Math.sin(a),.03+rand.nextFloat()*.06,.09*Math.cos(a));
        }
    }
    @Override public void onUpdate() {
        super.onUpdate();
        if (ticksExisted>(spine?18:LIFETIME)) { pop(); return; }
        Entity current=worldObj.getEntityByID(targetId);
        if (worldObj.isRemote) {
            if (!(current instanceof EntityLivingBase)) return;
            locked=(EntityLivingBase)current;
        } else if (current!=locked || !eligible(locked)) {
            pop();
            return;
        }
        double dx=locked.posX-posX,dy=center(locked)-posY,dz=locked.posZ-posZ;
        double scale=SPEED/Math.max(SPEED,Math.sqrt(dx*dx+dy*dy+dz*dz));
        if(!spine){motionX=dx*scale; motionY=dy*scale; motionZ=dz*scale;}
        Vec3 from=Vec3.createVectorHelper(posX,posY,posZ);
        Vec3 to=from.addVector(motionX,motionY,motionZ);
        if (worldObj.isRemote) {
            if ((ticksExisted&1)==0) worldObj.spawnParticle("bubble",posX,posY,posZ,-motionX*.04,.025,-motionZ*.04);
            setPosition(to.xCoord,to.yCoord,to.zCoord);
            return;
        }
        AxisAlignedBB body=locked.boundingBox;
        MovingObjectPosition hit=body.calculateIntercept(from,to);
        boolean touches=hit!=null || body.isVecInside(from);
        if (body.isVecInside(from)) to=from;
        else if (hit!=null) to=hit.hitVec;
        int x=MathHelper.floor_double(to.xCoord),y=MathHelper.floor_double(to.yCoord),z=MathHelper.floor_double(to.zCoord);
        if (!worldObj.blockExists(x,y,z)) { pop(); return; }
        MovingObjectPosition wall=worldObj.func_147447_a(from,to,false,true,false);
        if (wall!=null) {
            setPosition(wall.hitVec.xCoord,wall.hitVec.yCoord,wall.hitVec.zCoord);
            pop();
            return;
        }
        if (worldObj.getBlock(x,y,z).getMaterial()!=Material.water) {
            pop();
            return;
        }
        setPosition(to.xCoord,to.yCoord,to.zCoord);
        if (touches) {
            DamageSource damage=new DamageSource(spine?"bolt_fern":BlockTideBloom.ID).setProjectile();
            if (locked.attackEntityFrom(damage,spine?6F:DAMAGE) && !spine && locked.isEntityAlive()) {
                MarkManager.apply(locked,DepthMark.PRESSURE,new MarkApplyContext.Builder()
                    .applicationId(BlockTideBloom.ID).worldTime(worldObj.getTotalWorldTime())
                    .requestedStacks(1).refreshDuration(true).build());
            }
            pop();
        }
    }
}
