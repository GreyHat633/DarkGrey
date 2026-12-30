package com.greyhat.dark_grey.block;

import java.util.*;
import java.lang.ref.WeakReference;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

/** One bounded queue per server dimension. Positions, never players, own due times.
 * Handles chunks restored without TileTicks, including manually imported map sections. */
public final class BloomClock {
    private static final Map<World,BloomClock> worlds=new WeakHashMap<>();
    private final Map<Long,Map<Long,Job>> chunks=new HashMap<>();
    private final PriorityQueue<Job> due=new PriorityQueue<>();
    private final ArrayDeque<WeakReference<Chunk>> loaded=new ArrayDeque<>();
    private final boolean[] low=new boolean[256];
    private boolean ready;
    private static final int MAX_PLANTS=64, SECTIONS=48;
    private WeakReference<Chunk> checking;
    private int part;
    private static final class Job implements Comparable<Job>{
        final int x,y,z; final long when; final BlockTideBloom plant;
        Job(int x,int y,int z,BlockTideBloom p,long t){this.x=x;this.y=y;this.z=z;plant=p;when=t;}
        public int compareTo(Job b){return Long.compare(when,b.when);}
    }
    static long chunkKey(int x,int z){return ((long)x<<32) ^ (z&0xffffffffL);}
    static BloomClock forWorld(World w){
        BloomClock c=worlds.get(w);
        if(c==null){c=new BloomClock();worlds.put(w,c);}
        return c;
    }
    private Job job(int x,int y,int z){
        Map<Long,Job> entries=chunks.get(chunkKey(x>>4,z>>4));
        return entries==null?null:entries.get(BloomHarvests.pos(x,y,z));
    }
    static boolean waiting(World w,int x,int y,int z,BlockTideBloom b){
        BloomClock c=worlds.get(w);Job j=c==null?null:c.job(x,y,z);return j!=null && j.plant==b;
    }
    static void forget(World w,int x,int y,int z){
        BloomClock c=worlds.get(w);if(c==null)return;
        long key=chunkKey(x>>4,z>>4);Map<Long,Job> map=c.chunks.get(key);
        if(map!=null){map.remove(BloomHarvests.pos(x,y,z));if(map.isEmpty())c.chunks.remove(key);}
    }
    static void after(World w,int x,int y,int z,BlockTideBloom b,int delay){
        if(w.isRemote || delay<=0)return;
        BloomClock c=worlds.get(w);
        if(c==null){w.scheduleBlockUpdate(x,y,z,b,delay);return;}
        if(waiting(w,x,y,z,b))return;
        Job j=new Job(x,y,z,b,w.getTotalWorldTime()+delay);
        c.chunks.computeIfAbsent(chunkKey(x>>4,z>>4),k->new HashMap<Long,Job>()).put(BloomHarvests.pos(x,y,z),j);
        c.due.add(j);
    }
    static void unload(World w,int cx,int cz){
        BloomClock c=worlds.get(w);
        if(c!=null)c.chunks.remove(chunkKey(cx,cz));
    }
    private void recover(World w){
        if(loaded.isEmpty() && checking==null)return;
        if(!ready){
            for(Object b:Block.blockRegistry)if(b instanceof BlockTideBloom)low[Block.getIdFromBlock((Block)b)&255]=true;
            ready=true;
        }
        int budget=SECTIONS,visited=0;
        while(budget>0 && visited++<96){
            if(checking==null){checking=loaded.poll();part=0;if(checking==null)break;}
            Chunk c=checking.get();
            if(c==null || !c.isChunkLoaded){checking=null;continue;}
            ExtendedBlockStorage[] slices=c.getBlockStorageArray();
            if(part>=slices.length){checking=null;continue;}
            ExtendedBlockStorage s=slices[part++];
            if(s==null || s.isEmpty())continue;
            budget--;
            byte[] ids=s.getBlockLSBArray();
            for(int n=0;n<4096;n++){
                if(ids!=null && ids.length==4096 && !low[ids[n]&255])continue;
                int ix=n&15,iz=n>>4&15,iy=n>>8;
                Block b=s.getBlockByExtId(ix,iy,iz);
                if(!(b instanceof BlockTideBloom))continue;
                int x=(c.xPosition<<4)+ix,z=(c.zPosition<<4)+iz,y=s.getYLocation()+iy;
                if(job(x,y,z)!=null)continue;
                BlockTideBloom plant=(BlockTideBloom)b;
                int m=s.getExtBlockMetadata(ix,iy,iz);
                if(plant instanceof BlockWildBloom && BlockWildBloom.level(m)!=0)continue;
                int period=plant.clockInterval();
                if(period==0 && BlockTideBloom.hasFruit(m))continue;
                // A warning belongs to the old chunk session. Never detonate it on a new arrival.
                if(BlockTideBloom.open(m))w.setBlockMetadataWithNotify(x,y,z,BlockTideBloom.state(false,BlockTideBloom.hasFruit(m)),2);
                int delta=period<=0?1:1+Math.floorMod(x*43+y*71+z*59,period);
                after(w,x,y,z,plant,delta);
            }
        }
    }
    void tick(World w){
        recover(w);
        long now=w.getTotalWorldTime();
        int budget=MAX_PLANTS,polled=0;
        while(budget>0 && polled++<MAX_PLANTS*4 && !due.isEmpty() && due.peek().when<=now){
            Job j=due.poll();
            if(job(j.x,j.y,j.z)!=j)continue;
            forget(w,j.x,j.y,j.z);
            if(!w.blockExists(j.x,j.y,j.z) || w.getBlock(j.x,j.y,j.z)!=j.plant)continue;
            budget--;
            j.plant.updateTick(w,j.x,j.y,j.z,w.rand);
        }
    }
    void queue(Chunk c){loaded.add(new WeakReference<Chunk>(c));}
    public static final class Events {
        @SubscribeEvent public void load(ChunkEvent.Load e){
            if(!e.world.isRemote)forWorld(e.world).queue(e.getChunk());
        }
        @SubscribeEvent public void unload(ChunkEvent.Unload e){
            if(!e.world.isRemote)BloomClock.unload(e.world,e.getChunk().xPosition,e.getChunk().zPosition);
        }
        @SubscribeEvent public void clear(WorldEvent.Unload e){if(!e.world.isRemote)worlds.remove(e.world);}
        @SubscribeEvent public void tick(TickEvent.WorldTickEvent e){
            if(e.phase==TickEvent.Phase.END && !e.world.isRemote)forWorld(e.world).tick(e.world);
        }
    }
}