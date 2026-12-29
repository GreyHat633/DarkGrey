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
        double time = entity.ticksExisted + pt;
        double h = Math.max(0, ((EntityHydrothermalVent)entity).getWaterHeight() - .06);
        if (time >= 20 || h <= 0) return;
        boolean near = x*x+y*y+z*z < 32*32;
        push(x,y+.04,z);
        try {
            GL11.glRotatef(-90,1,0,0);
            double alpha = ease(time/3) * ease((20-time)/5);
            double heat = ease(time/10);
            double t = time-10;
            begin();
            ring(0,0,0,.1,.98,32,0xff5815,.46*alpha,0);
            ring(0,0,.01,.93,1,32,0xff8e30,alpha,.15*alpha);
            ring(0,0,.01,.79,.815,32,0x7beafa,alpha,.6*alpha);
            for (int i=0;i<12;i++) {
                double rad = .9 - .43*heat, a = TAU*i/12 + .045*time;
                kite(rad*Math.cos(a),rad*Math.sin(a),.023,a,.055+.12*heat,.043,0xffda77,alpha);
            }
            double ripple = (time*.18)%1;
            ring(0,0,.03,ripple*.85,.06+ripple*.85,24,0xacfaff,alpha*(1-ripple),0);
            if (t >= 0) {
                double front = ease(t/2.5);
                double top = h * front * (.7+.3*ease((10-t)/5));
                double r = .36+.15*front;
                double edge = ease(t/5);
                ring(0,0,.02,.66+edge,.87+edge,32,0x83e9ff,alpha*(1-edge),0);
                tube(0,0,top,.21,r,12,0xabffff,.39*alpha,.08*alpha);
                ring(0,0,top,0,r*1.75,20,0xacfaff,alpha*.64,0);
                T.draw();
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
                begin();
                // Narrow throat, widening turbulent plume and a scalloped crown.
                int layers = near ? 9 : 5, sides = near ? 14 : 8;
                for (int j=0;j<layers;j++) {
                    double f=j/(double)layers,g=(j+1.)/layers;
                    for (int k=0;k<sides;k++) {
                        double a=k*TAU/sides,b=(k+1)*TAU/sides;
                        water(f,a,t,top,alpha);
                        water(f,b,t,top,alpha);
                        water(g,b,t,top,alpha);
                        water(g,a,t,top,alpha);
                    }
                }
                for (int i=0;i<(near?36:14);i++) {
                    double a = i*2.39996 + entity.getEntityId();
                    double c=Math.cos(a),s=Math.sin(a);
                    double f=(t*.23+i*.373)%1;
                    double spread=.28+.39*f*f+.12*Math.sin(a*3);
                    double loc=top*f;
                    double v=.06+.24*(i%5)/4.;
                    color(0xb3faff,alpha*.76);
                    double u=spread*c,w=spread*s;
                    v(u-.046*s,w+.046*c,loc);
                    v(u+.046*s,w-.046*c,loc);
                    v(u+.02*s,w-.02*c,Math.min(top,loc+v));
                    v(u-.02*s,w+.02*c,Math.min(top,loc+v));
                    double age = (t-1.45-(i%7)*.45)/6.4;
                    if (age < 0 || age > 1) continue;
                    double d=.38+age*(1.08+.45*Math.cos(a*4));
                    double zDrop=Math.max(.04,Math.min(h,h*(.78+.21*Math.sin(Math.PI*age)) - age*age*3));
                    double size=.04+.044*(i%3);
                    color(i%2==0?0xeaffff:0x56dbff,alpha*(1-age*age));
                    u=c*d; w=s*d;
                    v(u-size*s,w+size*c,zDrop);
                    v(u,w,Math.min(h,zDrop+size*1.36));
                    v(u+size*s,w-size*c,zDrop);
                    v(u,w,Math.max(.01,zDrop-size*1.85));
                    kite(u,w,zDrop,a,size,.65*size,0xe4ffff,alpha*(1-age));
                }
            }
            T.draw();
        } finally {
            pop();
        }
    }

    private static void water(double f,double a,double t,double top,double alpha) {
        double wave = Math.sin(a*3+f*6-t*.65);
        double r = .43-.15*Math.sin(f*Math.PI)+.33*f*f + wave*.087;
        double foam = Math.sin(5*a+f*15-2.7*t);
        double h = f*top*(1-(.08+.08*wave)*f*f*f);
        color(f>.82?0xb9faff:foam>.5?0x71e8ff:0x138cd4, (.35+.14*foam)*alpha);
        v(r*Math.cos(a),r*Math.sin(a),h);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
