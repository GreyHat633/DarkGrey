package com.greyhat.dark_grey.combat;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentSuspendedClockhand;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

/** A snapshot of targets at cast time. Each world keeps ticking, including the caster and the network. */
public final class ClockStop {
    public static final int TICKS=100, RADIUS=20;
    private static final Map<Entity,Pause> SERVER=new IdentityHashMap<>(), CLIENT=new IdentityHashMap<>();
    private static EntityLivingBase applying;
    private static DamageSource source;
    private ClockStop() {}

    public static void register() {
        ClockStop hooks=new ClockStop();
        MinecraftForge.EVENT_BUS.register(hooks);
        FMLCommonHandler.instance().bus().register(hooks);
    }

    private static final class Hit {
        final DamageSource from;
        final float amount;
        final ItemStack clock;
        Hit(DamageSource damage,float value) {
            from=damage; amount=value;
            Entity e=damage.getEntity();
            ItemStack item=e instanceof EntityPlayer && damage.getSourceOfDamage()==e ?
                ((EntityPlayer)e).getHeldItem():null;
            clock=item!=null && item.getItem() instanceof IRPGItemContainer &&
                "suspended_clockhand".equals(((IRPGItemContainer)item.getItem()).getRpgItemId())?item:null;
        }
    }

    private static final class Pause {
        final Entity e;
        final World world;
        final double x,y,z,vx,vy,vz;
        final float yaw,pitch;
        long until;
        List<Hit> hits;

        Pause(Entity e,long until) {
            this.e=e; world=e.worldObj; x=e.posX;y=e.posY;z=e.posZ;
            vx=e.motionX;vy=e.motionY;vz=e.motionZ;
            yaw=e.rotationYaw;pitch=e.rotationPitch;
            this.until=until;
            if(e instanceof EntityPlayer) ((EntityPlayer)e).clearItemInUse();
            hold();
        }

        void hold() {
            if(e instanceof EntityPlayer) {
                EntityPlayer p=(EntityPlayer)e;
                p.moveForward=0; p.moveStrafing=0;
                if(p.isUsingItem()) p.clearItemInUse();
                if(p instanceof EntityPlayerMP && p.getDistanceSq(x,y,z)>.0625)
                    ((EntityPlayerMP)p).playerNetServerHandler.setPlayerLocation(x,y,z,yaw,pitch);
            }
            if(e.posX!=x || e.posY!=y || e.posZ!=z) e.setPosition(x,y,z);
            e.prevPosX=e.lastTickPosX=x; e.prevPosY=e.lastTickPosY=y; e.prevPosZ=e.lastTickPosZ=z;
            e.rotationYaw=e.prevRotationYaw=yaw; e.rotationPitch=e.prevRotationPitch=pitch;
            e.motionX=e.motionY=e.motionZ=0;
        }

        void release() {
            if(e.isDead || e.worldObj!=world) return;
            e.motionX=vx; e.motionY=vy; e.motionZ=vz;
            if(!world.isRemote) e.velocityChanged=true;
            if(hits==null || world.isRemote || !(e instanceof EntityLivingBase)) return;
            EntityLivingBase target=(EntityLivingBase)e;
            // Replay on this tick with the original attribution. Each queued hit already passed
            // the mod's offensive modifiers. Vanilla armor, absorption and death still apply.
            for(Hit hit:hits) {
                if(!target.isEntityAlive()) break;
                applying=target;source=hit.from;
                try {
                    target.hurtResistantTime=0;
                    target.attackEntityFrom(hit.from,hit.amount);
                    if(!target.isEntityAlive()) ComponentSuspendedClockhand.rewardDelayedKill(hit.clock);
                } finally { applying=null; source=null; }
            }
        }
    }

    public static boolean settling(EntityLivingBase e,DamageSource from) {
        return applying==e && source==from;
    }

    private static Map<Entity,Pause> map(World w) { return w.isRemote?CLIENT:SERVER; }
    public static boolean frozen(Entity e) {
        return e!=null && e.worldObj!=null && map(e.worldObj).containsKey(e);
    }

    /** Entry point for World.updateEntityWithOptionalForce. Never skip a player's network tick. */
    public static boolean skipUpdate(Object object) {
        if(!(object instanceof Entity) || object instanceof EntityPlayer) return false;
        Entity e=(Entity)object;
        if(e.isDead || e.worldObj==null) return false;
        Map<Entity,Pause> state=map(e.worldObj);
        return !state.isEmpty() && state.containsKey(e)
            && (!(e instanceof EntityLivingBase) || ((EntityLivingBase)e).isEntityAlive());
    }

    private static void pause(Entity e,long end) {
        Map<Entity,Pause> state=map(e.worldObj);
        Pause old=state.get(e);
        if(old==null) state.put(e,new Pause(e,end));
        else old.until=Math.max(old.until,end);
    }

