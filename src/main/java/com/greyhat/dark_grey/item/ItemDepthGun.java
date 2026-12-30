package com.greyhat.dark_grey.item;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.mark.type.ChaosMark;
import com.greyhat.dark_grey.entity.EntityDepthBeam;
import com.greyhat.dark_grey.network.WeaponBurstMessage;
import static com.greyhat.dark_grey.combat.RelicCombat.*;
import com.greyhat.dark_grey.combat.GunGear;
import com.greyhat.dark_grey.combat.GunRange;
import cpw.mods.fml.relauncher.*;

public final class ItemDepthGun extends ItemRPGGun {
    public static final String AUTO="dissociation", RIFLE="dusk_rifle", PISTOL="afterglow", CANNON="heat_death_cannon",
        SWAMP="swamp_blaster", RAIN="corrosive_rain", GRENADE="GreyGrenade", MODE="GreyModeReady";
    public static final String AMMO="deconstruction_round", COUNT="GreyRounds", LOAD="GreyLoading",
        DEAD="GreyDeathRounds", POWER="GreyDuskPower", HEAT="GreyHeatVents", COOLDOWN="GreyGunReady";
    private static final String BURST="GreyBurstLeft", LAST="GreyLastTrigger";
    private static final Map<EntityLivingBase,Map<UUID,Integer>> hits=new WeakHashMap<>();
    public final String key;
    public final int capacity, duration;
    public static boolean accepts(String k){return AUTO.equals(k)||RIFLE.equals(k)||PISTOL.equals(k)||CANNON.equals(k)||SWAMP.equals(k)||RAIN.equals(k);}
    public ItemDepthGun(String k,Item.ToolMaterial m,List<IRPGComponent> cs) {
        super(k,m,cs);key=k;
        capacity=AUTO.equals(k)?128:RIFLE.equals(k)?7:PISTOL.equals(k)?4:SWAMP.equals(k)?8:RAIN.equals(k)?7:1;
        duration=AUTO.equals(k)?30:RIFLE.equals(k)?50:PISTOL.equals(k)||SWAMP.equals(k)?70:RAIN.equals(k)?50:360;
    }
    @Override public com.google.common.collect.Multimap getItemAttributeModifiers(){
        return RAIN.equals(key)?com.google.common.collect.HashMultimap.create():super.getItemAttributeModifiers();
    }
    private static int inventory(EntityPlayer p,String item,int need,boolean take){
        int found=0;
        ItemStack[] slots=p.inventory.mainInventory;
        for(int i=0;i<slots.length && found<need;i++){
            ItemStack s=slots[i];
            if(s==null || !item.equals(id(s)))continue;
            int amount=Math.min(need-found,s.stackSize);
            if(take)p.inventory.decrStackSize(i,amount);
            found+=amount;
        }
        if(take && found>0)p.inventory.markDirty();
        return found;
    }
    public void manual(EntityPlayer p,ItemStack s){
        if(!AUTO.equals(key))reload(p,tag(s));
    }
    private void reload(EntityPlayer p,NBTTagCompound n) {
        if(n.getInteger(LOAD)>0 || n.getInteger(COUNT)>=capacity || n.getInteger(BURST)>0 || n.getBoolean(DEAD))return;
        if(inventory(p,AMMO,1,CANNON.equals(key))==0)return;
        int time=GunGear.duration(p,duration);
        n.setInteger(LOAD,time);n.setInteger(GunGear.TOTAL,time);
        if(CANNON.equals(key))n.setInteger(HEAT,0);
        p.worldObj.playSoundAtEntity(p,"random.click",.35F,.7F);
    }
    @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p){
        if(SWAMP.equals(key) && p.isSneaking()){
            if(!w.isRemote && tag(s).getLong(MODE)<=w.getTotalWorldTime()){
                NBTTagCompound n=tag(s);
                n.setBoolean(GRENADE,!n.getBoolean(GRENADE));n.setLong(MODE,w.getTotalWorldTime()+8);
                w.playSoundAtEntity(p,"random.click",.48F,n.getBoolean(GRENADE)?.7F:1.3F);
            }
            p.setItemInUse(s,72000);
        }else if(PISTOL.equals(key) && p.isSneaking()){
            if(s.hasTagCompound() && s.getTagCompound().getInteger(COUNT)>0 && !s.getTagCompound().getBoolean(DEAD)
                && s.getTagCompound().getInteger(LOAD)==0 && inventory(p,RIFLE,1,false)>0)p.setItemInUse(s,72000);
        }else if(!w.isRemote && CANNON.equals(key))reload(p,tag(s));
        return s;
    }
    @Override public EnumAction getItemUseAction(ItemStack s){return EnumAction.none;}
    @Override public int getMaxItemUseDuration(ItemStack s){return 72000;}
    @Override public void onUsingTick(ItemStack s,EntityPlayer p,int left){
        if(p.worldObj.isRemote || !PISTOL.equals(key))return;
        if(!p.isSneaking() || inventory(p,RIFLE,1,false)==0){p.clearItemInUse();return;}
        if(72000-left+1>=40){
            tag(s).setBoolean(DEAD,true);p.clearItemInUse();
            p.worldObj.playSoundAtEntity(p,"mob.endermen.portal",.5F,1.45F);
        }
    }
    @Override public void onPlayerStoppedUsing(ItemStack s,World w,EntityPlayer p,int remaining){}
    @Override public boolean onLeftClickEntity(ItemStack s,EntityPlayer p,Entity target){return true;}
    @Override public void onUpdate(ItemStack s,World w,Entity e,int slot,boolean selected){
        super.onUpdate(s,w,e,slot,selected);
        if(w.isRemote || !(e instanceof EntityPlayer))return;
        EntityPlayer p=(EntityPlayer)e;
        if(!s.hasTagCompound() && !selected)return;
        NBTTagCompound n=tag(s);
        if(n.getInteger(BURST)>0 && w.getTotalWorldTime()>=n.getLong("GreyBurstAt")){
            round(p,275,0,2);n.setInteger(BURST,n.getInteger(BURST)-1);
            n.setLong("GreyBurstAt",w.getTotalWorldTime()+1);
        }
        if(!selected || p.getHeldItem()!=s)return;
        int left=n.getInteger(LOAD);
        if(!CANNON.equals(key) && n.getInteger(COUNT)==0 && n.getInteger(BURST)==0 && GunGear.instant(p)){
            n.setInteger(LOAD,0);
            if(n.getLong("GreyAmmoRetry")>w.getTotalWorldTime())return;
            int added=inventory(p,AMMO,capacity,true);
            if(added>0){n.setInteger(COUNT,added);n.setInteger(POWER,0);n.setBoolean(DEAD,false);}
            else n.setLong("GreyAmmoRetry",w.getTotalWorldTime()+5);
            return;
        }
        if(AUTO.equals(key) && left==0 && !GunGear.instant(p) && (n.getInteger(COUNT)==0 || w.getTotalWorldTime()-n.getLong(LAST)>2)){
            reload(p,n);left=n.getInteger(LOAD);
        }
        if(left<=0)return;
        n.setInteger(LOAD,--left);
        if(left!=0)return;
        int old=n.getInteger(COUNT);
        int add=CANNON.equals(key)?1:inventory(p,AMMO,Math.min(64,capacity-old),true);
        if(add>0) {
            n.setInteger(COUNT,old+add);
            n.setInteger(POWER,0);
            w.playSoundAtEntity(p,"random.click",.48F,1.55F);
        }
    }

    public static int cannonPower(int shots){return 18000-1500*Math.max(0,Math.min(6,shots));}
    public void trigger(ItemStack s, EntityPlayer p){
        World w=p.worldObj; NBTTagCompound n=tag(s); long now=w.getTotalWorldTime();
        if(w.isRemote || p.isUsingItem() || n.getLong(COOLDOWN)>now || n.getInteger(BURST)>0)return;
        int count=n.getInteger(COUNT),load=n.getInteger(LOAD);
        if(CANNON.equals(key)){
            int shots=n.getInteger(HEAT);
            if(load>0 && shots<6){
                n.setInteger(HEAT,shots+1);n.setLong(COOLDOWN,now+10);
                w.spawnEntityInWorld(new EntityDepthBeam(p,1,3000));
            }else if(count>0){
                int spent=GunGear.spent(p,1);n.setInteger(COUNT,1-spent);n.setLong(COOLDOWN,now+10);
                w.spawnEntityInWorld(new EntityDepthBeam(p,2,cannonPower(shots)));
                if(spent>0)n.setInteger(HEAT,0);
            }
            return;
        }
        if(count<=0 || (load>0 && !AUTO.equals(key)))return;
        n.setLong(LAST,now);
        int remain=count-GunGear.spent(p,PISTOL.equals(key) && !n.getBoolean(DEAD)?count:1);
        if(SWAMP.equals(key)){
            boolean grenade=n.getBoolean(GRENADE);
            n.setInteger(COUNT,remain);n.setLong(COOLDOWN,now+(grenade?24:6));
            if(grenade)w.spawnEntityInWorld(new com.greyhat.dark_grey.entity.EntitySwampGrenade(p));
            else com.greyhat.dark_grey.entity.EntitySwampGrenade.scatter(p);
            w.playSoundAtEntity(p,"fireworks.blast",.68F,grenade?.66F:.92F);
        }else if(RAIN.equals(key)){
            n.setInteger(COUNT,remain);n.setLong(COOLDOWN,now+40);
            round(p,0,0,4);
        }else if(AUTO.equals(key)){
            n.setInteger(LOAD,0);n.setInteger(COUNT,remain);n.setLong(COOLDOWN,now+2);
            round(p,35,5,0);
        } else if(RIFLE.equals(key)){
            int power=n.getInteger(POWER);
            n.setInteger(COUNT,remain);n.setLong(COOLDOWN,now+10);
            round(p,50*(1<<power),0,1);
            if(p.getRNG().nextFloat()<.20F)n.setInteger(POWER,Math.min(16,power+1));
        } else if(n.getBoolean(DEAD)){
            n.setInteger(COUNT,remain);n.setBoolean(DEAD,remain>0);n.setLong(COOLDOWN,now+60);
            w.spawnEntityInWorld(new EntityDepthBeam(p,0,2750));
        } else {
            n.setInteger(COUNT,remain);n.setInteger(BURST,count-1);n.setLong("GreyBurstAt",now+1);
            n.setLong(COOLDOWN,now+4);round(p,275,0,2);
        }
    }

    private static boolean tenth(EntityPlayer p,EntityLivingBase e){
        Map<UUID,Integer> byShooter=hits.computeIfAbsent(e,k->new HashMap<>());
        int c=byShooter.getOrDefault(p.getUniqueID(),0)+1;
        if(c==10){byShooter.remove(p.getUniqueID());return true;}
        byShooter.put(p.getUniqueID(),c);return false;
    }
    private static void round(EntityPlayer p,float damage,double cone,int mode){
        World w=p.worldObj;
        Vec3 from=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ),d=p.getLookVec();
        if(cone>0) {
            double a=p.getRNG().nextDouble()*Math.PI*2;
            double r=Math.tan(Math.toRadians(cone))*Math.sqrt(p.getRNG().nextDouble());
            double yaw=Math.toRadians(p.rotationYaw),h=r*Math.cos(a),v=r*Math.sin(a);
            d=d.addVector(h*Math.cos(yaw)-v*d.yCoord*Math.sin(yaw),-v*Math.hypot(d.xCoord,d.zCoord),
                h*Math.sin(yaw)+v*d.yCoord*Math.cos(yaw)).normalize();
        }
        double range=GunRange.traceLength(mode);
        Vec3 to=from.addVector(d.xCoord*range,d.yCoord*range,d.zCoord*range);
        MovingObjectPosition wall=GunRange.wall(w,from,to);
        if(wall!=null)to=wall.hitVec;
        Iterable<?> candidates=GunRange.candidates(w,p.boundingBox,to.xCoord-from.xCoord,to.yCoord-from.yCoord,to.zCoord-from.zCoord,1);
        EntityLivingBase nearest=null;
        for(Object o:candidates){
            EntityLivingBase e=(EntityLivingBase)o;
            if(mode==4){
                if(!com.greyhat.dark_grey.entity.EntityCorrosiveRain.canTarget(p,e))continue;
            }else if(!e.isEntityAlive() || !CombatTargeting.canDamage(p,e,false))continue;
            AxisAlignedBB hull=e.boundingBox.expand(.075,.075,.075);
            MovingObjectPosition contact=hull.calculateIntercept(from,to);
            if(contact==null && !hull.isVecInside(from)) continue;
            if(mode==0)hit(p,e,damage,mode);
            else {to=hull.isVecInside(from)?from:contact.hitVec;nearest=e;}
        }
        if(nearest!=null){
            if(mode==4)w.spawnEntityInWorld(new com.greyhat.dark_grey.entity.EntityCorrosiveRain(p,nearest));
            else hit(p,nearest,damage,mode);
        }
        WeaponBurstMessage.tracer(w,from,to,mode);
        w.playSoundAtEntity(p,"fireworks.blast",mode==0?.18F:.48F,mode==1?.68F:1.5F);
    }
    private static void hit(EntityPlayer p,EntityLivingBase t,float damage,int mode){
        DamageSource src=new EntityDamageSource("depth_round",p).setProjectile();
        if(RPGDamageSources.dealDamageWithoutInvulnerability(t,src,damage) && t.isEntityAlive()
            && (mode==0?tenth(p,t):mode==2 || p.getRNG().nextFloat()<.20F))ChaosMark.expose(t,p);
    }

    @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean full){
        super.addInformation(s,p,lines,full);
        lines.add("§6解构弹 §f"+(s.hasTagCompound()?s.getTagCompound().getInteger(COUNT):0)+"/"+capacity);
        if(AUTO.equals(key)){
            lines.add("§a伤害 35 · 左键连射 10 发/秒 · 散射 5° · 射程 128 格");
            lines.add("§7贯穿单位，每命中同一单位 10 次施加 1 层混沌辐射");
            lines.add("§7松开或空仓自动装填，每 1.5 秒补至多 64 发");
        }else if(RIFLE.equals(key)){
            lines.add("§6伤害 50 · 射程 128 格 · 左键单发，间隔 0.5 秒 · 装填 2.5 秒");
            lines.add("§7每枪独立 20% 概率令后续伤害翻倍，换弹重置");
            lines.add("§7每发有 20% 概率附加混沌辐射");
        }else if(PISTOL.equals(key)){
            lines.add("§6伤害 275 · 射程 128 格 · 装填 3.5 秒 · 左键 0.2 秒内清空弹匣");
            lines.add("§7每发附加混沌辐射。携带此岸的黄昏时潜行并按右键 2 秒转化弹匣");
            lines.add("§d死神解构弹 · 激光长 128 格，持续 5 秒，冷却 3 秒");
            lines.add("§7首击 1000%，每 0.2 秒追加 10%，随准星穿墙，不附加辐射");
        }else if(SWAMP.equals(key)){
            lines.add("§a装填 3.5 秒 · 潜行右键切换模式，共用弹匣");
            lines.add("§7左键霰弹 · 90° 扇形，1～15 格伤害 750→15，每 0.3 秒一发");
            lines.add("§78 格内 8 层剧毒，更远 4 层");
            lines.add("§7左键榴弹 · 每 1.2 秒一发，飞 3 格后滚动 25 格，速度 3 格/秒");
            lines.add("§7遇敌、撞墙或到达终点爆炸，半径 3 格，650 伤害与 12 层剧毒");
        }else if(RAIN.equals(key)){
            lines.add("§a左键射击 · 命中后在目标上方 12 格召唤跟随 5 秒的乌云");
            lines.add("§7云下 4×5 格，每 0.2 秒 5 点伤害，穿墙，无击退");
            lines.add("§7可攻击中立怪和中立 NPC，保护被动动物、村民和宠物");
            lines.add("§7每次附加 2 层剧毒与 1 层混沌辐射，乌云独立生效");
            lines.add("§7攻击力 0 · 射程 35 格，子弹不造成伤害，间隔 2 秒，装填 2.5 秒");
        }else{
            lines.add("§6右键消耗 1 发装填 18 秒，切走暂停");
            lines.add("§7装好后左键主炮 18000 伤害，半径 8 格，长度 128 格，附加 5 层混沌辐射");
            lines.add("§7装填时左键可发射 6 次小激光，长 128 格，每次 3000 伤害、6 层灼痕");
            lines.add("§c每发小激光削减本轮主炮 1500 伤害");
        }
    }
}
