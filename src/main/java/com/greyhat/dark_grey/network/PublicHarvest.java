package com.greyhat.dark_grey.network;

import java.util.*;
import com.greyhat.dark_grey.block.BlockTideBloom;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.*;
import net.minecraft.world.World;

/** Server-granted gathering for DarkGrey plants only. This never dispatches a general block-use action. */
public final class PublicHarvest implements IMessage {
    private int x,y=-1,z,dimension;
    private static final Map<EntityPlayerMP,PublicHarvest> pending=Collections.synchronizedMap(new WeakHashMap<>());
    public PublicHarvest(){}
    public PublicHarvest(int dimension,int x,int y,int z){this.dimension=dimension;this.x=x;this.y=y;this.z=z;}
    @Override public void toBytes(ByteBuf b){b.writeInt(dimension).writeInt(x).writeByte(y).writeInt(z);}
    @Override public void fromBytes(ByteBuf b){
        if(b.readableBytes()!=13){b.skipBytes(b.readableBytes());return;}
        dimension=b.readInt();x=b.readInt();y=b.readUnsignedByte();z=b.readInt();
    }
    public static final class Handler implements IMessageHandler<PublicHarvest,IMessage>{
        @Override public IMessage onMessage(PublicHarvest m,MessageContext ctx){
            if(m.y>0 && m.y<255)pending.put(ctx.getServerHandler().playerEntity,m);
            return null;
        }
        @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
            if(e.phase!=TickEvent.Phase.END || e.player.worldObj.isRemote || !(e.player instanceof EntityPlayerMP))return;
            EntityPlayerMP p=(EntityPlayerMP)e.player;
            PublicHarvest m=pending.remove(p);
            if(m!=null)m.collect(p);
        }
    }
    static boolean inReach(double dx,double dy,double dz,double reach){
        double r=Math.min(6,reach);
        return r>0 && dx*dx+dy*dy+dz*dz<=r*r;
    }
    void collect(EntityPlayerMP p){
        World w=p.worldObj;
        if(w.isRemote || p.dimension!=dimension || !p.isEntityAlive() || p.openContainer!=p.inventoryContainer)return;
        double ex=p.posX,ey=p.posY+p.getEyeHeight(),ez=p.posZ;
        if(!inReach(x+.5-ex,y+.5-ey,z+.5-ez,p.theItemInWorldManager.getBlockReachDistance()) || !w.blockExists(x,y,z))return;
        Block block=w.getBlock(x,y,z);
        if(!(block instanceof BlockTideBloom))return;
        MovingObjectPosition hit=w.func_147447_a(Vec3.createVectorHelper(ex,ey,ez),Vec3.createVectorHelper(x+.5,y+.5,z+.5),false,false,false);
        if(hit==null || hit.blockX!=x || hit.blockY!=y || hit.blockZ!=z)return;
        ((BlockTideBloom)block).pickFruit(w,x,y,z,p);
    }
}