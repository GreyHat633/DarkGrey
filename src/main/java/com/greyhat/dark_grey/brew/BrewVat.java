package com.greyhat.dark_grey.brew;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;

// No tile ticks: elapsed game time is sampled only when a player inspects or bottles the batch.
public final class BrewVat extends TileEntity implements IInventory {
    public static final int FIRST=0,SECOND=1,WATER=2,STARTER=3,GLASS=4,OUT=5;
    private final ItemStack[] items=new ItemStack[6];
    private int batch=-1, remaining;
    private long start;
    @Override public boolean canUpdate(){return false;}
    @Override public int getSizeInventory(){return items.length;}
    @Override public int getInventoryStackLimit(){return 64;}
    @Override public ItemStack getStackInSlot(int i){return items[i];}
    @Override public String getInventoryName(){return "tile.dark_grey:brew_barrel.name";}
    @Override public boolean isCustomInventoryName(){return false;}
    @Override public void openChest(){}
    @Override public void closeChest(){}
    @Override public boolean isUseableByPlayer(EntityPlayer p){
        return !isInvalid() && worldObj!=null && p.worldObj==worldObj && worldObj.getTileEntity(xCoord,yCoord,zCoord)==this &&
            p.getDistanceSq(xCoord+.5,yCoord+.5,zCoord+.5)<=64;
    }
    @Override public boolean isItemValidForSlot(int i,ItemStack s){
        if(s==null || s.stackSize<=0)return false;
        switch(i){
            case FIRST:case SECOND:return Cellar.part(s)>=0;
            case WATER:return s.getItem()==Items.water_bucket;
            case STARTER:return s.getItem()==Cellar.yeast;
            case GLASS:return s.getItem()==Items.glass_bottle;
            default:return false;
        }
    }
    @Override public void setInventorySlotContents(int i,ItemStack s){
        if(s!=null)s.stackSize=Math.min(s.stackSize,Math.min(64,s.getMaxStackSize()));
        items[i]=s==null||s.stackSize<1?null:s;
        markDirty();
    }
    @Override public ItemStack decrStackSize(int i,int n){
        if(n<1||items[i]==null)return null;
        if(items[i].stackSize<=n)return getStackInSlotOnClosing(i);
        ItemStack result=items[i].splitStack(n);markDirty();return result;
    }
    @Override public ItemStack getStackInSlotOnClosing(int i){
        ItemStack s=items[i];items[i]=null;if(s!=null)markDirty();return s;
    }
    public int batch(){return batch;}
    public int left(){return remaining;}
    public int age(long now){return batch<0?0:(int)Math.max(0,Math.min(Cellar.MATURE,now-start));}
    public int preview(){
        return Cellar.recipe(Cellar.part(items[0]),Cellar.part(items[1]));
    }
    private int size(int i){return items[i]==null?0:items[i].stackSize;}
    public int yieldCount(){
        int id=preview();
        if(id<0)return 0;
        if(Cellar.RECIPES[id].b>=0)return Math.min(2,Math.min(size(0),size(1)))*2;
        return Math.min(4,size(0)+size(1));
    }
    public boolean canStart(){
        return batch<0 && yieldCount()>0 && isItemValidForSlot(WATER,items[WATER]) && size(WATER)==1 &&
            isItemValidForSlot(STARTER,items[STARTER]) && (items[0]==null||Cellar.part(items[0])>=0) &&
            (items[1]==null||Cellar.part(items[1])>=0);
    }
    private void consume(int i,int n){
        if(n>0 && (items[i].stackSize-=n)==0)items[i]=null;
    }
    boolean begin(long now){
        if(!canStart())return false;
        int id=preview(),n=yieldCount();
        int first=Cellar.RECIPES[id].b<0?Math.min(n,size(0)):n/2;
        consume(0,first);consume(1,n-first);
        items[WATER]=new ItemStack(Items.bucket);consume(STARTER,1);
        batch=id;remaining=n;start=now;markDirty();return true;
    }
    public int fillable(int id,int left,int ticks){
        if(id<0 || id>=Cellar.RECIPES.length || ticks<Cellar.YOUNG || !isItemValidForSlot(GLASS,items[GLASS]))return 0;
        ItemStack wine=new ItemStack(Cellar.RECIPES[id].bottles[ticks>=Cellar.MATURE?1:0]);
        ItemStack out=items[OUT];
        if(out!=null && (!wine.isItemEqual(out)||!ItemStack.areItemStackTagsEqual(wine,out)))return 0;
        return Math.max(0,Math.min(Math.min(left,size(GLASS)),wine.getMaxStackSize()-size(OUT)));
    }
    boolean bottle(long now){
        int t=age(now),n=fillable(batch,remaining,t);
        if(n<1)return false;
        ItemStack filled=new ItemStack(Cellar.RECIPES[batch].bottles[t>=Cellar.MATURE?1:0],n+size(OUT));
        consume(GLASS,n);items[OUT]=filled;
        remaining-=n;
        if(remaining==0){batch=-1;start=0;}
        markDirty();return true;
    }
    @Override public void writeToNBT(NBTTagCompound tag){
        super.writeToNBT(tag);
        tag.setInteger("Blend",batch);tag.setInteger("Left",remaining);tag.setLong("Started",start);
        NBTTagList list=new NBTTagList();
        for(int i=0;i<items.length;i++)if(items[i]!=null){
            NBTTagCompound entry=new NBTTagCompound();entry.setByte("Slot",(byte)i);
            items[i].writeToNBT(entry);list.appendTag(entry);
        }
        tag.setTag("Items",list);
    }
    @Override public void readFromNBT(NBTTagCompound tag){
        super.readFromNBT(tag);
        java.util.Arrays.fill(items,null);
        batch=tag.getInteger("Blend");remaining=tag.getInteger("Left");start=tag.getLong("Started");
        if(batch<0||batch>=Cellar.RECIPES.length||remaining<=0||remaining>4){batch=-1;remaining=0;start=0;}
        NBTTagList list=tag.getTagList("Items",10);
        for(int i=0;i<list.tagCount();i++){
            NBTTagCompound entry=list.getCompoundTagAt(i);int slot=entry.getByte("Slot");
            if(slot>=0&&slot<6)items[slot]=ItemStack.loadItemStackFromNBT(entry);
        }
    }
}
