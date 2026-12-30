package com.greyhat.dark_grey.item;

import java.util.List;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.api.MarkRemovalReason;
import com.greyhat.dark_grey.mark.type.DepthMark;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

public final class ItemTideMeal extends ItemFood {
    public static Item fruit;
    private enum Dish {
        CHOWDER("tide_chowder",8,.65F,Potion.regeneration,10,"生命恢复 I"),
        ROLL("tide_roll",6,.5F,Potion.waterBreathing,45,"水下呼吸"),
        SKEWER("tide_skewer",10,.8F,Potion.resistance,20,"抗性提升 I"),
        JELLY("tide_jelly",4,.35F,Potion.nightVision,60,"夜视");
        final String id,effect;
        final int hunger,seconds;
        final float saturation;
        final Potion potion;
        Dish(String id,int hunger,float saturation,Potion potion,int seconds,String effect) {
            this.id=id; this.hunger=hunger; this.saturation=saturation;
            this.potion=potion; this.seconds=seconds; this.effect=effect;
        }
    }
    private final Dish dish;
    private static void flavor(List lines,String key) {
        for(int i=1;i<=3;i++) {
            String text=net.minecraft.util.StatCollector.translateToLocal("item.dark_grey:"+key+".flavor."+i);
            lines.add("§8"+text);
        }
        lines.add("");
    }
    public static void register() {
        fruit=FreshProduce.create("tide_berry","");
        GameRegistry.registerItem(fruit,"tide_berry");
        for(Dish kind:Dish.values()) {
            GameRegistry.registerItem(new ItemTideMeal(kind),kind.id);
        }
    }
    private ItemTideMeal(Dish kind) {
        super(kind.hunger,kind.saturation,false);
        dish=kind;
        setUnlocalizedName("dark_grey:"+kind.id);
        setTextureName("dark_grey:"+kind.id);
        setCreativeTab(DarkGrey.foodTab);
        setAlwaysEdible();
    }
    @Override protected void onFoodEaten(ItemStack s,World w,EntityPlayer p) {
        if(w.isRemote)return;
        MarkManager.remove(p,DepthMark.SEAL,MarkRemovalReason.CLEANSED);
        MarkManager.remove(p,DepthMark.PRESSURE,MarkRemovalReason.CLEANSED);
        DepthMark.give(p,DepthMark.SHELTER,1,null);
        p.addPotionEffect(new PotionEffect(dish.potion.id,dish.seconds*20,0));
        if(dish==Dish.SKEWER) p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,80,0));
    }
    @Override @SideOnly(Side.CLIENT)
    public String getItemStackDisplayName(ItemStack s) { return "§3"+super.getItemStackDisplayName(s); }
    @Override @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced) {
        flavor(lines,dish.id);
        lines.add("§7类型  §b料理 · 蚀潮果");
        lines.add("§7饥饿值 +"+dish.hunger+" · "+dish.effect+" "+dish.seconds+" 秒"
            +(dish==Dish.SKEWER?" · 缓慢 I 4 秒":""));
        lines.add("§7长按右键食用，饱食时也可食用。");
        lines.add("§7潮息庇护 · 清除减压症与减压印记，30 秒内免疫两者。");
        lines.add("§7再次食用刷新时间，仍会受到水泡的直接伤害。");
    }
}
