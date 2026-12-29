package com.greyhat.dark_grey.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.greyhat.dark_grey.item.meteor.MeteorFlightTracker;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class MeteorImpactHandler implements IMessageHandler<MeteorImpactMessage, IMessage> {

    @Override
    public IMessage onMessage(MeteorImpactMessage message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().playerEntity;
        if (player != null) {
            MeteorFlightTracker.INSTANCE
                .handleClientImpact(player, message.getPosX(), message.getPosY(), message.getPosZ());
        }
        return null;
    }
}
