package com.greyhat.dark_grey.mark.type;

import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.util.ResourceLocation;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.mark.*;
import com.greyhat.dark_grey.mark.api.*;

public final class ChaosMark extends AbstractMarkType {
    public static final String CHAOS="chaos_radiation", BREAK="disintegration";
    private static final Potion[] EFFECTS={Potion.blindness,Potion.confusion,Potion.poison,
        Potion.moveSlowdown,Potion.digSlowdown,Potion.weakness};
    private final boolean broken;
    private final MarkVisualData visual;

    public ChaosMark(boolean broken) {
        this.broken=broken;
        String k="mark.dark_grey."+getId();
        visual=new MarkVisualData(new ResourceLocation("dark_grey","textures/gui/marks/"+getId()+".png"),
            k+".name",k+".description",broken?0xffff81ad:0xffbafb55,0xff8dca44,0xffe552ff,95,!broken,
            true,false,false,true,true,true,true,false);
    }
    public String getId(){return broken?BREAK:CHAOS;}
    public int getMaxStacks(){return broken?1:10;}
    public int getDefaultStableDurationTicks(){return broken?1200:600;}
    public MarkDecayMode getDecayMode(){return MarkDecayMode.INSTANT;}
    public int getDecayAmount(){return 1;}
    public int getDecayIntervalTicks(){return 0;}
    public MarkVisualData getVisualData(){return visual;}
    public static void expose(EntityLivingBase e,EntityPlayer p){
        if(!MarkManager.has(e,BREAK) && !RelicCombat.protectedNow(e)) DepthMark.give(e,CHAOS,1,p);
    }
    @Override public void onFirstApplied(EntityLivingBase e,MarkInstance m,MarkApplyContext c){
        long now=c.getWorldTime();
        m.setStableUntilWorldTime(now+getDefaultStableDurationTicks());
        m.setNextPeriodicTriggerWorldTime(now+(broken?100:200));
        if(broken)apply(e,m,127,1200);
        else choose(e,m);
    }
    @Override public void onApplied(EntityLivingBase e,MarkInstance m,MarkApplyContext c,int requested,int added){
        if(!broken && m.getStacks()>=10){
            MarkManager.remove(e,CHAOS,MarkRemovalReason.CONSUMED);
            DepthMark.give(e,BREAK,1,c.getSource());
        }
    }

    private static void choose(EntityLivingBase e,MarkInstance m){
        int used=m.getCustomData().getInteger("Used");
        int mask=0;
        for(int n=0;n<2;n++){
            int count=7-Integer.bitCount(used|mask);
            if(count<=0)break;
            int pick=e.getRNG().nextInt(count);
            for(int i=0;i<7;i++)if(((used|mask)&(1<<i))==0 && pick--==0){mask|=1<<i;break;}
        }
        m.getCustomData().setInteger("Used",used|mask);
        apply(e,m,mask,200);
    }
    private static void apply(EntityLivingBase e,MarkInstance m,int mask,int duration){
        for(int i=0;i<6;i++)if((mask&(1<<i))!=0)
            e.addPotionEffect(new PotionEffect(EFFECTS[i].id,duration,i<2?0:3));
        if((mask&64)!=0 && !MealWard.has(e,MealWard.VENOM)){
            int prior=MarkManager.getStacks(e,"poison");
            if(prior<5)MarkManager.setStacks(e,"poison",5,null);
            MarkInstance poison=MarkContainer.get(e).getMark("poison");
            if(poison!=null){
                m.getCustomData().setInteger("Toxic",Math.max(0,5-prior));
                poison.setStableUntilWorldTime(Math.max(poison.getStableUntilWorldTime(),e.worldObj.getTotalWorldTime()+duration));
                poison.setDecaying(false);poison.setNextDecayTriggerWorldTime(0);
                MarkManager.syncMark(e,poison,MarkRegistry.get("poison"),(byte)2,0,false);
            }
        }
    }
    private static void clean(EntityLivingBase e,MarkInstance m){
        int count=m.getCustomData().getInteger("Toxic");
        if(count>0){m.getCustomData().removeTag("Toxic");MarkManager.consume(e,"poison",count);}
    }
    @Override public void onPeriodicTrigger(EntityLivingBase e,MarkInstance m,MarkUpdateContext c){
        long now=c.getWorldTime();
        if(!broken){
            if(now>=m.getStableUntilWorldTime())return;
            clean(e,m); choose(e,m);m.setNextPeriodicTriggerWorldTime(now+200);
        }else{
            m.setNextPeriodicTriggerWorldTime(now+100);
            EntityPlayer p=m.getSourceUuid()==null?null:e.worldObj.func_152378_a(m.getSourceUuid());
            float damage=1;
            if(p!=null && p.getHeldItem()!=null){
                ItemStack s=p.getHeldItem();
                RPGItemDataManager.ItemConfig cfg=RPGItemDataManager.getInstance().getConfig(RelicCombat.id(s));
                if(cfg!=null && cfg.damage>0)damage=cfg.damage;
                else for(Object o:s.getAttributeModifiers().get("generic.attackDamage")){
                    net.minecraft.entity.ai.attributes.AttributeModifier a=(net.minecraft.entity.ai.attributes.AttributeModifier)o;
                    if(a.getOperation()==0)damage+=a.getAmount();
                }
            }
            RPGDamageSources.dealDamageWithoutInvulnerability(e,RPGDamageSources.causeMarkDamage(BREAK,p),Math.max(1,damage));
        }
    }
    @Override public void onEnterDecay(EntityLivingBase e,MarkInstance m,MarkUpdateContext c){m.setStacks(0);}
    @Override public void onRemoved(EntityLivingBase e,MarkInstance m,MarkUpdateContext c,MarkRemovalReason reason){
        if(reason!=MarkRemovalReason.ENTITY_DEATH)clean(e,m);
    }
}
