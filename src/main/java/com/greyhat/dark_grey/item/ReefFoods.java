package com.greyhat.dark_grey.item;

import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.block.BlockReefPlant;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ReefFoods {
    private ReefFoods(){}
    public static void register() {
        plant(0,"lamp_kelp","常倒挂在海蚀洞的石壁下|藻藤上的灯囊会从上往下依次亮起|早些年潜水的人沿途种上几株，方便认路","灯囊会依次亮起",0,0,0.65F,"摘下来后还能亮上好一阵子|剥开外面那层薄膜，里面全是淡青色的汁水|船上常拿剩下的薄膜包住夜钓用的鱼钩");
        meal("lamp_kelp_jelly",4,0.35F,"用灯囊里的汁水熬成的凉粉|搁在暗处能看清碗底的花纹|渔民习惯把这碗凉粉留到天黑才吃","夜视 60 秒",0,Potion.nightVision.id,1200,0);
        meal("lamp_kelp_rice",7,0.65F,"切碎的藻叶吃起来有些扎嘴|拌上一勺灯囊汁，米饭也跟着泛起了青光|船上吃这顿饭的时候常常省下一盏灯油","夜视 25 秒 · 速度 25 秒",0,Potion.nightVision.id,500,0,Potion.moveSpeed.id,500,0);
        meal("lamp_kelp_tea",3,0.2F,"喝着像是掺了盐的糖水|喝多了闭着眼睛也能看见亮点|老水手只肯往杯子里倒上半杯","夜视 120 秒 · 反胃 5 秒",0,Potion.nightVision.id,2400,0,Potion.confusion.id,100,0);
        plant(1,"whale_cap","常长在鲸骨附近的伞状菌类|菌盖下偶尔会飘出些蓝色的孢子|远远看去像是一群刚孵出来的小鱼","菌盖微微发亮，偶尔飘出孢子",0,0,0.33F,"靠近菌柄的部分有些发硬|撕开后能闻到一股浓郁的骨汤味|炖鱼的时候放上两片就能省去不少盐");
        meal("whale_cap_soup",6,0.6F,"只放了几片菌肉和一小撮盐|喝起来却像是熬了一整晚的骨汤|用面包把碗底擦干净才算吃完","生命恢复 12 秒",0,Potion.regeneration.id,240,0);
        meal("whale_cap_skewer",9,0.85F,"把菌盖翻过来烤，凹处便会积上一汪汤汁|一口咬下去很容易烫到舌头|摊主总会多递一只接汤的小碟","伤害吸收 60 秒",0,Potion.absorption.id,1200,0);
        meal("whale_cap_roll",8,0.75F,"用鱼片裹着撕成细丝的菌肉|蒸熟后很难分清哪一层才是鱼肉|只有中间那圈浅褐色的边还认得出来","恢复 4 点生命 · 生命恢复 6 秒",HEAL_4,Potion.regeneration.id,120,0);
        plant(2,"star_fan","枝叶会顺着水流朝一边倒去|上面布满了细小的亮斑|即便晒干了也很少褪色","扇叶随水流摆动",0,0,0.27F,"海扇末端新长出来的嫩枝|放在舌尖上会有轻微的麻痹感|老渔民说越靠近枝尖的部分越鲜");
        meal("star_fan_salad",4,0.4F,"用醋泡过的嫩枝嚼起来清脆爽口|吃完嘴里还会麻上一阵子|这时再喝一口清水，水也是甜的","速度 45 秒",0,Potion.moveSpeed.id,900,0);
        meal("star_fan_cake",6,0.55F,"把晒干的嫩枝磨成粉掺进面里|掰开后能看到不少蓝紫色的小点|烤得越薄，饼上的星星就越多","急迫 60 秒",0,Potion.digSpeed.id,1200,0);
        meal("star_fan_sugar",3,0.25F,"裹了糖浆的星屑嫩枝|含在嘴里会噼里啪啦地响个不停|小时候总有人把耳朵贴在糖罐上听","跳跃提升 II 30 秒 · 速度 15 秒",0,Potion.jump.id,600,1,Potion.moveSpeed.id,300,0);
        plant(3,"air_bells","半透明的白花里总是存着一团气|轻轻一碰便会冒出一串水泡|小鱼常把嘴伸进花里","右键补满氧气，冷却 30 秒。潜行右键采蜜",0,0,0.33F,"混着不少气泡的透明花蜜|装进瓶子后要记得把瓶塞留松些|不然半夜常会听见瓶塞碰到房梁的声音");
        meal("air_bells_tea",3,0.2F,"用冷水冲开的花蜜|咽下去时鼻子里会钻出几颗气泡|有人喝第一口的时候就呛出了眼泪","补满氧气 · 水下呼吸 40 秒",AIR,Potion.waterBreathing.id,800,0);
        meal("air_bells_sugar",4,0.25F,"每颗糖里都裹着一团气|潜水的人习惯把它含在舌头底下|包糖的蜡纸上常常留着一个圆坑","补满氧气 · 水下呼吸 100 秒 · 缓慢 6 秒",AIR,Potion.waterBreathing.id,2000,0,Potion.moveSlowdown.id,120,0);
        meal("air_bells_soup",7,0.6F,"揭开锅盖时能听到阵细碎的响声|是蛤蜊壳里藏着的气泡破了|汤里最后剩下的几颗总是捞不住","补满氧气 · 恢复 3 点生命 · 水下呼吸 20 秒",AIR|HEAL_3,Potion.waterBreathing.id,400,0);
        plant(4,"moor_vine","长着倒刺的黑蓝色藤蔓|常缠在沉船的舵上|有人试着拿它做缆绳，解开时费了不少功夫","每 4 秒缠住 3 格内目标 1.5 秒，造成 3 点伤害",80,3,0.08F,"剥掉带刺的外皮后露出的白色藤芯|看着挺嫩，嚼起来倒是很费劲|切成细丝晒干后常被水手带上船");
        meal("moor_vine_roll",9,0.8F,"藤芯煮熟后仍旧很有韧性|捆在肉卷上正好省了棉线|吃到最后还得在牙缝里找那根藤丝","抗性提升 45 秒",0,Potion.resistance.id,900,0);
        meal("moor_vine_cake",10,0.9F,"磨碎的藤芯压成的厚饼|一般要在汤里泡上一会儿才能下口|赶远路的人常在鞍袋里塞上两块","抗性提升 II 20 秒 · 缓慢 12 秒",0,Potion.resistance.id,400,1,Potion.moveSlowdown.id,240,0);
        meal("moor_vine_salad",4,0.45F,"泡在醋里的藤丝总会自己卷成一团|夹起一根，往往能带起小半碟|盘底的醋汁里还沉着一小撮蒜末","解除中毒 · 伤害吸收 30 秒",DETOX,Potion.absorption.id,600,0);
        plant(5,"bolt_fern","猩红色的蕨叶间夹着几根骨刺|有鱼游过时骨刺便会弹射出去|采摘时得绕到叶片背后","每 6 秒向 12 格内最近目标射出骨刺，造成 6 点伤害",120,12,0.13F,"还没来得及展开的弩蕨嫩芽|中间那根软刺吃之前得挑出来|挑晚了常会连着整颗嫩芽一起弹出去");
        meal("bolt_fern_skewer",6,0.55F,"没放辣椒也会辣得人直冒汗|据说是烤的时候没把软刺挑干净|吃完一串便知道摊主为什么要卖凉茶","力量 35 秒",0,Potion.damageBoost.id,700,0);
        meal("bolt_fern_rice",10,0.85F,"肥肉煸出的油刚好能压住蕨芽的苦味|锅底那层焦饭往往比肉还抢手|守着炉火的人总能分到最焦的那一块","力量 18 秒 · 急迫 35 秒",0,Potion.damageBoost.id,360,0,Potion.digSpeed.id,700,0);
        meal("bolt_fern_sugar",4,0.3F,"炸得酥脆的弩蕨嫩芽|吃完浑身发热，肚子也饿得快|糖纸上沾的红粉也带着些辣味","力量 II 12 秒 · 饥饿 12 秒",0,Potion.damageBoost.id,240,1,Potion.hunger.id,240,0);
        plant(6,"undertow_lotus","黑色花瓣围着一小团打转的水流|附近的沙粒常被卷进花心里|洗起来比别的花费事得多","每 10 秒牵引 5 格内目标，随后造成 5 点伤害",200,5,0.25F,"表面布满了一圈圈蓝色的细纹|丢进碗里总会先打上几个转|沉到碗底以后，细纹才慢慢褪去");
        meal("undertow_lotus_soup",7,0.65F,"煮软的莲子沉在碗底|用勺子搅上几圈，沙子便会聚在正中间|盛汤的人习惯把第一勺倒回锅里","解除中毒 · 生命恢复 8 秒",DETOX,Potion.regeneration.id,160,0);
        meal("undertow_lotus_cake",8,0.75F,"外面那层黑色的酥皮是用花瓣染的|掰开后里面是雪白的莲蓉|莲蓉里偶尔会漏下一点发苦的莲心","抗火 60 秒",0,Potion.fireResistance.id,1200,0);
        meal("undertow_lotus_tea",2,0.2F,"莲心泡的茶苦得让人打个哆嗦|常有人拿它来解酒|喝完的人大多还得再要一杯热水","解除反胃和失明 · 速度 II 12 秒",CLEAR,Potion.moveSpeed.id,240,1);
        plant(7,"knell_bloom","倒挂在海底洞顶的暗紫色大花|花瓣合拢时会传出一阵低沉的钟声|听见响声后附近的鱼便散得一干二净","每 8 秒震荡周围 6 格，造成 8 点伤害并附加 1 层减压症",160,6,0.29F,"从钟花里摘下来的细长花蕊|贴在耳边还能听见嗡嗡的响声|晒干以后这点动静就听不见了");
        meal("knell_bloom_jelly",5,0.4F,"用花蕊汁凝成的紫色冻子|轻敲碗沿，整块冻子都会跟着颤动|孩子们喜欢在开饭前用它敲一支曲子","隐身 35 秒",0,Potion.invisibility.id,700,0);
        meal("knell_bloom_roll",9,0.8F,"鳗肉里夹着几根细长的花蕊|嚼起来有股淡淡的药味|鳗皮烤得很脆，倒是把这股味道压下去不少","伤害吸收 II 40 秒 · 虚弱 8 秒",0,Potion.absorption.id,800,1,Potion.weakness.id,160,0);
        meal("knell_bloom_rice",8,0.7F,"焖饭时连花蕊一起放进锅里|等锅里的嗡嗡声停了，饭也就熟了|揭开盖子，锅边还粘着几朵干花","生命提升 60 秒 · 生命恢复 10 秒",0,Potion.healthBoost.id,1200,0,Potion.regeneration.id,200,0);
    }
    public static void registerWild(){
        wild(0,"pearl_coral",2,4,6,0x68ead3,0xe3fff4,"枝头长着乳白色的小珠子，受伤的鱼常在枝杈间歇息","照顾最近的受伤潜水者，回复最大生命的 4%，最低 2、最高 8 点","剖开硬壳能舀出一勺软髓|闻起来很像刚煮开的牛奶|放凉后会在勺背上结一层薄皮");
        meal("pearl_coral_dish1",5,.45F,"白粥里搅着几缕珊髓|放凉了会结一层薄皮|有人专等着挑这层粥皮吃","回复 3 点生命",HEAL_3);
        meal("pearl_coral_dish2",8,.65F,"咬开才发现鱼肉里灌着汤|烫得让人直吸气|最后几个鱼丸往往要先拿筷子戳破","生命恢复 I 12 秒",0,Potion.regeneration.id,240,0);
        meal("pearl_coral_dish3",4,.35F,"白得像片贝壳|舀起来却软得挂不住勺|盛在洗干净的扇贝壳里正好一人一份","伤害吸收 II 30 秒",0,Potion.absorption.id,600,1);
        wild(1,"moon_cup",1,6,5,0x66adff,0xefff9b,"叶片向上拢成小盏，月色落在里面能存上好几天","为附近潜水者各回复 2 点生命和 60 点氧气","盛在小盏里的露水|倒出来时还浮着一层银光|搁到天亮再看，和寻常的水没什么两样");
        meal("moon_cup_dish1",3,.25F,"杯底积着一轮淡月|喝到最后才尝出一点苦|赶船的人常往里面多挤半个柠檬","水下呼吸 60 秒",0,Potion.waterBreathing.id,1200,0);
        meal("moon_cup_dish2",7,.6F,"藻叶裹着虾一同蒸熟|揭开时能闻见一股海风味|虾壳上还印着一层细细的叶纹","补满氧气，水下呼吸 20 秒",AIR,Potion.waterBreathing.id,400,0);
        meal("moon_cup_dish3",6,.5F,"糖衣亮得晃眼|里面的米糕倒没放多少糖|吃完一块，指尖上还沾着几粒亮粉","夜视 60 秒",0,Potion.nightVision.id,1200,0);
        wild(2,"doe_bell",2,5,7,0xf3e6ab,0xffffff,"串串白花垂在枝头，林间的小鹿常在这里舔舐伤口","治疗最近的受伤玩家，回复最大生命的 6%，最低 3、最高 12 点","尝着像刚剥开的嫩笋|嚼到最后却有股奶味|林子里的小鹿常把最嫩的几片吃得精光");
        meal("doe_bell_dish1",5,.35F,"花瓣炸得很薄|拿重些就碎成一手渣|碎下来的几片正好撒在热牛奶上","跳跃提升 II 45 秒",0,Potion.jump.id,900,1);
        meal("doe_bell_dish2",6,.6F,"梨肉煮得透亮|碗底留着几片脆生生的花瓣|炖梨的人会特意把这几片留到最后再放","回复 4 点生命",HEAL_4);
        meal("doe_bell_dish3",7,.5F,"把焯过水的菌菇撕开，和鹿铃瓣拌在一起|菌菇的土腥味正好让花香盖了过去|拌进来的几根嫩茎比菌柄还要脆","解除反胃和失明",CLEAR);
        wild(3,"honey_bough",3,8,5,0xffb344,0xfff09b,"树干上的小孔里渗着蜜，蚂蚁沿树皮排了很长的队","树荫内玩家回复 4 点生命，并获得 3 秒生命恢复 I","剥开后蜜汁顺着手腕流|沾在袖口很难洗净|采果人总是先把两边袖子卷得老高");
        meal("honey_bough_dish1",10,.8F,"边角烤得焦黑|撕开后蜜汁还在往外冒|离火近的那一面总要先被切下来","力量 I 30 秒",0,Potion.damageBoost.id,600,0);
        meal("honey_bough_dish2",8,.7F,"掰开时能拉出长长的蜜丝|小孩子最爱这一截|剩下的面包用来蘸汤也很合适","速度 II 35 秒",0,Potion.moveSpeed.id,700,1);
        meal("honey_bough_dish3",4,.45F,"晒过三天仍旧黏手|泡在水里倒是很快就散了|包果片的纸得先抹上一层薄油","生命恢复 I 12 秒",0,Potion.regeneration.id,240,0);
        wild(4,"glaze_sun",2,6,9,0xbcdf36,0xfff370,"花盘像只开裂的瓷碗，裂纹里塞满了黄绿色粉末","瞄准 1 秒后朝原方向喷射孢子，命中造成 4 点伤害和一层混沌辐射。侧移或躲到墙后可避开","壳里藏着一颗翠绿的仁|炒熟后有股陈皮味|城里卖香料的铺子也会收购一些");
        meal("glaze_sun_dish1",4,.4F,"小火炒到外壳开裂|吃起来有些像焦香的橘皮|炒锅凉了，屋里还留着一股香味","急迫 II 45 秒",0,Potion.digSpeed.id,900,1);
        meal("glaze_sun_dish2",8,.7F,"锅盖上凝着一层黄油|翻到锅底才见得着米|铲饭的时候得连着锅底翻上来","解除中毒，生命恢复 I 8 秒",DETOX,Potion.regeneration.id,160,0);
        meal("glaze_sun_dish3",6,.5F,"烤过的饼面裂成细纹|咬一口就掉一地碎屑|院里的麻雀也知道烤饼出炉的时辰","抗性提升 I 35 秒",0,Potion.resistance.id,700,0);
        wild(5,"spine_pine",3,5,12,0x539569,0xf5c573,"松针长得又粗又硬，树皮上留着许多弹射过的凹痕","向视线内最近的目标弹出松针，造成 7 点伤害","砸开尖硬的松壳才见到仁|烘烤后满屋都是油香|火候过了，仁中间就会泛出苦味");
        meal("spine_pine_dish1",5,.45F,"糖里挤满了松仁|想挑一颗出来颇费功夫|咬下去常常连糖带松仁一起粘住了牙","速度 II 35 秒",0,Potion.moveSpeed.id,700,1);
        meal("spine_pine_dish2",9,.75F,"鱼皮刷了几遍松油|连刺都烤得酥脆|趁热挤几滴柠檬汁，松香便散开了","抗火 55 秒",0,Potion.fireResistance.id,1100,0);
        meal("spine_pine_dish3",7,.55F,"汤里浮着一圈油星|像林子里漏下来的日光|勺子刮到底还能舀上几颗完整的松仁","生命恢复 I 12 秒",0,Potion.regeneration.id,240,0);
        wild(6,"storm_iris",1,7,4,0x9a8aff,0xbaffff,"雷雨过后花瓣噼啪作响，伸手去摘会麻上好一阵","对周围目标放电，造成 4 点伤害并施加 3 秒虚弱 I","切面有一圈圈螺纹|咬下去舌尖会微微发麻|山里人习惯用它腌制过冬的鱼肉");
        meal("storm_iris_dish1",4,.35F,"刚开坛时酸得牙疼|咽下去后嘴里还麻着|坛里的酸水也被留下来腌下一茬菜","急迫 II 45 秒",0,Potion.digSpeed.id,900,1);
        meal("storm_iris_dish2",10,.85F,"牛肉炖得能用筷子夹断|根须却怎么都煮不软|吃完肉，盘里常常只剩下一小捆根须","力量 I 30 秒",0,Potion.damageBoost.id,600,0);
        meal("storm_iris_dish3",3,.3F,"藏在舌下会噼啪作响|雨天格外明显|雨季里卖糖的会把罐口封上两层蜡","跳跃提升 II 45 秒",0,Potion.jump.id,900,1);
        wild(7,"ankle_reed",1,6,3,0x9aaa45,0xf4dc86,"叶尖常卷成一个活结，草丛里偶尔能捡到只旧靴子","缠住最近目标 1.5 秒，造成 2 点伤害。短时间内不会再次被同类藤蔓缠住","剥到最里层才有甜味|整根下锅总会缠住筷子|做汤时得先切成指节长的小段");
        meal("ankle_reed_dish1",5,.45F,"熬了一大锅只剩小半碗|倒是再不用加糖|芦节里的汁都熬进这几勺汤里了","解除反胃和失明",CLEAR);
        meal("ankle_reed_dish2",9,.8F,"拆开最后一个结时|粽子多半已经凉了|街口的摊主干脆随粽子送把小剪子","抗性提升 I 35 秒",0,Potion.resistance.id,700,0);
        meal("ankle_reed_dish3",4,.35F,"嫩芦节泡过醋后脆得出奇|隔桌也听得见响声|切成细片，倒是很适合夹进面包里","速度 II 35 秒",0,Potion.moveSpeed.id,700,1);
        wild(8,"tether_anemone",2,8,4,0xeb5b85,0xffd5b2,"触手在水里轻轻打着旋，碰到东西会猛地收紧","水下束缚最近目标 2 秒，造成 3 点伤害。挣脱后有短暂保护","断下的触须还会蜷成小圈|在盐水里浸过才肯舒展|从盐水里捞出来又会缠在一起");
        meal("tether_anemone_dish1",5,.45F,"薄得能看见盘底的花纹|蘸盐后又卷了起来|还没动筷子就能看出哪片蘸过了盐","水下呼吸 60 秒",0,Potion.waterBreathing.id,1200,0);
        meal("tether_anemone_dish2",8,.7F,"里面的须子绕了好几层|嚼起来颇有韧性|做丸子的人得先把长须剪成小段","伤害吸收 II 30 秒",0,Potion.absorption.id,600,1);
        meal("tether_anemone_dish3",10,.8F,"汤色红得吓人|入口却只有淡淡的鲜甜|锅里最先被夹走的是吸饱汤汁的豆腐","抗火 55 秒",0,Potion.fireResistance.id,1100,0);
        wild(9,"hush_lantern",2,9,5,0xef7046,0xffe273,"橘红色的囊果在黄昏时亮起来，靠近会闻到呛鼻的酸味","向周围散出暗雾，造成 3 点伤害与 2 秒失明，离开花丛即可避开下一轮","薄薄的果皮透着红光|咬破时有一股浓酸涌上来|即便熟透了也得蘸上一点蜂蜜");
        meal("hush_lantern_dish1",4,.4F,"抹在黑面包上|夜里也能看清被咬掉的那一口|连装过果酱的空瓶也会亮上一阵","夜视 60 秒",0,Potion.nightVision.id,1200,0);
        meal("hush_lantern_dish2",6,.5F,"喝下去从舌根一直酸到喉咙|额头跟着出了一层汗|船工们上岸以后总喜欢先要一小碗","解除中毒，生命恢复 I 8 秒",DETOX,Potion.regeneration.id,160,0);
        meal("hush_lantern_dish3",10,.85F,"果汁把鸭皮染得通红|盘底的酸汁比肉更受欢迎|切下来的头一片得留着蘸盘底的汁","隐身 35 秒",0,Potion.invisibility.id,700,0);
    }
    public static void registerFrontier(){
        wild(10,"hearth_lotus",1,5,5,0xda7766,0xffe8a4,"贴着温泉边的石头长，拨开花瓣，里面总留着一汪不结冰的水","为范围内受伤的玩家各回复 4 点生命，同类治疗不叠加","剥掉外面的绒毛|里面是温热的白瓤|捏起来像刚蒸熟的栗子");
        ration("hearth_lotus_dish1",6,0.58F,"勺子碰开最上面那层油花|底下的莲心还烫得很|雪地里捧上一碗，连指节也跟着暖了","抗寒 90 秒 · 回复 3 点生命",1,90,HEAL_3);
        ration("hearth_lotus_dish2",5,0.46F,"酥皮上粘着几根莲绒|赶路的时候常常掉得满襟都是|碎屑留在口袋里还能香上好几天","稳足 90 秒 · 速度 II 35 秒",2,90,0,Potion.moveSpeed.id,700,1);
        ration("hearth_lotus_dish3",8,0.75F,"莲心打成浆以后煮得很稠|凉了也能用筷子夹起来|小贩常把凉透的莲羹切成方块卖","抗寒、稳足 60 秒 · 生命恢复 I 12 秒",3,60,0,Potion.regeneration.id,240,0);
        wild(11,"ibex_berry",2,8,5,0xa22753,0xff7460,"冬天落尽了叶子，枝头还挂着红果，雪地里常能找到一圈细小的蹄印","给最近饥饿的生存玩家补充 2 点饥饿值，同类补给不叠加","冻硬了像一小串石子|在嘴里含一会儿就会渗出酸汁|岩羊常把雪地里的落果一颗颗拱出来");
        ration("ibex_berry_dish1",4,0.36F,"刚揭开盖子就能闻到一股酸味|杯底那几颗莓子反倒最甜|吃到最后，木勺也染成了淡红色","稳足 120 秒 · 解除反胃和失明",2,120,CLEAR);
        ration("ibex_berry_dish2",10,0.84F,"肉排上刷了厚厚的莓酱|靠骨头的地方烤得有些焦|停下来歇脚时总有人拿着骨头慢慢啃","抗寒 120 秒 · 力量 I 30 秒",1,120,0,Potion.damageBoost.id,600,0);
        ration("ibex_berry_dish3",7,0.72F,"几粒果干裹着压实的碎麦|得含软了才能咬得动|一小块足够在嘴里嚼上半段山路","抗寒、稳足 75 秒",3,75,0);
        wild(12,"aurora_plume",3,0,0,0x4598af,0x88ffdc,"只有雪线以上的老茎才挂得住灯穗，装在帐篷里能照亮半张地图","纯观赏，青绿和淡紫的穗尖发出微光，采后仍然发亮","用小瓶接下来的露水|隔着玻璃晃一晃|能看见一线淡绿色的光");
        ration("aurora_plume_dish1",3,0.25F,"剥得很薄的糖片|举到月亮底下还能看见一道青光|怕碎的人会把糖夹在两张薄饼之间","稳足 75 秒 · 夜视 60 秒",2,75,0,Potion.nightVision.id,1200,0);
        ration("aurora_plume_dish2",4,0.36F,"喝起来有股烤麦子的味道|杯沿留着一圈亮晶晶的糖霜|杯子空了还可以沿着边舔上一圈","抗寒 90 秒 · 急迫 II 45 秒",1,90,0,Potion.digSpeed.id,900,1);
        ration("aurora_plume_dish3",6,0.55F,"一碰盘子整块奶冻就跟着晃|里面裹着几滴没化开的穗露|最后一点穗露总会顺着碟边溜出去","抗寒、稳足 60 秒 · 夜视 60 秒",3,60,0,Potion.nightVision.id,1200,0);
        wild(13,"rime_fang",2,5,9,0x5579a2,0xbcefff,"竹节里积的水一夜就会冻实，遇到动静，外壳便顺着裂口弹开","瞄准最近目标 1 秒后射出冰棱，造成 6 点寒霜伤害和 3 秒缓慢 II。可侧移躲避","切开时能听见细小的碎冰声|靠近笋根的几片又涩又硬|当地人只留下笋尖最嫩的那一小截");
        ration("rime_fang_dish1",4,0.42F,"切得薄如纸的笋片|拌进盐里仍旧留着一口脆劲|切笋的刀稍钝些就得重新磨过","稳足 150 秒",2,150,0);
        ration("rime_fang_dish2",9,0.82F,"笋段吸足了肉汁|掰开时还会往外冒热气|留两段拌饭，比单吃肉还要香","抗寒 150 秒 · 回复 4 点生命",1,150,HEAL_4);
        ration("rime_fang_dish3",8,0.68F,"米饭带着一股清淡的竹香|锅巴要沿着竹节一点点刮下来|竹筒劈开以后，常能分得一整条锅巴","抗寒、稳足 90 秒",3,90,0);
        wild(14,"avalanche_bell",1,7,5,0x7977c8,0xdde6ff,"花冠里吊着几根冰柱，碰到一起会发出铜铃似的响声","铃声响起 1 秒后在原地放出一圈寒雾，造成 4 点寒霜伤害和 4 秒缓慢 III。可退出范围","银白色的花萼薄得透光|放在热锅里|转眼就缩成小小一团");
        ration("avalanche_bell_dish1",4,0.33F,"花萼浸透了蜂蜜|咬到花梗的时候才尝出一点苦味|有人就着这点苦味喝完一大杯茶","稳足 90 秒 · 跳跃提升 II 45 秒",2,90,0,Potion.jump.id,900,1);
        ration("avalanche_bell_dish2",6,0.53F,"汤里浮着几片白萼|稍不留神就会跟着热气一起吸进嘴里|得先用勺背把它们轻轻按进汤里","抗寒 105 秒 · 伤害吸收 II 30 秒",1,105,0,Potion.absorption.id,600,1);
        ration("avalanche_bell_dish3",10,0.86F,"锅底垫了厚厚一层铃萼|肉汤煮干后还留着一点清香|贴着锅底的花萼已经煎得酥脆了","抗寒、稳足 70 秒 · 抗性提升 I 35 秒",3,70,0,Potion.resistance.id,700,0);
        wild(15,"rift_oculus",2,6,10,0x472965,0xf76ce3,"寄在腐兽空掉的眼窝里，裂开的竖瞳会追着远处的活人转动","锁定最近玩家 1 秒后向原处射出紫光，造成 4 点伤害和 1 层混沌辐射。可侧移躲避","从瞳孔边缘剥下的薄膜|背着光看|里面有一条很细的黑线");
        ration("rift_oculus_dish1",4,0.38F,"半透明的凉粉里嵌着黑线|搅碎了也不会散开|第一次吃的人往往要先把黑线挑出来","抗辐射 60 秒 · 解除反胃和失明",4,60,CLEAR);
        ration("rift_oculus_dish2",7,0.61F,"煎蛋卷里裹着几层脆膜|切面看得人有些不自在|卷得再紧，中间也会留着一道小缝","抗辐射 90 秒",4,90,0);
        ration("rift_oculus_dish3",8,0.72F,"盛在黑碗里几乎看不出颜色|喝完才发现碗底还有一层胶质|舀到最后得把勺子在碗沿上刮一刮","抗辐射 45 秒 · 夜视 60 秒",4,45,0,Potion.nightVision.id,1200,0);
        wild(16,"marrow_sac",1,5,4,0x38214a,0xc5fa6c,"骨头里的软髓烂光了，紫黑色的囊袋却一天天鼓了起来","向周围喷出毒雾，每名玩家受到 3 点伤害和 3 层剧毒","去了外皮还有一股冲鼻的气味|沾在木勺上很久都洗不掉|处理毒囊的厨子都有一把单独的勺子");
        ration("marrow_sac_dish1",5,0.48F,"外面炸得又干又脆|里面的软髓却烫得人直吸气|店里端上桌时总会配一小碗冰水","抗剧毒 75 秒",8,75,0);
        ration("marrow_sac_dish2",9,0.74F,"米粒煮得油亮|碗里还残留着几粒遮不住气味的胡椒|饭一凉，勺子就能直直插在碗里","抗剧毒 100 秒",8,100,0);
        ration("marrow_sac_dish3",6,0.48F,"撇过几遍浮沫的清汤|端上桌时还得撒些碎姜|靠近锅边还能闻到一点骨头的味道","抗剧毒 45 秒 · 解除中毒，生命恢复 I 8 秒",8,45,DETOX,Potion.regeneration.id,160,0);
        wild(17,"hollow_chime",3,8,6,0x514067,0xb48dff,"几节中空的脊骨被黑筋吊在一起，四周没有风，骨节也会自己敲响","骨铃亮起 1 秒后向四周释放辐射，每名玩家受到 2 点伤害和 2 层混沌辐射","肉质很薄|嚼起来咯吱作响|炖久了会把汤熬得很稠");
        ration("hollow_chime_dish1",4,0.34F,"咬起来一声接着一声|躲在暗处的人很少带这个|酒馆的常客拿它来打发等酒的工夫","抗辐射 50 秒 · 速度 II 35 秒",4,50,0,Potion.moveSpeed.id,700,1);
        ration("hollow_chime_dish2",8,0.63F,"软骨炖得发白|汤放凉后整锅都成了冻|第二天早晨得连锅一块架回火上","抗辐射 75 秒 · 回复 4 点生命",4,75,HEAL_4);
        ration("hollow_chime_dish3",6,0.56F,"夹着碎软骨的肉冻|切下来的一片片都叠得整整齐齐|薄片放在手心里很快就会化开","抗辐射 105 秒",4,105,0);
        wild(18,"vein_leech",1,4,3,0x482050,0xe86598,"沿腐兽腹部的血管铺开，成片的细须蜷在地上，压过后又慢慢立起来","伸出血丝刺向最近玩家，造成 5 点伤害和 4 层剧毒","扯下来还会在手心里打结|洗净后有股淡淡的铁锈味|泡过它的水会慢慢泛出暗红色");
        ration("vein_leech_dish1",4,0.38F,"酸得舌根发紧|细须倒是舒展开了|碟底的醋被染成了浓重的紫红色","抗剧毒 60 秒 · 速度 II 35 秒",8,60,0,Potion.moveSpeed.id,700,1);
        ration("vein_leech_dish2",7,0.65F,"面条和紫须拌在一起|吃到最后也分不清哪根是哪根|偶尔有一根会从筷子上慢慢滑下来","抗剧毒 90 秒 · 回复 3 点生命",8,90,HEAL_3);
        ration("vein_leech_dish3",8,0.71F,"卷在铁签上的须子烤得微焦|嚼久了能尝出一点甜味|铁签抽出来，须子还保持着原来的形状","抗剧毒 55 秒 · 力量 I 30 秒",8,55,0,Potion.damageBoost.id,600,0);
        wild(19,"fallen_spine",3,9,7,0x371952,0xed71ff,"黑色脊骨从巨兽的遗骸里钻了出来，骨刺围着一团明灭不定的紫光","脊冠双环亮起 1 秒后向四周迸裂，每名玩家受到 5 点伤害、1 层混沌辐射和 3 层剧毒","敲碎外面的黑壳|紫色的内核在碗底滚来滚去|闻着有点焦苦");
        ration("fallen_spine_dish1",5,0.48F,"表皮烤得漆黑|掰开以后紫色的馅会沿着指缝往下淌|最好趁它还没流到袖子里就吃完","抗辐射、抗剧毒 40 秒",12,40,0);
        ration("fallen_spine_dish2",9,0.82F,"敲开封口的面皮|里面还咕嘟咕嘟地翻着紫色的泡|蒸气里带着一股熟栗子的香味","抗辐射、抗剧毒 60 秒 · 生命恢复 I 12 秒",12,60,0,Potion.regeneration.id,240,0);
        ration("fallen_spine_dish3",10,0.88F,"饼边捏成一圈尖角|最苦的那点髓核藏在正中间|分饼的时候，人人都想要靠边的一块","抗辐射、抗剧毒 90 秒",12,90,0);
        wild(20,"ice_cup",1,5,5,0x448dd2,0xb7fff7,"长在冰湖底下，叶片托着一颗银亮的气泡，隔着冰层看去就像一面小镜子","为附近水下玩家各补充 80 点氧气，同类补给不叠加","夹在叶片间的凝珠|含在嘴里很快就化了|只留下一点冰凉的甜味");
        ration("ice_cup_dish1",4,0.32F,"轻轻晃动杯子|凝珠便在杯底碰得叮当作响|声音停下时杯子里就只剩下清水了","抗寒 65 秒 · 补满氧气，水下呼吸 20 秒",1,65,AIR,Potion.waterBreathing.id,400,0);
        ration("ice_cup_dish2",6,0.57F,"凝珠夹在一层层鱼肉里|看上去像是冻住的水泡|切开以后，那些水泡也跟着分成了两半","稳足 90 秒 · 水下呼吸 60 秒",2,90,0,Potion.waterBreathing.id,1200,0);
        ration("ice_cup_dish3",8,0.6F,"珍珠煮得又软又滑|舀进勺子里还会滚出去两颗|碗底最后几颗得用小勺慢慢追着舀","抗寒、稳足 65 秒 · 夜视 60 秒",3,65,0,Potion.nightVision.id,1200,0);
        wild(21,"glacial_fin",2,6,7,0x498ba0,0xe9faff,"细长的叶片很像白鱼的背鳍，冰面上有人走过，整丛叶子都会竖起来","鳍尖亮起 1 秒后向最近目标的原位置射出冰刺，造成 5 点寒霜伤害和 4 秒缓慢 II。可侧移躲避","中间有根透明的叶脉|嚼起来比鱼骨软些|末端还挂着细小的冰碴");
        ration("glacial_fin_dish1",4,0.45F,"嫩叶切成了细丝|拌上醋以后才看得清叶脉|牙齿碰上叶脉，仍能听见冰裂似的声音","稳足 120 秒 · 补满氧气，水下呼吸 20 秒",2,120,AIR,Potion.waterBreathing.id,400,0);
        ration("glacial_fin_dish2",8,0.75F,"鱼油浸透了外面那层嫩叶|揭开时带下来一小块鱼皮|有人专挑紧挨着鱼肚的那片叶子吃","抗寒 120 秒 · 水下呼吸 60 秒",1,120,0,Potion.waterBreathing.id,1200,0);
        ration("glacial_fin_dish3",7,0.63F,"汤色白得像碎冰下面翻起来的浪花|入口却是热的|盛汤的木碗外面很快就挂了一层水珠","抗寒、稳足 85 秒 · 水下呼吸 60 秒",3,85,0,Potion.waterBreathing.id,1200,0);
        wild(22,"drowned_gills",2,6,8,0x362054,0xda7af7,"寄在沉底的腐兽头骨内，鳃片一张一合，吐出来的气泡到了水面也不会破","鳃片亮起 1 秒后向最近水下玩家的原位置射出孢子，造成 4 点伤害和 1 层混沌辐射。可侧游躲避","撕开时里面尽是小孔|浸在清水里能挤出好几串紫色的泡|退了颜色以后，薄片几乎和水一样透明");
        ration("drowned_gills_dish1",4,0.4F,"薄片在油里打着转|捞出来的时候已经卷成了小喇叭|装进纸袋里一晃就能听见沙沙声","抗辐射 65 秒 · 补满氧气，水下呼吸 20 秒",4,65,AIR,Potion.waterBreathing.id,400,0);
        ration("drowned_gills_dish2",7,0.64F,"鱼羹里浮着一层极细的紫沫|怎么撇也撇不干净|灶边的人索性留着它在碗里画花","抗辐射 95 秒 · 水下呼吸 60 秒",4,95,0,Potion.waterBreathing.id,1200,0);
        ration("drowned_gills_dish3",8,0.7F,"咬开面皮|一点深紫色的汁液会先顺着筷子流下来|盘子上总会留下几道弯弯的紫印","抗辐射 75 秒 · 夜视 60 秒",4,75,0,Potion.nightVision.id,1200,0);
        wild(23,"abyss_maw",1,8,5,0x4d1c5a,0xa2f380,"几圈骨齿围着腐兽的喉骨缓慢生长，最里面那圈总沾着一层绿浆","骨齿双环亮起 1 秒后向四周喷出毒沫，每名水下玩家受到 3 点伤害、1 层混沌辐射和 2 层剧毒","腺肉上排着细密的齿印|剥净外皮|里面的肉像浸透了水的海绵");
        ration("abyss_maw_dish1",6,0.55F,"敲掉盐壳能看见一个个小窝|每个里面都汪着汁水|吃完那层腺肉，剩下的汁正好拌饭","抗剧毒 100 秒 · 水下呼吸 60 秒",8,100,0,Potion.waterBreathing.id,1200,0);
        ration("abyss_maw_dish2",7,0.58F,"腺肉和鱼糜捶在一起|煮熟后弹得很难用勺子按住|船上的厨子总要先拿一颗试试弹性","抗辐射、抗剧毒 55 秒 · 补满氧气，水下呼吸 20 秒",12,55,AIR,Potion.waterBreathing.id,400,0);
        ration("abyss_maw_dish3",10,0.86F,"锅里咕嘟冒着青绿色的泡|最鲜的几块肉都沉在底下|最后得用长柄勺子把它们一点点捞上来","抗辐射、抗剧毒 75 秒 · 水下呼吸 60 秒",12,75,0,Potion.waterBreathing.id,1200,0);
    }
    private static void ration(String id,int hunger,float sat,String lore,String detail,int mask,int seconds,int extra,int... fx){
        GameRegistry.registerItem(new Meal(id,hunger,sat,lore,detail,extra,fx,mask,seconds),id);
    }
    private static void wild(int k,String id,int h,int seconds,int r,int rgb,int tip,String lore,String effect,String ingredient) {
        Item part=ingredient(id+"_part",ingredient);
        GameRegistry.registerItem(part,id+"_part");
        GameRegistry.registerBlock(new com.greyhat.dark_grey.block.BlockWildBloom(k,id,h,seconds,r,rgb,tip,lore,effect,part),
            com.greyhat.dark_grey.block.BlockWildBloom.Seed.class,id);
    }
    private static void plant(int kind,String id,String lore,String action,int interval,int radius,float light,String ingredientLore) {
        Item part=ingredient(id+"_part",ingredientLore);
        GameRegistry.registerItem(part,id+"_part");
        GameRegistry.registerBlock(new BlockReefPlant(kind,id,lore,action,interval,radius,light,part),BlockReefPlant.Seed.class,id);
    }
    private static void meal(String id,int hunger,float saturation,String lore,String benefit,int extra,int... effects) {
        GameRegistry.registerItem(new Meal(id,hunger,saturation,lore,benefit,extra,effects),id);
    }
    private static final int AIR=1,DETOX=2,CLEAR=4,HEAL_3=8,HEAL_4=16;
    private static Item ingredient(String id,String lore){
        Item edible=FreshProduce.create(id,lore);
        return edible!=null?edible:new Ingredient(id,lore);
    }
    private static final class Ingredient extends Item {
        final String[] lines;
        Ingredient(String id,String lore){
            lines=lore.split("[|]");
            setUnlocalizedName("dark_grey:"+id);
            setTextureName("dark_grey:"+id);
            setCreativeTab(DarkGrey.foodTab);
        }
        @Override @SideOnly(Side.CLIENT)
        public String getItemStackDisplayName(ItemStack s){return "§3"+super.getItemStackDisplayName(s);}
        @Override @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s,EntityPlayer p,List out,boolean adv){
            for(String l:lines)out.add("§8"+l);
            out.add(""); out.add("§7类型  §b植物食材");out.add("§7不可直接食用，可用于酿酒。");
        }
    }
    private static final class Meal extends ItemFood {
        final String[] lines;
        final int[] effects;
        final int extra, hunger,mask,seconds;
        final String benefit,ingredientKey;
        Meal(String id,int h,float sat,String lore,String tooltip,int extra,int[] effects){this(id,h,sat,lore,tooltip,extra,effects,0,0);}
        Meal(String id,int h,float sat,String lore,String tooltip,int extra,int[] effects,int mask,int seconds){


            super(h,sat,false);this.mask=mask;this.seconds=seconds;
            int suffix=id.lastIndexOf("_");
            this.ingredientKey="item.dark_grey:"+id.substring(0,suffix)+"_part.name";
            this.hunger=h;this.lines=lore.split("[|]");this.benefit=tooltip;this.effects=effects;this.extra=extra;
            setUnlocalizedName("dark_grey:"+id);
            setTextureName("dark_grey:"+id);
            setCreativeTab(DarkGrey.foodTab);
            setAlwaysEdible();
        }
        @Override protected void onFoodEaten(ItemStack stack,World w,EntityPlayer p){
            if(w.isRemote)return;
            if(mask!=0)com.greyhat.dark_grey.mark.type.MealWard.serve(p,mask,seconds);
            if((extra&AIR)!=0)p.setAir(300);
            if((extra&HEAL_3)!=0)p.heal(3F);
            if((extra&HEAL_4)!=0)p.heal(4F);
            if((extra&DETOX)!=0)p.removePotionEffect(Potion.poison.id);
            if((extra&CLEAR)!=0){p.removePotionEffect(Potion.confusion.id);p.removePotionEffect(Potion.blindness.id);}
            for(int i=0;i<effects.length;i+=3)p.addPotionEffect(new PotionEffect(effects[i],effects[i+1],effects[i+2]));
        }
        @Override @SideOnly(Side.CLIENT)
        public String getItemStackDisplayName(ItemStack s){return "§3"+super.getItemStackDisplayName(s);}
        @Override @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s,EntityPlayer p,List out,boolean adv){
            for(String l:lines)out.add("§8"+l);
            out.add("");
            out.add("§7类型  §b料理 · "+net.minecraft.util.StatCollector.translateToLocal(ingredientKey));
            out.add("§7饥饿值 +"+hunger+" · "+benefit);
            out.add("§7长按右键食用，饱食时也可食用。");
            if((mask&1)!=0)out.add("§7抗寒 · 免疫雪山植物的寒霜伤害。");
            if((mask&2)!=0)out.add("§7稳足 · 免疫植物施加的减速和缠绕。");
            if((mask&4)!=0)out.add("§7抗辐射 · 清除并免疫混沌辐射，已触发的瓦解保留。");
            if((mask&8)!=0)out.add("§7抗剧毒 · 清除并免疫剧毒印记，不抵挡普通中毒。");
            if(mask!=0)out.add("§7再次食用刷新时间，较短的抗性不会覆盖较长的。");
        }
    }
}
