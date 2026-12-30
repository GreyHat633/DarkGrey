package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.event.ServerLeftClickHandler;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** 只传递一次按下操作，目标、归属、伤害和冷却由服务端判定。 */
public final class SunLaunchInput implements IMessage {
    private boolean valid;

    @Override public void toBytes(ByteBuf out) { out.writeByte(1); }
    @Override public void fromBytes(ByteBuf in) { valid = in.readableBytes() == 1 && in.readUnsignedByte() == 1; }

    public static final class Handler implements IMessageHandler<SunLaunchInput, IMessage> {
        @Override public IMessage onMessage(SunLaunchInput input, MessageContext ctx) {
            if (input.valid) ServerLeftClickHandler.requestSun(ctx.getServerHandler().playerEntity);
            return null;
        }
    }
}
