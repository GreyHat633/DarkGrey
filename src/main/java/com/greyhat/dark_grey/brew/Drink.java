package com.greyhat.dark_grey.brew;

import java.util.*;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.*;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class Drink extends Item {
    final Cellar.Blend blend;
    final boolean aged;
    Drink(Cellar.Blend r,boolean reserve){blend=r;aged=reserve;setMaxStackSize(16);}
    @Override public EnumAction getItemUseAction(ItemStack stack){return EnumAction.drink;}
    @Override public int getMaxItemUseDuration(ItemStack stack){return 32;}
    @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p){
        p.setItemInUse(s,getMaxItemUseDuration(s));return s;
    }
    @Override public ItemStack onItemUseFinish(ItemStack s,World w,EntityPlayer p){
        if(!w.isRemote){
            if(blend!=null)blend.serve(p,aged);
            Sobriety.drink(p,blend==null?0:aged?2:1);
        }
        if(!p.capabilities.isCreativeMode){
            if(--s.stackSize<=0)return new ItemStack(Items.glass_bottle);
            if(!w.isRemote){
                ItemStack empty=new ItemStack(Items.glass_bottle);
                if(!p.inventory.addItemStackToInventory(empty))p.dropPlayerItemWithRandomChoice(empty,false);
            }
        }
        return s;
    }
    @Override @SideOnly(Side.CLIENT) public String getItemStackDisplayName(ItemStack s){
        return (aged?"§6":"§3")+super.getItemStackDisplayName(s);
    }
    @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List out,boolean adv){
        if(blend==null){
            out.add("§8瓶底沉着一圈苹果茸");
            out.add("§8喝下去酸得让人直皱眉头");
            out.add("§7长按右键清除醉意和酒后减速，保留增益");
            out.add("§7苹果、糖、牛奶桶和玻璃瓶无序合成");return;
        }
        for(String l:blend.lore.split("，"))out.add("§8"+l);
        out.add("§7"+blend.recipe()+" · "+(aged?"陈酿 10 分钟":"新酿 3 分钟"));
        for(int i=0;i<blend.count();i++){
            String k=Potion.potionTypes[blend.id(i)].getName();
            out.add("§b"+StatCollector.translateToLocal(k)+" "+blend.level(i,aged)+" 级 · "+blend.seconds(i,aged)+" 秒");
        }
        out.add("§7长按右键饮用 · 醉意 +"+(aged?2:1)+" · 满 3 层减速");
        out.add("§8每 30 秒消退一层，可用解酒药清除");
    }

    public static final class Starter extends Item {
        @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List out,boolean adv){
            out.add("§8掰开一小块，里面有一股发甜的麦香");
            out.add("§7小麦、糖和棕色蘑菇无序合成 2 份");
            out.add("§7酿酒桶每批消耗 1 份，最多出酒 4 瓶");
        }
    }

    public static final class Sobriety {
        private static final String KEY="GreyAlcoholEnd";
        private static final UUID ID=UUID.fromString("ec921b8b-4b99-408c-943d-56edf241ca61");
        static int level(long left){return left<=0?0:(int)((Math.min(left,3600L)+599)/600);}
        static double penalty(int n){return n>=5?-.25:n>=3?-.10:0;}
        static void drink(EntityPlayer p,int amount){
            long time=p.worldObj.getTotalWorldTime();
            NBTTagCompound tag=p.getEntityData();
            long left=amount==0?0:Math.min(3600,Math.max(0,tag.getLong(KEY)-time)+600*amount);
            if(left>0)tag.setLong(KEY,time+left);
            sync(p,left,true);
        }
        private static void sync(EntityPlayer p,long left,boolean notify){
            int n=level(left);
            if(n==0)p.getEntityData().removeTag(KEY);
            IAttributeInstance speed=p.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
            AttributeModifier old=speed.getModifier(ID);
            double penalty=penalty(n);
            boolean changed=(old==null?0:old.getAmount())!=penalty;
            if(changed){
                if(old!=null)speed.removeModifier(old);
                if(penalty!=0)speed.applyModifier(new AttributeModifier(ID,"Grey alcohol",penalty,2).setSaved(false));
            }
            if(notify||changed)p.addChatMessage(new ChatComponentText(n==0?"§b醉意已散。":
                "§6醉意 "+n+"/6"+(penalty==0?"":n>=5?" · 移速降低 25%":" · 移速降低 10%")));
        }
        @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
            EntityPlayer p=e.player;
            if(e.phase!=TickEvent.Phase.END || p.worldObj.isRemote || p.ticksExisted%20!=0)return;
            if(p.getEntityData().hasKey(KEY))sync(p,p.getEntityData().getLong(KEY)-p.worldObj.getTotalWorldTime(),false);
        }
    }
}
