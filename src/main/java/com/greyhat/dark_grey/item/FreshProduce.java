package com.greyhat.dark_grey.item;
import cpw.mods.fml.relauncher.*;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.mark.type.MealWard;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.world.World;
import net.minecraft.util.StatCollector;

/** The very same harvested stack works both raw and in the brewing barrel. */
final class FreshProduce extends ItemFood {
    private final String id,benefit,cost;
    private final String[] story;
    private final int food,ward,duration;
    private final int[] effects;
    static Item create(String id,String lore){
        switch(id){
            case "tide_berry":return new FreshProduce(id,lore,3,0.35F,"水下呼吸 15 秒","无",0,0,Potion.waterBreathing.id,300,0);
            case "air_bells_part":return new FreshProduce(id,lore,2,0.23F,"水下呼吸 20 秒","无",0,0,Potion.waterBreathing.id,400,0);
            case "undertow_lotus_part":return new FreshProduce(id,lore,3,0.35F,"速度 I 15 秒","反胃 I 4 秒",0,0,Potion.moveSpeed.id,300,0,Potion.confusion.id,80,0);
            case "moon_cup_part":return new FreshProduce(id,lore,2,0.24F,"夜视 35 秒","无",0,0,Potion.nightVision.id,700,0);
            case "honey_bough_part":return new FreshProduce(id,lore,4,0.45F,"生命恢复 I 6 秒","无",0,0,Potion.regeneration.id,120,0);
            case "spine_pine_part":return new FreshProduce(id,lore,3,0.45F,"急迫 I 18 秒","无",0,0,Potion.digSpeed.id,360,0);
            case "hush_lantern_part":return new FreshProduce(id,lore,3,0.3F,"速度 II 15 秒","饥饿 I 5 秒",0,0,Potion.moveSpeed.id,300,1,Potion.hunger.id,100,0);
            case "hearth_lotus_part":return new FreshProduce(id,lore,3,0.38F,"抗寒 25 秒","无",1,25);
            case "ibex_berry_part":return new FreshProduce(id,lore,4,0.4F,"速度 I 18 秒","无",0,0,Potion.moveSpeed.id,360,0);
            case "aurora_plume_part":return new FreshProduce(id,lore,2,0.25F,"夜视 45 秒","无",0,0,Potion.nightVision.id,900,0);
            case "rime_fang_part":return new FreshProduce(id,lore,3,0.32F,"稳足 25 秒","挖掘疲劳 I 6 秒",2,25,Potion.digSlowdown.id,120,0);
            case "ice_cup_part":return new FreshProduce(id,lore,2,0.3F,"水下呼吸 30 秒","无",0,0,Potion.waterBreathing.id,600,0);
            case "glacial_fin_part":return new FreshProduce(id,lore,3,0.34F,"水下呼吸 25 秒","饥饿 I 6 秒",0,0,Potion.waterBreathing.id,500,0,Potion.hunger.id,120,0);
            case "vein_leech_part":return new FreshProduce(id,lore,3,0.32F,"力量 II 15 秒","中毒 I 5 秒",0,0,Potion.damageBoost.id,300,1,Potion.poison.id,100,0);
            case "fallen_spine_part":return new FreshProduce(id,lore,4,0.36F,"伤害吸收 II 30 秒","虚弱 II 8 秒、反胃 I 5 秒",0,0,Potion.absorption.id,600,1,Potion.weakness.id,160,1,Potion.confusion.id,100,0);
            case "drowned_gills_part":return new FreshProduce(id,lore,2,0.3F,"水下呼吸 45 秒","失明 I 3 秒",0,0,Potion.waterBreathing.id,900,0,Potion.blindness.id,60,0);
            default:return null;
        }
    }
    private FreshProduce(String id,String lore,int h,float sat,String good,String bad,int resist,int sec,int... fx){
        super(h,sat,false);this.id=id;story=lore.split("[|]");food=h;benefit=good;cost=bad;
        ward=resist;duration=sec;effects=fx;
        setUnlocalizedName("dark_grey:"+id);setTextureName("dark_grey:"+id);setCreativeTab(DarkGrey.foodTab);
        setAlwaysEdible();
    }
    @Override protected void onFoodEaten(ItemStack s,World w,EntityPlayer p){
        if(w.isRemote)return;
        if(ward!=0)MealWard.serve(p,ward,duration);
        for(int i=0;i<effects.length;i+=3)p.addPotionEffect(new PotionEffect(effects[i],effects[i+1],effects[i+2]));
    }
    @Override @SideOnly(Side.CLIENT) public String getItemStackDisplayName(ItemStack s){return "§3"+super.getItemStackDisplayName(s);}
    @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean adv){
        if("tide_berry".equals(id)){
            for(int i=1;i<=3;i++)lines.add("§8"+StatCollector.translateToLocal("item.dark_grey:tide_berry.flavor."+i));
        }else for(String l:story)lines.add("§8"+l);
        lines.add("");
        lines.add("§7类型  §b植物食材 · 可生食");
        lines.add("§7饥饿值 +"+food+" 点");
        lines.add("§7增益  "+benefit);
        lines.add("§7负面效果  "+cost);
        lines.add("§7长按右键食用，饱食时也可食用。也可用于酿酒。");
        if(ward==1)lines.add("§7抗寒 · 免疫雪山植物的寒霜伤害。");
        if(ward==2)lines.add("§7稳足 · 免疫植物新施加的减速和缠绕。");
    }
}
