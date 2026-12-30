package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.combat.GunGear;
import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;
public final class GunInput implements IMessage {
    private int op=-1,slot=-1;
    public GunInput(){}
    public GunInput(int op,int slot){this.op=op;this.slot=slot;}
    public void toBytes(ByteBuf b){b.writeByte(op);b.writeByte(slot);}
    public void fromBytes(ByteBuf b){if(b.readableBytes()==2){op=b.readUnsignedByte();slot=b.readUnsignedByte();}}
    public static final class Handler implements IMessageHandler<GunInput,IMessage>{
        public IMessage onMessage(GunInput m,MessageContext ctx){
            if(m.op>=0 && m.op<=1 && m.slot>=0 && m.slot<9)GunGear.request(ctx.getServerHandler().playerEntity,m.op,m.slot);
            return null;
        }
    }
}
