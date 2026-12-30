package com.greyhat.dark_grey.brew;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public final class BrewContainer extends Container {
    public static final int[] X={19,51,83,115,157,197};
    public final BrewVat vat;
    public int active=-1,remaining,elapsed;
    public static BrewContainer at(EntityPlayer p,World w,int x,int y,int z){
        if(!w.blockExists(x,y,z))return null;
        TileEntity tile=w.getTileEntity(x,y,z);
        return tile instanceof BrewVat && ((BrewVat)tile).isUseableByPlayer(p)?new BrewContainer(p,(BrewVat)tile):null;
    }
    private static final class Cell extends Slot {
        final int id;
        Cell(BrewVat vat,int id){super(vat,id,X[id],36);this.id=id;}
        @Override public boolean isItemValid(ItemStack s){return inventory.isItemValidForSlot(id,s);}
        @Override public int getSlotStackLimit(){return id==BrewVat.WATER?1:64;}
    }
    private BrewContainer(EntityPlayer p,BrewVat v){
        vat=v;
        for(int i=0;i<6;i++)addSlotToContainer(new Cell(v,i));
        for(int i=0;i<36;i++)addSlotToContainer(new Slot(p.inventory,(i+9)%36,36+(i%9)*18,136+i/9*18+(i>=27?4:0)));
    }
    @Override public boolean canInteractWith(EntityPlayer p){return vat.isUseableByPlayer(p);}
    @Override public ItemStack transferStackInSlot(EntityPlayer p,int i){
        if(i<0 || i>=inventorySlots.size() || !canInteractWith(p))return null;
        Slot slot=getSlot(i);ItemStack s=slot.getStack();
        if(s==null)return null;
        ItemStack before=s.copy();
        if(i<6){
            if(!mergeItemStack(s,6,42,true))return null;
        }else{
            int to=Cellar.part(s)>=0?0:vat.isItemValidForSlot(2,s)?2:vat.isItemValidForSlot(3,s)?3:vat.isItemValidForSlot(4,s)?4:-1;
            if(to<0 || !mergeItemStack(s,to,to==0?2:to+1,false))return null;
        }
        if(s.stackSize<=0)slot.putStack(null);else slot.onSlotChanged();
        slot.onPickupFromSlot(p,s);
        return before;
    }
    @Override public boolean enchantItem(EntityPlayer p,int action){
        if(p.worldObj.isRemote || !canInteractWith(p) || p.openContainer!=this)return false;
        long now=vat.getWorld().getTotalWorldTime();
        boolean done=action==0?vat.begin(now):action==1 && vat.bottle(now);
        if(done){
            vat.getWorld().playSoundEffect(vat.xCoord+.5,vat.yCoord+.5,vat.zCoord+.5,action==0?"random.splash":"random.pop",.4F,1.25F);
            detectAndSendChanges();
        }
        return done;
    }
    @Override public void detectAndSendChanges(){
        super.detectAndSendChanges();
        if(vat.getWorld()==null || vat.getWorld().isRemote)return;
        int id=vat.batch(),n=vat.left(),t=vat.age(vat.getWorld().getTotalWorldTime())/20;
        for(Object o:crafters){
            ICrafting c=(ICrafting)o;
            if(id!=active)c.sendProgressBarUpdate(this,0,id+1);
            if(n!=remaining)c.sendProgressBarUpdate(this,1,n);
            if(t!=elapsed)c.sendProgressBarUpdate(this,2,t);
        }
        active=id;remaining=n;elapsed=t;
    }
    @Override public void updateProgressBar(int key,int value){
        if(key==0)active=value-1;
        if(key==1)remaining=value;
        if(key==2)elapsed=value;
    }
}
