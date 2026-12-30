package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.combat.FrostCombat;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import static com.greyhat.dark_grey.combat.FrostPath.*;

/** Only a follow-up request. Movement, timing, hit lists and damage belong to the server. */
public final class FrostInput implements IMessage {
    private int step;
    public FrostInput() {}
    public FrostInput(int step) { this.step=step; }
    @Override public void fromBytes(ByteBuf b) { step=b.readableBytes()==1?b.readUnsignedByte():0; }
    @Override public void toBytes(ByteBuf b) { b.writeByte(step); }
    public static final class Handler implements IMessageHandler<FrostInput,IMessage> {
        @Override public IMessage onMessage(FrostInput m, MessageContext ctx) {
            if(m.step==DRAW || m.step==RETURN) FrostCombat.enqueue(ctx.getServerHandler().playerEntity,m.step);
            return null;
        }
    }
}
