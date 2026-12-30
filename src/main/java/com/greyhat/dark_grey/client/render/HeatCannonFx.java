package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.combat.GunGear;
import com.greyhat.dark_grey.entity.EntityDepthBeam;
import com.greyhat.dark_grey.item.ItemDepthGun;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.lwjgl.opengl.GL11;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

/** Local cannon geometry, in the weapon's grid or along the shot's +Z axis. */
final class HeatCannonFx {
    private static final int COLD=0x3b2730,COAL=0x6a2322,CRUST=0x9c3320,RED=0xe83d17,
        LAVA=0xff7419,AMBER=0xffb327,WHITE=0xfff5c8;
    private HeatCannonFx(){}

    private static void block(double x,double y,double z,double w,double h,double d,int c,double a){
        BlockFx.column(T,x,y-h,z,w,d,y+h,c,a,true);
    }

    // Match the eight cooling fins on RenderRPGGun's 0.32-unit voxel grid.
    static void barrel(ItemStack stack,int tick){
        if(stack==null || !stack.hasTagCompound())return;
        NBTTagCompound tag=stack.getTagCompound();
        int left=tag.getInteger(ItemDepthGun.LOAD),count=tag.getInteger(ItemDepthGun.COUNT);
        if(left<=0 && count<=0)return;
        double charge=left<=0?1:1-Math.min(1,left/(double)Math.max(1,tag.getInteger(GunGear.TOTAL)));
        int spent=Math.min(6,Math.max(0,tag.getInteger(ItemDepthGun.HEAT)));
        GL11.glPushMatrix();
        try{
            GL11.glScaled(.32,.32,.32);
            begin();
            for(int i=0;i<8;i++){
                int z=-16-4*i;
                double q=charge*8-i;
                int tint=q<=0?COLD:q<.5?RED:q<1?LAVA:(tick/3)%8==i?WHITE:AMBER;
                for(int s=-1;s<=1;s+=2){
                    block(9.56*s,10,z+.5,.10,1.47,.94,tint,1);
                    if(q>.75)block(9.69*s,10,z+.5,.06,.43,.55,WHITE,1);
                }
                block(0,18.56,z+.5,1.48,.10,.66,tint,1);
            }
            // Six smaller slots show how many vent shots are still available this load.
            for(int i=0;i<6;i++)for(int s=-1;s<=1;s+=2)
                block(8.53*s,10,-50-i,.16,.82,.39,i<spent?COLD:left>0?LAVA:WHITE,1);
            for(int i=0;i<16;i++){
                double a=TAU*i/16;
                block(Math.rint(7*Math.cos(a)),10+Math.rint(7*Math.sin(a)),-60.62,
                    .51,.51,.16,charge*16>i?(left<=0?WHITE:AMBER):CRUST,1);
            }
            T.draw();
        }finally{GL11.glPopMatrix();}
    }

    // A broken, square-stepped wavefront. Each pixel stays parallel to the barrel.
    private static void collar(double z,double r,double width,double depth,int n,int phase,
                               int primary,int hot,double opacity){
        for(int i=0;i<n;i++){
            int k=(i+phase)%n;
            if(k%7==0 || k%11==0)continue;
            double a=i*TAU/n;
            double x=Math.rint(r*Math.cos(a)/width)*width,y=Math.rint(r*Math.sin(a)/width)*width;
            double w=width*(k%4==0?.85:.58);
            block(x,y,z,w,w,depth,k%4==0?hot:primary,opacity);
        }
    }

