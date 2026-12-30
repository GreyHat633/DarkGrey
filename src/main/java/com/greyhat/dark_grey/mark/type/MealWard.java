package com.greyhat.dark_grey.mark.type;

import com.greyhat.dark_grey.mark.*;
import com.greyhat.dark_grey.mark.api.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/** Meal protections use the same absolute server clock and HUD sync as Tide Shelter. */
public final class MealWard extends AbstractMarkType {
    public static final int WARM=1, FOOTING=2, RADIATION=4, VENOM=8;
    private static final String[] IDS={"winter_warmth","sure_footing","radiation_ward","venom_ward"};
    private static final int[] COLORS={0xffffb161,0xff91e5ff,0xffd790ff,0xffa8eb76};
    private final String id;
    private final MarkVisualData visual;
    private MealWard(int n){
        id=IDS[n];
        String key="mark.dark_grey."+id;
        visual=new MarkVisualData(new ResourceLocation("dark_grey","textures/gui/marks/"+id+".png"),
            key+".name",key+".description",COLORS[n],COLORS[n],0xffffba64,105,false,true,false,false,false,false,true,true,false);
    }
    public static void register(){for(int i=0;i<IDS.length;i++)MarkRegistry.register(new MealWard(i));}
    public String getId(){return id;}
    public int getMaxStacks(){return 1;}
    public int getDefaultStableDurationTicks(){return 1200;}
    public MarkDecayMode getDecayMode(){return MarkDecayMode.INSTANT;}
    public int getDecayAmount(){return 1;}
    public int getDecayIntervalTicks(){return 0;}
    public MarkVisualData getVisualData(){return visual;}
    @Override public void onApplied(EntityLivingBase t,MarkInstance m,MarkApplyContext c,int requested,int added){
        m.setDecaying(false);
        m.setStableUntilWorldTime(c.getWorldTime()+m.getStableDurationTicks());
    }
    @Override public void onEnterDecay(EntityLivingBase t,MarkInstance m,MarkUpdateContext c){m.setStacks(0);}

    private static long until(EntityLivingBase t,String id){
        MarkContainer mc=MarkContainer.get(t);
        MarkInstance m=mc==null?null:mc.getMark(id);
        return m==null||m.getStacks()<1?0L:m.getStableUntilWorldTime();
    }
    public static boolean has(EntityLivingBase t,int bit){
        if(!(t instanceof EntityPlayer))return false;
        return until(t,IDS[Integer.numberOfTrailingZeros(bit)])>t.worldObj.getTotalWorldTime();
    }
    public static boolean blocks(EntityLivingBase t,String id){
        return ("poison".equals(id) && has(t,VENOM)) || (ChaosMark.CHAOS.equals(id) && has(t,RADIATION));
    }
    public static void serve(EntityPlayer p,int flags,int seconds){
        if(p.worldObj.isRemote || seconds<=0 || flags==0)return;
        if((flags&RADIATION)!=0)MarkManager.remove(p,ChaosMark.CHAOS,MarkRemovalReason.CLEANSED);
        if((flags&VENOM)!=0)MarkManager.remove(p,"poison",MarkRemovalReason.CLEANSED);
        long now=p.worldObj.getTotalWorldTime();
        for(int i=0;i<IDS.length;i++)if((flags&(1<<i))!=0 && until(p,IDS[i])<now+seconds*20L){
            MarkManager.apply(p,IDS[i],new MarkApplyContext.Builder().worldTime(now).requestedStacks(1)
                .stableDurationTicks(seconds*20).refreshDuration(true).build());
        }
    }
}