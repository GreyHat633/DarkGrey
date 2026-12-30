package com.greyhat.dark_grey.journal;

import java.util.*;
import java.io.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.item.ItemGreyJournal;
import com.greyhat.dark_grey.network.JournalSync;
import static com.greyhat.dark_grey.journal.CollectionIndex.*;

/** Server thread only. Inventory and progress never come from the requesting client. */
public final class CollectionLedger {
    private final Map<EntityPlayerMP,Session> sessions=new WeakHashMap<>();
    private final Map<Item,Integer> ids=new IdentityHashMap<>();
    private final Properties settings=new Properties();
    private final File file;
    private static final String SEEN="GreyJournalDiscoveries",CLAIMS="GreyJournalRewards";
    public CollectionLedger(File root){file=new File(root,"dark_grey/journal_rewards.properties");}
    public void start(){
        ids.clear();sessions.clear();settings.clear();
        for(int i=0;i<ITEMS.size();i++){
            Item it=GameRegistry.findItem("dark_grey",ITEMS.get(i));
            if(it!=null)ids.put(it,i);
            else DarkGrey.LOG.warn("Journal item missing: "+ITEMS.get(i));
        }
        for(int i=0;i<24;i++)if(i!=3)settings.setProperty(key(i),"");
        try{
            if(file.isFile()){
                try(FileInputStream input=new FileInputStream(file)){settings.load(input);}
            }else{
                file.getParentFile().mkdirs();
                try(FileOutputStream out=new FileOutputStream(file)){
                    settings.store(out,"Optional one-stack rewards, e.g. minecraft:emerald*3. Blank = reserved. weapon.100 is the hidden reward.");
                }
            }
        }catch(IOException|IllegalArgumentException e){DarkGrey.LOG.warn("Unable to read journal reward settings",e);}
    }
    private static NBTTagCompound child(NBTTagCompound root,String key){
        if(!root.hasKey(key,10))root.setTag(key,new NBTTagCompound());
        return root.getCompoundTag(key);
    }
    private static final class Session{
        final NBTTagCompound seen,claims;
        final byte[] flags=new byte[BYTES];
        final Item[] last=new Item[40];
        int taken;
        Session(EntityPlayerMP p){
            NBTTagCompound root=child(p.getEntityData(),EntityPlayer.PERSISTED_NBT_TAG);
            seen=child(root,SEEN);claims=child(root,CLAIMS);
            for(int i=0;i<ITEMS.size();i++)if(seen.getBoolean(ITEMS.get(i)))discover(flags,i);
            for(int i=0;i<24;i++)if(claims.getBoolean(key(i)))taken|=1<<i;
        }
    }
    private Session session(EntityPlayerMP p){return sessions.computeIfAbsent(p,Session::new);}
    private void note(Session s,Item item){
        if(item==null)return;
        Integer i=ids.get(item);
        if(i!=null && discover(s.flags,i))s.seen.setBoolean(ITEMS.get(i),true);
    }
    private void scan(Session s,ItemStack[] items,int offset,int limit){
        for(int i=0;i<Math.min(items.length,limit);i++){
            Item it=items[i]==null || items[i].stackSize<1?null:items[i].getItem();
            if(s.last[offset+i]!=it){s.last[offset+i]=it;note(s,it);}
        }
    }
    private Session scan(EntityPlayerMP p){
        Session s=session(p);
        scan(s,p.inventory.mainInventory,0,36);scan(s,p.inventory.armorInventory,36,4);return s;
    }
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.player instanceof EntityPlayerMP)scan((EntityPlayerMP)e.player);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){sessions.remove(e.player);JournalSync.clear(e.player);}
    @SubscribeEvent public void pickup(PlayerEvent.ItemPickupEvent e){
        if(e.player instanceof EntityPlayerMP && e.pickedUp!=null && e.pickedUp.getEntityItem()!=null)
            note(session((EntityPlayerMP)e.player),e.pickedUp.getEntityItem().getItem());
    }
    private ItemStack reward(int tier){
        if(tier==3){
            Item prize=GameRegistry.findItem("dark_grey",SECRET);
            return prize==null?null:new ItemStack(prize);
        }
        String value=settings.getProperty(key(tier),"").trim();
        if(value.isEmpty())return null;
        String[] fields=value.split("[*]",-1);
        if(fields.length>2 || !fields[0].matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))return null;
        String[] pair=fields[0].split(":");
        Item item=GameRegistry.findItem(pair[0],pair[1]);
        if(item==null)return null;
        try{
            int n=fields.length==2?Integer.parseInt(fields[1]):1;
            ItemStack out=new ItemStack(item,n);
            return n>0 && n<=Math.min(64,out.getMaxStackSize())?out:null;
        }catch(NumberFormatException ex){return null;}
    }
    private int available(){
        int bits=0;
        for(int i=0;i<24;i++)if(reward(i)!=null)bits|=1<<i;
        return bits;
    }
    // Commit a single whole stack. Never use creative's "discard overflow" insertion path.
    private static boolean deliver(EntityPlayerMP p,ItemStack gift){
        ItemStack[] pack=p.inventory.mainInventory;
        int free=-1;
        for(int i=0;i<Math.min(pack.length,36);i++){
            ItemStack slot=pack[i];
            if(slot==null){if(free<0)free=i;continue;}
            if(slot.isItemEqual(gift) && ItemStack.areItemStackTagsEqual(slot,gift) &&
                slot.stackSize+gift.stackSize<=Math.min(64,slot.getMaxStackSize())){
                slot.stackSize+=gift.stackSize;p.inventory.markDirty();return true;
            }
        }
        if(free<0)return false;
        p.inventory.setInventorySlotContents(free,gift);p.inventory.markDirty();return true;
    }
    int claim(EntityPlayerMP p,int tier){
        Session s=scan(p);
        if(!reached(s.flags,tier) || (s.taken&(1<<tier))!=0)return 3;
        ItemStack out=reward(tier);if(out==null)return 3;
        if(!deliver(p,out))return 2;
        s.taken|=1<<tier;s.claims.setBoolean(key(tier),true);
        note(s,out.getItem());
        p.inventoryContainer.detectAndSendChanges();
        return 1;
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof EntityPlayerMP) || e.player.worldObj.isRemote)return;
        EntityPlayerMP p=(EntityPlayerMP)e.player;
        if(!p.isEntityAlive() || p instanceof net.minecraftforge.common.util.FakePlayer)return;
        Session s=scan(p);
        JournalSync.Request q=JournalSync.poll(p);
        if(q==null || !ItemGreyJournal.collector(p.getHeldItem()))return;
        int result=q.tier<0?0:claim(p,q.tier);
        DarkGrey.NETWORK.sendTo(new JournalSync(q.serial,s.flags,s.taken,available(),result),p);
    }
}