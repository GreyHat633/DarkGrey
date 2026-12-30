//
// Decompiled by Procyon v0.6.0
//

package com.greyhat.dark_grey;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.function.Supplier;

import net.minecraft.command.ICommand;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.ComponentRegistry;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.RPGItemDataManager;
import com.greyhat.dark_grey.api.RPGItemLoader;
import com.greyhat.dark_grey.command.CommandRPGHelp;
import com.greyhat.dark_grey.command.CommandRPGReload;
import com.greyhat.dark_grey.common.CommonProxy;
import com.greyhat.dark_grey.common.DarkGreyTab;
import com.greyhat.dark_grey.common.EntityVampire;
import com.greyhat.dark_grey.common.ItemTabIcon;
import com.greyhat.dark_grey.component.ComponentBloodSacrifice;
import com.greyhat.dark_grey.component.ComponentBoneCrusher;
import com.greyhat.dark_grey.component.ComponentCalamity;
import com.greyhat.dark_grey.component.ComponentErebus;
import com.greyhat.dark_grey.component.ComponentLawOfCycles;
import com.greyhat.dark_grey.component.ComponentSolarFlare;
import com.greyhat.dark_grey.component.ComponentSupernovaSet;
import com.greyhat.dark_grey.component.ComponentTrueLawOfCycles;
import com.greyhat.dark_grey.component.HeavyStrikeComponent;
import com.greyhat.dark_grey.component.LifestealComponent;
import com.greyhat.dark_grey.entity.EntityMadokaArrow;
import com.greyhat.dark_grey.entity.EntityMadokaRing;
import com.greyhat.dark_grey.entity.EntityPhantomStrike;
import com.greyhat.dark_grey.entity.EntityScythe;
import com.greyhat.dark_grey.event.RPGCoreEventHandler;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

@Mod(modid = "dark_grey", version = Tags.VERSION, name = "DarkGrey", acceptedMinecraftVersions = "[1.7.10]")
public class DarkGrey {

