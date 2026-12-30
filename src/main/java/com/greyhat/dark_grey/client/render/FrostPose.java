package com.greyhat.dark_grey.client.render;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import com.greyhat.dark_grey.combat.FrostCombat;
import static com.greyhat.dark_grey.combat.FrostPath.*;
import static com.greyhat.dark_grey.client.render.AstralFx.ease;

/** Time in ticks, torso twist, right and left shoulder XYZ, blade roll/yaw, hand XY, scabbard, wrist. */
public final class FrostPose {
    private static final double[][] FIRST={
        {0,-37,-61,-48,14, -42,37,-10, -64,-38,-.33,-.10,1,-55},
        {1,-42,-78,-56,21, -46,39,-12, -77,-47,-.38,-.07,.72,-54},
        {2.4,24,-103,43,-33, -50,14,5, 53,34,.05,.10,0,8},
        {4.5,39,-86,72,-40, -34,21,8, 88,45,.19,-.02,0,28},
        {7,19,-57,36,-19, -40,19,0, 42,23,.11,.01,0,5},
        {11,-13,-49,-36,6, -56,34,-10, -47,-23,-.20,-.06,0,-48},
        {16,-24,-42,-49,16, -41,38,-8, -67,-40,-.29,-.12,1,-61}
    };
    private static final double[][] BACK={
        FIRST[FIRST.length-1].clone(),
        {2,18,-79,48,-22, -61,-17,14, 65,32,.11,.07,0,32},
        {4.5,-51,-103,-73,33, -62,8,13, -101,-49,-.50,.05,0,-9},
        {7,-58,-74,-83,42, -45,10,24, -123,-60,-.51,-.02,0,-14},
        {12,-24,-48,-28,9, -43,18,-7, -41,-19,-.20,-.05,0,-20}
    };
    private static final double[][] RESET={
        {0,-24,-48,-28,9, -43,18,-7, -41,-19,-.20,-.05,0,-20},
        {4,6,-61,10,-19, -49,20,2, 15,10,.05,-.06,0,-13},
        {9,-12,-48,-8,-9, -45,19,-4, -12,1,-.09,-.03,0,-20}
    };
    private static final double[][] LIFTING={
        RESET[2].clone(),
        {3,-18,-95,-22,-6, -92,23,4, -41,-14,-.26,.09,0,-28},
        {6,-26,-146,-26,-13, -137,23,8, -28,-10,-.24,.20,0,-34},
        {8,-28,-153,-27,-12, -146,26,9, -31,-14,-.23,.22,0,-36}
    };
    private static final double[][] SLASH={
        LIFTING[3].clone(),
        {1.6,18,-92,13,-22, -84,31,14, 40,14,.01,-.03,0,1},
        {3.5,41,-33,52,-37, -42,41,15, 104,47,.20,-.29,0,22},
        {6,33,-38,46,-35, -38,37,11, 94,39,.16,-.24,0,15},
        {13,0,0,0,0, 0,0,0, 0,0,0,0,0,0}
    };
    static { BACK[0][0]=LIFTING[0][0]=SLASH[0][0]=0; }
    // The normal attack follows vanilla swing progress and retains the weapon's original timing.
    private static final double[][] NORMAL={
        {0,0,-19,0,0, 0,0,0, 0,0,0,0,0,0},
        {.15,-12,-105,24,-21, -29,11,4, -18,-8,.065,.26,0,-24},
        {.26,-18,-125,27,-26, -42,14,7, -9,-3,.01,.36,0,-30},
        {.42,11,-83,-12,4, -32,7,15, 55,12,-.30,.28,0,-4},
        {.56,24,-49,-46,24, -20,5,21, 99,19,-.73,-.025,0,27},
        {.68,21,-42,-41,21, -17,5,18, 100,13,-.66,-.115,0,24},
        {.86,6,-34,-10,7, -9,3,5, 28,2,-.12,-.09,0,5},
        {1,0,-19,0,0, 0,0,0, 0,0,0,0,0,0}
    };
    private static final double[] SWING=new double[14];
    static double[] actorPose(EntityPlayer p) {
        if(p==null) return null;
        boolean frost=FrostCombat.holding(p);
        if(!frost && !com.greyhat.dark_grey.combat.RelicCombat.TIDE.equals(WeaponMotion.id(p))) return WeaponMotion.pose(p);
        // Share the ordinary diagonal cut, never the Frost Chord combo or sheath timer.
        double[] skill=frost?sample(FrostEffects.motion(p)):null;
        if(skill!=null) return skill;
        double progress=p.getSwingProgress(FrostEffects.partial);
        if(progress<=0 || progress>=1) return WeaponMotion.pose(p);
        interpolate(NORMAL,progress,SWING);
        SWING[0]=ease(progress/.15)*ease((1-progress)/.25);
        return SWING;
    }
    private static final double[] SAMPLE=new double[14];
    private static FrostEffects.Motion cached;
    private static double previous;
    static double[] sample(FrostEffects.Motion m) {
        if(m==null) return null;
        double t=m.age(FrostEffects.partial);
        if(m.phase==CUT && t>=13) return null;
        if(cached==m && previous==t) return SAMPLE;
        cached=m; previous=t;
        double[][] frames=m.phase==DRAW?FIRST:m.phase==BREAK?BACK:m.phase==RETURN?RESET:m.phase==RAISE?LIFTING:SLASH;
        interpolate(frames,t,SAMPLE);
        if(m.from!=null && t<1.75) {
            double blend=ease(t/1.75);
            for(int i=1;i<SAMPLE.length;i++) SAMPLE[i]=m.from[i]*(1-blend)+SAMPLE[i]*blend;
        }
        SAMPLE[0]=m.phase==CUT?ease((13-t)/7):1;
        return SAMPLE;
    }
    private static void interpolate(double[][] frames,double t,double[] out) {
        int i=1;
        while(i<frames.length-1 && t>frames[i][0]) i++;
        double[] a=frames[i-1],b=frames[i];
        double f=ease((t-a[0])/(b[0]-a[0]));
        for(int j=1;j<out.length;j++) out[j]=a[j]+(b[j]-a[j])*f;
    }
    private static float mix(float a,double degrees,double f) { return (float)(a+f*(Math.toRadians(degrees)-a)); }
    static void apply(ModelBiped model,Entity e) {
        if(!(e instanceof EntityPlayer)) return;
        double[] pose=actorPose((EntityPlayer)e);
        if(pose==null) return;
        apply(model.bipedRightArm,pose,2);
        apply(model.bipedLeftArm,pose,5);
    }
    private static void apply(ModelRenderer arm,double[] pose,int i) {
        arm.rotateAngleX=mix(arm.rotateAngleX,pose[i],pose[0]);
        arm.rotateAngleY=mix(arm.rotateAngleY,pose[i+1],pose[0]);
        arm.rotateAngleZ=mix(arm.rotateAngleZ,pose[i+2],pose[0]);
    }

