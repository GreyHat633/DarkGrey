package com.greyhat.dark_grey.block;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** Per-dimension sparse timestamps. Mature plants have no entry, no tile and no ticking inventory. */
public final class BloomHarvests extends WorldSavedData {
    private static final String NAME="DarkGreyBloomTimers";
    public static final int REGROW=3600;
    private final Map<Long,Long> next=new HashMap<Long,Long>();
    public BloomHarvests(String name){super(name);}
    static BloomHarvests get(World w) {return storage(w,NAME);}
    static BloomHarvests air(World w) {return storage(w,"DarkGreyAirBells");}
    private static BloomHarvests storage(World w,String name) {
        BloomHarvests data=(BloomHarvests)w.perWorldStorage.loadData(BloomHarvests.class,name);
        if(data==null){
            data=new BloomHarvests(name);
            w.perWorldStorage.setData(name,data);
        }
        return data;
    }
    static long pos(int x,int y,int z) {
        return ((x&0x3ffffffL)<<34)|((z&0x3ffffffL)<<8)|(y&255L);
    }
    boolean ready(long key,long now) {
        Long at=next.get(key);
        if(at==null)return true;
        if(at>now && at-now<=REGROW)return false;
        clear(key);
        return true;
    }
    boolean pick(long key,long now) {return pick(key,now,REGROW);}
    boolean pick(long key,long now,int duration) {
        if(!ready(key,now))return false;
        next.put(key,now+duration);
        markDirty();
        return true;
    }
    void clear(long key) {
        if(next.remove(key)!=null)markDirty();
    }
    @Override public void writeToNBT(NBTTagCompound n) {
        int[] rows=new int[next.size()*4];
        int i=0;
        for(Map.Entry<Long,Long> e:next.entrySet()) {
            long k=e.getKey(),t=e.getValue();
            rows[i++]=(int)(k>>>32);rows[i++]=(int)k;
            rows[i++]=(int)(t>>>32);rows[i++]=(int)t;
        }
        n.setIntArray("Harvests",rows);
    }
    @Override public void readFromNBT(NBTTagCompound n) {
        next.clear();
        int[] rows=n.getIntArray("Harvests");
        for(int i=0;i+3<rows.length;i+=4){
            long k=((long)rows[i]<<32)|(rows[i+1]&0xffffffffL);
            long t=((long)rows[i+2]<<32)|(rows[i+3]&0xffffffffL);
            next.put(k,t);
        }
    }
}
