package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import com.greyhat.dark_grey.network.WeaponBurstMessage;
import net.minecraft.client.renderer.entity.RenderManager;
import org.lwjgl.opengl.GL11;

/** Append all splinters to one quad batch. For horizontal effects local +Z points up. */
final class RelicFx {
    static final int ICE=0x6abcef, PEARL=0xffefd0, FIRE=0xff5425, GOLD=0xffc151;

    private RelicFx() {}

    static void faceCamera() {
        GL11.glRotatef(-RenderManager.instance.playerViewY,0,1,0);
        GL11.glRotatef(RenderManager.instance.playerViewX,1,0,0);
    }

    static void line(double x,double y,double h,double u,double w,double z,double width,int rgb,double a,double b) {
        double dx=u-x,dy=w-y,k=width/Math.sqrt(.000001+dx*dx+dy*dy);
        double sx=-dy*k,sy=dx*k;
        color(rgb,a);
        v(x+sx,y+sy,h); v(x-sx,y-sy,h);
        color(rgb,b);
        v(u-sx,w-sy,z); v(u+sx,w+sy,z);
    }

    static void shard(double x,double y,double z,double angle,double r,double length,int rgb,double alpha) {
        double dx=r*Math.cos(angle),dy=r*Math.sin(angle);
        for(int j=0;j<4;j++) {
            color(j==0?PEARL:rgb,alpha*(1-.18*j));
            v(x,y,z+length); v(x+dx,y+dy,z); v(x,y,z-length*.56); v(x-dy,y+dx,z);
            double old=dx; dx=-dy; dy=old;
        }
    }

    static int duration(WeaponBurstMessage m) {
        switch(m.kind) {
            case WeaponBurstMessage.CRUSH: return 10;
            case WeaponBurstMessage.CURSE: return m.count==1 ? 22 : 38;
            case WeaponBurstMessage.CLOCK: return m.data[0]>=20 ? com.greyhat.dark_grey.combat.ClockStop.TICKS : 21;
            default: return 17;
        }
    }

    static void effect(WeaponBurstMessage m,double x,double y,double z,double age) {
        double r=m.data[0];
        if(m.kind==WeaponBurstMessage.CURSE) poison(x,y,z,age,r,m.count==1);
        else if(m.kind==WeaponBurstMessage.CLOCK && r>=20) RelicTrails.stopDial(x,y,z,age,r);
        else if(m.kind==WeaponBurstMessage.CLOCK) RelicTrails.shatter(x,y,z,age,r);
        else impact(m.kind,x,y,z,age,r);
    }

    private static void poison(double x,double y,double z,double age,double r,boolean target) {
        double fade=ease(age*13)*(1-ease((age-.36)/.64));
        double radius=r*(.18+.82*ease(age*2.55));
        boolean far=x*x+y*y+z*z>24*24;
        int n=target?(far?5:9):(far?16:38);
        pushSmooth(x,y,z);
        try {
            double yaw=Math.toRadians(RenderManager.instance.playerViewY);
            double pitch=Math.toRadians(RenderManager.instance.playerViewX);
            double rx=Math.cos(yaw),rz=Math.sin(yaw),ux=-rz*Math.sin(pitch),uy=Math.cos(pitch),uz=rx*Math.sin(pitch);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            for(int i=0;i<n;i++) {
                double a=TAU*i/n+age*(i%2==0?.67:-.49);
                double q=(i*.618+age*.65)%1;
                double d=radius*(.66+.25*Math.sin(i*5.2+age*3));
                double u=d*Math.cos(a),v=d*Math.sin(a);
                double h=target?-.45+1.27*q:-.70+1.18*q+.17*Math.sin(a*3+age*6);
                double w=(target?.63:Math.min(2.32,r*.44))*(.68+.40*Math.sin(i*3.9+age*3));
                double k=fade*Math.sin(Math.PI*q);
                FlaskRenderer.puff(u,h,v,rx,rz,ux,uy,uz,w,0x321249,.63*k);
                FlaskRenderer.puff(u,h+.18,v,rx,rz,ux,uy,uz,w*.76,i%3==0?0x8c51b5:0x53ae72,.47*k);
            }
            T.draw();
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            GL11.glRotatef(-90,1,0,0);
            begin();
            if(!target) ring(0,0,-.79,.86*radius,radius,56,0x9b67cf,0,.39*fade);
            for(int i=0;i<n;i++) {
                double a=i*2.4+age*1.64,q=(age*1.29+i*.72)%1;
                double d=radius*(.69+.25*Math.cos(3*a));
                double u=d*Math.cos(a),v=d*Math.sin(a);
                shard(u,v,q*1.97-.61,a,.025,.078,i%2==0?0xaaff56:0xc397ff,fade*Math.sin(Math.PI*q));
            }
            T.draw();
        } finally { pop(); }
    }

    static void impact(int kind,double x,double y,double z,double age,double extent) {
        boolean crush=kind==WeaponBurstMessage.CRUSH, hot=kind==WeaponBurstMessage.STAR || kind==WeaponBurstMessage.FLARE;
        int glow=hot?FIRE:ICE, core=hot?GOLD:PEARL;
        double q=1-age, r=extent*(1-q*q*q), f=1-ease((age-.12)/.88);
        int n=crush?11:hot?28:16;
        pushSmooth(x,y+.045,z);
        try {
            if(crush || kind==WeaponBurstMessage.FLARE) faceCamera();
            else GL11.glRotatef(-90,1,0,0);
            begin();
            ring(0,0,0,0,extent*(.28+.69*age),32,glow,.82*q*q,0);
            ring(0,0,0,.73*r,r,48,glow,0,.55*f);
            ring(0,0,0,.982*r,1.014*r,48,core,.93*f,.12*f);
            if(hot) {
                ring(0,0,.03,0,.53*r,32,FIRE,.4*f,0);
                tube(0,0,1.6*q,.97*r,.88*r,48,FIRE,.31*f,0);
            }
            for(int i=0;i<n;i++) {
                double a=TAU*i/n+.18*Math.sin(i*53.0),c=Math.cos(a),s=Math.sin(a);
                double k=.69+.3*Math.sin(i*61.2),d=k*r;
                double height=crush?.24:Math.sin(age*Math.PI)*(.67+k)*(hot?1.65:1.05);
                if(!hot) {
                    double xx=.55*d*c-.10*d*s, yy=.55*d*s+.10*d*c;
                    double w=crush?.022:.041;
                    line(0,0,.025,xx,yy,.025,w,core,.9*f,.78*f);
                    line(xx,yy,.025,d*c,d*s,.025,w*.7,core,.78*f,.12*f);
                } else {
                    line(d*c,d*s,0,d*c+.15*s,d*s-.15*c,height,.055,core,.73*f,0);
                }
                double px=d*c,py=d*s-(crush?.44*age*age:0);
                if(crush) {
                    kite(px,py,height,a+age*3,.151*q,.048*q,core,f);
                    star(px,py,.05,.093*q,a,ICE,f);
                } else {
                    shard(px,py,height,a+4*age,.082*f,.33*f,hot?FIRE:PEARL,.87*f);
                    star(px,py,.056,(hot?.52:.26)*q,a,core,f);
                }
            }
            T.draw();
        } finally { pop(); }
    }
}
