package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.brew.*;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import org.lwjgl.opengl.GL11;

public final class BrewScreen extends GuiContainer {
    private final BrewContainer menu;
    private static final String[] LABELS={"主料","配料","水桶","酒曲","空瓶","成品"};
    public BrewScreen(BrewContainer c){super(c);menu=c;xSize=232;ySize=216;}
    private boolean working(){return menu.active>=0 && menu.active<Cellar.RECIPES.length;}
    private int bottles(){return menu.vat.fillable(menu.active,menu.remaining,menu.elapsed*20);}
    private boolean ready(int i){return i==0?!working() && menu.vat.canStart():working() && bottles()>0;}
    private static boolean hit(int x,int y,int i){
        int a=12+108*i;return x>=a && x<a+100 && y>=98 && y<115;
    }
    @Override protected void mouseClicked(int x,int y,int mouse){
        if(mouse==0)for(int i=0;i<2;i++)if(hit(x-guiLeft,y-guiTop,i)){
            if(ready(i))mc.playerController.sendEnchantPacket(inventorySlots.windowId,i);
            return;
        }
        super.mouseClicked(x,y,mouse);
    }
    @Override protected void drawGuiContainerBackgroundLayer(float tick,int mx,int my){
        int x=guiLeft,y=guiTop;
        GL11.glPushMatrix();GL11.glTranslatef(x,y,0);
        drawRect(-2,-2,234,218,0xff161218);drawRect(0,0,232,216,0xff543629);
        drawRect(2,2,230,214,0xff251f22);drawRect(4,4,228,20,0xff392827);
        drawRect(6,5,8,19,0xffd8a44b);drawRect(224,5,226,19,0xffd8a44b);
        drawRect(142,24,143,54,0xff72513b);
        for(Object o:inventorySlots.inventorySlots){
            Slot slot=(Slot)o;int a=slot.xDisplayPosition,b=slot.yDisplayPosition;
            int border=b>120?0xff605651:a==197?0xff67cca4:0xffbe8d58;
            drawRect(a-1,b-1,a+17,b+17,border);drawRect(a,b,a+16,b+16,0xff151417);
        }
        drawRect(12,73,220,79,0xff0f1518);
        int bar=Math.min(600,menu.elapsed)*206/600;
        if(bar>0)drawRect(13,74,13+bar,78,menu.elapsed>=600?0xffeab360:0xff63bcaa);
        drawRect(74,72,75,80,0xffffedce);
        for(int i=0;i<2;i++){
            int a=12+i*108;boolean on=ready(i),hover=hit(mx-x,my-y,i);
            drawRect(a,98,a+100,115,on?(hover?0xffffe1a1:0xffac8458):0xff524a46);
            drawRect(a+1,99,a+99,114,on?(hover?0xff48675c:0xff2c514c):0xff312c30);
        }
        GL11.glPopMatrix();GL11.glColor4f(1,1,1,1);
    }
    private void center(String s,int x,int y,int rgb){
        drawCenteredString(fontRendererObj,s,x,y,rgb);
    }
    private static String clock(int t){return t/60+":"+(t%60<10?"0":"")+t%60;}
    @Override protected void drawGuiContainerForegroundLayer(int mx,int my){
        BrewVat v=menu.vat;int time=menu.elapsed;
        center("酿 酒 桶",116,8,0xffdc92);
        for(int i=0;i<6;i++)center(LABELS[i],BrewContainer.X[i]+8,24,i==5?0x8fe4bb:0xf5dcaf);
        center("→",185,40,0xedbd73);
        int index=working()?menu.active:v.preview();
        String title=index<0?(v.getStackInSlot(0)==null && v.getStackInSlot(1)==null?"放入一种食材，或两种混酿原料":"配方不符，请查阅《灰之行记》"):
            Cellar.RECIPES[index].name+"  × "+(working()?menu.remaining:v.yieldCount());
        center(title,116,60,0xffefcd);
        if(working())center((time<180?"发酵中":time<600?"新酿可取":"陈酿已成")+"   "+clock(time)+" / 10:00",116,83,0xa4e6c7);
        else center("3:00 新酿       10:00 陈酿",116,83,0xcdb89f);
        center("封桶发酵",62,102,ready(0)?0xffebc7:0x958c85);
        center(time>=600?"装瓶 · 陈酿":"装瓶 · 新酿",170,102,ready(1)?0xffebc7:0x958c85);
        String tip=working()?(time<180?"取回空桶，放入玻璃瓶等待发酵":bottles()>0?"可装 "+bottles()+" 瓶，剩余酒液将留在桶中":v.getStackInSlot(4)==null?"放入玻璃瓶后即可装瓶":"请先取出成品"):
            v.canStart()?"每批用一桶水和一份酒曲":"单酿每份一瓶，混酿成对放入";
        center(tip,116,120,0xcdbda9);
    }
}