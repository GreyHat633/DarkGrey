package com.greyhat.dark_grey.combat;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.entity.EntityMadokaArrow;
import com.greyhat.dark_grey.network.WeaponBurstMessage;
import com.greyhat.dark_grey.util.SplashRecursionGuard;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;

/** 一支定位箭只建立一个固定雨区。服务端每秒查一次目标，客户端独立绘制所有光束。 */
public final class CycleRain {
    private static final Map<EntityPlayer,CycleRain> ACTIVE = new IdentityHashMap<>();
    public static final double SEAL_HEIGHT = 200;
    public static final int RAIN_HEIGHT = 60;
    private static final String UNTIL = "DarkGreyCycleRainUntil";
    private static final double RANGE = 64, SPEED = 3.1, MISS_RADIUS = 50;
    private final EntityPlayer owner;
    private final World world;
    private final EntityMadokaArrow arrow;
    private final float damage, radius;
    private final int seconds;
    private final Vec3 look;
    private final long fired;
    private long start;
    private int pulses;
    private double flown;
    private Vec3 center;

    private CycleRain(EntityPlayer p,float power,float size,int duration) {
        owner=p;
        world=p.worldObj;
        damage=power;
        radius=size;
        seconds=duration;
        fired=world.getTotalWorldTime();
        look=p.getLookVec().normalize();
        arrow=new EntityMadokaArrow(world,p,3,0);
        arrow.markRain();
        arrow.setPosition(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        aim(SPEED);
    }

    public static boolean busy(EntityPlayer p) {
        if (!p.worldObj.isRemote) return ACTIVE.containsKey(p);
        long remaining=p.getEntityData().getLong(UNTIL)-p.worldObj.getTotalWorldTime();
        return remaining>0 && remaining<=300;
    }

    public static void localLock(EntityPlayer p,int ticks) {
        if (p.worldObj.isRemote) p.getEntityData().setLong(UNTIL,p.worldObj.getTotalWorldTime()+ticks);
    }

    public static boolean launch(EntityPlayer p,float damage,float radius,int seconds) {
        if (p.worldObj.isRemote || busy(p)) return false;
        CycleRain rain=new CycleRain(p,damage,radius,seconds);
        ACTIVE.put(p,rain);
        if (!p.worldObj.spawnEntityInWorld(rain.arrow)) {
            ACTIVE.remove(p);
            return false;
        }
        WeaponBurstMessage.rain(p,p.posX,p.posY,p.posZ,0,40);
        return true;
    }

    /** 满蓄力直接确定雨区；箭只用于伤害归属，不生成飞行实体。 */
    public static boolean releaseRandom(EntityPlayer p,float damage,float radius,int seconds) {
        if (p.worldObj.isRemote || busy(p)) return false;
        CycleRain rain=new CycleRain(p,damage,radius,seconds);
        ACTIVE.put(p,rain);
        rain.miss();
        return true;
    }

    private void aim(double speed) {
        arrow.motionX=look.xCoord*speed;
        arrow.motionY=look.yCoord*speed;
        arrow.motionZ=look.zCoord*speed;
    }

    private static CycleRain find(EntityMadokaArrow arrow) {
        CycleRain rain=ACTIVE.get(arrow.getThrower());
        return rain!=null && rain.arrow==arrow && rain.center==null ? rain : null;
    }

    // 保留原版弹射物的实体和方块碰撞，最后一步截短，防止飞越 64 格。
    public static boolean prepare(EntityMadokaArrow a) {
        CycleRain rain=find(a);
        if (rain==null) return false;
        double step=Math.min(SPEED,RANGE-rain.flown);
        rain.aim(step);
        if (!a.worldObj.blockExists((int)Math.floor(a.posX+a.motionX),64,(int)Math.floor(a.posZ+a.motionZ))) {
            rain.miss();
            return false;
        }
        rain.flown+=step;
        return true;
    }

    public static void afterFlight(EntityMadokaArrow a) {
        CycleRain rain=find(a);
        if (rain!=null && rain.flown>=RANGE-1e-6) rain.miss();
    }

    public static void land(EntityMadokaArrow a,MovingObjectPosition hit) {
        CycleRain rain=find(a);
        if (rain==null) return;
        Entity e=hit.entityHit;
        if (e!=null) rain.begin(e.posX,e.boundingBox.minY,e.posZ);
        else if (hit.hitVec!=null) rain.begin(hit.hitVec.xCoord,hit.hitVec.yCoord,hit.hitVec.zCoord);
        else rain.miss();
    }

    // 以判定射空时的玩家为圆心，按面积均匀取样。仅查已加载的地表，不强制加载区块。
    private void miss() {
        for (int i=0;i<16;i++) {
            double angle=world.rand.nextDouble()*Math.PI*2;
            double distance=MISS_RADIUS*Math.sqrt(world.rand.nextDouble());
            double x=owner.posX+distance*Math.cos(angle),z=owner.posZ+distance*Math.sin(angle);
            int bx=(int)Math.floor(x), bz=(int)Math.floor(z);
            if (!world.blockExists(bx,64,bz)) continue;
            int y=world.getTopSolidOrLiquidBlock(bx,bz);
            if (y<=0) continue;
            begin(x,y,z);
            return;
        }
        // 虚空世界仍保留一个随机雨区。
        double angle=world.rand.nextDouble()*Math.PI*2;
        double r=MISS_RADIUS*Math.sqrt(world.rand.nextDouble());
        begin(owner.posX+r*Math.cos(angle),owner.boundingBox.minY,owner.posZ+r*Math.sin(angle));
    }

    private void begin(double x,double y,double z) {
        center=Vec3.createVectorHelper(x,y,z);
        start=world.getTotalWorldTime();
        arrow.setDead();
        WeaponBurstMessage.rain(owner,x,y,z,radius,20*seconds);
        world.playSoundEffect(x,y,z,"mob.enderdragon.growl",.13F,1.36F);
    }

    private void pulse() {
        double x=center.xCoord,y=center.yCoord,z=center.zCoord;
        AxisAlignedBB area=AxisAlignedBB.getBoundingBox(x-radius,y-3,z-radius,x+radius,y+RAIN_HEIGHT,z+radius);
        DamageSource source=RPGDamageSources.causeArrowDamage(arrow,owner);
        boolean prior=SplashRecursionGuard.isProcessingSplash();
        SplashRecursionGuard.setProcessingSplash(true);
        try {
            for (Object obj:world.getEntitiesWithinAABB(EntityLivingBase.class,area)) {
                EntityLivingBase e=(EntityLivingBase)obj;
                double dx=e.posX-x,dz=e.posZ-z;
                if (dx*dx+dz*dz>radius*radius || !e.isEntityAlive() || !CombatTargeting.canDamage(owner,e,false)) continue;
                RPGDamageSources.dealIndependentProjectileDamage(e,source,damage);
            }
        } finally {
            SplashRecursionGuard.setProcessingSplash(prior);
        }
    }

    private void tick() {
        if (ACTIVE.get(owner)!=this) return;
        if (!owner.isEntityAlive() || owner.worldObj!=world) {
            stop(owner);
            return;
        }
        long now=world.getTotalWorldTime();
        if (center==null) {
            if (!arrow.isDead && now-fired<32) return;
            miss();
        }
        long age=now-start;
        if (age>=20*seconds || age<0) {
            stop(owner);
            return;
        }
        if (pulses<seconds && age>=pulses*20) {
            pulses++;
            pulse();
        }
    }

    private static void stop(EntityPlayer p) {
        if (p.worldObj.isRemote) return;
        CycleRain rain=ACTIVE.remove(p);
        if (rain==null) return;
        if (!rain.arrow.isDead) rain.arrow.setDead();
        WeaponBurstMessage.rain(p,p.posX,p.posY,p.posZ,0,0);
    }

    public static void register() {
        Events events=new Events();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    public static final class Events {
        @SubscribeEvent public void end(TickEvent.ServerTickEvent e) {
            if (e.phase!=TickEvent.Phase.END || ACTIVE.isEmpty()) return;
            // 伤害回调可能同步触发另一名施法者的死亡。
            for (CycleRain rain:new ArrayList<>(ACTIVE.values())) rain.tick();
        }
        @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e) { stop(e.player); }
        @SubscribeEvent public void change(PlayerEvent.PlayerChangedDimensionEvent e) { stop(e.player); }
        @SubscribeEvent public void death(LivingDeathEvent e) {
            if (e.entityLiving instanceof EntityPlayer) stop((EntityPlayer)e.entityLiving);
        }
        @SubscribeEvent public void unload(WorldEvent.Unload e) {
            if (!e.world.isRemote) ACTIVE.values().removeIf(rain -> rain.world==e.world);
        }
    }
}
