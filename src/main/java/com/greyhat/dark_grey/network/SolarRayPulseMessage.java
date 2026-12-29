package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class SolarRayPulseMessage implements IMessage {

    public int casterEntityId;
    public boolean isFused;
    public float[] beamLengths;

    public SolarRayPulseMessage() {
        this.beamLengths = new float[4];
    }

    public SolarRayPulseMessage(int casterEntityId, boolean isFused, float[] beamLengths) {
        this.casterEntityId = casterEntityId;
        this.isFused = isFused;
        this.beamLengths = beamLengths != null && beamLengths.length == 4 ? beamLengths : new float[4];
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.casterEntityId = buf.readInt();
        this.isFused = buf.readBoolean();
        this.beamLengths = new float[4];
        for (int i = 0; i < 4; i++) {
            this.beamLengths[i] = buf.readFloat();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.casterEntityId);
        buf.writeBoolean(this.isFused);
        for (int i = 0; i < 4; i++) {
            buf.writeFloat(this.beamLengths != null && i < this.beamLengths.length ? this.beamLengths[i] : 32.0f);
        }
    }

    public static class Handler implements IMessageHandler<SolarRayPulseMessage, IMessage> {

        @Override
        public IMessage onMessage(SolarRayPulseMessage message, MessageContext ctx) {
            DarkGrey.proxy.scheduleSolarRayPulse(message);
            return null;
        }
    }
}
