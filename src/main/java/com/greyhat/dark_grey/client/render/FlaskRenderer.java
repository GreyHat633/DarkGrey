package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.ArrayDeque;
import java.util.Iterator;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.entity.EntityBoneFlask;
import com.greyhat.dark_grey.entity.EntityBoneSpikesField;
import com.greyhat.dark_grey.entity.EntityCorruptionBomb;
import com.greyhat.dark_grey.entity.EntityFlamegoldBurningField;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** 三种投掷瓶的立体瓶身、飞行轨迹及落地效果。不创建粒子实体。 */
public final class FlaskRenderer extends Render {
    private static final int BONE=0, POISON=1, FIRE=2;
    private static final int[] GLASS = {0x49435b,0x421462,0x521b3e};
    private static final int[] FLUID = {0xb6a784,0x67be26,0xe54312};
    private static final int[] BRIGHT = {0xffefca,0xcdff62,0xffc137};
    private static final int[] GLOW = {0x75d5fc,0xbb42ed,0xff5422};
    private static final FacetMesh[] BOTTLES={bottle(BONE),bottle(POISON),bottle(FIRE)};
    private final ArrayDeque<Splash> clouds = new ArrayDeque<>();

    private static final class Splash {
        final double x,y,z,radius,height;
        final long tick;
        Splash(EntityCorruptionBomb e) {
            x=e.posX; y=e.posY; z=e.posZ;
            radius=e.areaWidth*.5; height=e.areaHeight*.5;
            tick=e.worldObj.getTotalWorldTime();
        }
    }

