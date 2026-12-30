package com.greyhat.dark_grey.brew;

import com.greyhat.dark_grey.DarkGrey;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.potion.*;

public final class Cellar {
    private Cellar(){}
    public static final String[] RAW={"tide_berry","lamp_kelp_part","whale_cap_part","star_fan_part","air_bells_part","moor_vine_part","bolt_fern_part","undertow_lotus_part","knell_bloom_part","pearl_coral_part","moon_cup_part","doe_bell_part","honey_bough_part","glaze_sun_part","spine_pine_part","storm_iris_part","ankle_reed_part","tether_anemone_part","hush_lantern_part","hearth_lotus_part","ibex_berry_part","aurora_plume_part","rime_fang_part","avalanche_bell_part","rift_oculus_part","marrow_sac_part","hollow_chime_part","vein_leech_part","fallen_spine_part","ice_cup_part","glacial_fin_part","drowned_gills_part","abyss_maw_part"};
    public static final String[] NAMES={"蚀潮果","归灯藻灯囊","鲸落伞菌肉","星屑嫩枝","铃兰蜜","缚舟藤芯","弩蕨芽","逆流莲子","葬潮花蕊","珊花髓","月盏露","鹿铃瓣","蜜心果","裂釉籽","棘松仁","雷纹根","芦节","海葵须","暮灯果","绒莲心","岩羊莓串","灯穗露","霜牙笋","雪铃萼","裂瞳晶膜","毒囊髓","空骸软骨","紫脉须","堕星髓核","冰盏凝珠","雪鳍嫩叶","紫鳃薄片","棘轮腺肉"};
    public static final int YOUNG=3600, MATURE=12000;
    public static final Blend[] RECIPES={
        new Blend("白帆港的潮沫","白色酒沫粘在杯口，喝完能尝到一点海盐",0,-1,Potion.waterBreathing.id,1,110,Potion.regeneration.id,2,10),
        new Blend("雾港守灯人","倒在黑碗里，像一小盏漂在水上的灯",1,-1,Potion.nightVision.id,1,150,Potion.moveSpeed.id,3,55),
        new Blend("巨鲸湾的圣餐","入口像热汤，回味里却有一股淡淡的麦香",2,-1,Potion.healthBoost.id,4,100,Potion.regeneration.id,2,23),
        new Blend("星砂矮人的麦酒","酒底沉着细碎的亮斑，晃一晃便浮起来了",3,-1,Potion.digSpeed.id,4,85,Potion.moveSpeed.id,3,60),
        new Blend("风铃岛的晨祷","拔掉塞子会响一声，开瓶时记得离脸远些",4,-1,Potion.waterBreathing.id,1,180,Potion.nightVision.id,1,150),
        new Blend("黑锚骑士誓酒","喝进嘴里很沉，像有块石头坠进了胃里",5,-1,Potion.resistance.id,2,65,Potion.absorption.id,4,95),
        new Blend("赤羽猎手","第一口辛辣，第二口才尝到嫩芽的甜味",6,-1,Potion.damageBoost.id,4,70,Potion.fireResistance.id,1,90),
        new Blend("银莲密探","酒液总贴着杯壁往上爬，喝的时候得快些",7,-1,Potion.invisibility.id,1,75,Potion.moveSpeed.id,4,60),
        new Blend("圣维尔的晚钟","拿银匙搅一圈，杯底能响上好一会儿",8,-1,Potion.absorption.id,6,105,Potion.regeneration.id,3,12),
        new Blend("珍珠修院白露","杯底结了一层白霜，捂一会儿又化成了酒",9,-1,Potion.regeneration.id,3,18,Potion.healthBoost.id,3,90),
        new Blend("月井之泪","清澈得很，只有对着月光才看得出酒色",10,-1,Potion.waterBreathing.id,1,200,Potion.digSpeed.id,4,75),
        new Blend("白鹿林的春祭","有股初春草叶的青味，咽下去胸口暖洋洋的",11,-1,Potion.jump.id,3,75,Potion.regeneration.id,2,28),
        new Blend("金枝王庭蜜酒","甜得像没发酵的蜜汁，后劲却比烈酒大",12,-1,Potion.healthBoost.id,5,120,Potion.regeneration.id,2,32),
        new Blend("灰烬堡的龙息","葵籽烘过三遍，酒里仍带着一股焦橘皮味",13,-1,Potion.digSpeed.id,5,65,Potion.resistance.id,2,55),
        new Blend("北境松林烈酒","酒香像刚劈开的松木，喉咙里留着一点烟味",14,-1,Potion.damageBoost.id,3,85,Potion.absorption.id,5,100),
        new Blend("风暴领主的雷鸣","舌头先麻，过一阵耳边才像听到闷雷",15,-1,Potion.moveSpeed.id,5,45,Potion.digSpeed.id,5,45),
        new Blend("芦苇镇的风笛手","酒曲包在芦叶里，倒出来时还夹着几根细丝",16,-1,Potion.jump.id,4,70,Potion.moveSpeed.id,3,80),
        new Blend("人鱼礁的挽歌","入口绵软，过一会儿才觉出海水的咸味",17,-1,Potion.waterBreathing.id,1,125,Potion.resistance.id,2,70),
        new Blend("黄昏假面","迎着光看是橘色，背过光又像熟透的梅子",18,-1,Potion.nightVision.id,1,180,Potion.invisibility.id,1,90),
        new Blend("深海大教堂","酒里浮着一层银光，像从海沟往上看见的天色",4,10,Potion.waterBreathing.id,1,240,Potion.nightVision.id,1,240,Potion.digSpeed.id,4,110),
        new Blend("圣鹿的恩典","白花和蜂蜜泡在一起，连杯沿都带着甜味",11,12,Potion.healthBoost.id,6,150,Potion.regeneration.id,3,32,Potion.absorption.id,5,125),
        new Blend("赤龙与松冠","松木的苦味过去后，舌尖像含了一小簇火",6,14,Potion.damageBoost.id,5,85,Potion.digSpeed.id,4,95,Potion.fireResistance.id,1,150),
        new Blend("沉船湾的守誓者","酒液厚得像糖浆，喝完浑身暖得发沉",5,17,Potion.resistance.id,3,75,Potion.absorption.id,8,140,Potion.regeneration.id,2,22),
        new Blend("星幕渡鸦","摇动酒瓶，紫色酒液里会划过细长的银线",3,18,Potion.invisibility.id,1,120,Potion.moveSpeed.id,4,90,Potion.jump.id,3,85),
        new Blend("圣烛修院的初火","蜂蜡似的酒香贴在唇边，凉透了也能尝到姜味",19,-1,Potion.regeneration.id,3,22,Potion.fireResistance.id,1,120),
        new Blend("红角猎王","一开瓶就闻得到熟透的莓香，咽下去才有一点涩",20,-1,Potion.moveSpeed.id,3,80,Potion.healthBoost.id,4,95,Potion.regeneration.id,2,16),
        new Blend("北境天幕","杯中微光时青时紫，空杯举起来还能照见指纹",21,-1,Potion.nightVision.id,1,240,Potion.invisibility.id,1,80,Potion.moveSpeed.id,2,85),
        new Blend("白狼关的长夜","酒里飘着一点竹屑，喝过以后舌尖微微发麻",22,-1,Potion.damageBoost.id,4,85,Potion.resistance.id,2,65),
        new Blend("霜钟圣咏","拔出软木塞时有一声轻响，回味里全是花香",23,-1,Potion.absorption.id,6,120,Potion.resistance.id,2,80),
        new Blend("独眼公爵的密令","对着烛光举起酒杯，杯中会多出一道竖着的细影",24,-1,Potion.nightVision.id,1,200,Potion.digSpeed.id,4,85,Potion.damageBoost.id,3,65),
        new Blend("瘟医的黑瓷瓶","黑瓷瓶口凝着一点青霜，酒里带着很重的草药味",25,-1,Potion.healthBoost.id,5,100,Potion.regeneration.id,3,16),
        new Blend("白骨座堂的安魂曲","碰杯的响声格外清脆，喉咙里留着一丝冷意",26,-1,Potion.invisibility.id,1,110,Potion.regeneration.id,3,18,Potion.resistance.id,2,55),
        new Blend("绯棘骑士","看着像一杯很稠的血，喝起来却有酸樱桃的味道",27,-1,Potion.moveSpeed.id,4,75,Potion.damageBoost.id,4,60),
        new Blend("陨星王冠","瓶底的紫色碎屑怎么摇也化不开，倒进杯里又不见了",28,-1,Potion.damageBoost.id,5,60,Potion.absorption.id,6,105,Potion.digSpeed.id,3,85),
        new Blend("银镜湖的誓约","酒面平得照得见人影，咽下去才觉得满口是气泡",29,-1,Potion.waterBreathing.id,1,260,Potion.nightVision.id,1,190,Potion.regeneration.id,2,22),
        new Blend("冰峡白帆","清酒透着一层很浅的蓝，尝起来有股淡淡的松脂味",30,-1,Potion.waterBreathing.id,1,200,Potion.digSpeed.id,5,95,Potion.resistance.id,2,60),
        new Blend("沉没唱诗班","细小的紫泡贴在杯壁上，凑近了能听见低低的嘶声",31,-1,Potion.waterBreathing.id,1,230,Potion.invisibility.id,1,95,Potion.moveSpeed.id,3,80),
        new Blend("深渊捕鲸人","入口先是一股咸味，过一会儿才有浓烈的回甘",32,-1,Potion.waterBreathing.id,1,170,Potion.damageBoost.id,4,80,Potion.absorption.id,5,95),
        new Blend("雪后圣杯","银白色酒沫下面透着暖光，像冰层底下点了一盏灯",19,29,Potion.healthBoost.id,6,145,Potion.regeneration.id,3,35,Potion.waterBreathing.id,1,240,Potion.resistance.id,2,95),
        new Blend("无光王座","酒液近乎漆黑，只有挂在杯沿的几滴泛着幽绿的光",28,32,Potion.damageBoost.id,5,95,Potion.resistance.id,3,70,Potion.absorption.id,7,130,Potion.waterBreathing.id,1,200)
    };
    public static final Item[] parts=new Item[RAW.length];
    public static Item yeast, remedy;
    public static BlockBarrel barrel;

