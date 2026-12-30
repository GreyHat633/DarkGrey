package com.greyhat.dark_grey.network;

import java.util.*;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.journal.CollectionIndex;
import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

public final class JournalSync implements IMessage {
    public int serial,taken,available,result;
    public byte[] flags;
    public JournalSync(){}
    public JournalSync(int session,byte[] flags,int taken,int available,int status){
        this.serial=session;this.flags=flags.clone();this.taken=taken;this.available=available;result=status;
    }
    @Override public void fromBytes(ByteBuf b){
        if(b.readableBytes()!=13+CollectionIndex.BYTES){b.skipBytes(b.readableBytes());return;}
        serial=b.readInt();taken=b.readInt();available=b.readInt();result=b.readUnsignedByte();
        flags=new byte[CollectionIndex.BYTES];b.readBytes(flags);
    }
    @Override public void toBytes(ByteBuf b){b.writeInt(serial).writeInt(taken).writeInt(available).writeByte(result).writeBytes(flags);}
    public static final class Reply implements IMessageHandler<JournalSync,IMessage>{
        public IMessage onMessage(JournalSync s,MessageContext ctx){
            if(s.flags!=null)DarkGrey.proxy.journalReply(s);return null;
        }
    }
    public static final class Request implements IMessage {
        public int tier=-2,serial;
        public Request(){}
        public Request(int serial,int tier){this.serial=serial;this.tier=tier;}
        @Override public void toBytes(ByteBuf b){b.writeInt(serial).writeByte(tier);}
        @Override public void fromBytes(ByteBuf b){
            if(b.readableBytes()!=5){b.skipBytes(b.readableBytes());return;}
            serial=b.readInt();tier=b.readByte();
        }
    }
    private static final Map<EntityPlayerMP,Request> requests=Collections.synchronizedMap(new WeakHashMap<>());
    public static Request poll(EntityPlayerMP p){return requests.remove(p);}
    public static void clear(EntityPlayer p){requests.remove(p);}
    public static final class Handler implements IMessageHandler<Request,IMessage>{
        public IMessage onMessage(Request r,MessageContext ctx){
            if(r.tier>=-1 && r.tier<24)requests.put(ctx.getServerHandler().playerEntity,r);
            return null;
        }
    }
}