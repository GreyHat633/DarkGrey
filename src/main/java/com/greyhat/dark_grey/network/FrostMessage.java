package com.greyhat.dark_grey.network;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.combat.FrostPath;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** One small snapshot per transition. No per-frame particles or position streaming. */
public final class FrostMessage implements IMessage {
    public int caster,dimension,phase;
    public FrostPath path;
    public int[] marks;
    public FrostMessage() {}
    public FrostMessage(int caster,int dimension,int phase,FrostPath path,int[] marks) {
        this.caster=caster; this.dimension=dimension; this.phase=phase;
        this.path=path; this.marks=marks;
    }
    @Override public void toBytes(ByteBuf b) {
        b.writeInt(caster).writeInt(dimension).writeByte(phase);
        b.writeDouble(path.x).writeDouble(path.y).writeDouble(path.z);
        b.writeFloat((float)path.dx).writeFloat((float)path.dy).writeFloat((float)path.dz);
        int n=marks==null?0:Math.min(64,marks.length);
        b.writeByte(n);
        for(int i=0;i<n;i++) b.writeInt(marks[i]);
    }
    @Override public void fromBytes(ByteBuf b) {
        if (b.readableBytes()<46) return;
        caster=b.readInt(); dimension=b.readInt(); phase=b.readUnsignedByte();
        path=new FrostPath(b.readDouble(),b.readDouble(),b.readDouble(),b.readFloat(),b.readFloat(),b.readFloat());
        int n=b.readUnsignedByte();
        if(n>64 || b.readableBytes()!=n*4) { path=null; return; }
        marks=new int[n];
        for(int i=0;i<n;i++) marks[i]=b.readInt();
    }
    public static final class Handler implements IMessageHandler<FrostMessage,IMessage> {
        @Override public IMessage onMessage(FrostMessage m,MessageContext ctx) {
            if(m.path!=null && m.phase>=FrostPath.DRAW && m.phase<=FrostPath.END) DarkGrey.proxy.scheduleFrost(m);
            return null;
        }
    }
}