    static void beam(EntityDepthBeam b,float partial,double distanceSq){
        boolean full=b.kind==2,near=distanceSq<3,far=distanceSq>48*48;
        double t=b.age+partial,life=b.life(),u=t/life;
        if(u>=1)return;
        double alpha=ease((life-t)/(full?6:3));
        double r=b.radius(),len=b.length(),spark=1-ease(u);
        // Keep the first-person muzzle open so the reticle and target stay readable.
        double start=near?(full?3.6:1.65):.85;
        double width=r*(.70+.30*ease(t/1.8))*(.62+.38*alpha);
        int phase=(int)(t*1.6);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        // Two interlocking rectangular cores, with hot seams and a darker fractured skin.
        double k=near?.19:1;
        double half=(len-start)*.5;
        block(0,0,start+half,width*.14*k,width*.078*k,half,WHITE,alpha*(near?.18:.93));
        block(0,0,start+half,width*.078*k,width*.14*k,half,AMBER,alpha*(near?.12:.68));
        int tracks=full?(far?8:16):8,parts=full?(far?5:9):5;
        for(int i=0;i<tracks;i++){
            double a=TAU*i/tracks,cs=Math.cos(a),sn=Math.sin(a);
            for(int j=0;j<parts;j++){
                double f=(j+((i*.381966+t*.137)%1))/parts;
                double z=start+(len-start)*f;
                double laneRadius=width*(.21+.035*(i%3)+.015*((i+j)%3));
                double w=width*(.035+.013*((i*7+j)%4));
                double d=Math.min(Math.min(z-start,len-z),(len-start)/parts*(.33+.062*((i+j)%5)));
                int c=(j+i)%5==0?CRUST:(j+i)%3==0?RED:(i%2==0?AMBER:LAVA);
                double opacity=alpha*(near?.32:.81);
                block(cs*laneRadius,sn*laneRadius,z,w,w,d,c,opacity);
            }
        }
        // Clipped obsidian pieces at the muzzle; no terrain particles or spawned entities.
        for(int i=0;i<(full?22:10);i++){
            double a=i*2.39996,q=(i*.61803)%1;
            double rad=r*(.16+(.32+q*.47)*ease(u*2));
            double w=r*(.012+.025*q)*spark;
            double z=start+u*(full?9:4)*(.35+q);
            block(rad*Math.cos(a),rad*Math.sin(a),z,w,w,w*1.7,i%3==0?CRUST:COAL,.85*spark);
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        int sections=full?(far?4:7):3;
        // Packets of light run from the muzzle down the beam, dissolving at the end.
        for(int i=0;i<sections;i++){
            double f=((t/(full?8.:4.))+(double)i/sections)%1;
            double z=start+(len-start)*f;
            double envelope=ease(f*8)*ease((1-f)*8)*alpha;
            double rr=width*(.47+f*.42);
            collar(z,rr,rr*(far?.34:.205),full?.34:.16,far?16:28,phase+i,
                i%2==0?RED:LAVA,AMBER,.48*envelope);
        }
        // Micro-embers have different speeds, fixed angular lanes and block-sized ends.
        int n=full?(far?36:82):32;
        for(int i=0;i<n;i++){
            double a=2.39996*i,q=(i*.75487766)%1;
            double f=(i*.381966+t*(.064+.074*q))%1;
            double z=start+(len-start)*f;
            double rr=width*(.36+.6*q),w=width*(.007+.014*(1-q));
            double d=Math.min(Math.min(z-start,len-z),(full?1.6:.85)*(.26+q));
            block(Math.cos(a)*rr,Math.sin(a)*rr,z,w,w,d,i%5==0?WHITE:i%3==0?LAVA:AMBER,
                alpha*ease((1-f)*8)*.78);
        }
        double shock=ease(t/(full?5.:2.4));
        collar(start+.2,r*(.17+.53*shock),r*.056,.25,28,phase,AMBER,WHITE,spark*(near?.32:.78));
        // A terminal burst at full range, independent of the number of pierced targets.
        double end=r*(.23+.73*shock);
        collar(len-.07,end,r*.097,.07,far?20:40,phase,RED,LAVA,alpha*.62);
        for(int i=0;i<(full?32:14);i++){
            double a=i*2.39996,q=(i*.618033)%1,rr=end*(.31+.67*q);
            double w=r*(.026+.038*q)*alpha;
            double d=(full?1.5:.6)*spark*(.26+q);
            block(rr*Math.cos(a),rr*Math.sin(a),len-d-3*u*q,w,w,d,i%4==0?WHITE:AMBER,.80*alpha);
        }
        T.draw();
    }
}
