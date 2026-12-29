package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.combat.CycleRain;
import com.greyhat.dark_grey.network.WeaponBurstMessage;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** 圆环之理。所有落光只用客户端网格，雨丝不参与命中判定。 */
final class LightRainRenderer {
    static final LightRainRenderer INSTANCE=new LightRainRenderer();
    private static final double TAU=Math.PI*2;
    private static final double HEIGHT=CycleRain.RAIN_HEIGHT;
    private static final int GOLD=0xffb764,ROSE=0xff80b7,WHITE=0xfff8d9,LILAC=0xb692ff;
    private final ArrayDeque<Shower> active=new ArrayDeque<>();

    private static final class Shower {
        final WeaponBurstMessage m;
        final long born;
        Shower(WeaponBurstMessage msg,long now) { m=msg; born=now; }
    }

    private static final class Drop {
        final double x,z,phase,speed,size;
        final int color;
        Drop(Random rng,int i) {
            double a=rng.nextDouble()*TAU, r=Math.sqrt(rng.nextDouble())*.986;
            x=r*Math.cos(a);
            z=r*Math.sin(a);
            phase=rng.nextDouble();
            speed=1/(20+8*rng.nextDouble());
            size=.55+.86*rng.nextDouble();
            color=i%7==0 ? LILAC : i%3==0 ? ROSE : GOLD;
        }
    }

    private static final Drop[] drops=new Drop[256];
    static {
        Random rng=new Random(0x6c69676874L);
        for (int i=0;i<drops.length;i++) drops[i]=new Drop(rng,i);
    }

    void clear() { active.clear(); }

    void accept(WeaponBurstMessage m) {
        Minecraft mc=Minecraft.getMinecraft();
        if (mc.thePlayer==null || mc.theWorld==null || mc.thePlayer.dimension!=m.dimension) return;
        if (mc.thePlayer.getEntityId()==m.caster) CycleRain.localLock(mc.thePlayer,(int)m.data[0]);
        if (m.data[1]<=0 && m.data[0]>0) return;
        active.removeIf(s -> s.m.caster==m.caster);
        if (m.data[1]<=0 || m.data[0]<=0) return;
        if (active.size()>=24) active.removeFirst();
        active.addLast(new Shower(m,mc.theWorld.getTotalWorldTime()));
    }

    void render(Minecraft mc,Entity camera,float partial) {
        if (active.isEmpty()) return;
        double cx=camera.lastTickPosX+(camera.posX-camera.lastTickPosX)*partial;
        double cy=camera.lastTickPosY+(camera.posY-camera.lastTickPosY)*partial;
        double cz=camera.lastTickPosZ+(camera.posZ-camera.lastTickPosZ)*partial;
        long now=mc.theWorld.getTotalWorldTime();
        GL11.glPushAttrib(ItanisLight.SAVED);
        try {
            ItanisLight.setup();
            double density=RenderRedSunFireball.density()*Math.min(1,4.0/active.size());
            for (Iterator<Shower> i=active.iterator();i.hasNext();) {
                Shower s=i.next();
                WeaponBurstMessage m=s.m;
                double age=now-s.born+partial;
                if (age<0 || age>=m.data[0]) { i.remove(); continue; }
                double x=m.x-cx,y=m.y-cy,z=m.z-cz;
                double d=x*x+y*y+z*z;
                if (d>112*112) continue;
                GL11.glPushMatrix();
                try {
                    GL11.glTranslated(x,y+.075,z);
                    draw(Tessellator.instance,age,m.data[0],m.data[1],d>48*48 ? density*.45 : density);
                } finally { GL11.glPopMatrix(); }
            }
        } finally { GL11.glPopAttrib(); }
    }

    private static void color(Tessellator t,int c,double a) {
        t.setColorRGBA_I(c,(int)Math.max(0,Math.min(255,a)));
    }

    private static final int N=96;
    private static final double[] X=new double[N+1],Z=new double[N+1];
    static {
        for (int i=0;i<=N;i++) {
            X[i]=Math.cos(i*TAU/N);
            Z[i]=Math.sin(i*TAU/N);
        }
    }

    private static void rim(Tessellator t,double y,double r,double w,int c,double alpha,int gap) {
        for (int i=0;i<N;i++) {
            if (gap>0 && i%gap==0) continue;
            color(t,c,alpha);
            t.addVertex(X[i]*(r-w),y,Z[i]*(r-w));
            t.addVertex(X[i+1]*(r-w),y,Z[i+1]*(r-w));
            t.addVertex(X[i+1]*r,y,Z[i+1]*r);
            t.addVertex(X[i]*r,y,Z[i]*r);
        }
    }

