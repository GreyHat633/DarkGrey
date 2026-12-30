package com.greyhat.dark_grey.client.event;

import net.minecraft.client.entity.EntityClientPlayerMP;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientInputEventHandler {

    public static final ClientInputEventHandler INSTANCE = new ClientInputEventHandler();

    private boolean wasAttackKeyDown = false;
    private boolean requestedAutoFire;

    private ClientInputEventHandler() {}

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && event.side == Side.CLIENT) {
            if (event.player instanceof EntityClientPlayerMP) {
                EntityClientPlayerMP clientPlayer = (EntityClientPlayerMP) event.player;
                if (com.greyhat.dark_grey.combat.ShatteredBoneStaffCastManager.locked(clientPlayer)) {
                    if (clientPlayer.movementInput != null) {
                        clientPlayer.movementInput.moveForward = 0.0f;
                        clientPlayer.movementInput.moveStrafe = 0.0f;
                        clientPlayer.movementInput.jump = false;
                        clientPlayer.movementInput.sneak = false;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.side == Side.CLIENT) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            if (mc.thePlayer != null && mc.currentScreen == null) {
                boolean isKeyDown = mc.gameSettings.keyBindAttack.getIsKeyPressed();
                if (isKeyDown && !wasAttackKeyDown) {
                    net.minecraft.item.ItemStack held = mc.thePlayer.getCurrentEquippedItem();
                    if (held != null && held.getItem() instanceof com.greyhat.dark_grey.api.IRPGItemContainer) {
                        if ("slag_eruptor"
                            .equals(((com.greyhat.dark_grey.api.IRPGItemContainer) held.getItem()).getRpgItemId())) {
                            com.greyhat.dark_grey.DarkGrey.NETWORK
                                .sendToServer(new com.greyhat.dark_grey.network.MessageStartAutomaticFire());
                            requestedAutoFire = true;
                        }
                    }
                } else if (!isKeyDown && requestedAutoFire) {
                    requestedAutoFire = false;
                    com.greyhat.dark_grey.DarkGrey.NETWORK
                        .sendToServer(new com.greyhat.dark_grey.network.MessageStopAutomaticFire());
                }
                wasAttackKeyDown = isKeyDown;
            } else {
                if (requestedAutoFire && mc.thePlayer != null && mc.getNetHandler() != null) {
                    com.greyhat.dark_grey.DarkGrey.NETWORK.sendToServer(
                        new com.greyhat.dark_grey.network.MessageStopAutomaticFire());
                }
                requestedAutoFire = wasAttackKeyDown = false;
            }
        }
    }

    private float lastRenderYaw = 0.0f;
    private float lastRenderPitch = 0.0f;
    private boolean hasLastRenderRot = false;

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.side != Side.CLIENT) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            hasLastRenderRot = false;
            return;
        }

        boolean isFused = com.greyhat.dark_grey.client.render.SolarRayRenderer.INSTANCE
            .isPlayerFused(mc.thePlayer.getEntityId());

        if (event.phase == TickEvent.Phase.START) {
            lastRenderYaw = mc.thePlayer.rotationYaw;
            lastRenderPitch = mc.thePlayer.rotationPitch;
            hasLastRenderRot = true;
        } else if (event.phase == TickEvent.Phase.END && isFused && hasLastRenderRot) {
            float deltaYaw = mc.thePlayer.rotationYaw - lastRenderYaw;
            float deltaPitch = mc.thePlayer.rotationPitch - lastRenderPitch;

            while (deltaYaw > 180.0F) deltaYaw -= 360.0F;
            while (deltaYaw < -180.0F) deltaYaw += 360.0F;

            float effectiveDeltaYaw = deltaYaw * 0.20F;
            float effectiveDeltaPitch = deltaPitch * 0.20F;

            mc.thePlayer.rotationYaw = lastRenderYaw + effectiveDeltaYaw;
            mc.thePlayer.rotationPitch = net.minecraft.util.MathHelper
                .clamp_float(lastRenderPitch + effectiveDeltaPitch, -90.0F, 90.0F);
        }
    }
}
