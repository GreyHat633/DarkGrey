package com.greyhat.dark_grey.combat;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import com.greyhat.dark_grey.network.FrostMessage;
import static com.greyhat.dark_grey.combat.FrostPath.*;

/** A combo owns one original stroke. Walking and looking around cannot redirect its detonations. */
public final class FrostCombat {
    private static final String NEXT="DarkGreyFrostReady";
    private static final Map<EntityPlayer,Combo> ACTIVE=new IdentityHashMap<>();
    private static final Map<EntityPlayerMP,Integer> INPUT=new ConcurrentHashMap<>();

    private static final class Combo {
        final World world;
        final int slot;
        FrostPath path;
        int phase, nextBlast;
        long since;
        Combo(EntityPlayer p,FrostPath stroke) {
            world=p.worldObj; slot=p.inventory.currentItem; path=stroke;
        }
        boolean valid(EntityPlayer p) {
            return p.worldObj==world && p.isEntityAlive() && !p.isRiding() && holding(p) && p.inventory.currentItem==slot;
        }
    }
    public static void register() {
        FrostCombat instance=new FrostCombat();
        FMLCommonHandler.instance().bus().register(instance);
        MinecraftForge.EVENT_BUS.register(instance);
    }
    public static boolean holding(EntityPlayer p) {
        ItemStack s=p.getCurrentEquippedItem();
        return s!=null && s.getItem() instanceof IRPGItemContainer
            && "frost_chord".equals(((IRPGItemContainer)s.getItem()).getRpgItemId());
    }
    public static void enqueue(EntityPlayerMP p,int step) {
        if(p!=null) INPUT.put(p,step);
    }
    private static boolean clear(EntityPlayer p,double x,double y,double z) {
        if(y<0 || Math.abs(x)>=29999984 || Math.abs(z)>=29999984) return false;
        AxisAlignedBB body=p.boundingBox.getOffsetBoundingBox(x-p.posX,y-p.boundingBox.minY,z-p.posZ);
        return p.worldObj.checkChunksExist((int)Math.floor(body.minX),0,(int)Math.floor(body.minZ),
            (int)Math.floor(body.maxX),255,(int)Math.floor(body.maxZ))
            && p.worldObj.func_147461_a(body.contract(.001,.001,.001)).isEmpty();
    }
    private static void move(EntityPlayerMP p,double x,double y,double z) {
        p.motionX=p.motionY=p.motionZ=0;
        p.fallDistance=0;
        p.playerNetServerHandler.setPlayerLocation(x,y,z,p.rotationYaw,p.rotationPitch);
    }
    private static void phase(EntityPlayerMP p,Combo c,int phase,int[] marks) {
        phaseStart(c,phase);
        FrostMessage m=new FrostMessage(p.getEntityId(),p.dimension,phase,c.path,marks);
        DarkGrey.NETWORK.sendToAllAround(m,new NetworkRegistry.TargetPoint(p.dimension,p.posX,p.posY,p.posZ,80));
    }
    public static void draw(EntityPlayer who) {
        if(!(who instanceof EntityPlayerMP) || who.worldObj.isRemote || !who.isEntityAlive()
            || who.isRiding() || ClockStop.frozen(who) || !holding(who) || ACTIVE.containsKey(who)
            || who.worldObj.getTotalWorldTime()<who.getEntityData().getLong(NEXT)) return;
        EntityPlayerMP p=(EntityPlayerMP)who;
        Vec3 v=p.getLookVec();
        if(p.onGround && v.yCoord<0) {
            double yaw=Math.toRadians(p.rotationYaw);
            v=Vec3.createVectorHelper(-Math.sin(yaw),0,Math.cos(yaw));
        }
        double x=p.posX,y=p.boundingBox.minY,z=p.posZ,travel=0;
        for(int i=1;i<=DASH_LENGTH*8;i++) {
            double d=i*.125;
            if(!clear(p,x+v.xCoord*d,y+v.yCoord*d,z+v.zCoord*d)) break;
            travel=d;
        }
        if(travel<.125) return;
        FrostPath line=new FrostPath(x,y+1,z,v.xCoord*travel,v.yCoord*travel,v.zCoord*travel);
        Combo c=new Combo(p,line);
        INPUT.remove(p);
        ACTIVE.put(p,c);
        phaseStart(c,DRAW);
        move(p,x+line.dx,y+line.dy,z+line.dz);
        int[] marks=hit(p,line,SCAR_RADIUS,2500,true,false);
        phase(p,c,DRAW,marks);
        sound(p,line.point(.5),"mob.endermen.portal",.38F,1.65F);
        sound(p,line.point(1),"random.bow",.56F,1.18F);
    }
    private static void phaseStart(Combo c,int phase) {
        c.phase=phase;
        c.since=c.world.getTotalWorldTime();
    }
    private static void sound(EntityPlayer p,FrostPath l,String id,float volume,float pitch) {
        p.worldObj.playSoundEffect(l.x,l.y,l.z,id,volume,pitch);
    }
    private static int[] hit(EntityPlayerMP p,FrostPath path,double radius,float damage,boolean tag,boolean burn) {
        int[] marks=tag?new int[64]:null;
        int n=0;
        for(Object obj:p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,path.bounds(radius).expand(.01,.01,.01))) {
            EntityLivingBase target=(EntityLivingBase)obj;
            if(!target.isEntityAlive() || !CombatTargeting.canDamage(p,target,false) || !path.hits(target.boundingBox,radius)) continue;
            if(!RPGDamageSources.dealDamageWithoutInvulnerability(target,RPGDamageSources.causeCasterDamage(p),damage)) continue;
            if(tag && n<marks.length) marks[n++]=target.getEntityId();
            if(burn && target.isEntityAlive()) MarkManager.apply(target,ScorchMarkType.ID,7,p);
        }
        return tag?Arrays.copyOf(marks,n):null;
    }
    private static void blast(EntityPlayerMP p,Combo c,int i) {
        FrostPath center=c.path.point(fraction(i));
        hit(p,center,radius(i),1500,false,false);
        sound(p,center,"random.glass",.34F,1.32F-i*.19F);
        sound(p,center,"random.explode",.32F,1.7F-i*.2F);
    }
    private static void cooldown(EntityPlayer p) {
        p.getEntityData().setLong(NEXT,p.worldObj.getTotalWorldTime()+COOLDOWN);
    }
    private static void cancel(EntityPlayerMP p,Combo c) {
        ACTIVE.remove(p);
        INPUT.remove(p);
        if(c.phase==CUT) return;
        cooldown(p);
        if(p.worldObj==c.world) phase(p,c,END,null);
    }
    private static void raise(EntityPlayerMP p,Combo c) {
        c.path=new FrostPath(p.posX,p.boundingBox.minY+1,p.posZ,0,0,0);
        phase(p,c,RAISE,null);
        hold(p,c.path);
        sound(p,c.path,"random.orb",.32F,1.53F);
    }
    private static void hold(EntityPlayerMP p,FrostPath path) {
        p.motionX=p.motionY=p.motionZ=0;
        p.fallDistance=0;
        if(p.getDistanceSq(path.x,path.y-1,path.z)>.0025) move(p,path.x,path.y-1,path.z);
    }
    private static void slash(EntityPlayerMP p,Combo c) {
        Vec3 v=p.getLookVec();
        c.path=new FrostPath(c.path.x,c.path.y,c.path.z,v.xCoord*CUT_LENGTH,v.yCoord*CUT_LENGTH,v.zCoord*CUT_LENGTH);
        phase(p,c,CUT,null);
        cooldown(p);
        hit(p,c.path,CUT_RADIUS,5000,false,true);
        sound(p,c.path,"random.bow",.68F,.68F);
        sound(p,c.path.point(.35),"random.glass",.67F,.68F);
        sound(p,c.path.point(.6),"random.explode",.52F,.92F);
    }
    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || event.player.worldObj.isRemote || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p=(EntityPlayerMP)event.player;
        Integer next=INPUT.remove(p);
        Combo c=ACTIVE.get(p);
        if(c==null) return;
        long elapsed=c.world.getTotalWorldTime()-c.since;
        // After the cut, only the independent closing hit remains. Any item may be used.
        if(c.phase==CUT) {
            if(p.worldObj!=c.world || elapsed>=RIFT) {
                ACTIVE.remove(p);
                if(p.worldObj==c.world) {
                    hit(p,c.path,CUT_RADIUS,3000,false,false);
                    sound(p,c.path.point(.5),"random.glass",.62F,1.32F);
                }
            }
            return;
        }
        if(!c.valid(p) || ClockStop.frozen(p)) { cancel(p,c); return; }
        if(c.phase==DRAW || c.phase==RETURN) {
            if(elapsed>=WINDOW) { cancel(p,c); return; }
            if(next==null || next.intValue()!=c.phase) return;
            if(c.phase==DRAW) {
                phase(p,c,BREAK,null);
                sound(p,c.path.point(1),"random.bow",.62F,.82F);
                c.nextBlast=1;
                blast(p,c,0);
            } else raise(p,c);
        } else if(c.phase==BREAK) {
            while(c.nextBlast<3 && elapsed>=c.nextBlast*STEP) blast(p,c,c.nextBlast++);
            if(elapsed>=BURST) {
                FrostPath line=c.path;
                hit(p,line,SCAR_RADIUS,2000,false,false);
                sound(p,line.point(.5),"random.explode",.46F,.78F);
                // The origin may have been filled with blocks since the draw.
                for(int i=0;i<=16;i++) {
                    double y=line.y-1+i*.25;
                    if(clear(p,line.x,y,line.z)) { move(p,line.x,y,line.z); break; }
                }
                phase(p,c,RETURN,null);
                sound(p,line,"mob.endermen.portal",.39F,1.86F);
            }
        } else if(c.phase==RAISE) {
            hold(p,c.path);
            if(elapsed>=LIFT) slash(p,c);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public void hurt(LivingHurtEvent e) {
        if(e.entityLiving.worldObj.isRemote || !(e.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer p=(EntityPlayer)e.entityLiving;
        Combo c=ACTIVE.get(p);
        if(c!=null && c.phase!=CUT && c.valid(p)) e.ammount*=.35F;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void attack(AttackEntityEvent e) {
        if(e.entityPlayer.worldObj.isRemote) return;
        Combo c=ACTIVE.get(e.entityPlayer);
        if(c!=null && c.phase!=CUT && c.valid(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent public void leave(PlayerEvent.PlayerLoggedOutEvent e) { remove(e.player); }
    @SubscribeEvent public void travel(PlayerEvent.PlayerChangedDimensionEvent e) { remove(e.player); }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void death(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if(!e.entityLiving.worldObj.isRemote && e.entityLiving instanceof EntityPlayerMP) {
            EntityPlayerMP p=(EntityPlayerMP)e.entityLiving;
            Combo c=ACTIVE.get(p);
            if(c!=null) cancel(p,c);
        }
    }
    private void remove(EntityPlayer p) {
        INPUT.remove(p);
        Combo c=ACTIVE.remove(p);
        if(c!=null && c.phase!=CUT) cooldown(p);
    }
    @SubscribeEvent public void unload(WorldEvent.Unload e) {
        if(e.world.isRemote) return;
        Iterator<Map.Entry<EntityPlayer,Combo>> it=ACTIVE.entrySet().iterator();
        while(it.hasNext()) {
            Map.Entry<EntityPlayer,Combo> entry=it.next();
            if(entry.getValue().world==e.world) { INPUT.remove(entry.getKey()); it.remove(); }
        }
    }
}
