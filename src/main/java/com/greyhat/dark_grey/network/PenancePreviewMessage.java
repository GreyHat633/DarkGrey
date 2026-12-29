package com.greyhat.dark_grey.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.Vec3;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** 仅发给当前施法者。空落点或蓄力结束时用零半径清除指示器。 */
public final class PenancePreviewMessage implements IMessage {

    public int playerId, dimension;
    public double x, y, z;
    public float radius;
    public int hoverTicks;

    public PenancePreviewMessage() {}

    public static void send(EntityPlayer player, Vec3 point, float radius) {
        send(player, point, radius, 0);
    }

    public static void send(EntityPlayer player, Vec3 point, float radius, int hoverTicks) {
        if (!(player instanceof EntityPlayerMP)) return;
        EntityPlayerMP mp = (EntityPlayerMP) player;
        if (mp.playerNetServerHandler == null) return;
        PenancePreviewMessage message = new PenancePreviewMessage();
        message.playerId = mp.getEntityId();
        message.hoverTicks = hoverTicks;
        message.dimension = mp.dimension;
        if (point != null) {
            message.x = point.xCoord;
            message.y = point.yCoord;
            message.z = point.zCoord;
            message.radius = radius;
        }
        DarkGrey.NETWORK.sendTo(message, mp);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(playerId).writeInt(dimension).writeFloat(radius);
        if (radius > 0) buf.writeDouble(x).writeDouble(y).writeDouble(z);
        buf.writeByte(hoverTicks);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        playerId = buf.readInt();
        dimension = buf.readInt();
        radius = buf.readFloat();
        if (radius > 0) {
            x = buf.readDouble();
            y = buf.readDouble();
            z = buf.readDouble();
        }
        hoverTicks = buf.isReadable() ? buf.readUnsignedByte() : 0;
    }

    public static final class Handler implements IMessageHandler<PenancePreviewMessage, IMessage> {
        @Override
        public IMessage onMessage(PenancePreviewMessage message, MessageContext context) {
            if (context.side.isClient()) DarkGrey.proxy.schedulePenancePreview(message);
            return null;
        }
    }
}
