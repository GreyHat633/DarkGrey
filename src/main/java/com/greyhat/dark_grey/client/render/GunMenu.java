package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.item.ItemDepthGun;
import com.greyhat.dark_grey.item.SightSlot;
import com.greyhat.dark_grey.network.GunInput;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.entity.player.EntityPlayer;

/** Mouse-only fallback. No changes to key bindings or other mods' options. */
final class GunMenu extends GuiScreen {
    private final int slot;
    private final String id;
    GunMenu(EntityPlayer p){slot=p.inventory.currentItem;id=RelicCombat.id(p.getHeldItem());}
    private boolean valid(){
        EntityPlayer p=mc.thePlayer;
        return p!=null && p.isEntityAlive() && p.inventory.currentItem==slot &&
            SightSlot.accepts(p.getHeldItem()) && id.equals(RelicCombat.id(p.getHeldItem()));
    }
    public boolean doesGuiPauseGame(){return false;}
    public void initGui(){
        buttonList.clear();
        boolean automatic=ItemDepthGun.AUTO.equals(id);
        GuiButton reload=new GuiButton(0,width/2-78,height/2-15,156,20,automatic?"解离 · 自动装填":"装填弹药");
        reload.enabled=!automatic;buttonList.add(reload);
        buttonList.add(new GuiButton(1,width/2-78,height/2+10,156,20,"装卸瞄具"));
    }
    public void updateScreen(){if(!valid())mc.displayGuiScreen(null);}
    protected void actionPerformed(GuiButton b){
        if(!b.enabled || !valid() || b.id<0 || b.id>1)return;
        mc.displayGuiScreen(null);
        DarkGrey.NETWORK.sendToServer(new GunInput(b.id,slot));
    }
    public void drawScreen(int x,int y,float pt){
        drawDefaultBackground();
        int a=width/2,b=height/2;
        drawRect(a-90,b-43,a+90,b+42,0xe4111c2a);
        drawRect(a-90,b-43,a+90,b-41,0xff78ead7);
        drawCenteredString(fontRendererObj,"枪械操作",a,b-32,0xd5fff9);
        super.drawScreen(x,y,pt);
    }
}
