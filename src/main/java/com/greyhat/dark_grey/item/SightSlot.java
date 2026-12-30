package com.greyhat.dark_grey.item;

import com.greyhat.dark_grey.combat.RelicCombat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import cpw.mods.fml.common.network.IGuiHandler;
import com.greyhat.dark_grey.DarkGrey;

public final class SightSlot extends Container {
    private static final String TAG="GreyGunOptic";
    private final ItemStack weapon;
    private final int index;
    private final InventoryBasic socket;
    public static boolean accepts(ItemStack s){
        return s!=null && s.getItem() instanceof ItemRPGGun && !RelicCombat.id(s).endsWith("_cannon");
    }
    public static int zoom(ItemStack s){
        if(!accepts(s) || !s.hasTagCompound())return 0;
        int v=s.getTagCompound().getInteger("GreyZoom");
        return s.getTagCompound().hasKey(TAG) && (v==1 || v==2 || v==4 || v==8)?v:0;
    }
    public SightSlot(final EntityPlayer p){
        weapon=p.getHeldItem();index=p.inventory.currentItem;
        socket=new InventoryBasic("optic",true,1){
            @Override public int getInventoryStackLimit(){return 1;}
            @Override public boolean isItemValidForSlot(int i,ItemStack s){return s!=null && s.getItem() instanceof ItemSight;}
            @Override public void markDirty(){
                super.markDirty();
                if(p.worldObj.isRemote || !canInteractWith(p) || this!=socket)return;
                ItemStack optic=getStackInSlot(0);
                NBTTagCompound n=RelicCombat.tag(weapon);
                if(optic==null || optic.stackSize<=0){
                    n.removeTag(TAG);n.removeTag("GreyZoom");
                }else if(isItemValidForSlot(0,optic)){
                    n.setTag(TAG,optic.writeToNBT(new NBTTagCompound()));
                    n.setInteger("GreyZoom",((ItemSight)optic.getItem()).power);
                }
                p.inventory.markDirty();
            }
        };
        if(zoom(weapon)>0){
            ItemStack installed=ItemStack.loadItemStackFromNBT(weapon.getTagCompound().getCompoundTag(TAG));
            if(installed!=null && installed.getItem() instanceof ItemSight)socket.setInventorySlotContents(0,installed);
        }
        addSlotToContainer(new Slot(socket,0,80,30){
            @Override public boolean isItemValid(ItemStack s){return socket.isItemValidForSlot(0,s);}
        });
        for(int i=0;i<36;i++){
            int inv=(i+9)%36;
            Slot slot=new Slot(p.inventory,inv,8+(i%9)*18,71+i/9*18+(i>=27?4:0));
            if(inv==index)slot=new Slot(p.inventory,inv,8+(i%9)*18,129){
                @Override public boolean canTakeStack(EntityPlayer player){return false;}
                @Override public boolean isItemValid(ItemStack s){return false;}
            };
            addSlotToContainer(slot);
        }
    }
    @Override public boolean canInteractWith(EntityPlayer p){
        return p.isEntityAlive() && p.inventory.currentItem==index && accepts(weapon)
            && (p.worldObj.isRemote || p.getHeldItem()==weapon);
    }
    @Override public ItemStack slotClick(int i,int button,int mode,EntityPlayer p){
        if(!canInteractWith(p) || i==28+index || mode==2 && button==index || mode==6)return null;
        return super.slotClick(i,button,mode,p);
    }
    @Override public ItemStack transferStackInSlot(EntityPlayer p,int i){
        if(!canInteractWith(p) || i<0 || i>=inventorySlots.size() || i==28+index)return null;
        Slot slot=(Slot)inventorySlots.get(i);
        ItemStack s=slot.getStack();if(s==null)return null;
        ItemStack old=s.copy();
        if(i==0){
            if(!mergeItemStack(s,1,37,true))return null;
        }else if(!socket.isItemValidForSlot(0,s) || socket.getStackInSlot(0)!=null || !mergeItemStack(s,0,1,false))return null;
        if(s.stackSize<=0)slot.putStack(null);else slot.onSlotChanged();
        return old;
    }
    public static final class Handler implements IGuiHandler {
        public Object getServerGuiElement(int id,EntityPlayer p,World w,int x,int y,int z){
            if(id==2)return com.greyhat.dark_grey.brew.BrewContainer.at(p,w,x,y,z);
            return id==1 && accepts(p.getHeldItem())?new SightSlot(p):null;
        }
        public Object getClientGuiElement(int id,EntityPlayer p,World w,int x,int y,int z){
            if(id==2)return DarkGrey.proxy.brewery(com.greyhat.dark_grey.brew.BrewContainer.at(p,w,x,y,z));
            return id==1 && accepts(p.getHeldItem())?DarkGrey.proxy.optics(p):null;
        }
    }
}
