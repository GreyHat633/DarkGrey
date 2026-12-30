package com.greyhat.dark_grey.client.render;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import com.greyhat.dark_grey.item.SightSlot;

public final class SightGui extends GuiContainer {
    public SightGui(EntityPlayer p){super(new SightSlot(p));xSize=176;ySize=153;}
    protected void drawGuiContainerBackgroundLayer(float tick,int mx,int my){
        int x=guiLeft,y=guiTop;
        drawRect(x-2,y-2,x+xSize+2,y+ySize+2,0xff10131b);
        drawRect(x,y,x+xSize,y+ySize,0xff263345);
        drawRect(x,y,x+xSize,y+2,0xff78ead7);
        drawRect(x+77,y+27,x+99,y+49,0xff78ead7);
        for(Object o:inventorySlots.inventorySlots){
            net.minecraft.inventory.Slot s=(net.minecraft.inventory.Slot)o;
            int a=x+s.xDisplayPosition,b=y+s.yDisplayPosition;
            drawRect(a-1,b-1,a+17,b+17,0xff526175);
            drawRect(a-1,b-1,a+16,b+16,0xff111922);
        }
    }
    protected void drawGuiContainerForegroundLayer(int mx,int my){
        drawCenteredString(fontRendererObj,"瞄具插槽",88,10,0xd5fff9);
        drawCenteredString(fontRendererObj,"放入或取回瞄具  ·  Shift 点击快速装卸",88,55,0xc5d4e2);
    }
}
