package com.greyhat.dark_grey.common;

import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.Tags;
import com.greyhat.dark_grey.event.BoneCrusherCombatHandler;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

public class CommonProxy {
    public void openJournal(boolean collect) {}
    public void journalReply(com.greyhat.dark_grey.network.JournalSync state){}
    public void ignisReleased(int caster,int age) {}

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        DarkGrey.LOG.info(Config.greeting);
        DarkGrey.LOG.info("DarkGrey mod loaded, version " + Tags.VERSION);
        MinecraftForge.EVENT_BUS.register((Object) new BoneCrusherCombatHandler());
    }

    public void spawnParticle(net.minecraft.world.World world, String particleName, double x, double y, double z,
        double velX, double velY, double velZ) {}

    public void spawnPenanceParticle(net.minecraft.world.World world, double x, double y, double z,
        double vx, double vy, double vz, boolean spark) {}

    public void init(FMLInitializationEvent event) {}

    public void postInit(FMLPostInitializationEvent event) {}

    public void serverStarting(FMLServerStartingEvent event) {}

    public void registerItemRenderer(Item item, String equippedTextureName) {}

    public void registerScaledItemRenderer(Item item, String equippedTextureName, float scale) {}

    public void registerLanceRenderer(Item item, String equippedTextureName) {}

    public void registerAnimatedItemRenderer(Item item, String equippedTextureName, int frames, int frameTimeMs) {}

    public void registerRenderers() {}

    public void registerBowRenderer(Item item) {}

    public void registerScytheRenderer(Item item, String equippedTextureName) {}

    public void registerGunRenderer(Item item, String id, String texture) {}

    public Object brewery(com.greyhat.dark_grey.brew.BrewContainer c){return null;}
    public Object optics(net.minecraft.entity.player.EntityPlayer p){return null;}
    public void registerNetworkHandlers() {
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.ConfigSyncHandler.class,
            com.greyhat.dark_grey.network.ConfigSyncMessage.class,
            0,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.SolarFlareImpactHandler.class,
            com.greyhat.dark_grey.network.SolarFlareImpactMessage.class,
            1,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.ItanisModeSwitchHandler.class,
            com.greyhat.dark_grey.network.ItanisModeSwitchMessage.class,
            2,
            cpw.mods.fml.relauncher.Side.SERVER);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.UndergroundSunExplosionHandler.class,
            com.greyhat.dark_grey.network.UndergroundSunExplosionMessage.class,
            3,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MarkSyncHandler.class,
            com.greyhat.dark_grey.network.MarkSyncMessage.class,
            4,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MarkRemoveHandler.class,
            com.greyhat.dark_grey.network.MarkRemoveMessage.class,
            5,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MarkSnapshotHandler.class,
            com.greyhat.dark_grey.network.MarkSnapshotMessage.class,
            6,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MarkClearEntityHandler.class,
            com.greyhat.dark_grey.network.MarkClearEntityMessage.class,
            7,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.ErebusHitHandler.class,
            com.greyhat.dark_grey.network.ErebusHitMessage.class,
            8,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.ShatteredBoneParticlesHandler.class,
            com.greyhat.dark_grey.network.ShatteredBoneParticlesMessage.class,
            9,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.ShatteredBoneStaffCastStartHandler.class,
            com.greyhat.dark_grey.network.ShatteredBoneStaffCastStartMessage.class,
            10,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.ShatteredBoneStaffCastEndHandler.class,
            com.greyhat.dark_grey.network.ShatteredBoneStaffCastEndMessage.class,
            11,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.BeyondStarSatelliteSyncMessage.Handler.class,
            com.greyhat.dark_grey.network.BeyondStarSatelliteSyncMessage.class,
            12,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.PolarityExplosionEffectHandler.class,
            com.greyhat.dark_grey.network.PolarityExplosionEffectMessage.class,
            14,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MessageStartAutomaticFireHandler.class,
            com.greyhat.dark_grey.network.MessageStartAutomaticFire.class,
            15,
            cpw.mods.fml.relauncher.Side.SERVER);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MessageStopAutomaticFireHandler.class,
            com.greyhat.dark_grey.network.MessageStopAutomaticFire.class,
            16,
            cpw.mods.fml.relauncher.Side.SERVER);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.PenancePreviewMessage.Handler.class,
            com.greyhat.dark_grey.network.PenancePreviewMessage.class,
            17,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.KingdomStatusMessage.Handler.class,
            com.greyhat.dark_grey.network.KingdomStatusMessage.class,
            18,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.KingdomDashMessage.Handler.class,
            com.greyhat.dark_grey.network.KingdomDashMessage.class,
            19,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.KingdomChargeMessage.Handler.class,
            com.greyhat.dark_grey.network.KingdomChargeMessage.class,
            20,
            cpw.mods.fml.relauncher.Side.SERVER);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.WeaponBurstMessage.Handler.class,
            com.greyhat.dark_grey.network.WeaponBurstMessage.class,
            21,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.MeteorImpactHandler.class,
            com.greyhat.dark_grey.network.MeteorImpactMessage.class,
            22,
            cpw.mods.fml.relauncher.Side.SERVER);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.SolarRayCastSyncMessage.Handler.class,
            com.greyhat.dark_grey.network.SolarRayCastSyncMessage.class,
            23,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.SolarRayPulseMessage.Handler.class,
            com.greyhat.dark_grey.network.SolarRayPulseMessage.class,
            24,
            cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.FrostMessage.Handler.class,
            com.greyhat.dark_grey.network.FrostMessage.class, 25, cpw.mods.fml.relauncher.Side.CLIENT);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.FrostInput.Handler.class,
            com.greyhat.dark_grey.network.FrostInput.class, 26, cpw.mods.fml.relauncher.Side.SERVER);
        DarkGrey.NETWORK.registerMessage(
            com.greyhat.dark_grey.network.SunLaunchInput.Handler.class,
            com.greyhat.dark_grey.network.SunLaunchInput.class, 27, cpw.mods.fml.relauncher.Side.SERVER);
    }

    public void scheduleWeaponBurst(com.greyhat.dark_grey.network.WeaponBurstMessage message) {}
    public void scheduleFrost(com.greyhat.dark_grey.network.FrostMessage message) {}

    public void scheduleKingdomDash(com.greyhat.dark_grey.network.KingdomDashMessage message) {}

    public void scheduleKingdomStatus(com.greyhat.dark_grey.network.KingdomStatusMessage message) {}

    public void schedulePenancePreview(com.greyhat.dark_grey.network.PenancePreviewMessage message) {}

    public void scheduleConfigApply(String json) {}

    public void scheduleSolarFlareImpact(double motionX, double motionY, double motionZ) {}

    public void scheduleBeyondStarSatelliteSync(com.greyhat.dark_grey.network.BeyondStarSatelliteSyncMessage message) {}

    public void scheduleMarkSync(com.greyhat.dark_grey.network.MarkSyncMessage message) {}

    public void scheduleMarkRemove(com.greyhat.dark_grey.network.MarkRemoveMessage message) {}

    public void scheduleMarkSnapshot(com.greyhat.dark_grey.network.MarkSnapshotMessage message) {}

    public void scheduleMarkClearEntity(com.greyhat.dark_grey.network.MarkClearEntityMessage message) {}

    public void scheduleErebusHit(com.greyhat.dark_grey.network.ErebusHitMessage message) {}

    public void scheduleUndergroundSunExplosion(com.greyhat.dark_grey.network.UndergroundSunExplosionMessage message) {}

    public void scheduleShatteredBoneParticles(com.greyhat.dark_grey.network.ShatteredBoneParticlesMessage message) {}

    public void scheduleShatteredBoneCastStart(
        com.greyhat.dark_grey.network.ShatteredBoneStaffCastStartMessage message) {}

    public void scheduleShatteredBoneCastEnd(com.greyhat.dark_grey.network.ShatteredBoneStaffCastEndMessage message) {}

    public void scheduleSolarRayCastSync(com.greyhat.dark_grey.network.SolarRayCastSyncMessage message) {}

    public void scheduleSolarRayPulse(com.greyhat.dark_grey.network.SolarRayPulseMessage message) {}
}