    // 两个交叉的渐隐平面，任何方向都能看见光芯。
    private static void ray(Tessellator t,double x,double y,double z,double h,double w,int c,double alpha) {
        color(t,c,alpha);
        t.addVertex(x-w,y,z); t.addVertex(x+w,y,z);
        color(t,c,0);
        t.addVertex(x+w*.24,y+h,z); t.addVertex(x-w*.24,y+h,z);
        color(t,c,alpha);
        t.addVertex(x,y,z-w); t.addVertex(x,y,z+w);
        color(t,c,0);
        t.addVertex(x,y+h,z+w*.24); t.addVertex(x,y+h,z-w*.24);
    }

    private static void star(Tessellator t,double x,double y,double z,double size,int c,double a) {
        color(t,c,a);
        t.addVertex(x-size,y,z); t.addVertex(x,y+.06*size,z-size*.1);
        t.addVertex(x+size,y,z); t.addVertex(x,y+.06*size,z+size*.1);
        t.addVertex(x,y,z-size); t.addVertex(x-size*.1,y+.06*size,z);
        t.addVertex(x,y,z+size); t.addVertex(x+size*.1,y+.06*size,z);
        ray(t,x,y,z,size*1.8,.095*size,c,a);
    }

    static void draw(Tessellator t,double age,double duration,double r,double detail) {
        double fade=Math.min(1,Math.min((age+1)/4,(duration-age)/8));
        double pulse=age%20/20, heat=(1-pulse)*(1-pulse);
        int n=(int)(36+(drops.length-36)*Math.max(0,Math.min(1,detail)));
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        rim(t,0,r,.103,ROSE,205*fade,0);
        rim(t,.012,r-.25,.05,WHITE,220*fade,4);
        rim(t,HEIGHT,r,.122,ROSE,147*fade,0);
        rim(t,HEIGHT,r*.94,.07,GOLD,155*fade,6);
        for (int i=0;i<n;i++) {
            Drop p=drops[i];
            double f=(p.phase+age*p.speed)%1;
            if (f>=.8) continue;
            double y=HEIGHT*(1-f/.8);
            double a=fade*Math.min(1,f*12);
            ray(t,p.x*r,y,p.z*r,Math.min(HEIGHT-y,11.6*p.size),.099*p.size,p.color,208*a);
            ray(t,p.x*r,y,p.z*r,Math.min(HEIGHT-y,9.4*p.size),.045*p.size,WHITE,255*a);
        }
        t.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        rim(t,.023,r,.38,GOLD,(28+heat*65)*fade,0);
        rim(t,.045,r*Math.sqrt(pulse),Math.min(.16,pulse*r),WHITE,150*heat*fade,0);
        rim(t,HEIGHT,r,.65,LILAC,(23+heat*40)*fade,0);
        for (int i=0;i<N;i+=4) {
            double s=(i%12==0 ? .84 : .45)+.18*heat;
            star(t,r*X[i],.05,r*Z[i],s,WHITE,210*fade);
            star(t,r*X[i],HEIGHT,r*Z[i],s,WHITE,160*fade);
            ray(t,r*X[i],0,r*Z[i],1.2+2.3*heat,.11,GOLD,125*fade);
        }
        ray(t,0,0,0,HEIGHT,.12+.21*heat,WHITE,(98+154*heat)*fade);
        ray(t,0,0,0,HEIGHT,.52+.67*heat,ROSE,(21+72*heat)*fade);
        for (int i=0;i<n;i++) {
            Drop p=drops[i];
            double f=(p.phase+age*p.speed)%1,x=r*p.x,z=r*p.z;
            if (f<.8) {
                double y=HEIGHT*(1-f/.8),a=fade*Math.min(1,f*12),s=p.size;
                ray(t,x,y,z,Math.min(HEIGHT-y,13.4*s),.32*s,p.color,56*a);
                ray(t,x,y,z,.76*s,.102*s,WHITE,220*a);
                ray(t,x,y,z,-.31*s,.084*s,WHITE,174*a);
            } else {
                double s=(f-.8)*5,a=(1-s)*fade;
                star(t,x,.04,z,(.38+.96*s)*p.size,WHITE,245*a);
                ray(t,x,.02,z,1.7*p.size,.26,p.color,155*a);
            }
        }
        t.draw();
    }
}
