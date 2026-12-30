package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class RenderBeyondStarSatellite extends Render {
    private static final ResourceLocation SURFACE=new ResourceLocation("dark_grey","textures/entity/beyond_star_satellite.png");

    static void star(double x,double y,double z,double t) {
        star(x,y,z,t,0);
    }

    static void star(double x,double y,double z,double t,double fade) {
        if (fade >= 1) return;
        double opacity = 1 - fade;
        pushSmooth(x,y,z);
        try {
            if (fade > 0) {
                double scale = 1 - .74 * fade;
                GL11.glScaled(scale,scale,scale);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Minecraft.getMinecraft().getTextureManager().bindTexture(SURFACE);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDepthMask(fade == 0);
            GL11.glColor4f(1,.91F,.77F,(float)opacity);
            GL11.glPushMatrix();
            GL11.glRotatef(20,0,0,1);
            GL11.glRotatef((float)(t*2.2),0,1,0);
            GL11.glRotatef(90,1,0,0);
            SphereDisplayList.draw(.25F);
            GL11.glPopMatrix();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            if (fade > 0) GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            GL11.glDepthMask(false);
            RelicFx.faceCamera();
            begin();
            ring(0,0,.018,.235,.52,32,0xff4b13,.55*opacity,0);
            ring(0,0,.036,.244,.288,32,0xffd463,.95*opacity,0);
            boolean near=x*x+y*y+z*z<26*26;
            double detail=RenderRedSunFireball.density();
            int count=near && detail>.4?14:7;
            for(int i=0;i<count;i++) {
                double a=i*TAU/count+t*.022;
                double length=.059+.032*Math.sin(i*1.9+t*.22);
                for(int k=0;k<5;k++) {
                    double f=k*.25,d=.245+length*Math.sin(f*Math.PI);
                    double ang=a+.21*f;
                    double u=Math.rint(Math.cos(ang)*d*64)/64,v=Math.rint(Math.sin(ang)*d*64)/64;
                    BlockFx.column(T,u,v-.014,.026,.014,.012,v+.014,k==2?0xffdc57:0xff6e1f,.82*opacity,true);
                }
            }
            for(int j=0;j<(int)(count*1.6*detail);j++) {
                double a=t*.067+j*2.4,d=.36+.075*Math.cos(j*5);
                double u=d*Math.cos(a),v=d*.43*Math.sin(a)+u*.32;
                double w=.008+.009*(.5+.5*Math.cos(t*.21+j*2.3));
                BlockFx.column(T,u,v-w,d*Math.sin(a),w,w,v+w,j%3==0?0xffffca:0xffae3b,.82*opacity,true);
            }
            T.draw();
        } finally { pop(); }
    }

    @Override public void doRender(Entity e,double x,double y,double z,float yaw,float partial) {
        double t=e.ticksExisted+partial;
        star(x,y,z,t);
        double dx=e.lastTickPosX-e.posX,dy=e.lastTickPosY-e.posY,dz=e.lastTickPosZ-e.posZ;
        if(dx*dx+dy*dy+dz*dz<.00001) { dx=-e.motionX; dy=-e.motionY; dz=-e.motionZ; }
        double h=Math.min(2.25,Math.sqrt(dx*dx+dy*dy+dz*dz)*Math.min(9,t));
        if(h<.1) return;
        pushSmooth(x,y,z);
        try {
            GL11.glRotated(Math.toDegrees(Math.atan2(dx,dz)),0,1,0);
            GL11.glRotated(-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz))),1,0,0);
            begin();
            tube(0,0,h,.228,.009,16,RelicFx.FIRE,.43,0);
            tube(0,.1,h*.79,.153,.012,16,RelicFx.GOLD,.63,0);
            int steps=x*x+y*y+z*z<26*26?20:9;
            for(int i=0;i<steps;i++) {
                double q=(i*.618+t*.061)%1,a=i*2.4+t*.064;
                double radius=.21*(1-.73*q);
                double u=Math.cos(a)*radius,v=Math.sin(a)*radius;
                double w=.014+.027*(1-q);
                BlockFx.column(T,u,v-w,h*q,w,w*2.1,v+w,i%3==0?0xfff7ad:0xff801a,1-q,true);
            }
            T.draw();
        } finally { pop(); }
    }
    @Override protected ResourceLocation getEntityTexture(Entity entity) { return SURFACE; }
}