    public static final class Blend {
        public final String name,lore;
        public final int a,b;
        public final Item[] bottles=new Item[2];
        private final int[] stats;
        Blend(String label,String lore,int a,int b,int... stats){
            this.name=label;this.lore=lore;this.a=a;this.b=b;this.stats=stats;
        }
        public String recipe(){return NAMES[a]+(b<0?"":" + "+NAMES[b]);}
        public int count(){return stats.length/3;}
        public int id(int i){return stats[3*i];}
        public int level(int i,boolean aged){
            int k=id(i);
            boolean scales=k!=Potion.waterBreathing.id && k!=Potion.nightVision.id && k!=Potion.invisibility.id && k!=Potion.fireResistance.id;
            return stats[3*i+1]+(aged && scales?1:0);
        }
        public int seconds(int i,boolean aged){return stats[3*i+2]*(aged?2:1);}
        public void serve(EntityPlayer p,boolean aged){
            for(int i=0;i<count();i++)
                p.addPotionEffect(new PotionEffect(id(i),20*seconds(i,aged),level(i,aged)-1));
        }
    }

    public static int part(ItemStack s){
        if(s!=null && s.getItem()!=null)for(int i=0;i<parts.length;i++)if(parts[i]==s.getItem())return i;
        return -1;
    }
    public static int recipe(int a,int b){
        // Ingredient positions and saved recipe IDs diverge after the original five blends.
        if(a==b)b=-1;
        if(a<0){a=b;b=-1;}
        if(a<0 || a>=parts.length || b>=parts.length)return -1;
        for(int i=0;i<RECIPES.length;i++){
            Blend r=RECIPES[i];
            if((a==r.a && b==r.b)||(a==r.b && b==r.a))return i;
        }
        return -1;
    }
    private static Item add(String key,Item item){
        item.setUnlocalizedName("dark_grey:"+key).setTextureName("dark_grey:"+key).setCreativeTab(DarkGrey.foodTab);
        GameRegistry.registerItem(item,key);
        return item;
    }
    public static void register(){
        com.greyhat.dark_grey.item.ReefFoods.registerFrontier();
        for(int i=0;i<parts.length;i++){
            parts[i]=GameRegistry.findItem("dark_grey",RAW[i]);
            if(parts[i]==null)throw new IllegalStateException("Missing cellar ingredient: "+RAW[i]);
        }
        barrel=new BlockBarrel();
        GameRegistry.registerBlock(barrel,BlockBarrel.Placement.class,"brew_barrel");
        GameRegistry.registerTileEntity(BrewVat.class,"dark_grey:brew_barrel");
        yeast=add("brew_yeast",new Drink.Starter());
        remedy=add("sobering_dose",new Drink(null,false));
        for(int stage=0;stage<=1;stage++)for(int i=0;i<RECIPES.length;i++)
            RECIPES[i].bottles[stage]=add((stage==0?"wine_":"reserve_")+i,new Drink(RECIPES[i],stage==1));
        GameRegistry.addRecipe(new ItemStack(barrel),"PIP","P P","PPP",'P',new ItemStack(Blocks.planks,1,32767),'I',Items.iron_ingot);
        GameRegistry.addShapelessRecipe(new ItemStack(yeast,2),Items.wheat,Items.sugar,Blocks.brown_mushroom);
        GameRegistry.addShapelessRecipe(new ItemStack(remedy),Items.sugar,Items.apple,Items.milk_bucket,Items.glass_bottle);
        FMLCommonHandler.instance().bus().register(new Drink.Sobriety());
    }
}