    // Vanilla sets arm angles inside ModelBiped.render. The body is rendered immediately before the arms.
    // A geometry-free child can set their final angles without replacing a shared model or texture.
    private static final class Shoulders extends ModelRenderer {
        final ModelBiped model;
        EntityPlayer player;
        Shoulders(ModelBiped model) {
            super(model);
            this.model=model;
            model.boxList.remove(this);
        }
        @Override public void render(float scale) { if(player!=null) apply(model,player); }
    }
    private final Map<ModelBiped,Shoulders> hooks=new IdentityHashMap<>();
    private EntityPlayer actor;
    private float yaw,lastYaw;
    private void bind(ModelBiped model) {
        if(model==null || model.bipedBody==null) return;
        Shoulders h=hooks.get(model);
        if(h==null) { h=new Shoulders(model); hooks.put(model,h); }
        if(h.player==null) {
            h.player=actor;
            model.bipedBody.addChild(h);
        }
    }
    private void restore() {
        if(actor==null) return;
        actor.renderYawOffset=yaw; actor.prevRenderYawOffset=lastYaw;
        for(Shoulders h:hooks.values()) if(h.player!=null) {
            h.player=null;
            if(h.model.bipedBody.childModels!=null) h.model.bipedBody.childModels.remove(h);
        }
        actor=null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void before(RenderPlayerEvent.Pre e) {
        restore();
        EntityPlayer p=e.entityPlayer;
        double[] pose=actorPose(p);
        if(pose==null) return;
        actor=p;
        yaw=p.renderYawOffset; lastYaw=p.prevRenderYawOffset;
        p.renderYawOffset+=pose[1]; p.prevRenderYawOffset+=pose[1];
        bind(e.renderer.modelBipedMain);
        bind(e.renderer.modelArmorChestplate);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void after(RenderPlayerEvent.Post e) { if(actor==e.entityPlayer) restore(); }
    @SubscribeEvent public void finish(cpw.mods.fml.common.gameevent.TickEvent.RenderTickEvent e) {
        if(e.phase==cpw.mods.fml.common.gameevent.TickEvent.Phase.END) restore();
    }
}
