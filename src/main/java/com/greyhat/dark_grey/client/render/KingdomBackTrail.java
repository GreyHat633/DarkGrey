package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.combat.KingdomCombat;
import com.greyhat.dark_grey.common.Config;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 灰与黑之国的背部星雾。只取客户端已同步的持物和位置，不发送粒子或移动包。 */
public final class KingdomBackTrail {
    private static final ResourceLocation MIST =
        new ResourceLocation("dark_grey", "textures/effects/kingdom_nebula.png");
    private static final int STEPS = 12;
    private static final int SAMPLES = STEPS + 2;
    private static final int RANGE = 40;
    private final Map<EntityPlayer, Trail> trails = new WeakHashMap<>();
    private final ArrayList<Trail> visible = new ArrayList<>();
    private final Frustrum frustum = new Frustrum();
    private World world;

    public static void register() {
        KingdomBackTrail effect = new KingdomBackTrail();
        FMLCommonHandler.instance().bus().register(effect);
        MinecraftForge.EVENT_BUS.register(effect);
    }

    private static boolean eligible(EntityPlayer p, EntityPlayer viewer) {
        return p.isEntityAlive() && !p.isInvisible() && !p.isPlayerSleeping()
            && p.getDistanceSqToEntity(viewer) < RANGE * RANGE && KingdomCombat.held(p);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != world) {
            world = mc.theWorld;
            trails.clear();
            visible.clear();
        }
        if (world == null || mc.thePlayer == null || mc.isGamePaused()) return;
        for (Object obj : world.playerEntities) {
            EntityPlayer p = (EntityPlayer) obj;
            if (!eligible(p, mc.thePlayer)) {
                trails.remove(p);
                continue;
            }
            Trail trail = trails.get(p);
            if (trail == null) {
                trail = new Trail();
                trails.put(p, trail);
            }
            trail.record(p.posX, p.boundingBox.minY + (p.isSneaking() ? 1.03 : 1.29), p.posZ, p.ticksExisted);
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (world == null || world != mc.theWorld || mc.thePlayer == null || trails.isEmpty()) return;
        double cx = RenderManager.renderPosX, cy = RenderManager.renderPosY, cz = RenderManager.renderPosZ;
        double pt = event.partialTicks;
        frustum.setPosition(cx,cy,cz);
        visible.clear();
        for (Object obj : world.playerEntities) {
            EntityPlayer p = (EntityPlayer) obj;
            if (p == mc.renderViewEntity && mc.gameSettings.thirdPersonView == 0) continue;
            Trail trail = trails.get(p);
            if (trail == null || !eligible(p, mc.thePlayer)) continue;
            double x = p.posX, y = p.boundingBox.minY, z = p.posZ;
            if (!frustum.isBoundingBoxInFrustum(AxisAlignedBB.getBoundingBox(x-4,y-3,z-4,x+4,y+4,z+4))) continue;
            double yaw = p.prevRenderYawOffset + MathHelper.wrapAngleTo180_float(
                p.renderYawOffset - p.prevRenderYawOffset) * pt;
            double distance = Math.sqrt(p.getDistanceSqToEntity(mc.thePlayer));
            trail.shape(pt, Math.toRadians(yaw), p.ticksExisted + pt + p.getEntityId() * .17,
                cx,cy,cz, ease((RANGE-distance)/8));
            visible.add(trail);
        }
        if (visible.isEmpty()) return;
        // 所有可见玩家合并绘制。星屑受粒子设置控制，雾带在最低粒子档仍可见。
        push(0,0,0);
        GL11.glPushAttrib(GL11.GL_LIGHTING_BIT);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.getTextureManager().bindTexture(MIST);
            begin();
            for (int i=0;i<visible.size();i++) visible.get(i).ribbons();
            T.draw();
            int level = mc.gameSettings.particleSetting;
            int stars = (int) (Math.min(1,Config.particleDensity) * (level==2 ? 0 : level==1 ? 4 : 8));
            if (stars > 0) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                double camera = Math.toRadians(RenderManager.instance.playerViewY);
                double rx = Math.cos(camera), rz = Math.sin(camera);
                begin();
                for (int i=0;i<visible.size();i++) visible.get(i).stardust(stars,rx,rz);
                T.draw();
            }
        } finally {
            GL11.glPopAttrib();
            pop();
        }
    }

    static final class Trail {
        // 保存 0.6 秒的真实路径及插值所需的前一个位置。只在首次手持时分配。
        private final double[] px=new double[SAMPLES], py=new double[SAMPLES], pz=new double[SAMPLES];
        private final double[] x=new double[STEPS+1], y=new double[STEPS+1], z=new double[STEPS+1];
        private int head, ticks, last;
        private double time, light, sx, sz;

        void record(double a,double b,double c,int tick) {
            double dx=a-px[head], dy=b-py[head], dz=c-pz[head];
            // 换维度、传送或中断跟踪后绝不连接两段路径。正常大撕裂每步最多 2.45 格。
            if (ticks==0 || tick!=last+1 || dx*dx+dy*dy+dz*dz>25) {
                java.util.Arrays.fill(px,a);
                java.util.Arrays.fill(py,b);
                java.util.Arrays.fill(pz,c);
                ticks=0;
            }
            head=(head+1)%SAMPLES;
            px[head]=a; py[head]=b; pz[head]=c;
            last=tick;
            ticks=Math.min(6,ticks+1);
        }

        void shape(double pt,double yaw,double t,double cx,double cy,double cz,double visibility) {
            time=t;
            light=ease((ticks-1+pt)/4.5)*visibility;
            sx=Math.cos(yaw); sz=Math.sin(yaw);
            double ox=0,oy=0,oz=0;
            for (int i=0;i<=STEPS;i++) {
                int a=(head+SAMPLES-i)%SAMPLES, b=(a+SAMPLES-1)%SAMPLES;
                double dx=px[b]+(px[a]-px[b])*pt-cx;
                double dy=py[b]+(py[a]-py[b])*pt-cy;
                double dz=pz[b]+(pz[a]-pz[b])*pt-cz;
                if (i==0) { ox=dx; oy=dy; oz=dz; }
                dx-=ox; dy-=oy; dz-=oz;
                // 以身体朝向为基准。倒走时避开胸口，冲刺时限制长度，不覆盖技能原有的星云。
                double back=Math.max(0,dx*sz-dz*sx);
                double side=dx*sx+dz*sz;
                double scale=1/Math.sqrt(1+(back*back+side*side+dy*dy)/6.25);
                double f=i/(double)STEPS;
                double drift=.34+1.02*f+back*scale;
                double wind=side*scale+(.14+.21*f)*Math.sin(4.7*f-t*.105)*f;
                x[i]=ox+sz*drift+sx*wind;
                z[i]=oz-sx*drift+sz*wind;
                y[i]=oy+dy*scale-.48*f+.086*f*Math.sin(6*f-t*.14);
            }
        }

        void ribbons() {
            for (int layer=0;layer<2;layer++) {
                for (int i=0;i<STEPS;i++) {
                    point(i,layer,-1); point(i,layer,1);
                    point(i+1,layer,1); point(i+1,layer,-1);
                }
            }
        }

        private void point(int i,int layer,int edge) {
            double f=i/(double)STEPS, bell=Math.sin(Math.PI*f);
            double wave=Math.sin(7.2*f-time*.14+layer*2.35);
            double width=(.58+.42*bell)*(1-.65*f);
            double across=width*(edge*(layer==0?.36:.17)+wave*.15);
            double up=width*(edge*(layer==0?.235:-.128)+wave*.082);
            double fade=light*(1-ease((f-.18)/.82))*(.65+.35*bell);
            color(layer==0?0xad68ff:0x6ddcff,fade*(layer==0?.76:.84));
            double u=.09+.82*f+.072*bell*Math.sin(5*f-time*.12);
            T.addVertexWithUV(x[i]+sx*across,y[i]+up,z[i]+sz*across,u,.5+edge*.495);
        }

        void stardust(int amount,double rx,double rz) {
            for (int k=0;k<amount;k++) {
                double f=(time*.022+k*.618034)%1;
                if (f<0) f+=1;
                int i=Math.min(STEPS-1,(int)(f*STEPS));
                double w=f*STEPS-i, a=time*.11+k*2.4;
                double dx=x[i]+(x[i+1]-x[i])*w+.19*sx*Math.cos(a);
                double dy=y[i]+(y[i+1]-y[i])*w+.18*Math.sin(a);
                double dz=z[i]+(z[i+1]-z[i])*w+.19*sz*Math.cos(a);
                double glow=light*Math.sin(Math.PI*f)*(.68+.32*Math.sin(2*a));
                double r=(k%3==0?.048:.028)*glow;
                color(k%2==0?0x9cecff:0xe1b0ff,glow);
                v(dx-r*rx,dy,dz-r*rz); v(dx,dy+r*.22,dz);
                v(dx+r*rx,dy,dz+r*rz); v(dx,dy-r*.22,dz);
                v(dx,dy+r*1.23,dz); v(dx+r*.20*rx,dy,dz+r*.20*rz);
                v(dx,dy-r*1.23,dz); v(dx-r*.20*rx,dy,dz-r*.20*rz);
            }
        }
    }
}
