package com.greyhat.dark_grey.api;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.network.BeyondStarSatelliteSyncMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class BeyondStarSatelliteManager implements IExtendedEntityProperties {

    public static final String PROP_NAME = "BeyondStarSatellites";
    private static final String LIFETIME_KEY = "BeyondStarRemainingTicks";
    private static final int LIFETIME = 60 * 20;
    private static final int FADE = 20;
    private static final UUID SPEED_MODIFIER_UUID = UUID.fromString("1f2a3c4b-5d6e-7f8a-9b0c-1d2e3f4a5b6c");
    private static final AttributeModifier SPEED_MODIFIER = new AttributeModifier(
        SPEED_MODIFIER_UUID,
        "BeyondStarSatelliteSpeed",
        0.20,
        2).setSaved(false);

    private final EntityPlayer player;
    private int satellites = 0;
    // One deadline for the entire volley. Adding satellites never renews it.
    private int remainingTicks;
    private int clientFadeEnd;

    public BeyondStarSatelliteManager(EntityPlayer player) {
        this.player = player;
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new EventHandler());
        FMLCommonHandler.instance()
            .bus()
            .register(new EventHandler());
    }

    public static BeyondStarSatelliteManager get(EntityPlayer player) {
        return (BeyondStarSatelliteManager) player.getExtendedProperties(PROP_NAME);
    }

    public static int getCount(EntityPlayer player) {
        BeyondStarSatelliteManager mgr = get(player);
        return mgr != null ? mgr.satellites : 0;
    }

    public int getCount() {
        return satellites;
    }

    public static void addSatellites(EntityPlayer player, int amount) {
        BeyondStarSatelliteManager mgr = get(player);
        if (mgr != null) {
            mgr.setSatellites(Math.min(8, mgr.satellites + amount));
        }
    }

    public static void consumeAll(EntityPlayer player) {
        BeyondStarSatelliteManager mgr = get(player);
        if (mgr != null) {
            mgr.setSatellites(0);
        }
    }

    public void setSatellites(int count) {
        setSatellites(count, satellites == 0 ? LIFETIME : remainingTicks);
    }

    private void setSatellites(int count, int remaining) {
        count = Math.max(0, Math.min(8, count));
        remainingTicks = count == 0 ? 0 : remaining;
        if (this.satellites != count) {
            this.satellites = count;
            updateSpeedModifier();
            sync();
        }
    }

    private void tickOrbit() {
        if (satellites == 0) return;
        if (--remainingTicks <= 0) {
            setSatellites(0);
        } else if (remainingTicks == FADE) {
            sync();
        }
    }

    // Only the server removes satellites. A fade does not prevent firing.
    public void applyClientSync(int count, int fadeTicks) {
        setSatellites(count);
        clientFadeEnd = fadeTicks > 0 && satellites > 0
            ? player.ticksExisted + Math.min(FADE, fadeTicks) : 0;
    }

    public float fadeProgress(float partialTicks) {
        if (clientFadeEnd == 0) return 0F;
        float left = (clientFadeEnd - player.ticksExisted - partialTicks) / FADE;
        return 1F - Math.max(0F, Math.min(1F, left));
    }

    private void updateSpeedModifier() {
        IAttributeInstance attr = player.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (attr != null) {
            attr.removeModifier(SPEED_MODIFIER);
            if (this.satellites > 0) {
                attr.applyModifier(SPEED_MODIFIER);
            }
        }
    }

    public void sync() {
        if (player instanceof EntityPlayerMP) {
            int fadeTicks = remainingTicks <= FADE ? remainingTicks : 0;
            DarkGrey.NETWORK.sendTo(new BeyondStarSatelliteSyncMessage(satellites, fadeTicks), (EntityPlayerMP) player);
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound compound) {
        compound.setInteger("Satellites", this.satellites);
        if (satellites > 0) compound.setInteger(LIFETIME_KEY, remainingTicks);
        else compound.removeTag(LIFETIME_KEY);
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        satellites = Math.max(0, Math.min(8, compound.getInteger("Satellites")));
        // Legacy saves have a count but no timer. Allow one full minute on first load.
        int saved = compound.hasKey(LIFETIME_KEY) ? compound.getInteger(LIFETIME_KEY) : LIFETIME;
        remainingTicks = satellites > 0 ? Math.max(0, Math.min(LIFETIME, saved)) : 0;
        if (remainingTicks == 0) satellites = 0;
        updateSpeedModifier();
    }

    @Override
    public void init(Entity entity, World world) {}

    public static class EventHandler {

        @SubscribeEvent
        public void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.player.worldObj.isRemote) return;
            BeyondStarSatelliteManager mgr = get(event.player);
            if (mgr != null) mgr.tickOrbit();
        }

        @SubscribeEvent
        public void onEntityConstructing(EntityEvent.EntityConstructing event) {
            if (event.entity instanceof EntityPlayer && event.entity.getExtendedProperties(PROP_NAME) == null) {
                event.entity
                    .registerExtendedProperties(PROP_NAME, new BeyondStarSatelliteManager((EntityPlayer) event.entity));
            }
        }

        @SubscribeEvent
        public void onPlayerClone(Clone event) {
            if (!event.wasDeath) {
                BeyondStarSatelliteManager oldMgr = get(event.original);
                BeyondStarSatelliteManager newMgr = get(event.entityPlayer);
                if (oldMgr != null && newMgr != null) {
                    newMgr.setSatellites(oldMgr.satellites, oldMgr.remainingTicks);
                }
            } else {
                BeyondStarSatelliteManager newMgr = get(event.entityPlayer);
                if (newMgr != null) {
                    newMgr.setSatellites(0);
                }
            }
        }

        @SubscribeEvent
        public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
            BeyondStarSatelliteManager mgr = get(event.player);
            if (mgr != null) {
                mgr.sync();
                mgr.updateSpeedModifier();
            }
        }

        @SubscribeEvent
        public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            BeyondStarSatelliteManager mgr = get(event.player);
            if (mgr != null) {
                mgr.sync();
                mgr.updateSpeedModifier();
            }
        }

        @SubscribeEvent
        public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
            BeyondStarSatelliteManager mgr = get(event.player);
            if (mgr != null) {
                mgr.sync();
                mgr.updateSpeedModifier();
            }
        }
    }
}
