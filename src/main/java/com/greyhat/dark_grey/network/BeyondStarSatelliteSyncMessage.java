package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class BeyondStarSatelliteSyncMessage implements IMessage {

    public int satellites;
    public int fadeTicks;

    public BeyondStarSatelliteSyncMessage() {}

    public BeyondStarSatelliteSyncMessage(int satellites) {
        this(satellites, 0);
    }

    public BeyondStarSatelliteSyncMessage(int satellites, int fadeTicks) {
        this.satellites = satellites;
        this.fadeTicks = fadeTicks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.satellites = buf.readInt();
        // Older packets contain only the count. The extra byte is only needed during fade-out.
        this.fadeTicks = buf.isReadable() ? buf.readUnsignedByte() : 0;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.satellites);
        if (fadeTicks > 0) buf.writeByte(fadeTicks);
    }

    public static class Handler implements IMessageHandler<BeyondStarSatelliteSyncMessage, IMessage> {

        @Override
        public IMessage onMessage(BeyondStarSatelliteSyncMessage message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                DarkGrey.proxy.scheduleBeyondStarSatelliteSync(message);
            }
            return null;
        }
    }
}
