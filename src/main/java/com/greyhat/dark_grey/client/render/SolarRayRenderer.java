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
            push(x,y,z);
            try {
                GL11.glRotatef(-yaw,0,1,0);
                GL11.glRotatef(pitch,1,0,0);
                GL11.glTranslated(0,0,1.5);
                begin();
                arrays(cast,pt,near,mc.gameSettings.thirdPersonView == 0 && who == mc.thePlayer);
                T.draw();
            } finally {
                pop();
            }
        }
    }

    private static void arrays(ClientCastData data, double pt, boolean near, boolean firstPerson) {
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
                dial(x,radius,(i%2==0?1:-1)*t*.036,a,near,false);
                if (power > 0) ray(x,length(data,i,pt),.142,t+i*5,power*(1-fuse),flash,near,firstPerson);
            }
        }
        if (fuse > 0) {
            dial(0,(firstPerson ? .80 : 1.26)*(.4+.6*fuse+.04*flash),t*.018,alpha*fuse,near,true);
            ray(0,length(data,0,pt),.19+.61*fuse,t,power*fuse,flash,near,firstPerson);
        }
    }

    private static double length(ClientCastData data,int i,double pt) {
        // A zero-length pulse is valid when the wall is closer than the casting plane.
        double a = ease((data.beamVisualTicks[i]-pt-2)/3);
        return Math.min(data.visibleLength, data.visibleLength*(1-a)+Math.max(0,data.beamLengths[i])*a);
    }

    private static void dial(double x,double r,double turn,double a,boolean near,boolean fused) {
        int n = near ? 64 : 32;
        ring(x,0,0,r*.74,r*1.14,n,0xff600b,0,a*.085);
        ring(x,0,0,r*.98,r*1.17,n,0xff6411,.25*a,0);
        ring(x,0,0,r*.971,r,n,0xffbb3d,.95*a,.5*a);
        ring(x,0,0,r*.862,r*.875,n,0xfff5ac,.8*a,.66*a);
        ring(x,0,0,r*.56,r*.583,n,0xff7824,.45*a,.86*a);
        ring(x,0,0,r*.3,r*.45,n,0xffaf1c,.28*a,0);
        for (int k=0;k<12;k++) {
            double p = turn+k*TAU/12, c=Math.cos(p), s=Math.sin(p);
            double d = k%3==0 ? .221 : .11;
            kite(x+c*r,s*r,0,p,d*r,.044*r,0xffdf7a,a);
            if (near) {
                double b = p+TAU/24;
                kite(x+Math.cos(b)*r*.93,Math.sin(b)*r*.93,0,b,.04*r,.013*r,0xffb636,a);
                double q = k*TAU/12-turn*1.56;
                kite(x+Math.cos(q)*r*.65,Math.sin(q)*r*.65,0,q,.15*r,.035*r,0xff9524,.80*a);
            }
        }
        int points = fused ? 8 : 6;
        for (int k=0;k<points;k++) {
            double p = k*TAU/points-turn*.52;
            double b = p+TAU*(fused ? 3 : 2)/points;
            double dx=.008*r*(Math.sin(p)-Math.sin(b)),dy=.008*r*(Math.cos(b)-Math.cos(p));
            double x1=x+.80*r*Math.cos(p),y1=.80*r*Math.sin(p);
            double x2=x+.80*r*Math.cos(b),y2=.80*r*Math.sin(b);
            color(0xffc54c,.68*a);
            v(x1+dx,y1+dy,0);v(x2+dx,y2+dy,0);v(x2-dx,y2-dy,0);v(x1-dx,y1-dy,0);
            star(x1,y1,0,.093*r,p,0xfff8c4,a);
        }
        ring(x,0,0,0,r*.38,24,0xff9a12,.54*a,0);
        star(x,0,0,r*.39,-turn,0xfff8ba,a);
    }

    private static void ray(double x,double len,double radius,double t,double alpha,double pulse,
        boolean near,boolean firstPerson) {
        if (len < .01 || alpha <= .002) return;
        double r = radius*(1+.04*Math.sin(t*.43)+.13*pulse);
        int sides = near ? 16 : 8;
        // Keep the sightline readable when the local caster looks straight down the beam.
        double a = alpha*(firstPerson ? (x==0 ? .115 : .40) : .87);
        tube(x,0,len,r*1.16,r*1.07,sides,0xff440a,a*.13,a*.04);
        tube(x,0,len,r*.76,r*.81,sides,0xff8e0d,a*.22,a*.13);
        tube(x,0,len,r*.38,r*.34,sides,0xffda49,a*.58,a*.39);
        tube(x,0,len,r*.155,r*.125,sides,0xfffce2,a,a*.95);
        if (near) {
            for(int i=0;i<3;i++) {
                double angle = t*.12+i*TAU/3;
                double c = Math.cos(angle), s = Math.sin(angle);
                double k = .72*r;
                double z = ((t*.045+i*.333)%1)*len;
                double end = Math.min(len,z+2.6);
                color(0xffe49d,alpha*(firstPerson?.24:.8));
                v(x+k*c,k*s,z);v(x+k*c-.061*r*s,k*s+.061*r*c,z);
                v(x+.8*k*c-.024*r*s,.8*k*s+.024*r*c,end);v(x+.8*k*c,.8*k*s,end);
                ring(x,0,z,.92*r,1.1*r,20,0xffb426,a*.56,0);
            }
        }
        double hit = Math.max(.001,len-.042);
        ring(x,0,hit,0,2.2*r,20,0xff7512,alpha*.58,0);
        star(x,0,hit,r*(1.3+pulse),t*.05,0xffe98b,alpha);
        if (near && len < 30.49) {
            for (int i=0;i<12;i++) {
                double u = (t*.087+i*.271)%1;
                double b = i*2.4, d = r*(.42+u*2.6);
                kite(x+d*Math.cos(b),d*Math.sin(b),Math.max(0,hit-u*.66),b,
                    .055+r*.14,.019+r*.018,0xffc646,alpha*(1-u));
            }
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
