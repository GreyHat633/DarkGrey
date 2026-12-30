package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityHydrothermalVent;

public class RenderHydrothermalVent extends Render {
    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        double time=entity.ticksExisted+pt;
        double h=Math.max(0,((EntityHydrothermalVent)entity).getWaterHeight()-.06);
        if(time>=20 || time<=0 || h<=0) return;
        boolean near=x*x+y*y+z*z<32*32;
        push(x,y+.04,z);
        try {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            double alpha=ease(time/3)*ease((20-time)/5);
            GL11.glDepthMask(true);
            begin();
            crater(time,h,alpha);
            T.draw();
            if(time>10) {
                GL11.glDepthMask(false);
                begin();
                fountain(time-10,h,alpha,near,entity.getEntityId());
                T.draw();
            }
        } finally {
            pop();
        }
    }

    private static void crater(double time,double h,double alpha) {
        double heat=ease(time/10);
        for(int i=-3;i<=3;i++) for(int j=-3;j<=3;j++) {
            int d=i*i+j*j;
            if(d<4 || d>12) continue;
            int k=(i*17+j*7+90)%5;
            double y=Math.min(h,(d>8?.13:.26)*alpha+.047*k*alpha);
            double x=i*.25,z=j*.25;
            int c=k==2?0x544251:k==3?0x866758:0x63525b;
            BlockFx.column(T,x,-.04,z,.125,.125,y,c,Math.min(1,alpha*1.75),false);
            if(d<=6 && k!=1)
                BlockFx.tile(T,x,y+.002,z,.0625,.0625,k<2?0xffab34:0xf56022,heat*alpha);
        }
        BlockFx.tile(T,0,.025,0,.375,.375,0xd74513,alpha);
        BlockFx.tile(T,0,.03,0,.25,.25,0xffcb53,alpha*heat);
    }

    // Staggered strands, moving highlights and square foam with a ceiling
    // shared by the client effect and the synced water column.
    private static void fountain(double t,double h,double alpha,boolean near,int seed) {
        double top=h*ease(t/2.5)*(.7+.3*ease((10-t)/5));
        if(top<.01) return;
        BlockFx.column(T,0,.025,0,.245,.245,top,0x29b2fa,.56*alpha,false);
        BlockFx.column(T,0,top*.94,0,.31,.31,top,0xa9fbff,.75*alpha,true);
        for(int i=0;i<8;i++) {
            int u=i<3?i-1:i<5?2*i-7:i-6;
            int v=i<3?-1:i<5?0:1;
            double x=u*.25,z=v*.25;
            double end=top*(.83+.09*Math.sin(t*.83+i*2.36));
            int color=i%3==1?0x58dafa:0x288bdb;
            BlockFx.column(T,x,0,z,.124,.124,end,color,.42*alpha,false);
            if(near) for(int j=0;j<3;j++) {
                double y=((t*.17+i*.618+j/3.)%1)*end;
                BlockFx.column(T,1.32*x,y,1.32*z,.068,.068,Math.min(end,y+.19+.17*j),
                    j==0?0xd6ffff:0x82ebff,.75*alpha,true);
            }
            // Individual jets arc outwards in steps. Extend the foam as the
            // head rises, then break up the tips as the pressure drops.
            double spray=ease(t/3)*ease((10-t)/3);
            double lip=top*(.943+.057*Math.sin(i*2.36+t*.83));
            double drop=Math.min(.6,top*.15);
            double dx=u*(u*v==0?1:.75),dz=v*(u*v==0?1:.75);
            BlockFx.column(T,1.67*x,Math.max(0,end-drop*.43),1.67*z,.195,.195,lip,0x5de1ff,.60*alpha,true);
            double edge=.43+.17*spray;
            BlockFx.column(T,edge*dx,lip-drop*.39,edge*dz,.17,.17,lip,0xebffff,.78*alpha,true);
            if(near && spray>.08) {
                double far=edge+spray*.28;
                double low=lip-drop*(.48+.18*Math.cos(t+i));
                BlockFx.column(T,far*dx,low-drop*.53,far*dz,.125,.125,low+.08*drop,
                    0x7ae8ff,.77*alpha*spray,true);
                BlockFx.tile(T,far*dx,low+.084*drop,far*dz,.125,.125,0xf5fffe,.94*alpha*spray);
            }
        }
        for(int i=0;i<(near?32:12);i++) {
            double age=(t-1.45-(i%7)*.45)/6.4;
            if(age<=0 || age>=1) continue;
            double a=i*2.39996+seed;
            double r=.55+age*(1.75+.54*Math.cos(a*4));
            double y=Math.max(0,top*(.89+.1*Math.sin(age*Math.PI))-age*age*4);
            double w=(1+i%3)*.04;
            BlockFx.column(T,Math.cos(a)*r,Math.max(0,y-w),Math.sin(a)*r,w,w,Math.min(h,y+w),
                i%3==0?0x4fc4ff:0xe0ffff,alpha*(1-age*age),true);
        }
        double splash=ease(t/5);
        if(splash<1) for(int i=0;i<20;i++) {
            double a=i*TAU/20,r=.72+splash;
            BlockFx.tile(T,Math.round(Math.cos(a)*r*8)/8.,.056,Math.round(Math.sin(a)*r*8)/8.,
                .125,.125,0x9bebff,alpha*(1-splash));
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
