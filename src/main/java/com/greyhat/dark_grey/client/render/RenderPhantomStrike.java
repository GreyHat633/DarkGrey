package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;
import static com.greyhat.dark_grey.client.render.BlockFx.*;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import com.greyhat.dark_grey.entity.EntityPhantomStrike;

/** 以真实碰撞后的枪尖位置为终点，残影在身后逐段消散。 */
public final class RenderPhantomStrike extends Render {
    @Override public void doRender(Entity e,double x,double y,double z,float yaw,float pt) {
        EntityPhantomStrike f=(EntityPhantomStrike)e;
        double t=e.ticksExisted+pt;
        double dx=e.lastTickPosX+(e.posX-e.lastTickPosX)*pt-f.startX;
        double dy=e.lastTickPosY+(e.posY-e.lastTickPosY)*pt-f.startY;
        double dz=e.lastTickPosZ+(e.posZ-e.lastTickPosZ)*pt-f.startZ;
        double len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(t<1 || t>=15 || len<.05 || x*x+y*y+z*z>64*64) return;
        push(x,y,z);
        try {
            GL11.glRotated(Math.toDegrees(Math.atan2(dx,dz)),0,1,0);
            GL11.glRotated(Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,dy/len)))),1,0,0);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            lance(Math.min(11,len),t,RenderRedSunFireball.density());
            T.draw();
        } finally {pop();}
    }

    static void lance(double len,double t,double detail) {
        double fade=ease(t/1.7)*ease((15-t)/7);
        int steps=Math.min(80,(int)Math.ceil(len*8));
        for(int i=0;i<steps;i++) {
            double h=i*.125,lo=-Math.min(len,h+.125);
            double a=fade*(1-ease((h/len-.70)/.31));
            double w=i<12?.0625*(1+i/2):i<17?.0625*(6-(i-12)):.086;
            double d=i<16?.097:.068;
            int c=i<3?0xffffec:i<15?0xffbb32:i%6<2?0xffda62:0xe77418;
            column(T,0,lo,0,w,d,-h,c,.8*a,false);
            if(i<16) {
                column(T,0,lo,0,.052,d+.028,-h,0xfffdcc,a,false);
                for(int s=-1;s<=1;s+=2)
                    column(T,s*w,lo,0,.04,.064,-h,0xfff59b,a,false);
            }
            if(i>14 && i<22) for(int s=-1;s<=1;s+=2)
                column(T,s*(i-13)*.083,lo,0,.067,.079,-h,i<19?0xffde74:0xff7c17,a,false);
        }
        for(int i=0;i<(int)(26*detail);i++) {
            double u=(MartyrCloudMesh.random(i)+t*.053)%1,ang=i*2.4,r=.16+.93*u;
            double x=r*Math.cos(ang),z=r*Math.sin(ang),h=-len*u;
            column(T,x,h,z,.045,.045,h+.07+.15*u,i%3==0?0xff7623:0xffeb80,fade*Math.sin(u*Math.PI),true);
        }
    }
    @Override protected ResourceLocation getEntityTexture(Entity e){return null;}
}
