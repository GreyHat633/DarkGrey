package com.greyhat.dark_grey.client.render;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;
import com.greyhat.dark_grey.block.BlockTideBloom;
import static com.greyhat.dark_grey.block.BlockReefPlant.*;

/** A two-tone bioluminescent mote on the vanilla particle sheet. No tile entity or particle packets. */
public final class ReefLight extends EntityFX {
    private static final int[] COLORS={0x53ffd3,0x78daff,0xf5a5ff,0xb5fffb,0x37e4b2,0xff7954,0x439eff,0xae79ff,0x63dfff};
    private static final int[] PEARL={0xe1ffd0,0xe8fbff,0x9bddff,0xfff9c6,0x80ffed,0xffda7b,0xacfbff,0xffb0ed,0xffaceb};
    private static final double[] HEIGHT={.32,.56,.76,.69,.42,.72,.57,.21,.81};
    private static long frame=Long.MIN_VALUE;
    private static int left;
    private final int kind;
    private final double x0,y0,z0,angle,reach,drift;
    private final float base;

    public static void show(World w,int x,int y,int z,int k,Random r){
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.effectRenderer==null || mc.renderViewEntity==null || mc.gameSettings.particleSetting>=2 ||
            mc.renderViewEntity.getDistanceSq(x+.5,y+.5,z+.5)>16*16)return;
        long tick=w.getTotalWorldTime();
        if(tick!=frame){frame=tick;left=mc.gameSettings.particleSetting==1?3:7;}
        if(left==0 || r.nextInt(mc.gameSettings.particleSetting==1?4:2)!=0)return;
        int m=w.getBlockMetadata(x,y,z);
        boolean ripe=BlockTideBloom.hasFruit(m);
        double phase=r.nextDouble()*Math.PI*2;
        int n=ripe && r.nextInt(3)==0?2:1;
        for(int i=0;i<n && left>0;i++){
            left--;
            mc.effectRenderer.addEffect(new ReefLight(w,x+.5,y+HEIGHT[k],z+.5,k,phase+i*.48,ripe,r));
        }
    }

    public static void wild(World w,int x,int y,int z,com.greyhat.dark_grey.block.BlockWildBloom b,Random r){
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.effectRenderer==null || mc.renderViewEntity==null || mc.gameSettings.particleSetting>=2 ||
            mc.renderViewEntity.getDistanceSq(x+.5,y+.5,z+.5)>256 || r.nextInt(2+mc.gameSettings.particleSetting)!=0)return;
        long tick=w.getTotalWorldTime();
        if(frame!=tick){frame=tick;left=mc.gameSettings.particleSetting==0?7:3;}
        if(left<1)return;
        left--;
        ReefLight f=new ReefLight(w,x+.5,y+.64,z+.5,b.kind==8?LOTUS:b.kind==7?VINE:FAN,
            r.nextDouble()*6.28,b.ripe(w.getBlockMetadata(x,y,z)),r);
        int c=r.nextBoolean()?b.color:b.tip;
        f.particleRed=(c>>16&255)/255F;f.particleGreen=(c>>8&255)/255F;f.particleBlue=(c&255)/255F;
        mc.effectRenderer.addEffect(f);
    }
    private ReefLight(World w,double x,double y,double z,int k,double a,boolean ripe,Random r){
        super(w,x,y,z);
        x0=x;y0=y;z0=z;kind=k;angle=a;
        reach=(k==LOTUS?.48:k==CAP?.42:k==LAMP?.13:.25)+r.nextDouble()*.13;
        drift=(k==BELL || k==LAMP?-1:1)*(.34+.49*r.nextDouble());
        base=(ripe?.82F:.57F)*(.74F+r.nextFloat()*.36F);
        int c=ripe && r.nextBoolean()?PEARL[k]:COLORS[k];
        particleRed=((c>>16)&255)/255F;particleGreen=((c>>8)&255)/255F;particleBlue=(c&255)/255F;
        particleMaxAge=22+r.nextInt(18);noClip=true;
        update(0);
        prevPosX=posX;prevPosY=posY;prevPosZ=posZ;
    }

    private void update(float f){
        float pulse=(float)Math.sin(Math.PI*f);
        double a=angle+f*(kind==LOTUS?4.8:kind==VINE?2.7:1.1);
        double r=reach*(kind==LOTUS?1-f*.94:kind==BELL?.55+f:1);
        double h=drift*f;
        if(kind==LOTUS)h=.07+.06*pulse;
        if(kind==FAN)h=.45*f+.1*Math.sin(a*3);
        if(kind==CAP)h=.14*Math.sin(f*4+angle);
        if(kind==FERN)h*=.56;
        setPosition(x0+Math.cos(a)*r,y0+h,z0+Math.sin(a)*r);
        particleScale=base*(.18F+pulse*.82F);particleAlpha=.93F*pulse;
        setParticleTextureIndex(pulse>.8F?2:0);
    }
    @Override public int getBrightnessForRender(float partial){return 0xf000f0;}
    @Override public float getBrightness(float partial){return 1F;}
    @Override public void onUpdate(){
        prevPosX=posX;prevPosY=posY;prevPosZ=posZ;
        if(++particleAge>=particleMaxAge){setDead();return;}
        update((float)particleAge/particleMaxAge);
    }
}
