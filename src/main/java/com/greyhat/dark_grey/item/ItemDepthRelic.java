package com.greyhat.dark_grey.item;

import static com.greyhat.dark_grey.combat.RelicCombat.*;
import java.util.List;
import java.util.UUID;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.entity.*;
import com.greyhat.dark_grey.mark.type.DepthMark;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemDepthRelic extends ItemRPGWeapon {
    private final String key;
    private static final UUID SPEED=UUID.fromString("657c484b-1358-484e-a24a-3721dece8206");
    private static final UUID POWER=UUID.fromString("cb3f55d3-645c-4f38-a497-9c13a33db5cf");
    private static final String SWING="GreyAnchorNext", REVERSE="GreyAnchorReverse";
    @SideOnly(Side.CLIENT) private IIcon awakened;

    public ItemDepthRelic(String id,Item.ToolMaterial m,List<IRPGComponent> parts) {
        super(id,m,parts);
        key=id;
    }
    public static boolean accepts(String id){
        return WAND.equals(id)||TIDE.equals(id)||ANCHOR.equals(id)||BOOK.equals(id)||"ignis".equals(id);
    }
    private float power(){
        RPGItemDataManager.ItemConfig c=RPGItemDataManager.getInstance().getConfig(key);
        return c!=null ? c.damage : TIDE.equals(key)?350:ANCHOR.equals(key)?225:150;
    }
    @Override public Multimap getItemAttributeModifiers(){
        Multimap<String,AttributeModifier> out=HashMultimap.create();
        if(!BOOK.equals(key) && !"ignis".equals(key))out.put("generic.attackDamage",new AttributeModifier(POWER,"Depth relic",power()-1,0));
        if(TIDE.equals(key))out.put("generic.movementSpeed",new AttributeModifier(SPEED,"Tide current",.2,2));
        return out;
    }
    @Override public String getItemStackDisplayName(ItemStack s){
        if(TIDE.equals(key) && s.hasTagCompound() && s.getTagCompound().hasKey(FORM))return "妖刀-常世之潮";
        return super.getItemStackDisplayName(s);
    }
    @Override public void onUpdate(ItemStack s,World w,Entity e,int slot,boolean selected){
        super.onUpdate(s,w,e,slot,selected);
        if(!w.isRemote && TIDE.equals(key) && s.hasTagCompound() && s.getTagCompound().hasKey(FORM) && !active(s,w)){
            tag(s).removeTag(FORM); tag(s).removeTag(CHAIN);
        }
    }
    @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r){
        super.registerIcons(r);
        if(TIDE.equals(key)) awakened=r.registerIcon("dark_grey:eternal_tide_awakened");
    }
    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack s,int pass) {
        return awakened!=null && s!=null && s.hasTagCompound() && s.getTagCompound().hasKey(FORM) ? awakened : itemIcon;
    }
    @Override @SideOnly(Side.CLIENT) public IIcon getIconIndex(ItemStack s){return getIcon(s,0);}
    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(ItemStack s,int pass,EntityPlayer p,ItemStack using,int count){
        return getIcon(s,pass);
    }
    @Override public EnumAction getItemUseAction(ItemStack s){return "ignis".equals(key)?EnumAction.none:ANCHOR.equals(key)?EnumAction.bow:EnumAction.block;}
    @Override public int getMaxItemUseDuration(ItemStack s){return 72000;}

    public static int tideHits(ItemStack s) {
        return s!=null && s.hasTagCompound()?Math.max(0, Math.min(3, s.getTagCompound().getInteger(CHAIN))):0;
    }

    public static void gainFilth(ItemStack s){
        tag(s).setInteger(FILTH,Math.min(10,filth(s)+1));
    }
    public static int filth(ItemStack s){
        return s.hasTagCompound()? Math.max(0,Math.min(10,s.getTagCompound().getInteger(FILTH))):0;
    }

    @Override public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if("ignis".equals(key)){
            if(!p.isRiding() && (w.isRemote || p.getEntityData().getLong("GreyIgnisReady")<=w.getTotalWorldTime())) {
                p.setItemInUse(s,72000);
                if(!w.isRemote && !w.spawnEntityInWorld(new EntityIgnisField(p,s)))p.clearItemInUse();
            }
        }else if(BOOK.equals(key)) launch(p,false);
        else if(WAND.equals(key)){
            int value=filth(s);
            if(!w.isRemote && value>=5 && p.getEntityData().getLong("GreyCurseRelease")<=w.getTotalWorldTime()){
                if(EntityRelicWave.visual(p,value==10?EntityRelicWave.CURSE_FULL:EntityRelicWave.CURSE,
                    p.posX,p.boundingBox.minY,p.posZ)) {
                    tag(s).setInteger(FILTH,value==10?0:value-5);
                    p.getEntityData().setLong("GreyCurseRelease",w.getTotalWorldTime()+4);
                }
            }
        } else if(TIDE.equals(key) && active(s,w)) {
            if(!w.isRemote && p.isEntityAlive() && p.getHeldItem()==s && tideHits(s)==3
                    && EntityRelicWave.dash(p,power())) tag(s).setInteger(CHAIN,0);
        } else if(ANCHOR.equals(key) || TIDE.equals(key)) p.setItemInUse(s,72000);
        return s;
    }
    @Override public void onUsingTick(ItemStack s,EntityPlayer p,int count) {
        if(TIDE.equals(key) && 72000-count+1>=100 && !p.worldObj.isRemote){
            if(!active(s,p.worldObj)){
                tag(s).setLong(FORM,p.worldObj.getTotalWorldTime()+300);
                tag(s).setInteger(CHAIN,0);
                p.worldObj.playSoundAtEntity(p,"mob.endermen.portal",.66F,1.6F);
                EntityRelicWave.visual(p,EntityRelicWave.AWAKEN,p.posX,p.boundingBox.minY,p.posZ);
            }
            p.clearItemInUse();
        }
    }
    @Override public void onPlayerStoppedUsing(ItemStack s,World w,EntityPlayer p,int timeLeft){
        if(!w.isRemote && ANCHOR.equals(key) && p.isEntityAlive()) {
            double f=Math.max(0,Math.min(1,(72000-timeLeft)/160.0));
            w.spawnEntityInWorld(new EntityCastAnchor(p,f,power()));
        }
    }

    public static final String ANCHOR_SWING="GreyAnchorSwingClient";
    public static final int ANCHOR_TICKS=20;
    @Override public boolean onEntitySwing(EntityLivingBase wielder, ItemStack s) {
        if(ANCHOR.equals(key) && wielder.worldObj.isRemote && wielder instanceof EntityPlayer){
            EntityPlayer p=(EntityPlayer)wielder;
            NBTTagCompound d=p.getEntityData();
            int age=p.ticksExisted-d.getInteger(ANCHOR_SWING);
            if(p.isUsingItem() || (d.hasKey(ANCHOR_SWING) && age>=0 && age<ANCHOR_TICKS))return true;
            d.setInteger(ANCHOR_SWING,p.ticksExisted);
        }
        return super.onEntitySwing(wielder,s);
    }

    // Direct hits enter through the ordinary attack, air swings through the existing server input queue.
    public boolean swing(ItemStack s, EntityPlayer p){
        if(WAND.equals(key)){
            World w=p.worldObj;
            if(!w.isRemote && p.isEntityAlive() && !p.isUsingItem() && p.getHeldItem()==s &&
                p.getEntityData().getLong("GreyTalismanNext")<=w.getTotalWorldTime() &&
                w.spawnEntityInWorld(new EntityDefilementSeal(p,s)))
                p.getEntityData().setLong("GreyTalismanNext",w.getTotalWorldTime()+20);
            return false; // The extra projectile never consumes a melee attack.
        }
        if(BOOK.equals(key)){
            if(!protectedNow(p))return false;
            launch(p,true);
            return true;
        }
        if(!ANCHOR.equals(key))return false;
        long now=p.worldObj.getTotalWorldTime();
        if(p.isUsingItem() || p.getEntityData().getLong(SWING)>now) return true;
        p.getEntityData().setLong(SWING,now+ANCHOR_TICKS);
        boolean reverse=tag(s).getBoolean(REVERSE);
        tag(s).setBoolean(REVERSE,!reverse);
        EntityRelicWave.sweep(p,reverse,power());
        return false;
    }
    @Override public boolean onLeftClickEntity(ItemStack s, EntityPlayer p, Entity target) {
        if(!p.worldObj.isRemote){
            if(swing(s,p))return true;
            if(TIDE.equals(key) && active(s,p.worldObj) && target instanceof EntityLivingBase){
                p.getEntityData().setFloat("GreyTideBefore",((EntityLivingBase)target).getHealth());
                p.getEntityData().setInteger("GreyTideTarget",target.getEntityId());
            }
        }
        return false;
    }
    @Override public boolean hitEntity(ItemStack s,EntityLivingBase e,EntityLivingBase wielder){
        if(!wielder.worldObj.isRemote && wielder instanceof EntityPlayer){
            EntityPlayer p=(EntityPlayer)wielder;
            if(WAND.equals(key))gainFilth(s);
            else if(ANCHOR.equals(key))DepthMark.give(e,DepthMark.PRESSURE,1,p);
            else if(TIDE.equals(key) && active(s,p.worldObj)){
                if(p.getEntityData().getInteger("GreyTideTarget")==e.getEntityId()){
                    drain(p,p.getEntityData().getFloat("GreyTideBefore"),e.getHealth());
                    p.getEntityData().removeTag("GreyTideTarget");
                }
                DepthMark.rend(e,p,power()*2);
                if(p.getRNG().nextBoolean())DepthMark.give(e,DepthMark.PRESSURE,1,p);
                int hits=tideHits(s);
                if(hits<3)tag(s).setInteger(CHAIN,hits+1);
            }
        }
        return super.hitEntity(s,e,wielder);
    }
    public static void drain(EntityPlayer p,float before,float after) {
        float loss=before-Math.max(0,after);
        if(loss>0 && !protectedNow(p))p.heal(loss*.03F);
    }

    @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced){
        super.addInformation(s,p,lines,advanced);
        if("ignis".equals(key)){
            lines.add("§6右键引导 · 原地定身并获得抗性 II，中断即结束");
            lines.add("§e5 秒 §7· 头顶 70 格展开半径 35 格火阵，每 0.1 秒降下火雨，飞行 1.2 秒");
            lines.add("§6第 25 秒 §7· 展开半径 45 格的外环，每 0.2 秒降下穿墙流星，飞行 4.8 秒");
            lines.add("§7追踪最近的敌人，火雨与流星分别扣除 200、500 点生命并施加 1 层灼痕");
            lines.add("§c第 60 秒 §7· 自动解除定身，可松开右键、移动或切换武器");
            lines.add("§7再过 5 秒，半径 35 格内降下激光，扣除 50000 点生命并施加 7 层灼痕");
            return;
        }
        if(!BOOK.equals(key))lines.add("§6基础伤害："+(int)power());
        if(WAND.equals(key)){
            lines.add("§4污秽 §c"+filth(s)+"/10 §7· 近战与灵符命中各积攒 1 点");
            lines.add("§7左键发出追踪灵符，空挥有效，每秒最多 1 张");
            lines.add("§7灵符伤害 75，速度 2 格/秒，最远 20 格");
            lines.add("§7右键消耗 5 点，灵魂汇聚后诅咒半径 25 格的敌人");
            lines.add("§7【减压印记】5 秒后转为 1 层【减压症】");
            lines.add("§7期间受到玩家直击或箭击，立即转为 2 层");
            lines.add("§c满 10 点消耗全部，直接施加 4 层【减压症】");
        } else if(TIDE.equals(key)){
            lines.add("§b持有移速 +20% §7· 右键蓄力 5 秒化为妖刀，持续 15 秒");
            lines.add("§7妖刀吸取直接伤害的 3%，命中附加【撕裂】");
            lines.add("§7撕裂每秒造成 200% 真实伤害，持续 5 秒，再次命中刷新");
            lines.add("§7普攻有 50% 概率施加 1 层【减压症】");
            lines.add("§b妖刀普攻命中 3 次后，点按右键向前冲刺 3 格");
            lines.add("§7终点半径 15 格斩切 · 可储存 1 次，妖刀结束时清空");
            lines.add("§7斩切造成 375% 伤害，吸血并附加撕裂和 1 层减压症");
        } else if(ANCHOR.equals(key)){
            lines.add("§b左键重挥 1 秒 §7· 0.5 秒后残影交替横扫 4 格");
            lines.add("§7落点半径 4 格，蓝色或金色可牵引，灰色为空投");
            lines.add("§7残影造成 100% 伤害，普攻、残影各附加 1 层【减压症】");
            lines.add("§7右键蓄力至多 8 秒，投锚 8～40 格，命中后才会牵引");
            lines.add("§7投出 1 秒后随锚冲出，钩空不会移动");
            lines.add("§7落点半径 4 格造成 50%～750% 伤害并附加 4 层【减压症】");
        } else {
            lines.add("§3右键 §7· 128 格内优先锁定准星指向的目标，冷却 1.2 秒");
            lines.add("§7未锁定时直飞，碰墙或到达终点爆发。可攻击中立怪和中立 NPC");
            lines.add("§7保护友方 NPC、被动动物、村民和宠物");
            lines.add("§7每页对半径 25 格内敌人扣除 2000 点生命并附加 1 层【减压症】");
            lines.add("§b手持抵挡致命伤，保留 1 点生命并无敌锁血 10 秒，冷却 30 秒");
            lines.add("§7庇护期间左键同时释放 4 张书页，冷却 1.2 秒");
        }
        lines.add("§8减压症 · 每层易伤 8%，五层扣除 400 点生命后回到一层");
    }
}
