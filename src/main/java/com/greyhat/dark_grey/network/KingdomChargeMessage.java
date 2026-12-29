package com.greyhat.dark_grey.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** 客户端只报告按键状态。蓄力时长、攻击力与朝向都由服务端决定。 */
public final class KingdomChargeMessage implements IMessage {
    public static final int BEGIN = 0, HOLD = 1, RELEASE = 2, CANCEL = 3;
    private static final Map<EntityPlayerMP, List<KingdomChargeMessage>> PENDING = new WeakHashMap<>();
    public int action, slot, sequence;

    public KingdomChargeMessage() {}

    public KingdomChargeMessage(int action, int slot, int sequence) {
        this.action = action;
        this.slot = slot;
        this.sequence = sequence;
    }

    @Override
    public void toBytes(ByteBuf out) {
        out.writeByte(action).writeByte(slot).writeInt(sequence);
    }

    @Override
    public void fromBytes(ByteBuf in) {
        action = in.readUnsignedByte();
        slot = in.readUnsignedByte();
        sequence = in.readInt();
    }

    public static synchronized void queue(EntityPlayerMP player, KingdomChargeMessage input) {
        if (player == null || input.action < BEGIN || input.action > CANCEL || input.slot < 0 || input.slot > 8) return;
        List<KingdomChargeMessage> inputs = PENDING.computeIfAbsent(player, k -> new ArrayList<>(4));
        if (inputs.size() < 12) inputs.add(input);
    }

    public static synchronized List<KingdomChargeMessage> drain(EntityPlayerMP player) {
        return PENDING.remove(player);
    }

    public static final class Handler implements IMessageHandler<KingdomChargeMessage, IMessage> {
        @Override
        public IMessage onMessage(KingdomChargeMessage input, MessageContext ctx) {
            queue(ctx.getServerHandler().playerEntity, input);
            return null;
        }
    }
}
