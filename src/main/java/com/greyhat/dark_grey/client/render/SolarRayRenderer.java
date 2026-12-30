package com.greyhat.dark_grey.client.render;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import static com.greyhat.dark_grey.client.render.AstralFx.*;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class SolarRayRenderer {

    public static final SolarRayRenderer INSTANCE = new SolarRayRenderer();

    public static class ClientCastData {

        public final int entityId;
        public byte phaseId;
        public int currentTicks;
        int closing = -1;
        double visibleLength = 30.5;
        public float[] beamVisualTicks = new float[4];
        public float[] beamLengths = new float[4];
        public boolean isFused;

        public ClientCastData(int entityId, byte phaseId, int currentTicks) {
            this.entityId = entityId;
            this.phaseId = phaseId;
            this.currentTicks = currentTicks;
            for (int i = 0; i < 4; i++) {
                this.beamLengths[i] = 30.5f;
            }
        }
    }

    private final Map<Integer, ClientCastData> activeCasts = new ConcurrentHashMap<>();

    private SolarRayRenderer() {}

    public void updateCast(int entityId, byte phaseId, int currentTicks, boolean isEnd) {
        if (isEnd) {
            ClientCastData past = activeCasts.get(entityId);
            if (past != null && past.closing < 0) past.closing = 0;
        } else {
            ClientCastData data = activeCasts.get(entityId);
            if (data == null || data.closing >= 0) {
                data = new ClientCastData(entityId, phaseId, currentTicks);
                activeCasts.put(entityId, data);
            } else {
                data.phaseId = phaseId;
                data.currentTicks = currentTicks;
            }
            data.isFused = (phaseId == 3);
        }
    }

    public void triggerPulse(int entityId, boolean isFused, float[] lengths) {
        ClientCastData data = activeCasts.get(entityId);
        if (data != null) {
            data.isFused = isFused;
            for (int i = 0; i < 4; i++) {
                data.beamVisualTicks[i] = 6.0f; // Visual beam duration in ticks
                if (lengths != null && i < lengths.length) {
                    data.beamLengths[i] = lengths[i];
                }
            }
        }
    }

    public boolean isPlayerFused(int entityId) {
        ClientCastData data = activeCasts.get(entityId);
        return data != null && data.closing < 0 && data.isFused && data.phaseId == 3;
    }

    public void clearAll() {
        activeCasts.clear();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.isGamePaused()) return;

        Iterator<Map.Entry<Integer, ClientCastData>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ClientCastData> entry = it.next();
            ClientCastData data = entry.getValue();
            if (data.closing >= 0) data.closing++;
            else data.currentTicks++;

            for (int i = 0; i < 4; i++) {
                if (data.beamVisualTicks[i] > 0) {
                    data.beamVisualTicks[i] -= 1.0f;
                }
            }

            Entity entity = mc.theWorld.getEntityByID(data.entityId);
            if (entity == null || entity.isDead || data.closing >= 6 || data.currentTicks > 430) {
                it.remove();
                continue;
            }
            // Preview between pulses locally, so a turn into a nearby wall shortens the beam immediately.
            if (data.phaseId > 0 && data.closing < 0 && entity instanceof EntityLivingBase) {
                EntityLivingBase caster = (EntityLivingBase) entity;
                Vec3 dir = caster.getLook(1);
                Vec3 eye = Vec3.createVectorHelper(caster.posX, caster.posY + caster.getEyeHeight(), caster.posZ);
                Vec3 end = eye.addVector(dir.xCoord*32, dir.yCoord*32, dir.zCoord*32);
                MovingObjectPosition hit = caster.worldObj.func_147447_a(
                    Vec3.createVectorHelper(eye.xCoord,eye.yCoord,eye.zCoord),end,false,true,false);
                data.visibleLength = hit == null || hit.hitVec == null ? 30.5 : Math.max(0, eye.distanceTo(hit.hitVec)-1.5);
            }
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null || activeCasts.isEmpty()) return;
        float pt = event.partialTicks;
        for (ClientCastData cast : activeCasts.values()) {
            Entity e = mc.theWorld.getEntityByID(cast.entityId);
            if (!(e instanceof EntityLivingBase)) continue;
            EntityLivingBase who = (EntityLivingBase)e;
            double x = e.lastTickPosX+(e.posX-e.lastTickPosX)*pt-RenderManager.renderPosX;
            double y = e.lastTickPosY+(e.posY-e.lastTickPosY)*pt+who.getEyeHeight()-RenderManager.renderPosY;
            double z = e.lastTickPosZ+(e.posZ-e.lastTickPosZ)*pt-RenderManager.renderPosZ;
            boolean near = x*x+y*y+z*z < 32*32;
            float yaw = e.prevRotationYaw+MathHelper.wrapAngleTo180_float(e.rotationYaw-e.prevRotationYaw)*pt;
            float pitch = e.prevRotationPitch+(e.rotationPitch-e.prevRotationPitch)*pt;
            if (x*x+y*y+z*z>96*96) continue;
            pushSmooth(x,y,z);
            try {
                GL11.glRotatef(-yaw,0,1,0);
                GL11.glRotatef(pitch,1,0,0);
                GL11.glTranslated(0,0,1.5);
                boolean own=mc.gameSettings.thirdPersonView == 0 && who == mc.thePlayer;
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
                begin();
                layers(cast,pt,near,own,true);
                T.draw();
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
                begin();
                layers(cast,pt,near,own,false);
                T.draw();
            } finally {
                pop();
            }
        }
    }

    private static void layers(ClientCastData data, double pt, boolean near, boolean firstPerson, boolean base) {
        double t = data.currentTicks + (data.closing < 0 ? pt : 0);
        double fade = data.closing < 0 ? 1 : 1-ease((data.closing+pt)/6);
        double aggregate = data.phaseId == 3 ? 1 : data.phaseId < 2 ? 0 : ease((t-100)/100);
        double fuse = data.phaseId == 3 ? 1 : ease((aggregate-.78)/.22);
        double flash = ease((data.beamVisualTicks[0]-pt)/6);
        double power = data.phaseId == 0 ? 0 : fade*ease((t-40)/4);
        double alpha = fade * (firstPerson ? .72 : 1);
        if (fuse < 1) {
            for (int i=0;i<4;i++) {
                double open = data.phaseId == 0 ? ease((t-Math.abs(i-1.5)*4)/31) : 1;
                if (open <= 0) continue;
                double x = (1.5-i)*1.15*(1-aggregate);
                double radius = .504*open*(1-.30*aggregate+.033*Math.sin(t*.24+i));
                double a = alpha*open*(1-fuse);
                dial(x,radius,(i%2==0?1:-1)*t*.036,a,near,false,base);
                if (!base && power > 0) ray(x,length(data,i,pt),.142,t+i*5,power*(1-fuse),flash,near,firstPerson);
            }
        }
        if (fuse > 0) {
            dial(0,(firstPerson ? .80 : 1.26)*(.4+.6*fuse+.04*flash),t*.018,alpha*fuse,near,true,base);
            if (!base) ray(0,length(data,0,pt),.19+.61*fuse,t,power*fuse,flash,near,firstPerson);
        }
    }

    private static double length(ClientCastData data,int i,double pt) {
        // A zero-length pulse is valid when the wall is closer than the casting plane.
        double a = ease((data.beamVisualTicks[i]-pt-2)/3);
        return Math.min(data.visibleLength, data.visibleLength*(1-a)+Math.max(0,data.beamLengths[i])*a);
    }

    // Two passes: a narrow, translucent bronze engraving followed by luminous inlays.
    private static void dial(double x,double r,double turn,double a,boolean near,boolean fused,boolean base) {
        if (a<.004 || r<.002) return;
        int n=near?72:36, petals=fused?12:8;
        if(base) {
            ring(x,0,0,r*.73,r*.99,n,0x3d1611,.32*a,.76*a);
            ring(x,0,0,r*.32,r*.52,n,0x762508,.50*a,0);
            for(int i=0;i<petals;i++) {
                double p=turn+i*TAU/petals;
                kite(x+Math.cos(p)*r*.94,Math.sin(p)*r*.94,0,p,.28*r,.097*r,0x682109,a*.66);
            }
            return;
        }
        ring(x,0,0,.56*r,1.05*r,n,0xfa4109,0,.23*a);
        ring(x,0,0,.98*r,1.43*r,n,0xff580a,.34*a,0);
        ring(x,0,.024*r,.952*r,.974*r,n,0xffd380,.87*a,.44*a);
        ring(x,0,.024*r,.754*r,.773*r,n,0xff9c37,.48*a,.72*a);
        ring(x,0,.04*r,.375*r,.56*r,n,0xff460a,.54*a,0);
        ring(x,0,.04*r,.342*r,.38*r,n,0xffdc94,a,.25*a);
        for(int i=0;i<petals;i++) {
            double p=turn+i*TAU/petals,c=Math.cos(p),s=Math.sin(p);
            double shine=.67+.32*Math.sin(3*p+turn*2);
            double len=r*((i%2==0?.36:.21)+.044*Math.sin(turn*7+i*11));
            double u=x+c*r*.96,v=s*r*.96;
            // Tapered rays with a shaded side and hairline-bright edge.
            color(0xff6516,.78*a);
            v(u-c*.21*r,v-s*.21*r,0); v(u+s*.074*r,v-c*.074*r,.045*r);
            color(0xffc86e,.08*a);
            v(u+c*len+s*.075*r,v+s*len-c*.075*r,.12*r);
            color(0xff9123,shine*a); v(u-s*.074*r,v+c*.074*r,.045*r);
            RelicFx.line(u-c*.14*r,v-s*.14*r,.015*r,u+c*len+s*.075*r,v+s*len-c*.075*r,
                .12*r,.013*r,0xfff4bd,a,.13*a);
            star(u,v,.06*r,r*.082*(1+shine*.36),p,0xffedb4,a);
            double b=i*TAU/petals-turn*.58;
            double ax=x+Math.cos(b)*r*.72,ay=Math.sin(b)*r*.72;
            for(int sign=-1;sign<=1;sign+=2) {
                double q=b+sign*TAU/(petals*2);
                double bx=x+Math.cos(q)*r*.456,by=Math.sin(q)*r*.456;
                RelicFx.line(ax,ay,.04*r,bx,by,.082*r,.0095*r,0xffd786,.9*a,.41*a);
            }
            kite(ax,ay,.07*r,b,.077*r,.028*r,0xffbd5d,a);
            if(!near) continue;
            for(int j=1;j<6;j++) {
                double k=p+j*TAU/(petals*6);
                double d=j==3?.083:.034;
                kite(x+.86*r*Math.cos(k),.86*r*Math.sin(k),.035*r,k,d*r,.010*r,0xffda87,shine*a);
            }
            // Counter-rotating filigree in the inner annulus.
            double lastX=ax,lastY=ay;
            for(int j=1;j<=6;j++) {
                double f=j/6.,q=b+TAU*f/petals,rr=r*(.72-.13*Math.sin(Math.PI*f));
                double xx=x+Math.cos(q)*rr,yy=Math.sin(q)*rr;
                RelicFx.line(lastX,lastY,.046*r,xx,yy,.046*r,.0065*r,0xff7814,a*.83,a*.79);
                lastX=xx; lastY=yy;
            }
        }
        ring(x,0,0,0,.38*r,24,0xff7517,.41*a,0);
        star(x,0,0,.33*r,-turn,0xffeeb9,.78*a);
    }

    private static void ray(double x,double len,double radius,double t,double alpha,double pulse,
        boolean near,boolean firstPerson) {
        if(len<.01 || alpha<=.002) return;
        double r=radius*(1+.025*Math.sin(t*.43)+.14*pulse);
        double a=alpha*(firstPerson?(x==0?.084:.30):.81);
        // Crossed sheets with transverse falloff avoid solid concentric tube silhouettes.
        int planes=near?3:2;
        for(int i=0;i<planes;i++) {
            double p=Math.PI*i/planes+.13;
            sheet(x,len,p,1.36*r,0xff3c05,a*.125);
            sheet(x,len,p,.62*r,0xff9d19,a*.31);
            sheet(x,len,p,.235*r,0xffffc9,a*.96);
        }
        int lanes=near?(radius>.35?11:6):3;
        int segments=Math.max(3,Math.min(near?25:10,(int)Math.ceil(len*1.2)));
        for(int i=0;i<lanes;i++) {
            double b=i*TAU/lanes+t*.071, px=0,py=0,pz=0,w=0,light=0;
            double c=Math.cos(b),s=Math.sin(b);
            for(int j=0;j<=segments;j++) {
                double f=(double)j/segments,z=len*f;
                double flow=z*1.7-t*.64+i*13.2, wave=Math.sin(flow);
                double d=r*(.56+.19*wave+.12*Math.sin(z*.87+t*.25+i));
                double side=.26*r*Math.cos(.93*z-t*.22+i);
                double u=x+c*d-s*side,v=s*d+c*side;
                double ww=r*(.044+.028*wave),k=a*(.45+.37*Math.cos(flow*.71)+.13*pulse);
                if(j>0) {
                    int rgb=i%3==0?0xff6515:0xffdb76;
                    color(rgb,light); v(px-s*w,py+c*w,pz); v(px+s*w,py-c*w,pz);
                    color(rgb,k); v(u+s*ww,v-c*ww,z); v(u-s*ww,v+c*ww,z);
                }
                px=u;py=v;pz=z;w=ww;light=k;
            }
        }
        double hit=Math.max(.001,len-.044);
        boolean surface=len<30.49;
        double edge=firstPerson && x==0?.14:1;
        double strength=alpha*edge*(surface?1:.27);
        ring(x,0,hit,0,2.45*r,28,0xff500a,strength*.61,0);
        star(x,0,hit,r*(1.3+pulse),t*.05,0xffed9c,strength);
        if(!near || !surface) return;
        for(int i=0;i<16;i++) {
            double f=(t*.087+i*.273)%1,b=i*2.4+.1*Math.sin(i*8.1);
            double d=r*(.33+f*(1.65+Math.sin(i)));
            double u=x+d*Math.cos(b),v=d*Math.sin(b)-f*f*.33,z=Math.max(0,hit-f*.68);
            kite(u,v,z,b,.038+r*.23*(1-f),.015+r*.023,0xffc34c,strength*(1-f));
        }
    }

    private static void sheet(double x,double len,double p,double w,int rgb,double strength) {
        double u=Math.cos(p)*w,v=Math.sin(p)*w;
        for(int side=-1;side<=1;side+=2) {
            color(rgb,strength);
            v(x,0,0); v(x,0,len);
            color(rgb,0);
            v(x+u*side,v*side,len); v(x+u*side,v*side,0);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world != null && event.world.isRemote) {
            clearAll();
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        clearAll();
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        clearAll();
    }
}
