package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** HUD snapshot, sent only to the wielder. No client timing is used to authorize casts. */
public final class KingdomStatusMessage implements IMessage {

    public int count, required, guard, cooldown, rift, dash;
    public int charge, chargeTicks, sequence;

    public KingdomStatusMessage() {}

    public KingdomStatusMessage(int count, int required, int guard, int cooldown, int rift, int dash) {
        this.count = count;
        this.required = required;
        this.guard = guard;
        this.cooldown = cooldown;
        this.rift = rift;
        this.dash = dash;
    }

    @Override
    public void fromBytes(ByteBuf in) {
        count = in.readUnsignedByte();
        required = in.readUnsignedByte();
        guard = in.readUnsignedShort();
        cooldown = in.readUnsignedShort();
        rift = in.readUnsignedShort();
        dash = in.readUnsignedShort();
        charge = in.readUnsignedShort();
        chargeTicks = in.readUnsignedShort();
        sequence = in.readInt();
    }

    @Override
    public void toBytes(ByteBuf out) {
        out.writeByte(count).writeByte(required).writeShort(guard).writeShort(cooldown).writeShort(rift).writeShort(dash);
        out.writeShort(charge).writeShort(chargeTicks).writeInt(sequence);
    }

    public static final class Handler implements IMessageHandler<KingdomStatusMessage, IMessage> {
        @Override
        public IMessage onMessage(KingdomStatusMessage message, MessageContext ctx) {
            DarkGrey.proxy.scheduleKingdomStatus(message);
            return null;
        }
    }
}
