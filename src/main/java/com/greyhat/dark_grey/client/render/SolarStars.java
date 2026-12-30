package com.greyhat.dark_grey.client.render;

import java.util.ArrayDeque;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.network.UndergroundSunExplosionMessage;

/** 地底太阳。星芒和金箔碎星共用爆炸消息，客户端按爆心和时间重建。 */
public final class SolarStars {
    public static final SolarStars INSTANCE = new SolarStars();
    private static final double TAU = 2*Math.PI;
    private static final int LIFE = 44;
    private final ArrayDeque<Flash> bursts = new ArrayDeque<>();
    private World world;

    private static final class Flash {
        final double x,y,z,r;
        final long start;
        Flash(UndergroundSunExplosionMessage m,long start) {
            x=m.x; y=m.y; z=m.z; r=Math.min(m.radius,64); this.start=start;
        }
    }

    public void add(World w,UndergroundSunExplosionMessage m) {
        if (w == null || !(m.radius > 0) || !Double.isFinite(m.x+m.y+m.z+m.radius)) return;
        if (w != world) { bursts.clear(); world=w; }
        if (bursts.size() >= 12) bursts.removeFirst();
        bursts.addLast(new Flash(m,w.getTotalWorldTime()));
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload e) {
        if (world == e.world) { world=null; bursts.clear(); }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent e) {
        if (bursts.isEmpty()) return;
        Minecraft mc=Minecraft.getMinecraft();
        Entity view=mc.renderViewEntity;
        if (world==null || world!=mc.theWorld || view==null) { bursts.clear(); return; }
        double t=e.partialTicks, time=world.getTotalWorldTime()+t;
        double x=view.lastTickPosX+(view.posX-view.lastTickPosX)*t;
        double y=view.lastTickPosY+(view.posY-view.lastTickPosY)*t;
        double z=view.lastTickPosZ+(view.posZ-view.lastTickPosZ)*t;
        double density=RenderRedSunFireball.density();
        GL11.glPushAttrib(ItanisLight.SAVED);
        try {
            ItanisLight.setup();
            for (Iterator<Flash> it=bursts.iterator();it.hasNext();) {
                Flash f=it.next();
                double age=time-f.start;
                if (age<0 || age>=LIFE) { it.remove(); continue; }
                if (view.getDistanceSq(f.x,f.y,f.z)>96*96) continue;
                GL11.glPushMatrix();
                try {
                    GL11.glTranslated(f.x-x,f.y-y+.25,f.z-z);
                    GL11.glRotatef(180-RenderManager.instance.playerViewY,0,1,0);
                    GL11.glRotatef(-RenderManager.instance.playerViewX,1,0,0);
                    draw(Tessellator.instance,age,f.r,density);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static double smooth(double v) {
        v=Math.max(0,Math.min(1,v));
        return v*v*(3-2*v);
    }

    private static void point(Tessellator m,double x,double y,double z,double a,double r,int color,double alpha) {
        m.setColorRGBA_I(color,(int)Math.min(255,Math.max(0,alpha)));
        m.addVertex(x+Math.cos(a)*r,y+Math.sin(a)*r,z);
    }

    private static void star(Tessellator m,double x,double y,double z,double r,double a,double opacity,boolean large) {
        int n=large ? 16 : 8;
        for (int i=0;i<n;i++) {
            double u=a+i*TAU/n, length=r*(i%4==0 ? 1 : i%2==0 ? .71 : .43);
            double root=r*(large ? .196 : .245);
            for (int k=0;k<2;k++) {
                double edge=opacity*(k==0 ? 241 : 226);
                double base=u+(k==0 ? -1 : 1)*Math.PI/n;
                int dark=k==0 ? 0xf5bb49 : 0x9b4318;
                int light=k==0 ? 0xfff9cf : 0xf5ae32;
                // 交替的金箔明暗面与赭色勾线。
                point(m,x,y,z,u,0,0xfffcca,edge);
                point(m,x,y,z,base,root,0x622511,edge);
                point(m,x,y,z,u,length,0x803512,edge);
                point(m,x,y,z,u,length,0x803512,edge);
                point(m,x,y,z,u,0,0xfffee4,edge);
                point(m,x,y,z,base,root*.88,dark,edge);
                point(m,x,y,z,u,length*.94,light,edge);
                point(m,x,y,z,u,length*.94,light,edge);
            }
        }
    }

    static void draw(Tessellator m,double age,double radius,double density) {
        double phase=age/LIFE;
        double bloom=1-Math.pow(1-Math.min(1,(age+.3)/8),3);
        double fade=Math.pow(1-smooth((phase-.10)/.90),1.35);
        double spin=.07*Math.sin(phase*Math.PI);
        double r=Math.min(5.3,radius*.24)*bloom;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        m.startDrawingQuads();
        m.setBrightness(0xf000f0);
        star(m,0,0,0,r*(1+.16*phase),spin,fade,true);
        for (int k=0;k<2;k++) {
            double d=r*(k==0 ? .318 : .356);
            for (int i=0;i<96;i++) {
                if (k==1 && i%3!=0) continue;
                double a=i*TAU/96+spin,b=a+TAU/96;
                point(m,0,0,0,a,d,0xa6571e,216*fade);
                point(m,0,0,0,b,d,0xa6571e,216*fade);
                point(m,0,0,0,b,d+r*.012,0xfff5b4,235*fade);
                point(m,0,0,0,a,d+r*.012,0xfff5b4,235*fade);
            }
        }
        // 八角镀金星的长短光束逐格亮起，边缘金箔与爆心共用淡出曲线。
        for(int i=0;i<8;i++) {
            double a=i*TAU/8+spin,s=r*(i%2==0?1:.68);
            for(int j=0;j<7;j++) {
                double q=.42+.12*j;
                double x=Math.rint(Math.cos(a)*q*32)*s/32,y=Math.rint(Math.sin(a)*q*32)*s/32;
                double b=s*(.055-.0043*j);
                double f=fade*smooth((age-.7*j)/2.6);
                BlockFx.column(m,x,y-b,.015,b,.007,y+b,j%3==0?0xfff6bc:0xffb523,f,true);
            }
        }
        int count=(int)(32*density);
        for (int i=0;i<count;i++) {
            double q=(age-(i%6))/35;
            if (q<=0 || q>=1) continue;
            double a=i*2.399963+.08*q;
            double d=radius*(.18+.021*(i%13))*(1-Math.pow(1-q,3));
            double f=smooth(q*4)*(1-smooth((q-.32)/.68));
            star(m,Math.cos(a)*d,Math.sin(a)*d+.85*q-1.9*q*q,Math.sin(3*a)*d*.44,
                (.135+.058*(i%6))*f,spin+i*.45+q*.48,f,false);
        }
        m.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        m.startDrawingQuads();
        m.setBrightness(0xf000f0);
        for (int i=0;i<64;i++) {
            double a=i*TAU/64, b=(i+1)*TAU/64;
            double d=r*(.5+.68*Math.pow(Math.cos(a*4),12));
            double D=r*(.5+.68*Math.pow(Math.cos(b*4),12));
            point(m,0,0,0,a,0,0xffef9c,122*fade);
            point(m,0,0,0,a,d,0xffa12b,0);
            point(m,0,0,0,b,D,0xffa12b,0);
            point(m,0,0,0,b,0,0xffef9c,122*fade);
        }
        m.draw();
    }
}
