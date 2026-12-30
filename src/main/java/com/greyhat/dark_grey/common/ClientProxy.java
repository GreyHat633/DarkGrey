package com.greyhat.dark_grey.common;

import net.minecraft.item.Item;

public class ClientProxy extends CommonProxy {
    @Override public void journalReply(com.greyhat.dark_grey.network.JournalSync state){
        com.greyhat.dark_grey.client.render.GreyJournalScreen.receive(state);
    }
    @Override public void openJournal(boolean collect){
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
            new com.greyhat.dark_grey.client.render.GreyJournalScreen(collect));
    }

    @Override
    public void init(cpw.mods.fml.common.event.FMLInitializationEvent event) {
        super.init(event);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);

        com.greyhat.dark_grey.mark.client.ClientMarkCache cache = new com.greyhat.dark_grey.mark.client.ClientMarkCache();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(cache);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(cache);

        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.greyhat.dark_grey.mark.client.render.MarkEntityOverlayRenderer());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(com.greyhat.dark_grey.client.render.ShatteredBoneCircleRenderer.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(com.greyhat.dark_grey.client.render.PenancePreviewRenderer.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.greyhat.dark_grey.client.render.KingdomHud.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.greyhat.dark_grey.client.render.ClockSoulHud());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.greyhat.dark_grey.client.render.SunOrbHud.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.greyhat.dark_grey.client.render.BloodBannerRenderer());
        com.greyhat.dark_grey.client.render.KingdomBackTrail.register();
        com.greyhat.dark_grey.client.render.RelicTrails.register();
        com.greyhat.dark_grey.client.render.FrostEffects.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.greyhat.dark_grey.client.render.WeaponBursts.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.greyhat.dark_grey.client.render.CycleConstellation.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.greyhat.dark_grey.client.render.SolarStars.INSTANCE);
        com.greyhat.dark_grey.client.render.MartyrHud.register();
        com.greyhat.dark_grey.client.event.HeliumInput.register();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new com.greyhat.dark_grey.client.event.MantleInput());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.greyhat.dark_grey.client.event.KingdomChargeInput.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(
            com.greyhat.dark_grey.client.event.KingdomChargeInput.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(
            com.greyhat.dark_grey.client.event.KingdomStride.INSTANCE);
        com.greyhat.dark_grey.client.render.PolarityUIRenderer polarityRenderer = new com.greyhat.dark_grey.client.render.PolarityUIRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(polarityRenderer);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(polarityRenderer);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(com.greyhat.dark_grey.client.event.ClientInputEventHandler.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(com.greyhat.dark_grey.client.event.ClientInputEventHandler.INSTANCE);

        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(com.greyhat.dark_grey.client.render.SolarRayRenderer.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(com.greyhat.dark_grey.client.render.SolarRayRenderer.INSTANCE);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.greyhat.dark_grey.mark.client.render.MarkTargetPanelRenderer());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.greyhat.dark_grey.mark.client.render.MarkSelfHudRenderer());
    }

    @Override
    public void spawnParticle(net.minecraft.world.World world, String particleName, double x, double y, double z,
        double velX, double velY, double velZ) {
        if (world != null) {
            world.spawnParticle(particleName, x, y, z, velX, velY, velZ);
        }
    }

    @Override
    public void spawnPenanceParticle(net.minecraft.world.World world, double x, double y, double z,
        double vx, double vy, double vz, boolean spark) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (world != mc.theWorld || mc.renderViewEntity == null || mc.effectRenderer == null
            || mc.renderViewEntity.getDistanceSq(x, y, z) > 48 * 48) return;
        int setting = mc.gameSettings.particleSetting;
        if (setting >= 2 || world.rand.nextDouble() >= Config.particleDensity * (setting == 1 ? 0.5 : 1.0)) return;
        mc.effectRenderer.addEffect(new com.greyhat.dark_grey.client.particle.EntityPenanceMistFX(
            world, x, y, z, vx, vy, vz, spark));
    }

    @cpw.mods.fml.common.eventhandler.SubscribeEvent
    public void onMouseEvent(net.minecraftforge.client.event.MouseEvent event) {
        // 在各武器独立处理左键之前附带投球，不取消或重放原攻击。
        com.greyhat.dark_grey.client.render.SunOrbHud.INSTANCE.press(event);
        if (com.greyhat.dark_grey.client.render.FrostEffects.press(event)
            || com.greyhat.dark_grey.client.event.MantleInput.press(event)
            || com.greyhat.dark_grey.client.event.HeliumInput.press(event)) {
            event.setCanceled(true);
            return;
        }
        if (com.greyhat.dark_grey.client.event.KingdomChargeInput.INSTANCE.mouse(event)) {
            event.setCanceled(true);
            return;
        }
        if (event.button == 0 && event.buttonstate) { // Left click pressed
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            if (mc.thePlayer != null && mc.currentScreen == null) {
                net.minecraft.item.ItemStack held = mc.thePlayer.getCurrentEquippedItem();
                if (held != null && held.getItem() instanceof com.greyhat.dark_grey.api.IRPGItemContainer) {
                    com.greyhat.dark_grey.api.IRPGItemContainer container = (com.greyhat.dark_grey.api.IRPGItemContainer) held
                        .getItem();
                    if (held.getItem() instanceof com.greyhat.dark_grey.item.ItemDepthGun) {
                        com.greyhat.dark_grey.DarkGrey.NETWORK.sendToServer(new com.greyhat.dark_grey.network.ItanisModeSwitchMessage());
                        event.setCanceled(true);
                        return;
                    }
                    if (("ocean_anchor".equals(container.getRpgItemId()) || "abyss_pages".equals(container.getRpgItemId()) || "defilement".equals(container.getRpgItemId()))
                        && (mc.objectMouseOver == null || mc.objectMouseOver.entityHit == null)) {
                        com.greyhat.dark_grey.DarkGrey.NETWORK.sendToServer(new com.greyhat.dark_grey.network.ItanisModeSwitchMessage());
                    }
                    if ("itanis".equals(container.getRpgItemId())
                        || "underground_sun".equals(container.getRpgItemId())) {
                        com.greyhat.dark_grey.DarkGrey.NETWORK
                            .sendToServer(new com.greyhat.dark_grey.network.ItanisModeSwitchMessage());
                        event.setCanceled(true);
                    }
                }
            }
        }
    }

    @Override
    public void scheduleSolarFlareImpact(final double motionX, final double motionY, final double motionZ) {
        net.minecraft.client.Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    net.minecraft.entity.player.EntityPlayer player = net.minecraft.client.Minecraft
                        .getMinecraft().thePlayer;
                    if (player == null) {
                        return;
                    }
                    com.greyhat.dark_grey.event.SolarDashTracker.markHit(player);
                    player.motionX = motionX;
                    player.motionY = motionY;
                    player.motionZ = motionZ;

                }
            });
    }

    @Override
    public void scheduleConfigApply(final String json) {
        net.minecraft.client.Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    com.greyhat.dark_grey.api.RPGItemDataManager.getInstance()
                        .applyRemoteConfig(json);
                }
            });
    }

    @Override
    public void scheduleMarkSync(final com.greyhat.dark_grey.network.MarkSyncMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.mark.client.ClientMarkCache.updateMark(
                    message.entityId,
                    message.data,
                    message.changeReason,
                    message.displayedDelta,
                    message.immediateTriggered);
            }
        });
    }

    @Override
    public void scheduleBeyondStarSatelliteSync(
        final com.greyhat.dark_grey.network.BeyondStarSatelliteSyncMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                net.minecraft.entity.player.EntityPlayer player = net.minecraft.client.Minecraft
                    .getMinecraft().thePlayer;
                if (player == null) return;
                com.greyhat.dark_grey.api.BeyondStarSatelliteManager manager = com.greyhat.dark_grey.api.BeyondStarSatelliteManager
                    .get(player);
                if (manager != null) {
                    manager.applyClientSync(message.satellites, message.fadeTicks);
                }
            }
        });
    }

    @Override
    public void scheduleMarkRemove(final com.greyhat.dark_grey.network.MarkRemoveMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.mark.client.ClientEntityMarks marks = com.greyhat.dark_grey.mark.client.ClientMarkCache
                    .get(message.entityId);
                if (marks != null) {
                    marks.removeMark(message.markId);
                }
            }
        });
    }

    @Override
    public void scheduleMarkSnapshot(final com.greyhat.dark_grey.network.MarkSnapshotMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.mark.client.ClientMarkCache.clear(message.entityId);
                if (message.marks == null) {
                    return;
                }
                for (com.greyhat.dark_grey.network.MarkSyncMessage.MarkData data : message.marks) {
                    com.greyhat.dark_grey.mark.client.ClientMarkCache
                        .updateMark(message.entityId, data, (byte) 0, 0, false);
                }
            }
        });
    }

    @Override
    public void scheduleMarkClearEntity(final com.greyhat.dark_grey.network.MarkClearEntityMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.mark.client.ClientMarkCache.clear(message.entityId);
            }
        });
    }

    @Override
    public void scheduleErebusHit(final com.greyhat.dark_grey.network.ErebusHitMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().theWorld;
                if (world == null || message.entityIds == null) {
                    return;
                }
                for (int id : message.entityIds) {
                    net.minecraft.entity.Entity entity = world.getEntityByID(id);
                    if (entity != null) {
                        com.greyhat.dark_grey.client.render.WeaponBursts.INSTANCE.curseTarget(entity);
                    }
                }
            }
        });
    }

    @Override
    public void scheduleUndergroundSunExplosion(
        final com.greyhat.dark_grey.network.UndergroundSunExplosionMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                spawnUndergroundSunExplosion(message);
            }
        });
    }

    @Override
    public void scheduleShatteredBoneParticles(
        final com.greyhat.dark_grey.network.ShatteredBoneParticlesMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().theWorld;
                if (world == null) {
                    return;
                }
                for (int i = 0; i < com.greyhat.dark_grey.network.ShatteredBoneParticlesMessage.PARTICLE_COUNT; i++) {
                    int offset = i * 3;
                    world.spawnParticle(
                        "iconcrack_352",
                        message.x,
                        message.y,
                        message.z,
                        message.velocities[offset],
                        message.velocities[offset + 1],
                        message.velocities[offset + 2]);
                }
            }
        });
    }

    public void scheduleShatteredBoneCastStart(
        final com.greyhat.dark_grey.network.ShatteredBoneStaffCastStartMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.client.render.ShatteredBoneCircleRenderer.INSTANCE.addCast(
                    message.casterEntityId,
                    message.anchorX,
                    message.anchorY,
                    message.anchorZ,
                    message.radius,
                    message.castStartWorldTime,
                    message.castEndWorldTime);
            }
        });
    }

    public void scheduleShatteredBoneCastEnd(
        final com.greyhat.dark_grey.network.ShatteredBoneStaffCastEndMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.client.render.ShatteredBoneCircleRenderer.INSTANCE
                    .removeCast(message.casterEntityId);
            }
        });
    }

    @Override
    public void schedulePenancePreview(final com.greyhat.dark_grey.network.PenancePreviewMessage message) {
        runOnClientThread(() -> com.greyhat.dark_grey.client.render.PenancePreviewRenderer.INSTANCE.update(message));
    }

    @Override
    public void scheduleKingdomStatus(final com.greyhat.dark_grey.network.KingdomStatusMessage message) {
        runOnClientThread(() -> com.greyhat.dark_grey.client.render.KingdomHud.INSTANCE.update(message));
    }

    @Override
    public void scheduleFrost(final com.greyhat.dark_grey.network.FrostMessage message) {
        runOnClientThread(() -> com.greyhat.dark_grey.client.render.FrostEffects.accept(message));
    }

    @Override
    public void scheduleWeaponBurst(final com.greyhat.dark_grey.network.WeaponBurstMessage message) {
        runOnClientThread(() -> com.greyhat.dark_grey.client.render.WeaponBursts.INSTANCE.accept(message));
    }

    @Override
    public void scheduleKingdomDash(final com.greyhat.dark_grey.network.KingdomDashMessage message) {
        runOnClientThread(() -> com.greyhat.dark_grey.client.event.KingdomStride.INSTANCE.begin(message));
    }

    @Override
    public void scheduleSolarRayCastSync(final com.greyhat.dark_grey.network.SolarRayCastSyncMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.client.render.SolarRayRenderer.INSTANCE
                    .updateCast(message.casterEntityId, message.phaseId, message.currentTicks, message.isEnd);
            }
        });
    }

    @Override
    public void scheduleSolarRayPulse(final com.greyhat.dark_grey.network.SolarRayPulseMessage message) {
        runOnClientThread(new Runnable() {

            @Override
            public void run() {
                com.greyhat.dark_grey.client.render.SolarRayRenderer.INSTANCE
                    .triggerPulse(message.casterEntityId, message.isFused, message.beamLengths);
            }
        });
    }

    private static void runOnClientThread(Runnable runnable) {
        net.minecraft.client.Minecraft.getMinecraft()
            .func_152344_a(runnable);
    }


    private static void spawnUndergroundSunExplosion(
        com.greyhat.dark_grey.network.UndergroundSunExplosionMessage message) {
        net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().theWorld;
        if (world == null) {
            return;
        }
        double x = message.x;
        double y = message.y;
        double z = message.z;
        float radius = message.radius;
        if (!Double.isFinite(x+y+z+radius) || radius <= 0 || radius > 64) return;
        com.greyhat.dark_grey.client.render.SolarStars.INSTANCE.add(world,message);
        int setting = net.minecraft.client.Minecraft.getMinecraft().gameSettings.particleSetting;
        double density = Math.min(1,Math.max(0,Config.particleDensity))*(setting==2 ? .15 : setting==1 ? .52 : 1);
        if (density <= 0) return;

        // 让星芒逐渐虚化，减少遮挡轮廓的白烟。
        for (int i = 0; i < (int)(2*density); i++) {
            double ox = (world.rand.nextDouble() - 0.5D) * radius * 0.5D;
            double oy = (world.rand.nextDouble() - 0.5D) * radius * 0.5D;
            double oz = (world.rand.nextDouble() - 0.5D) * radius * 0.5D;
            world.spawnParticle("largeexplode", x + ox, y + oy, z + oz, 0.0D, 0.0D, 0.0D);
        }
        for (int i = 0; i < (int)(76*density); i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double dist = world.rand.nextDouble() * radius;
            double px = x + Math.cos(angle) * dist;
            double pz = z + Math.sin(angle) * dist;
            double py = y + (world.rand.nextDouble() - 0.5D) * 4.0D;
            double vx = Math.cos(angle) * 1.5D;
            double vz = Math.sin(angle) * 1.5D;
            double vy = (world.rand.nextDouble() - 0.5D) * 1.5D;
            world.spawnParticle("flame", px, py, pz, vx, vy, vz);
            if (i % 3 == 0) {
                world.spawnParticle("crit", px, py, pz, vx * 1.5D, vy * 1.5D, vz * 1.5D);
            }
        }
    }

    @Override public Object brewery(com.greyhat.dark_grey.brew.BrewContainer c){
        return c==null?null:new com.greyhat.dark_grey.client.render.BrewScreen(c);
    }
    @Override public Object optics(net.minecraft.entity.player.EntityPlayer p){return new com.greyhat.dark_grey.client.render.SightGui(p);}
    @Override
    public void registerRenderers() {
        com.greyhat.dark_grey.client.render.DepthHud.install();
        com.greyhat.dark_grey.client.render.TideBloomRenderer.install();
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityTideBubble.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityEmberArrow.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityDefilementSeal.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityAbyssPage.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityCastAnchor.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityRelicWave.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityDepthBeam.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityIgnisField.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityFissionFlask.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntitySwampGrenade.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(com.greyhat.dark_grey.entity.EntityCorrosiveRain.class,new com.greyhat.dark_grey.client.render.DepthRenderer());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityMadokaArrow.class,
            new com.greyhat.dark_grey.client.render.RenderMadokaArrow());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityMadokaRing.class,
            new com.greyhat.dark_grey.client.render.RenderMadokaRing());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityScythe.class,
            new com.greyhat.dark_grey.client.render.RenderScythe());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityAuraTorrent.class,
            new com.greyhat.dark_grey.client.render.RenderInvisible());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityPhantomStrike.class,
            new com.greyhat.dark_grey.client.render.RenderPhantomStrike());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityItanisArrow.class,
            new com.greyhat.dark_grey.client.render.RenderItanisArrow());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityUndergroundSunOrb.class,
            new com.greyhat.dark_grey.client.render.RenderUndergroundSunOrb());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityRedSunFireball.class,
            new com.greyhat.dark_grey.client.render.RenderRedSunFireball());
        com.greyhat.dark_grey.client.render.FlaskRenderer flasks = new com.greyhat.dark_grey.client.render.FlaskRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(flasks);
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityCorruptionBomb.class, flasks);
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityStarBullet.class,
            new com.greyhat.dark_grey.client.render.RenderStarBullet());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityWolfsbaneBullet.class,
            new com.greyhat.dark_grey.client.render.GunRoundRenderer(com.greyhat.dark_grey.client.render.GunRoundRenderer.WOLF));
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityBoneFlask.class, flasks);
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityBoneSpikesField.class, flasks);
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityBoneMarrowProjectile.class,
            new com.greyhat.dark_grey.client.render.GunRoundRenderer(com.greyhat.dark_grey.client.render.GunRoundRenderer.BONE));
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityBeyondStarSatellite.class,
            new com.greyhat.dark_grey.client.render.RenderBeyondStarSatellite());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityBoneMeteor.class,
            new com.greyhat.dark_grey.client.render.RenderBoneMeteor());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntitySunflameBullet.class,
            new com.greyhat.dark_grey.client.render.GunRoundRenderer(com.greyhat.dark_grey.client.render.GunRoundRenderer.SOLAR));
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityHeliosBurningField.class,
            new com.greyhat.dark_grey.client.render.RenderHeliosBurningField());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityMeteorFireTrail.class,
            new com.greyhat.dark_grey.client.render.RenderInvisible());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityHydrothermalVent.class,
            new com.greyhat.dark_grey.client.render.RenderHydrothermalVent());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityFlamegoldFlask.class, flasks);
        // 燃烧区域与飞行瓶共用客户端渲染器。
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityFlamegoldBurningField.class, flasks);

        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityPenanceThorns.class,
            new com.greyhat.dark_grey.client.render.RenderPenanceThorns());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityKingdomArc.class,
            new com.greyhat.dark_grey.client.render.RenderKingdomArc());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityMartyrCloud.class,
            new com.greyhat.dark_grey.client.render.RenderMartyrCloud());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityHeliumFlash.class,
            new com.greyhat.dark_grey.client.render.RenderHeliumFlash());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.greyhat.dark_grey.entity.EntityMantleWave.class,
            new com.greyhat.dark_grey.client.render.RenderMantleWave());

        // Register BeyondStarOrbitRenderer
        com.greyhat.dark_grey.client.render.BeyondStarOrbitRenderer beyondStarRenderer = new com.greyhat.dark_grey.client.render.BeyondStarOrbitRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(beyondStarRenderer);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(beyondStarRenderer);

        com.greyhat.dark_grey.client.render.SupernovaArmorModel.registerIcons();
        if (com.greyhat.dark_grey.DarkGrey.tabIcon != null)
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
                com.greyhat.dark_grey.DarkGrey.tabIcon, new com.greyhat.dark_grey.client.render.RuneBookIcon());
        net.minecraft.item.Item frost = cpw.mods.fml.common.registry.GameRegistry.findItem("dark_grey", "frost_chord");
        if (frost != null) net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            frost, new com.greyhat.dark_grey.client.render.FrostBladeRenderer());
        net.minecraft.item.Item anchor = cpw.mods.fml.common.registry.GameRegistry.findItem("dark_grey","ocean_anchor");
        if(anchor!=null)net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(anchor,
            com.greyhat.dark_grey.client.render.AnchorModel.INSTANCE);
        net.minecraft.item.Item tide = cpw.mods.fml.common.registry.GameRegistry.findItem("dark_grey", "eternal_tide");
        if (tide != null) net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            tide, com.greyhat.dark_grey.client.render.FrostBladeRenderer.tide());
        net.minecraft.item.Item hammer = cpw.mods.fml.common.registry.GameRegistry.findItem("dark_grey", "bone_crusher");
        if (hammer != null) net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            hammer, new com.greyhat.dark_grey.client.render.BoneHammerRenderer());

        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.greyhat.dark_grey.client.render.HarvestInput());
        com.greyhat.dark_grey.client.render.ArsenalRenderer.register();

        // Register Supernova planet renderer
        com.greyhat.dark_grey.client.render.SupernovaPlanetRenderer planetRenderer = new com.greyhat.dark_grey.client.render.SupernovaPlanetRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(planetRenderer);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(planetRenderer);

        // Register Shattered Bone Circle Renderer
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(com.greyhat.dark_grey.client.render.ShatteredBoneCircleRenderer.INSTANCE);

        // Register Gun HUD Renderer
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(com.greyhat.dark_grey.client.render.GunHudRenderer.INSTANCE);

        // Register Meteor Trajectory Renderer
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.greyhat.dark_grey.item.meteor.MeteorTrajectoryRenderer());
    }

    @Override
    public void registerItemRenderer(Item item, String equippedTextureName) {
        if ("mantle_collapse_equipped".equals(equippedTextureName)) {
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
                item, new com.greyhat.dark_grey.client.render.MantleHammerRenderer());
            return;
        }
        if ("ash_and_black_equipped".equals(equippedTextureName)) {
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
                item, new com.greyhat.dark_grey.client.render.KingdomBladeRenderer(equippedTextureName));
            return;
        }
        net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(item, new com.greyhat.dark_grey.client.render.RPGItemRenderer(equippedTextureName));
    }

    @Override
    public void registerScaledItemRenderer(Item item, String equippedTextureName, float scale) {
        if ("meteor".equals(equippedTextureName) || "meteor_equipped".equals(equippedTextureName)) {
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
                item, new com.greyhat.dark_grey.client.render.MantleHammerRenderer(equippedTextureName));
            return;
        }
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            item,
            new com.greyhat.dark_grey.client.render.RPGItemRenderer(equippedTextureName, scale));
    }

    public void registerBowRenderer(Item item) {
        if (item instanceof com.greyhat.dark_grey.item.ItemRPGBow &&
            "emberwake_bow".equals(((com.greyhat.dark_grey.item.ItemRPGBow)item).getRpgItemId())) {
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(item,
                new com.greyhat.dark_grey.client.render.RenderEmberwake());
            return;
        }
        net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(item, new com.greyhat.dark_grey.client.render.RenderRPGBow());
    }

    public void ignisReleased(int caster,int age) {
        com.greyhat.dark_grey.client.render.DepthHud.detached(caster,age);
    }

    public void registerScytheRenderer(Item item, String equippedTextureName) {
        // Scythes use custom RenderScytheWeapon in first person/third person for scaled sword grip.
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            item,
            new com.greyhat.dark_grey.client.render.RenderScytheWeapon(equippedTextureName));
    }

    public void registerLanceRenderer(Item item, String equippedTextureName) {
        net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(item, new com.greyhat.dark_grey.client.render.RenderRPGLance(equippedTextureName));
    }

    @Override
    public void registerGunRenderer(Item item, String id, String texture) {
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            item, new com.greyhat.dark_grey.client.render.RenderRPGGun(id));
    }

    public void registerAnimatedItemRenderer(Item item, String equippedTextureName, int frames, int frameTimeMs) {
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            item,
            new com.greyhat.dark_grey.client.render.AnimatedRPGItemRenderer(equippedTextureName, frames, frameTimeMs));
    }
}