    public static void cast(EntityPlayer owner) {
        World w=owner.worldObj;
        if(w.isRemote) return;
        double x=owner.posX,y=owner.boundingBox.minY+owner.height*.5,z=owner.posZ;
        long end=w.getTotalWorldTime()+TICKS;
        int[] ids=new int[32];
        int count=0;
        WeaponBurstMessage.impact(w,WeaponBurstMessage.CLOCK,x,y,z,RADIUS);
        w.playSoundEffect(x,y,z,"dark_grey:clock.tower",.55F,.8F);
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(x-RADIUS,y-RADIUS,z-RADIUS,x+RADIUS,y+RADIUS,z+RADIUS);
        for(Object obj:w.getEntitiesWithinAABBExcludingEntity(owner,box)) {
            Entity e=(Entity)obj;
            if(e==owner || e.isDead || e.boundingBox==null) continue;
            AxisAlignedBB b=e.boundingBox;
            double dx=Math.max(0,Math.max(b.minX-x,x-b.maxX)),dy=Math.max(0,Math.max(b.minY-y,y-b.maxY));
            double dz=Math.max(0,Math.max(b.minZ-z,z-b.maxZ));
            if(dx*dx+dy*dy+dz*dz>RADIUS*RADIUS) continue;
            if(e instanceof EntityLivingBase) {
                EntityLivingBase target=(EntityLivingBase)e;
                if(!target.isEntityAlive() || !CombatTargeting.canDamage(owner,target,false)) continue;
            } else if(!KingdomCombat.projectile(e) || e.onGround) continue;
            pause(e,end);
            ids[count++]=e.getEntityId();
            if(count==ids.length) { WeaponBurstMessage.stasis(w,x,y,z,ids,count); count=0; }
        }
        if(count>0) WeaponBurstMessage.stasis(w,x,y,z,ids,count);
    }

    public static void mirror(World w,int[] ids) {
        if(!w.isRemote || ids==null) return;
        for(int id:ids) {
            Entity e=w.getEntityByID(id);
            if(e!=null && !e.isDead) pause(e,w.getTotalWorldTime()+TICKS);
        }
    }

    public static void tick(World w) {
        Map<Entity,Pause> state=map(w);
        if(state.isEmpty()) return;
        long now=w.getTotalWorldTime();
        List<Pause> due=null;
        for(Iterator<Pause> it=state.values().iterator();it.hasNext();) {
            Pause p=it.next();
            if(p.world!=w) continue;
            if(p.e.isDead || p.e.worldObj!=w) { it.remove();continue; }
            if(now>=p.until || !(p.e instanceof EntityPlayer) && !p.e.addedToChunk) {
                it.remove();
                if(due==null) due=new ArrayList<>();
                due.add(p);
            } else {
                p.hold();
                if(!(p.e instanceof EntityPlayer) && p.e.hurtResistantTime>0) p.e.hurtResistantTime--;
            }
        }
        if(due!=null) for(Pause p:due) p.release();
    }

    @SubscribeEvent public void server(TickEvent.WorldTickEvent e) {
        if(e.phase==TickEvent.Phase.END && !e.world.isRemote) tick(e.world);
    }
    @SubscribeEvent public void player(TickEvent.PlayerTickEvent e) {
        Pause p=map(e.player.worldObj).get(e.player);
        if(p!=null && p.world==e.player.worldObj && e.player.isEntityAlive()) p.hold();
    }
    @SubscribeEvent public void leave(PlayerEvent.PlayerLoggedOutEvent e) { forgetPlayer(e.player); }
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { forgetPlayer(e.player); }
    private static void forgetPlayer(EntityPlayer player) {
        Pause p=map(player.worldObj).remove(player);
        if(p!=null) p.release();
    }
    @SubscribeEvent public void unload(WorldEvent.Unload event) {
        Map<Entity,Pause> state=map(event.world);
        for(Iterator<Pause> it=state.values().iterator();it.hasNext();) if(it.next().world==event.world) it.remove();
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST) public void interact(PlayerInteractEvent e) {
        if(frozen(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void use(PlayerUseItemEvent.Start e) {
        if(frozen(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void swing(AttackEntityEvent e) {
        if(frozen(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void attack(LivingAttackEvent e) {
        if(!settling(e.entityLiving,e.source) && frozen(e.source.getSourceOfDamage())) e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void defer(LivingHurtEvent e) {
        if(e.entityLiving.worldObj.isRemote || e.ammount<=0 || settling(e.entityLiving,e.source)
            || RPGDamageSources.isFoolsHangingDamage(e.source) || e.source==DamageSource.outOfWorld) return;
        Pause pause=SERVER.get(e.entityLiving);
        if(pause==null) return;
        if(pause.hits==null) pause.hits=new ArrayList<>();
        pause.hits.add(new Hit(e.source,e.ammount));
        e.ammount=0;
        e.setCanceled(true);
    }
}
