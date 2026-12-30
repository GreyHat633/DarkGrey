package com.greyhat.dark_grey.combat;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.component.*;
import com.greyhat.dark_grey.item.*;
import com.greyhat.dark_grey.entity.*;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import static com.greyhat.dark_grey.combat.RelicCombat.*;

public final class GunGear {
    public static final String[] SETS={"gunsmith_","master_gunsmith_","fallen_gunsmith_","trainee_gunsmith_","plague_doctor_"};
    private static final String[] PARTS={"boots","leggings","chestplate","helmet"};
    private static final UUID SPEED=UUID.fromString("139f16d4-649e-45cd-a100-30abb351f71b");
    public static final String LEFT="GreyReloadLeft",TOTAL="GreyReloadTotal",SHIELD="GreyShells",NEXT="GreyShellAt";
    private static final Map<UUID,Integer> INPUT=new ConcurrentHashMap<>();
    private static final Map<EntityLivingBase,Map<UUID,Focus>> TARGETS=new WeakHashMap<>();
    private static final class Focus { int value;long until; }
    public static int type(String id){for(int i=0;i<SETS.length;i++)if(id.startsWith(SETS[i]))return i+1;return 0;}
    public static int pieces(EntityPlayer p,int set){
        int count=0;
        for(int i=0;i<4;i++){
            String k=id(p.inventory.armorInventory[i]);
            if(type(k)==set && k.endsWith(PARTS[i]))count++;
        }
        return count;
    }
    public static int tier(EntityPlayer p,int required){
        for(int i=3;i>0;i--)if(pieces(p,i)>=required)return i;
        return pieces(p,4)>=required?4:0;
    }
    public static int duration(EntityPlayer p,int ticks){
        return reloadTicks(pieces(p,1)>=2?1:pieces(p,4)>=2?4:0,ticks);
    }
    public static int reloadTicks(int tier,int ticks){
        return tier==1?Math.max(1,(ticks+1)/2):tier==4?(ticks*3+3)/4:ticks;
    }
    public static boolean instant(EntityPlayer p){int v=tier(p,2);return v==2||v==3;}
    public static int spent(EntityPlayer p,int n){
        int t=tier(p,4);
        if(t!=2 && t!=3)return n;
        int count=0;
        for(int i=0;i<n;i++)if(p.getRNG().nextFloat()>=(t==3?.65F:.5F))count++;
        return count;
    }
    public static void describe(String k,List lines){
        int t=type(k);if(t==0)return;
        if(t==5){
            lines.add("§2二件 · 移速 +30%，每 3 秒给半径 20 格内敌人施加 3 层剧毒");
            lines.add("§a四件 · 你施加的剧毒每次跳伤有 20% 概率额外结算一次");
            return;
        }
        lines.add("§b二件 · 移速 +"+(t==3?40:t==4?10:20)+"%  §7"+(t==4?"所有枪炮装填时间减少 25%":t==1?"所有枪炮装填时间减半":"非炮类空仓立即补弹，消耗原弹药"));
        if(t==3)lines.add("§d三层护盾 · 每层抵挡一次伤害，每 30 秒恢复一层，献祭除外");
        lines.add("§6四件 · 枪炮直接伤害 +"+(t==3?45:t==2?25:t==4?5:10)+(t==2||t==3?"  每发 "+(t==3?65:50)+"% 概率节弹":""));
        if(t==2||t==3)lines.add("§7直击使你的枪炮对该目标增伤 "+(t==3?"2%，最高 30%":"1%，最高 25%")+"，10 秒未命中清空");
        lines.add("§8同套计件，混穿移速取最高值");
    }
    private static void shells(EntityPlayer p){
        NBTTagCompound d=p.getEntityData();
        long now=p.worldObj.getTotalWorldTime();
        if(!d.hasKey(SHIELD))d.setInteger(SHIELD,3);
        if(d.getInteger(SHIELD)<3 && now>=d.getLong(NEXT)){
            d.setInteger(SHIELD,d.getInteger(SHIELD)+1);d.setLong(NEXT,now+600);
            p.addChatMessage(new ChatComponentText("§b沉沦护盾 §f"+d.getInteger(SHIELD)+" / 3"));
        }
    }
    public static boolean block(EntityLivingBase t){
        if(!(t instanceof EntityPlayer) || t.worldObj.isRemote || !t.isEntityAlive())return false;
        EntityPlayer p=(EntityPlayer)t;
        if(pieces(p,3)<2 || MartyrCast.isCharging(p) || p.capabilities.disableDamage)return false;
        shells(p);
        NBTTagCompound d=p.getEntityData();int n=d.getInteger(SHIELD);
        if(n<=0)return false;
        if(n==3)d.setLong(NEXT,p.worldObj.getTotalWorldTime()+600);
        d.setInteger(SHIELD,n-1);
        p.worldObj.playSoundAtEntity(p,"random.glass",.36F,1.35F);
        p.addChatMessage(new ChatComponentText("§b沉沦护盾 §f"+(n-1)+" / 3"));
        return true;
    }
    @SubscribeEvent public void copy(PlayerEvent.Clone e){
        NBTTagCompound old=e.original.getEntityData(),d=e.entityPlayer.getEntityData();
        if(old.hasKey(SHIELD)){d.setInteger(SHIELD,old.getInteger(SHIELD));d.setLong(NEXT,old.getLong(NEXT));}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void shield(LivingAttackEvent e){
        if(e.ammount>0 && !protectedNow(e.entityLiving) && !(e.source instanceof MartyrCast.BlastDamage
            && e.source.getEntity()==e.entityLiving) && block(e.entityLiving))e.setCanceled(true);
    }
    private static boolean direct(DamageSource s){
        Entity a=s.getSourceOfDamage();
        return a instanceof EntityWolfsbaneBullet || a instanceof EntityBoneMarrowProjectile ||
            a instanceof EntitySunflameBullet || a instanceof EntitySwampGrenade ||
            a instanceof EntityDepthBeam && ((EntityDepthBeam)a).age==0 ||
            "depth_round".equals(s.damageType)||"mire_shot".equals(s.damageType)||"grey_pellet".equals(s.damageType);
    }
    public static float bonus(int tier,float base,int percent){
        return (base+(tier==3?45:tier==2?25:tier==1?10:tier==4?5:0))*(1+percent*.01F);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public void focus(LivingHurtEvent e){
        if(e.entityLiving.worldObj.isRemote || !(e.ammount>0) || !direct(e.source) ||
            !(e.source.getEntity() instanceof EntityPlayer))return;
        EntityPlayer p=(EntityPlayer)e.source.getEntity(); int tier=tier(p,4);
        long now=p.worldObj.getTotalWorldTime();
        Map<UUID,Focus> map=TARGETS.get(e.entityLiving);
        Focus f=map==null?null:map.get(p.getUniqueID());
        int old=f==null || f.until<=now?0:f.value;
        e.ammount=bonus(tier,e.ammount,old);
        if(tier!=2 && tier!=3)return;
        if(map==null){map=new HashMap<>();TARGETS.put(e.entityLiving,map);}
        if(f==null){f=new Focus();map.put(p.getUniqueID(),f);}
        f.value=Math.min(tier==3?30:25,old+(tier==3?2:1));f.until=now+200;
    }
    public static void request(EntityPlayer p,int op,int slot){if(p!=null)INPUT.put(p.getUniqueID(),slot*2+op);}
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || e.player.worldObj.isRemote)return;
        EntityPlayer p=e.player;Integer cmd=INPUT.remove(p.getUniqueID());
        int t=tier(p,2);
        boolean plague=pieces(p,5)>=2;
        if(plague && p.isEntityAlive()){
            long at=p.getEntityData().getLong("GreyPlaguePulse"),now=p.worldObj.getTotalWorldTime();
            if(at<=0 || at>now+60)p.getEntityData().setLong("GreyPlaguePulse",now+60);
            else if(now>=at){
                p.getEntityData().setLong("GreyPlaguePulse",now+60);
                for(Object o:p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,p.boundingBox.expand(20,20,20))){
                    EntityLivingBase target=(EntityLivingBase)o;
                    double x=target.posX-p.posX,z=target.posZ-p.posZ;
                    if(x*x+z*z<=400 && EntityMantleWave.enemy(p,target))
                        com.greyhat.dark_grey.mark.MarkManager.apply(target,"poison",3,p);
                }
            }
        }else p.getEntityData().removeTag("GreyPlaguePulse");
        IAttributeInstance speed=p.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        AttributeModifier prev=speed.getModifier(SPEED);
        double amount=t==3?.4:t==4?.1:t>0?.2:0;
        if(plague)amount=Math.max(.3,amount);
        if(prev!=null && prev.getAmount()!=amount){speed.removeModifier(prev);prev=null;}
        if(prev==null && amount>0)speed.applyModifier(new AttributeModifier(SPEED,"Gunsmith mobility",amount,2).setSaved(false));
        if(t==3)shells(p);
        ItemStack held=p.getHeldItem();
        if(held==null || !(held.getItem() instanceof ItemRPGGun) || !p.isEntityAlive() || p.isUsingItem())return;
        boolean action=cmd!=null && cmd/2==p.inventory.currentItem && p.openContainer==p.inventoryContainer;
        if(action && cmd%2==1){
            if(!SightSlot.accepts(held))return;
            p.openGui(DarkGrey.instance,1,p.worldObj,0,0,0);return;
        }
        ItemRPGGun gun=(ItemRPGGun)held.getItem();
        if(gun instanceof ItemDepthGun){
            if(action)((ItemDepthGun)gun).manual(p,held);
            return;
        }
        if(!SightSlot.accepts(held)){
            // Bone cannon retains its original right-click hold.
            return;
        }
        NBTTagCompound n=tag(held);
        int left=n.getInteger(LEFT),ammo=GunMagazineHelper.getLoadedAmmo(held);
        boolean auto=(t==2 || t==3) && (ammo==0 || "helios_blast_gun".equals(id(held)) && ammo<6);
        if(!action && left==0 && (!auto || n.getLong("GreyRetry")>p.worldObj.getTotalWorldTime()))return;
        n.removeTag("GreyRetry");
        int time=0,cap=0;
        for(IRPGComponent c:gun.getAllComponents()){
            if(c instanceof ComponentBoneSplasher){time=((ComponentBoneSplasher)c).getReloadTicks();cap=((ComponentBoneSplasher)c).getMagazineCapacity();}
            if(c instanceof ComponentWolfsbaneM271){time=((ComponentWolfsbaneM271)c).getLoadTicksRequired();cap=((ComponentWolfsbaneM271)c).getMagazineCapacity();}
            if(c instanceof ComponentSlagEruptor){time=((ComponentSlagEruptor)c).getLoadTicksRequired();cap=((ComponentSlagEruptor)c).getMagazineCapacity();}
            if(c instanceof ComponentHeliosBlastGun){time=((ComponentHeliosBlastGun)c).getReloadTicks();cap=((ComponentHeliosBlastGun)c).getMagazineCapacity();}
        }
        if(time<1 || ammo>=cap){n.removeTag(LEFT);return;}
        if(left==0){left=duration(p,time);n.setInteger(TOTAL,left);}
        n.setInteger(LEFT,auto?0:--left);
        if(auto || left==0){
            do {
                int before=GunMagazineHelper.getLoadedAmmo(held);
                gun.onUsingTick(held,p,gun.getMaxItemUseDuration(held)-time);
                if(GunMagazineHelper.getLoadedAmmo(held)<=before){n.setLong("GreyRetry",p.worldObj.getTotalWorldTime()+10);break;}
            }while(auto && GunMagazineHelper.getLoadedAmmo(held)<cap);
        }
    }
}
