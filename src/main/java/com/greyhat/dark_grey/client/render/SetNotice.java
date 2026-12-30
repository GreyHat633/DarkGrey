package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.combat.GunGear;
import com.greyhat.dark_grey.combat.RelicCombat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;

/** Local equipment snapshot, no network messages or persistent player tags. */
final class SetNotice {
    private static final String[] NAME={"枪械师","大师枪械师","沉沦枪械师","见习枪械师","疫病","骸骨","超新星"};
    private static final String[] TWO={"装填耗时 -50% · 移速 +20%","非炮类空仓瞬装 · 移速 +20%",
        "瞬装 · 移速 +40% · 三层护盾","装填耗时 -25% · 移速 +10%","剧毒扩散 · 移速 +30%",
        "移速 +25% · 骨折额外 1 层","周期重击 · 移速提升"};
    private static final String[] FOUR={"枪炮直击 +10","直击 +25 · 节弹 50% · 伤害加深","直击 +45 · 节弹 65% · 伤害加深",
        "枪炮直击 +5","剧毒跳伤有 20% 概率额外触发","最大生命 +128","伴飞星球 · 追踪星弹"};
    private static final String[] SLOTS={"boots","leggings","chestplate","helmet"};
    private static final int[] times=new int[14];
    private static final String[] last=new String[4];
    private static final int[] count=new int[7];
    private static EntityPlayer user;
    private static int active;
    static void tick(EntityPlayer p,boolean visible){
        if(p!=user || p==null || !p.isEntityAlive()){
            user=p;active=0;
            java.util.Arrays.fill(last,null);
            java.util.Arrays.fill(times,0);
            if(p==null || !p.isEntityAlive())return;
        }
        boolean dirty=false;
        for(int i=0;i<4;i++){
            String k=RelicCombat.id(p.inventory.armorInventory[i]);
            if(!k.equals(last[i])){dirty=true;last[i]=k;}
        }
        if(visible)for(int i=0;i<14;i++)if(times[i]>0)--times[i];
        if(!dirty)return;
        java.util.Arrays.fill(count,0);
        for(int i=0;i<4;i++){
            String k=last[i];
            int type=k.startsWith("shattered_skeleton_")?6:k.startsWith("supernova_")?7:GunGear.type(k);
            if(type>0 && k.endsWith("_"+SLOTS[i]))count[type-1]++;
        }
        int bits=0;
        for(int i=0;i<7;i++){
            if(count[i]>=2)bits|=1<<(i*2);
            if(count[i]>=4)bits|=2<<(i*2);
        }
        for(int i=0;i<14;i++){
            if((bits&(1<<i))==0)times[i]=0;
            else if((active&(1<<i))==0)times[i]=60;
        }
        active=bits;
    }
    static void draw(Minecraft mc,int center){
        int y=20;
        for(int i=0;i<14;i++){
            if(times[i]<=0)continue;
            int a=Math.min(255,times[i]*26);
            String text=NAME[i/2]+((i&1)==0?" · 两件已生效  ":" · 四件已生效  ")+
                ((i&1)==0?TWO[i/2]:FOUR[i/2]);
            int half=mc.fontRenderer.getStringWidth(text)/2;
            Gui.drawRect(center-half-6,y-3,center+half+6,y+12,(a*3/4<<24)|0x101927);
            int tint=(i&1)==0?0x90f6e3:0xffd48a;
            Gui.drawRect(center-half-7,y-3,center-half-5,y+12,(a<<24)|tint);
            mc.fontRenderer.drawStringWithShadow(text,center-half,y,(a<<24)|tint);
            y+=17;
        }
    }
}