    @SubscribeEvent
    public void burst(EntityCorruptionBomb.Shatter event) {
        if (event.bottle==null || event.bottle.worldObj!=Minecraft.getMinecraft().theWorld) return;
        if (clouds.size()>=16) clouds.removeFirst();
        clouds.addLast(new Splash(event.bottle));
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) clouds.clear();
    }

    @SubscribeEvent
    public void worldLast(RenderWorldLastEvent event) {
        World world=Minecraft.getMinecraft().theWorld;
        if (clouds.isEmpty() || world==null) return;
        for (Iterator<Splash> it=clouds.iterator();it.hasNext();) {
            Splash s=it.next();
            double age=world.getTotalWorldTime()-s.tick+event.partialTicks;
            if (age>=28 || age<0) { it.remove(); continue; }
            double x=s.x-RenderManager.renderPosX,y=s.y-RenderManager.renderPosY,z=s.z-RenderManager.renderPosZ;
            if (x*x+y*y+z*z>48*48) continue;
            pushSmooth(x,y,z);
            try {
                double detail=density()*(x*x+y*y+z*z<24*24?1:.40);
                poison(age,s.radius,s.height,detail);
            } finally { popSmooth(); }
        }
    }

    // 先用透明混合铺暗紫色烟底，日光下也可辨认。亮绿的药液、气泡与碎屑再叠加。
    private static void poison(double age,double radius,double height,double detail) {
        double fade=1-ease((age-11)/17);
        double expand=.17+.83*ease(age/7);
        double yaw=Math.toRadians(RenderManager.instance.playerViewY);
        double pitch=Math.toRadians(RenderManager.instance.playerViewX);
        double rx=Math.cos(yaw), rz=Math.sin(yaw);
        double ux=-rz*Math.sin(pitch), uy=Math.cos(pitch), uz=rx*Math.sin(pitch);
        int count=12+(int)(16*detail);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        for (int i=0;i<count;i++) {
            double a=i*2.39996+age*(.025+.017*noise(i+71));
            double d=radius*expand*Math.sqrt((i+.5)/count)*.90;
            double x=d*Math.cos(a), z=d*Math.sin(a);
            double y=height*(.07+(.14+.47*noise(38+i))*ease(age/15)+.15*age/28);
            double size=radius*(.26+.15*noise(i+49))*(.56+.44*expand);
            double alpha=fade*(.6+.4*expand);
            puff(x,y,z,rx,rz,ux,uy,uz,size,0x552079,.43*alpha);
            puff(x+.07,y+.10,z,rx,rz,ux,uy,uz,size*.73,i%3==1?0xc87bfa:0x80cd2e,.55*alpha);
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        splash(POISON,age,radius,detail);
        for (int i=0;i<count;i++) {
            double a=i*2.4+age*.037;
            double d=radius*expand*(.13+.81*noise(i+9));
            double x=d*Math.cos(a),z=d*Math.sin(a);
            double h=height*(.05+(.35+.48*noise(i+65))*age/28.);
            double r=.066+.107*noise(22+i);
            double shine=fade*(.64+.31*Math.sin(i+age*.34));
            puff(x,h,z,rx,rz,ux,uy,uz,r*2.5,FLUID[POISON],.48*shine);
            puff(x,h,z,rx,rz,ux,uy,uz,r,BRIGHT[POISON],shine);
            if (i%3==0) halo(x,.07,z,.74,GLOW[POISON],.37*fade);
        }
        T.draw();
    }

    // 面向观察者的渐变烟团。八段扇面共用顶点批次，无额外纹理切换。
    static void puff(double x,double y,double z,double rx,double rz,double ux,double uy,double uz,
        double radius,int rgb,double alpha) {
        double c=radius,s=0;
        for (int i=0;i<8;i++) {
            double u=(c-s)*.70710678, w=(c+s)*.70710678;
            color(rgb,alpha);
            v(x,y,z); v(x,y,z);
            color(rgb,0);
            v(x+c*rx+s*ux,y+s*uy,z+c*rz+s*uz);
            v(x+u*rx+w*ux,y+w*uy,z+u*rz+w*uz);
            c=u; s=w;
        }
    }

    private static void pushSmooth(double x,double y,double z) {
        push(x,y,z);
        GL11.glPushAttrib(GL11.GL_LIGHTING_BIT);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    private static void popSmooth() {
        GL11.glPopAttrib();
        pop();
    }

    private static double density() {
        int level=Minecraft.getMinecraft().gameSettings.particleSetting;
        return Math.min(1,Config.particleDensity)*(level==2?.18:level==1?.54:1);
    }

    private static double noise(int i) {
        double h=Math.sin(i*91.3+3.2)*23877.17;
        return h-Math.floor(h);
    }

    private static FacetMesh bottle(int type) {
        FacetMesh m=new FacetMesh();
        // 八棱瓶肩收进细口，药液、玻璃反光、瓶塞和金属箍分别着色。
        section(m,-.176,.002,-.165,.107,GLASS[type]);
        section(m,-.165,.107,-.122,.153,GLASS[type]);
        section(m,-.122,.153,-.013,.169,FLUID[type]);
        section(m,-.013,.169,.009,.167,BRIGHT[type]);
        section(m,.009,.167,.065,.142,GLASS[type]);
        section(m,.065,.142,.123,.073,GLASS[type]);
        section(m,.123,.073,.188,.073,0x584260);
        section(m,.158,.081,.192,.081,0xc88c41);
        section(m,.192,.081,.207,.059,0xffdb84);
        section(m,.207,.059,.257,.055,0x70402b);
        section(m,.257,.055,.258,.001,0xbe8451);
        for (int s : new int[]{-1,1}) {
            m.box(0xffecc4,-.088,.036,s*.125-.012,.028,.052,.024);
            m.box(GLOW[type],-.042,-.089,s*.166-.012,.084,.065,.024);
            m.box(BRIGHT[type],-.019,-.106,s*.174-.012,.038,.098,.024);
        }
        return m;
    }

    private static void section(FacetMesh m,double y,double r,double h,double q,int rgb) {
        for (int i=0;i<8;i++) {
            double a=(i+.5)*TAU/8,b=a+TAU/8;
            int shade=FacetMesh.shade(rgb,.83+.26*Math.cos(a+2.3));
            m.face(shade, r*Math.cos(a),y,r*Math.sin(a),r*Math.cos(b),y,r*Math.sin(b),
                q*Math.cos(b),h,q*Math.sin(b),q*Math.cos(a),h,q*Math.sin(a));
        }
    }

    @Override
    public void doRender(Entity e,double x,double y,double z,float yaw,float pt) {
        double d2=x*x+y*y+z*z;
        if (d2>64*64) return;
        boolean near=d2<26*26;
        double age=e.ticksExisted+pt;
        pushSmooth(x,y,z);
        try {
            if (e instanceof EntityBoneSpikesField) {
                spikes(((EntityBoneSpikesField)e).activeSpikes(),age,near);
            } else if (e instanceof EntityFlamegoldBurningField) {
                EntityFlamegoldBurningField f=(EntityFlamegoldBurningField)e;
                flames(age,f.fieldRadius,f.fieldHeight,f.pulseIntervalTicks,f.fieldDurationTicks,near);
            } else {
                int type=e instanceof EntityBoneFlask ? BONE : e instanceof EntityCorruptionBomb ? POISON : FIRE;
                GL11.glPushMatrix();
                FacetMesh.push();
                try {
                    GL11.glRotated(24*age+e.getEntityId()*19.,.36,0,1);
                    GL11.glRotated(9*age,0,1,0);
                    BOTTLES[type].draw();
                } finally {
                    GL11.glPopAttrib();
                    GL11.glPopMatrix();
                }
                if (!near) return;
                GL11.glRotated(Math.toDegrees(Math.atan2(-e.motionX,-e.motionZ)),0,1,0);
                GL11.glRotated(Math.toDegrees(Math.atan2(e.motionY,Math.hypot(e.motionX,e.motionZ))),1,0,0);
                begin();
                double length=Math.min(1.04,Math.sqrt(e.motionX*e.motionX+e.motionY*e.motionY+e.motionZ*e.motionZ)*1.42);
                tube(0,.06,Math.max(.08,length),.095,.008,8,GLOW[type],.47,0);
                int count=(int)(12*density());
                for (int i=0;i<count;i++) {
                    double u=(age*.075+i*.618)%1, a=i*2.4+age*.18;
                    double w=.045+.119*u;
                    star(Math.cos(a)*w,Math.sin(a)*w+.14*u*u,u*length,.041*(1-u),a,BRIGHT[type],.9*(1-u));
                }
                T.draw();
            }
        } finally { popSmooth(); }
    }

    // 主骨刺与消耗位完全一一对应。用实体原有的九位掩码，无逐帧地形查询。
    private static void spikes(int mask,double age,boolean near) {
        if (mask==0) return;
        begin();
        if (age<16 && near) splash(BONE,age,1.55,density());
        for (int i=0;i<9;i++) {
            if ((mask & (1<<i))==0) continue;
            int x=i%3-1,z=i/3-1;
            halo(x,.046,z,.49,GLOW[BONE],.31+.08*Math.sin(age*.14+i));
            halo(x,.049,z,.23,BRIGHT[BONE],.34);
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        for (int i=0;i<9;i++) {
            if ((mask & (1<<i))==0) continue;
            double x=i%3-1, z=i/3-1;
            double t=ease((age-noise(i)*2)/4.2);
            for (int j=0;j<(near?3:1);j++) {
                double a=i*4.28+j*2.47,dx=Math.cos(a),dz=Math.sin(a);
                double h=t*(j==0?.55+.22*noise(i+13):.21+.2*noise(i+j+6));
                double r=j==0?.126:.074;
                double cx=x+(j==0?0:dx*.25),cz=z+(j==0?0:dz*.25);
                for (int k=0;k<4;k++) {
                    double p=k*TAU/4,q=p+TAU/4;
                    color(k%2==0?0x716054:0x948169,t);
                    v(cx+r*Math.cos(p),.025,cz+r*Math.sin(p));
                    v(cx+r*Math.cos(q),.025,cz+r*Math.sin(q));
                    color(k%2==0?0xe7d6be:BRIGHT[BONE],t);
                    v(cx+dx*.115,h,cz+dz*.115); v(cx+dx*.115,h,cz+dz*.115);
                }
            }
        }
        T.draw();
    }

    private static void flames(double age,double r,double height,int interval,int duration,boolean near) {
        if (r<=0 || height<=0 || age>=duration) return;
        double fade=ease(age/4)*ease((duration-age)/8.);
        double cycle=(age/Math.max(1,interval))%1;
        double pulse=.5+.5*Math.cos(TAU*cycle);
        double top=height*(.32+.68*ease(age/5));
        int n=near?64:32;
        double detail=density();
        int columns=near ? 8 : 4;
        // 明暗两层错开的上升火柱，顶端与服务端同步的圆柱高度一致。
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        for (int i=0;i<columns;i++) {
            plume(i,columns,age,r,top,fade,pulse,false,near);
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        if (near && age<16) splash(FIRE,age,r,detail);
        halo(0,.04,0,r,0xcf300a,.27*fade);
        double wave=r*cycle;
        for (int i=0;i<n;i++) {
            double a=i*TAU/n,b=(i+1)*TAU/n;
            strip(a,b,r*.94,r,0xff7718,.04,fade*.74);
            strip(a,b,Math.max(0,wave-.26),wave,0xffba32,.075,fade*.52*(1-cycle));
            if ((i&1)==0 || near) {
                double h=Math.min(top,.41+.54*noise(i)+.19*Math.sin(age*.31+i*4.7));
                tongue(a,r*.96,.19,h,age,fade);
                if (near && i%2==0) tongue(a+.26,r*(.18+.58*noise(i+55)),.13,h*.86,age,fade*.80);
            }
            // 顶部断续的金焰随伤害脉冲起伏。水平与竖直亮边分别照顾俯视、平视。
            double start=a+age*.021, end=b+age*.021;
            double cap=fade*(.38+.29*pulse)*(.52+.48*Math.cos(8*start-age*.52));
            if (cap<.045) continue;
            strip(start,end,r*.958,r,0xffad36,top,cap);
            double ax=r*Math.cos(start),az=r*Math.sin(start),bx=r*Math.cos(end),bz=r*Math.sin(end);
            color(0xff4b10,0);
            v(ax,top*.94,az); v(bx,top*.94,bz);
            color(0xffb342,cap);
            v(bx,top,bz); v(ax,top,az);
        }
        for (int i=0;i<columns;i++) plume(i,columns,age,r,top,fade,pulse,true,near);
        // 火星贯穿整个高度，内圈留出空间观察飞行目标。
        int count=near?12+(int)(28*detail):8;
        for (int i=0;i<count;i++) {
            double f=(age*(.034+.023*noise(i+29))+noise(i+52))%1;
            double a=i*2.39996+f*.94;
            double d=r*(.16+.78*noise(i+14)),x=d*Math.cos(a),z=d*Math.sin(a);
            double dx=.032*Math.cos(a),dz=.032*Math.sin(a);
            double intensity=fade*Math.sin(Math.PI*f);
            color(0xff5310,0);
            double base=Math.max(0,f-.089);
            v(x-dx,top*base,z-dz); v(x+dx,top*base,z+dz);
            color(i%3==0?0xffffaa:0xffac38,intensity);
            v(x+dx*.37,top*f,z+dz*.37); v(x-dx*.37,top*f,z-dz*.37);
        }
        T.draw();
    }

    private static void plume(int index,int count,double age,double r,double top,
        double fade,double pulse,boolean core,boolean near) {
        double base=index*TAU/count+age*.021, phase=index*2.4-age*.22;
        double height=top*(index%2==0?1:.64+.18*Math.cos(phase));
        double width=(core?.16:.34)*Math.min(1,r/3);
        double rad=r*(core?.90:.89);
        int steps=near?6:4;
        double lx=0,lz=0,rx=0,rz=0,py=0,prevAlpha=0;
        int prevColor=0;
        for (int i=0;i<=steps;i++) {
            double f=i/(double)steps;
            double a=base+.32*f+.069*Math.sin(phase+8*f);
            double c=Math.cos(a),s=Math.sin(a);
            double half=width*(1-.91*f)*(.94+.23*Math.sin(7*f+phase));
            double x=rad*c,z=rad*s;
            double x0=x-half*s,z0=z+half*c,x1=x+half*s,z1=z-half*c;
            double y=f*height;
            int rgb=core?(f<.4?0xffe587:0xff971c):(f<.5?0xef5210:0xcd260a);
            double alpha=fade*(.75+.25*pulse)*(core?.83:.52)*(1-.86*f*f);
            if (i>0) {
                color(prevColor,prevAlpha);
                v(lx,py,lz); v(rx,py,rz);
                color(rgb,alpha);
                v(x1,y,z1); v(x0,y,z0);
            }
            lx=x0; lz=z0; rx=x1; rz=z1; py=y;
            prevColor=rgb; prevAlpha=alpha;
        }
    }

    private static void tongue(double a,double r,double w,double height,double age,double fade) {
        double x=r*Math.cos(a),z=r*Math.sin(a),bend=.14*Math.sin(a*6-age*.21);
        double rx=Math.sin(a)*w,rz=-Math.cos(a)*w;
        color(0xff8f19,.64*fade);
        v(x-rx,.05,z-rz); v(x+rx,.05,z+rz);
        color(0xff2107,0);
        v(x+bend+rx*.13,height,z+rz*.13); v(x+bend-rx*.13,height,z-rz*.13);
    }

    private static void splash(int type,double age,double radius,double density) {
        double t=Math.min(1,age/16),f=1-ease(t);
        if (f<=0) return;
        double wave=radius*(1-Math.pow(1-t,3));
        for (int i=0;i<36;i++) strip(i*TAU/36,(i+1)*TAU/36,Math.max(0,wave-.35),wave,BRIGHT[type],.11,.68*f);
        for (int i=0;i<32*density;i++) {
            double a=i*2.39996, d=radius*(.23+.74*noise(i))*Math.sqrt(t);
            double h=.08+(2.1+3.7*noise(i+8))*t*(1-t);
            double x=Math.cos(a)*d,z=Math.sin(a)*d;
            double size=.036+.062*noise(i+21);
            kite(x,h,z,a+age*.31,size,size*.34,i%3==0?GLOW[type]:BRIGHT[type],f);
            if (i%4==0) star(x,h,z,size*.73,a,0xfff4c3,f);
        }
    }

    private static void halo(double x,double y,double z,double r,int rgb,double light) {
        for (int i=0;i<12;i++) {
            double a=i*TAU/12,b=(i+1)*TAU/12;
            color(rgb,light);
            v(x,y,z); v(x,y,z);
            color(rgb,0);
            v(x+r*Math.cos(a),y,z+r*Math.sin(a)); v(x+r*Math.cos(b),y,z+r*Math.sin(b));
        }
    }

    private static void strip(double a,double b,double r,double s,int rgb,double y,double alpha) {
        color(rgb,0);
        v(r*Math.cos(a),y,r*Math.sin(a)); v(r*Math.cos(b),y,r*Math.sin(b));
        color(rgb,alpha);
        v(s*Math.cos(b),y,s*Math.sin(b)); v(s*Math.cos(a),y,s*Math.sin(a));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
