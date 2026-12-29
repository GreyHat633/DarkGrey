package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** 服务端批准一次冲刺，只传水平位移。命中、印记和冷却均留在服务端。 */
public final class KingdomDashMessage implements IMessage {
    public int dimension;
    public double dx, dz;

    public KingdomDashMessage() {}

    public KingdomDashMessage(int dimension, double dx, double dz) {
        this.dimension = dimension;
        this.dx = dx;
        this.dz = dz;
    }

    @Override
    public void toBytes(ByteBuf out) { out.writeInt(dimension).writeDouble(dx).writeDouble(dz); }

    @Override
    public void fromBytes(ByteBuf in) {
        dimension = in.readInt();
        dx = in.readDouble();
        dz = in.readDouble();
    }

    public static final class Handler implements IMessageHandler<KingdomDashMessage, IMessage> {
        @Override
        public IMessage onMessage(KingdomDashMessage message, MessageContext ctx) {
            DarkGrey.proxy.scheduleKingdomDash(message);
            return null;
        }
    }
}
