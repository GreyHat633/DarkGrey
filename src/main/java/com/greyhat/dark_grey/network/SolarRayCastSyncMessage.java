package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class SolarRayCastSyncMessage implements IMessage {

    public int casterEntityId;
    public byte phaseId;
    public int currentTicks;
    public boolean isEnd;

    public SolarRayCastSyncMessage() {}

    public SolarRayCastSyncMessage(int casterEntityId, byte phaseId, int currentTicks, boolean isEnd) {
        this.casterEntityId = casterEntityId;
        this.phaseId = phaseId;
        this.currentTicks = currentTicks;
        this.isEnd = isEnd;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.casterEntityId = buf.readInt();
        this.phaseId = buf.readByte();
        this.currentTicks = buf.readInt();
        this.isEnd = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.casterEntityId);
        buf.writeByte(this.phaseId);
        buf.writeInt(this.currentTicks);
        buf.writeBoolean(this.isEnd);
    }

    public static class Handler implements IMessageHandler<SolarRayCastSyncMessage, IMessage> {

        @Override
        public IMessage onMessage(SolarRayCastSyncMessage message, MessageContext ctx) {
            DarkGrey.proxy.scheduleSolarRayCastSync(message);
            return null;
        }
    }
}