    public static final String MODID = "dark_grey";
    public static final String NAME = "DarkGrey";
    public static final String VERSION = Tags.VERSION;
    @Mod.Instance("dark_grey")
    public static DarkGrey instance;
    private com.greyhat.dark_grey.journal.CollectionLedger ledger;
    public static Item tabIcon;
    public static Item arrowOfLight;
    public static CreativeTabs creativeTab;
    public static CreativeTabs foodTab;
    public static CreativeTabs armorTab;
    public static CreativeTabs plantTab;
    public static final Logger LOG;
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("darkgrey");
    @SidedProxy(
        clientSide = "com.greyhat.dark_grey.common.ClientProxy",
        serverSide = "com.greyhat.dark_grey.common.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(final FMLPreInitializationEvent event) {
        ledger=new com.greyhat.dark_grey.journal.CollectionLedger(event.getModConfigurationDirectory());
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(ledger);
        NETWORK.registerMessage(com.greyhat.dark_grey.network.JournalSync.Handler.class,
            com.greyhat.dark_grey.network.JournalSync.Request.class,30,cpw.mods.fml.relauncher.Side.SERVER);
        NETWORK.registerMessage(com.greyhat.dark_grey.network.JournalSync.Reply.class,
            com.greyhat.dark_grey.network.JournalSync.class,31,cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.proxy.preInit(event);
        DarkGrey.proxy.registerNetworkHandlers();
        NETWORK.registerMessage(com.greyhat.dark_grey.network.GunInput.Handler.class,com.greyhat.dark_grey.network.GunInput.class,28,cpw.mods.fml.relauncher.Side.SERVER);
        NetworkRegistry.INSTANCE.registerGuiHandler(instance,new com.greyhat.dark_grey.item.SightSlot.Handler());
        NETWORK.registerMessage(com.greyhat.dark_grey.network.PublicHarvest.Handler.class,
            com.greyhat.dark_grey.network.PublicHarvest.class,29,cpw.mods.fml.relauncher.Side.SERVER);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new com.greyhat.dark_grey.network.PublicHarvest.Handler());
        com.greyhat.dark_grey.block.BloomClock.Events plants=new com.greyhat.dark_grey.block.BloomClock.Events();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(plants);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(plants);
        com.greyhat.dark_grey.combat.GunGear gear=new com.greyhat.dark_grey.combat.GunGear();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(gear);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(gear);
        com.greyhat.dark_grey.combat.AutomaticFireManager.register();
        RPGItemDataManager.getInstance()
            .initialize(event.getModConfigurationDirectory());
        GameRegistry.registerItem(DarkGrey.tabIcon = new ItemTabIcon(), "tab_icon");
        DarkGrey.creativeTab = new DarkGreyTab("DarkGrey");
        DarkGrey.foodTab = new DarkGreyTab("dark_grey.food", "tide_berry");
        DarkGrey.armorTab = new DarkGreyTab.ArmorSets();
        DarkGrey.plantTab = new DarkGreyTab.Plants();
        GameRegistry.registerItem(new com.greyhat.dark_grey.item.ItemBloodBanner(), "blood_banner");
        ComponentRegistry.register("裂解烧瓶", com.greyhat.dark_grey.component.ComponentFission::new);
        ComponentRegistry.register("滞火弓", com.greyhat.dark_grey.component.ComponentEmberwake::new);
        ComponentRegistry.register("永罚", com.greyhat.dark_grey.component.ComponentEternalPunishment::new);
        ComponentRegistry.register("灰与黑之国", com.greyhat.dark_grey.component.ComponentAshKingdom::new);
        ComponentRegistry.register("霜弦", com.greyhat.dark_grey.component.ComponentFrostChord::new);
        ComponentRegistry.register("核子殉道者", com.greyhat.dark_grey.component.ComponentNuclearMartyr::new);
        ComponentRegistry.register("氦闪", com.greyhat.dark_grey.component.ComponentHeliumFlash::new);
        ComponentRegistry.register("地幔崩坏", com.greyhat.dark_grey.component.ComponentMantleCollapse::new);
        ComponentRegistry.register("重击", (Supplier<IRPGComponent>) HeavyStrikeComponent::new);
        ComponentRegistry.register("吸血", (Supplier<IRPGComponent>) LifestealComponent::new);
        ComponentRegistry.register("超新星", (Supplier<IRPGComponent>) ComponentSupernovaSet::new);
        ComponentRegistry.register("虹之愿", (Supplier<IRPGComponent>) ComponentLawOfCycles::new);
        ComponentRegistry.register("圆环之理", (Supplier<IRPGComponent>) ComponentTrueLawOfCycles::new);
        ComponentRegistry.register("血祭", (Supplier<IRPGComponent>) ComponentBloodSacrifice::new);
        ComponentRegistry.register("劫难", (Supplier<IRPGComponent>) ComponentCalamity::new);
        ComponentRegistry.register("厄瑞波斯", (Supplier<IRPGComponent>) ComponentErebus::new);
        ComponentRegistry
            .register("灵气洪流", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentAuraTorrent::new);
        ComponentRegistry
            .register("炬火的残光", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentTorchAfterglow::new);
        ComponentRegistry
            .register("炬火残光", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentTorchAfterglow::new);
        ComponentRegistry.register("耀斑", (Supplier<IRPGComponent>) ComponentSolarFlare::new);
        ComponentRegistry
            .register("倒悬", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentSuspendedClockhand::new);
        ComponentRegistry
            .register("伊塔尼斯", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentItanis::new);
        ComponentRegistry
            .register("地底太阳", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentUndergroundSun::new);
        ComponentRegistry
            .register("烈阳", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentRedSun::new);
        ComponentRegistry
            .register("腐败瓶", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentCorruptionBomb::new);
        ComponentRegistry
            .register("彼方之星", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentBeyondStar::new);
        ComponentRegistry
            .register("陨骨星", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentBoneMeteorStar::new);
        ComponentRegistry.register(
            "碎骨瓶",
            (java.util.function.Supplier<com.greyhat.dark_grey.api.IRPGComponent>) com.greyhat.dark_grey.component.ComponentBoneFlask::new);
        ComponentRegistry.register("粉碎之骨", (Supplier<IRPGComponent>) ComponentBoneCrusher::new);
        ComponentRegistry
            .register("极性", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentPolarity::new);
        ComponentRegistry.register(
            "赫利俄斯爆破枪",
            (java.util.function.Supplier<com.greyhat.dark_grey.api.IRPGComponent>) com.greyhat.dark_grey.component.ComponentHeliosBlastGun::new);
        ComponentRegistry.register(
            "陨星",
            (java.util.function.Supplier<com.greyhat.dark_grey.api.IRPGComponent>) com.greyhat.dark_grey.component.ComponentMeteor::new);
        ComponentRegistry.register(
            "熔渣喷发器",
            (java.util.function.Supplier<com.greyhat.dark_grey.api.IRPGComponent>) com.greyhat.dark_grey.component.ComponentSlagEruptor::new);
        ComponentRegistry.register(
            "日耀",
            (java.util.function.Supplier<com.greyhat.dark_grey.api.IRPGComponent>) com.greyhat.dark_grey.component.ComponentSolarRay::new);
        com.greyhat.dark_grey.api.ComponentRegistry
            .register("狼毒M271", () -> new com.greyhat.dark_grey.component.ComponentWolfsbaneM271());
        com.greyhat.dark_grey.api.ComponentRegistry
            .register("热液喷口", () -> new com.greyhat.dark_grey.component.ComponentHydrothermalVent());
        ComponentRegistry.register(
            "碎骨权杖",
            (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentShatteredBoneStaff::new);
        ComponentRegistry
            .register("骸骨大炮", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentBoneCannon::new);
        ComponentRegistry
            .register("碎骨喷溅者", (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentBoneSplasher::new);
        ComponentRegistry.register(
            "粉碎骸骨",
            (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentShatteredSkeletonSet::new);
        ComponentRegistry.register(
            "焰金瓶",
            (Supplier<IRPGComponent>) com.greyhat.dark_grey.component.ComponentFlamegoldFlask::new);
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.ChaosMark(false));
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.ChaosMark(true));
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.DepthMark("decompression",0xff65e1ff));
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.DepthMark("pressure_seal",0xffee567a));
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.DepthMark("tide_rend",0xff83adff));
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.ScorchMarkType());
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.PoisonMarkType());
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.FractureMarkType());
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.AshScarMarkType());
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.ShatteredBoneMarkType());
        com.greyhat.dark_grey.mark.MarkRegistry
            .register(new com.greyhat.dark_grey.mark.type.PositivePolarityMarkType());
        com.greyhat.dark_grey.mark.MarkRegistry
            .register(new com.greyhat.dark_grey.mark.type.NegativePolarityMarkType());
        DarkGrey.LOG.info("======== DarkGrey Mod: RPG 组件和印记已注册 ========");
        com.greyhat.dark_grey.mark.MarkRegistry.register(new com.greyhat.dark_grey.mark.type.DepthMark("tide_shelter",0xff42e7ec));
        com.greyhat.dark_grey.mark.type.MealWard.register();
        RPGItemLoader.loadItemsFromData();
        GameRegistry.registerBlock(new com.greyhat.dark_grey.block.BlockTideBloom(),
            com.greyhat.dark_grey.block.BlockTideBloom.PlantItem.class,com.greyhat.dark_grey.block.BlockTideBloom.ID);
        com.greyhat.dark_grey.item.ItemTideMeal.register();
        com.greyhat.dark_grey.item.ReefFoods.register();
        GameRegistry.registerItem(new com.greyhat.dark_grey.item.ItemGreyJournal(),
            com.greyhat.dark_grey.item.ItemGreyJournal.ID);
        com.greyhat.dark_grey.item.ReefFoods.registerWild();
        com.greyhat.dark_grey.brew.Cellar.register();
        GameRegistry.registerItem(new com.greyhat.dark_grey.item.ItemGreyJournal(true),
            com.greyhat.dark_grey.item.ItemGreyJournal.COLLECTION);
        DarkGrey.LOG.info("======== DarkGrey Mod: RPG 物品已加载 ========");
        EntityRegistry
            .registerModEntity((Class) EntityVampire.class, "vampire", 0, (Object) DarkGrey.instance, 64, 3, true);
        EntityRegistry.registerModEntity(
            (Class) EntityMadokaArrow.class,
            "madoka_arrow",
            1,
            (Object) DarkGrey.instance,
            64,
            2,
            true);
        EntityRegistry.registerModEntity(
            (Class) EntityMadokaRing.class,
            "madoka_ring",
            2,
            (Object) DarkGrey.instance,
            64,
            20,
            true);
        EntityRegistry.registerModEntity(
            (Class) EntityScythe.class,
            "calamity_scythe",
            3,
            (Object) DarkGrey.instance,
            64,
            20,
            true);
        EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityAuraTorrent.class,
            "aura_torrent",
            4,
            (Object) DarkGrey.instance,
            64,
            20,
            true);
        EntityRegistry.registerModEntity(
            (Class) EntityPhantomStrike.class,
            "phantom_strike",
            5,
            (Object) DarkGrey.instance,
            64,
            20,
            true);
        EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityItanisArrow.class,
            "itanis_arrow",
            6,
            (Object) DarkGrey.instance,
            64,
            2,
            true);
        EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityUndergroundSunOrb.class,
            "underground_sun_orb",
            7,
            (Object) DarkGrey.instance,
            64,
            2,
            true);
        EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityRedSunFireball.class,
            "red_sun_fireball",
            8,
            (Object) DarkGrey.instance,
            64,
            2,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityCorruptionBomb.class,
            "corruption_bomb",
            9,
            (Object) DarkGrey.instance,
            64,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityStarBullet.class,
            "star_bullet",
            10,
            (Object) DarkGrey.instance,
            64,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityBoneFlask.class,
            "bone_flask",
            11,
            (Object) DarkGrey.instance,
            64,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityBoneSpikesField.class,
            "bone_spikes_field",
            12,
            (Object) DarkGrey.instance,
            64,
            10,
            false);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityBoneMarrowProjectile.class,
            "bone_marrow_projectile",
            13,
            (Object) DarkGrey.instance,
            144,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityBeyondStarSatellite.class,
            "beyond_star_satellite",
            14,
            (Object) DarkGrey.instance,
            64,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityBoneMeteor.class,
            "bone_meteor",
            15,
            (Object) DarkGrey.instance,
            64,
            4,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityHeliosBurningField.class,
            "helios_burning_field",
            17,
            (Object) DarkGrey.instance,
            64,
            10,
            false);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntitySunflameBullet.class,
            "sunflame_bullet",
            18,
            (Object) DarkGrey.instance,
            144,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityMeteorFireTrail.class,
            "meteor_fire_trail",
            24,
            (Object) DarkGrey.instance,
            64,
            10,
            false);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityHydrothermalVent.class,
            "hydrothermal_vent",
            25,
            (Object) DarkGrey.instance,
            64,
            10,
            false);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityFlamegoldFlask.class,
            "flamegold_flask",
            26,
            (Object) DarkGrey.instance,
            64,
            10,
            true);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityFlamegoldBurningField.class,
            "flamegold_burning_field",
            27,
            (Object) DarkGrey.instance,
            64,
            10,
            false);
        DarkGrey.LOG.info("======== DarkGrey Mod: 实体已注册 ========");
    }

    @Mod.EventHandler
    public void init(final FMLInitializationEvent event) {
        DarkGrey.LOG.info("======== DarkGrey Mod: Init 阶段开始 ========");
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            (Class) com.greyhat.dark_grey.entity.EntityWolfsbaneBullet.class,
            "wolfsbane_bullet",
            16,
            (Object) DarkGrey.instance,
            144,
            10,
            true);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityPenanceThorns.class,
            "penance_thorns", 19, DarkGrey.instance, 64, 5, false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityKingdomArc.class,
            "kingdom_arc", 20, DarkGrey.instance, 64, 20, false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityMartyrCloud.class,
            "martyr_cloud", 21, DarkGrey.instance, 128, 20, false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityHeliumFlash.class,
            "helium_flash", 22, DarkGrey.instance, 96, 20, false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityMantleWave.class,
            "mantle_wave", 23, DarkGrey.instance, 64, 20, false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityEmberArrow.class,"ember_arrow",28,instance,80,10,true);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityRelicWave.class,"relic_wave",29,instance,144,1,false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityAbyssPage.class,"abyss_page",30,instance,144,1,true);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityCastAnchor.class,"cast_anchor",31,instance,80,1,true);
        com.greyhat.dark_grey.combat.RelicCombat relics=new com.greyhat.dark_grey.combat.RelicCombat();
        MinecraftForge.EVENT_BUS.register(relics);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(relics);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityIgnisField.class,"ignis_field",32,instance,128,20,false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityFissionFlask.class,"fission_flask",33,instance,64,4,true);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityDepthBeam.class,"depth_beam",34,instance,144,4,false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntitySwampGrenade.class,"swamp_grenade",35,instance,64,2,false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityCorrosiveRain.class,"corrosive_rain",36,instance,80,5,false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityTideBubble.class,"tide_bubble",37,instance,40,5,false);
        EntityRegistry.registerModEntity(com.greyhat.dark_grey.entity.EntityDefilementSeal.class,"defilement_seal",38,instance,48,4,true);
        DarkGrey.proxy.registerRenderers();
        DarkGrey.proxy.init(event);
        DarkGrey.LOG.info("======== DarkGrey Mod: Init 阶段完成 ========");
        RPGCoreEventHandler eventHandler = new RPGCoreEventHandler();
        MinecraftForge.EVENT_BUS.register((Object) eventHandler);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) eventHandler);

        com.greyhat.dark_grey.event.UndergroundSunLifecycleHandler lifecycleHandler = new com.greyhat.dark_grey.event.UndergroundSunLifecycleHandler();
        MinecraftForge.EVENT_BUS.register((Object) lifecycleHandler);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) lifecycleHandler);

        com.greyhat.dark_grey.mark.MarkEventHandler markEventHandler = new com.greyhat.dark_grey.mark.MarkEventHandler();
        MinecraftForge.EVENT_BUS.register((Object) markEventHandler);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) markEventHandler);

        com.greyhat.dark_grey.mark.MarkTrackingHandler markTrackingHandler = new com.greyhat.dark_grey.mark.MarkTrackingHandler();
        MinecraftForge.EVENT_BUS.register((Object) markTrackingHandler);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) markTrackingHandler);

        com.greyhat.dark_grey.combat.PolarityPhysicsManager polarityPhysicsManager = new com.greyhat.dark_grey.combat.PolarityPhysicsManager();
        MinecraftForge.EVENT_BUS.register((Object) polarityPhysicsManager);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) polarityPhysicsManager);

        com.greyhat.dark_grey.event.RedSunBurnTracker redSunHandler = new com.greyhat.dark_grey.event.RedSunBurnTracker();
        MinecraftForge.EVENT_BUS.register((Object) redSunHandler);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) redSunHandler);

        com.greyhat.dark_grey.event.ErebusStateHandler erebusHandler = new com.greyhat.dark_grey.event.ErebusStateHandler();
        MinecraftForge.EVENT_BUS.register(erebusHandler);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) erebusHandler);

        com.greyhat.dark_grey.combat.ShatteredBoneAttackHandler shatteredBoneHandler = new com.greyhat.dark_grey.combat.ShatteredBoneAttackHandler();
        MinecraftForge.EVENT_BUS.register((Object) shatteredBoneHandler);

        MinecraftForge.EVENT_BUS.register((Object) new com.greyhat.dark_grey.event.CombatExplosionHandler());
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register((Object) new com.greyhat.dark_grey.event.ServerLeftClickHandler());

        com.greyhat.dark_grey.api.death.AbsoluteDeathService absoluteDeathService = new com.greyhat.dark_grey.api.death.AbsoluteDeathService();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(absoluteDeathService);
        com.greyhat.dark_grey.api.death.AbsoluteDeathEventHandler absoluteDeathEventHandler = new com.greyhat.dark_grey.api.death.AbsoluteDeathEventHandler();
        MinecraftForge.EVENT_BUS.register(absoluteDeathEventHandler);

        com.greyhat.dark_grey.combat.ShatteredBoneStaffCastManager.init();
        com.greyhat.dark_grey.combat.PenanceCast.Events.register();
        com.greyhat.dark_grey.combat.CycleRain.register();
        com.greyhat.dark_grey.entity.EntityMantleWave.register();
        com.greyhat.dark_grey.combat.KingdomCombat.register();
        com.greyhat.dark_grey.combat.FrostCombat.register();
        com.greyhat.dark_grey.combat.MartyrCast.register();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus()
            .register(new com.greyhat.dark_grey.event.PenanceLoginSync());
        com.greyhat.dark_grey.combat.SolarRayCastManager.init();
        com.greyhat.dark_grey.event.SolarDashTracker.register();
        com.greyhat.dark_grey.combat.ClockStop.register();
        com.greyhat.dark_grey.api.BeyondStarSatelliteManager.register();
        com.greyhat.dark_grey.item.meteor.MeteorDashTracker.register();
        com.greyhat.dark_grey.item.meteor.MeteorFlightTracker.register();
        com.greyhat.dark_grey.combat.HydrothermalVentManager.register();

        DarkGrey.LOG.info("======== DarkGrey Mod: RPG 事件处理器已注册 ========");
    }

    @Mod.EventHandler
    public void postInit(final FMLPostInitializationEvent event) {
        DarkGrey.proxy.postInit(event);
        final Boolean isDevEnv = (Boolean) Launch.blackboard.get("fml.deobfuscatedEnvironment");
        if (isDevEnv != null && isDevEnv) {
            this.dumpEnchantments();
        }
    }

    private void dumpEnchantments() {
        final JsonArray enchantArray = new JsonArray();
        for (final Enchantment ench : Enchantment.enchantmentsList) {
            if (ench != null) {
                final JsonObject obj = new JsonObject();
                obj.addProperty("id", (Number) ench.effectId);
                obj.addProperty("name", StatCollector.translateToLocal(ench.getName()));
                obj.addProperty("unlocalizedName", ench.getName());
                enchantArray.add((JsonElement) obj);
            }
        }
        final File dumpFile = new File("../RPGItem/enchantments_dump.json");
        try (final FileWriter writer = new FileWriter(dumpFile)) {
            final Gson gson = new GsonBuilder().setPrettyPrinting()
                .create();
            gson.toJson((JsonElement) enchantArray, (Appendable) writer);
            DarkGrey.LOG.info(
                "======== DarkGrey Mod: \u6210\u529f\u5bfc\u51fa\u9644\u9b54\u5217\u8868\u5230 "
                    + dumpFile.getAbsolutePath()
                    + " ========");
        } catch (final IOException e) {
            DarkGrey.LOG.error("Failed to dump enchantments", (Throwable) e);
        }
    }

    @Mod.EventHandler
    public void serverStarting(final FMLServerStartingEvent event) {
        ledger.start();
        DarkGrey.proxy.serverStarting(event);
        event.registerServerCommand((ICommand) new CommandRPGReload());
        event.registerServerCommand((ICommand) new CommandRPGHelp());
        event.registerServerCommand((ICommand) new com.greyhat.dark_grey.command.CommandDarkGrey());
    }

    static {
        LOG = LogManager.getLogger("dark_grey");
    }
}
