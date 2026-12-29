package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.component.ComponentTrueLawOfCycles;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.greyhat.dark_grey.combat.CycleRain;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.network.WeaponBurstMessage;
import net.minecraft.client.renderer.entity.RenderManager;

/** 圆环之理。坐标以纹章顶端为原点，每条枝干都随相邻星环逐段展开。 */
public final class CycleConstellation {
    public static final CycleConstellation INSTANCE = new CycleConstellation();
    private static final double TAU = Math.PI * 2;
    private static final int ROSE = 0xff907f, PEARL = 0xffe1cb, LILAC = 0xbf94ff;
    // x, y, radius, reveal time in hundredths of the charge duration
    private static final int[][] NODES = {
        {218,186,7,0},{218,96,37,12},{214,30,23,42},{159,66,17,50},{286,60,15,52},
        {126,126,32,38},{124,220,34,43},{182,201,20,19},{161,284,25,62},{244,152,11,26},
        {326,118,38,39},{316,214,37,41},{256,212,16,20},{370,169,18,65},{268,268,14,58},{218,300,13,64}
    };
    private static final int[][] BRANCHES = {
        {0,218,186,218,132},{0,218,186,218,287},{50,185,285,205,296},{50,231,295,256,277},{12,218,185,196,165,153,165,139,154},
        {13,218,185,237,158},{16,218,185,275,141,296,141},{10,213,189,199,196},
        {10,222,191,243,205},{22,218,263,186,235,155,235},{34,218,279,246,279,256,273},
        {22,218,253,275,253,294,238},{23,218,108,184,75,172,75},{27,218,60,216,52},
        {38,161,54,198,39},{29,218,63,242,39,272,51},{34,223,64,245,56,270,56},
        {41,326,80,305,57,299,57},{42,353,145,361,155},{48,351,200,369,188},
        {21,247,141,231,128},{40,141,250,153,263},{37,146,100,157,83},
        {17,182,181,182,165},{32,218,269,199,269,185,280},{42,270,218,279,218}
    };
    private static final double[] RINGS = {1,.904,.731,.644,.406,.312,.115};

    private static int chargeDuration(EntityPlayer player) {
        if (!player.isUsingItem() || player.onGround || !player.isEntityAlive()) return 0;
        ItemStack use = player.getItemInUse();
        if (use == null || !(use.getItem() instanceof IRPGItemContainer)) return 0;
        for (IRPGComponent c : ((IRPGItemContainer)use.getItem()).getAllComponents()) {
            if (c instanceof ComponentTrueLawOfCycles)
                return ((ComponentTrueLawOfCycles)c).requiredChargeTicks();
        }
        return 0;
    }

    private static float elapsed(EntityPlayer p,float partial) {
        return Math.max(0,p.getItemInUse().getMaxItemUseDuration()-p.getItemInUseCount()+partial);
    }

    private static double progress(EntityPlayer p,float partial) {
        int duration=chargeDuration(p);
        return duration>0 ? Math.min(1,elapsed(p,partial)/duration) : 0;
    }

    private static String clock(int tenths) {
        return tenths/10+"."+tenths%10;
    }

    static String chargeLabel(int duration,float ticks) {
        int tenths=(int)(Math.min(duration,Math.max(0,ticks))/2);
        String action=duration-ticks<=40 ? "§6即将随机降雨" : "§7松开射箭";
        return "圆环之理  §f"+clock(tenths)+" / "+clock(duration/2)+" 秒  "+action;
    }

    @SubscribeEvent
    public void chargeHud(RenderGameOverlayEvent.Post event) {
        if (event.type!=RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc=Minecraft.getMinecraft();
        EntityPlayer p=mc.thePlayer;
        if (p==null || mc.theWorld==null || mc.gameSettings.hideGUI || !p.isUsingItem()
            || p.getItemInUse()!=p.getCurrentEquippedItem() || CycleRain.busy(p)) return;
        int duration=chargeDuration(p);
        if (duration<=0) return;
        float ticks=Math.min(duration,elapsed(p,event.partialTicks));
        String label=chargeLabel(duration,ticks);
        int x=event.resolution.getScaledWidth()/2, y=event.resolution.getScaledHeight()-70;
        int width=mc.fontRenderer.getStringWidth(label);
        int half=Math.max(83,(width+1)/2);
        int fill=Math.round(2*half*ticks/duration);
        int tint=duration-ticks<=40 ? 0xffffcf79 : 0xffffabc7;
        Gui.drawRect(x-half-5,y-4,x+half+5,y+15,0xa61a102a);
        Gui.drawRect(x-half,y+10,x+half,y+12,0xb659385c);
        if (fill>0) Gui.drawRect(x-half,y+10,x-half+fill,y+12,tint);
        mc.fontRenderer.drawStringWithShadow(label,x-width/2,y,tint);
    }
    // Weak keys keep the afterglow local to this world, even on disconnect or dimension change.
    private final java.util.Map<EntityPlayer, Afterglow> casts = new java.util.WeakHashMap<>();

    public void sync(WeaponBurstMessage msg) {
        Minecraft mc=Minecraft.getMinecraft();
        if (mc.theWorld==null || mc.thePlayer==null || mc.thePlayer.getEntityId()==msg.caster
            || mc.thePlayer.dimension!=msg.dimension) return;
        Entity source=mc.theWorld.getEntityByID(msg.caster);
        if (!(source instanceof EntityPlayer) || !visibleTo(source,mc.thePlayer)) return;
        EntityPlayer p=(EntityPlayer)source;
        Afterglow cast=casts.get(p);
        if (cast==null) {
            if (msg.data[0]<0) return;
            cast=new Afterglow();
            casts.put(p,cast);
        }
        if (msg.data[0]>=0) {
            if (msg.data[0]==0) cast.born=Double.NaN;
            cast.pin(msg.x,msg.y,msg.z);
        }
        cast.syncTick=p.ticksExisted;
        cast.syncCharge=msg.data[0];
        cast.syncDuration=msg.data[1];
    }

    private static boolean visibleTo(Entity source, Entity viewer) {
        double dx=source.posX-viewer.posX, dy=source.boundingBox.minY-viewer.boundingBox.minY;
        double dz=source.posZ-viewer.posZ;
        return nearby(dx*dx+dy*dy+dz*dz);
    }

    static boolean nearby(double distanceSq) {
        return distanceSq<=35*35;
    }

    static final class Afterglow {
        double born=Double.NaN, syncCharge, syncDuration;
        int syncTick;
        double ax,ay,az;
        boolean anchored;

        void pin(double x,double y,double z) {
            ax=x;
            ay=y;
            az=z;
            anchored=true;
        }
        double last, phase, brightness, start;
        private double previousCharge, tailTime, tailPhase, tailStart;

        void update(double time, double charge) {
            if (charge > 0) {
                if (Double.isNaN(born)) born=time;
                // Use elapsed ticks, independent of frame rate, even when charging again before dark fades.
                if (previousCharge == 0 || charge + .02 < previousCharge) {
                    tailTime = last;
                    tailPhase = phase;
                    tailStart = start;
                }
                double residual = time < tailTime ? 0 : 1-ease((time-tailTime)/18);
                phase = Math.max(charge,tailPhase*residual);
                brightness = Math.max(ease(charge*5),tailStart*residual);
                start = brightness;
                last = time;
            } else {
                brightness = time < last ? 0 : start*(1-ease((time-last)/18));
            }
            previousCharge = charge;
        }
    }
    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity camera = mc.renderViewEntity;
        if (mc.thePlayer == null || mc.theWorld == null || camera == null) return;
        float t = event.partialTicks;
        drawPlayer(mc.thePlayer, camera, t, true);
        int remaining = 8;
        for (Object obj : mc.theWorld.playerEntities) {
            if (!(obj instanceof EntityPlayer) || obj == mc.thePlayer) continue;
            EntityPlayer p = (EntityPlayer) obj;
            if (!p.isUsingItem() && !casts.containsKey(p)) continue;
            if (!visibleTo(p,mc.thePlayer) || p.isInvisibleToPlayer(mc.thePlayer)) {
                casts.remove(p);
                continue;
            }
            drawPlayer(p, camera, t, false);
            if (casts.containsKey(p) && --remaining == 0) break;
        }
        LightRainRenderer.INSTANCE.render(mc,camera,t);
    }

    @SubscribeEvent
    public void unload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.world.isRemote) {
            casts.clear();
            LightRainRenderer.INSTANCE.clear();
        }
    }

    private void drawPlayer(EntityPlayer p, Entity camera, float t, boolean local) {
        double charge = local && CycleRain.busy(p) ? 0 : progress(p,t);
        Afterglow cast = casts.get(p);
        if (!local && cast!=null && cast.syncDuration>0) {
            double elapsed=p.ticksExisted+t-cast.syncTick;
            if (elapsed>=0 && elapsed<=26) {
                charge=cast.syncCharge<0 ? 0 : Math.min(1,(cast.syncCharge+elapsed+.01)/cast.syncDuration);
            }
        }
        if (cast == null) {
            if (charge <= 0) return;
            cast = new Afterglow();
            casts.put(p, cast);
        }
        double time = p.ticksExisted + t;
        // 以起弓时的头顶为原点。之后转身、抬头和移动均不改变法阵位置。
        if (charge>0 && (!cast.anchored ||
            (local && (cast.previousCharge==0 || charge+.02<cast.previousCharge)))) {
            cast.pin(p.posX,p.boundingBox.maxY+CycleRain.SEAL_HEIGHT,p.posZ);
            cast.born=time;
        }
        cast.update(time,charge);
        if (cast.brightness <= 0 || !p.isEntityAlive()) {
            casts.remove(p);
            return;
        }
        double phase = cast.phase;
        double detail = RenderRedSunFireball.density();
        double dx = p.lastTickPosX - camera.lastTickPosX, dy = p.lastTickPosY - camera.lastTickPosY;
        double dz = p.lastTickPosZ - camera.lastTickPosZ;
        double x = dx + (p.posX-camera.posX-dx)*t, z = dz + (p.posZ-camera.posZ-dz)*t;
        double y = dy + (p.posY-camera.posY-dy)*t + p.boundingBox.minY-p.posY;
        double camX = camera.lastTickPosX + (camera.posX-camera.lastTickPosX)*t;
        double camY = camera.lastTickPosY + (camera.posY-camera.lastTickPosY)*t;
        double camZ = camera.lastTickPosZ + (camera.posZ-camera.lastTickPosZ)*t;
        double viewAngle = Math.toRadians(RenderManager.instance.playerViewY);
        GL11.glPushAttrib(ItanisLight.SAVED);
        GL11.glPushMatrix();
        try {
            ItanisLight.setup();
            Tessellator tess = Tessellator.instance;
            if (local) CycleSky.draw(tess,phase,time,detail,cast.brightness);
            double distance = x*x+y*y+z*z;
            double quality = local || distance<225 ? detail : detail*.48;
            skySeal(tess,cast.ax-camX,cast.ay-camY,cast.az-camZ,phase,time,quality,cast.brightness);
            HeavenlyFeathers.draw(tess,x,y,z,viewAngle,time-cast.born,phase,cast.brightness,quality);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static final double SEAL_RADIUS=180;
    // XZ 平面固定朝向。等比缩短投影空间里的距离，以免短视距裁剪 200 格高的天空图案。
    // 保留完整的观察矩阵和透视比例，深度仅通过天空，建筑和地形仍能遮挡。
    static void skySeal(Tessellator tess,double x,double y,double z,
        double phase,double time,double detail,double fade) {
        if (Math.abs(y)<.01 || phase<=0 || fade<=0) return;
        GL11.glPushAttrib(GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_VIEWPORT_BIT);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthRange(1,1);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glScaled(.04,.04,.04);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x,y,z);
            GL11.glRotated(90,1,0,0);
            GL11.glRotated(180,0,0,1);
            double growth=.08+.92*ease(phase);
            GL11.glScaled(growth,growth,1);
            boundary(tess,phase,time,detail,fade);
            GL11.glScaled(.96,.96,1);
            GL11.glTranslated(-239,-160,0);
            draw(tess,phase,time,detail,fade);
        } finally {
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopAttrib();
        }
    }

    private static void boundary(Tessellator t,double phase,double time,double detail,double fade) {
        double f=ease(phase*1.35), glow=fade*(.8+.2*ease((phase-.8)*5));
        int n=detail>.35 ? 256 : 128;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        for (int k=0;k<4;k++) {
            double a=k*TAU/4;
            arc(t,0,0,SEAL_RADIUS-2,2,n/4,a,.25*f,1,LILAC,42*glow);
            arc(t,0,0,SEAL_RADIUS-.55,.55,n/4,a,.25*f,1,PEARL,176*glow);
            arc(t,0,0,SEAL_RADIUS-5,.46,n/4,a,-.25*f,1,ROSE,181*glow);
            if (detail>.15) arc(t,0,0,SEAL_RADIUS-2.9,.65,96,a,.25*f,3,ROSE,120*glow);
        }
        for (int i=0;i<32;i++) {
            double a=TAU*i/32, u=Math.cos(a), v=Math.sin(a);
            double shine=glow*ease(phase*3-(i%8)*.21);
            if (shine<=0) continue;
            double r=SEAL_RADIUS-5, size=i%8==0 ? 4.8 : i%2==0 ? 3 : 1.75;
            spark(t,u*r,v*r,size,shine*(.83+.17*Math.cos(time*.12+i)));
            if (i%4==0) arc(t,u*r,v*r,3.4,.44,20,0,1,1,PEARL,160*shine);
        }
        t.draw();
    }
    private static double ease(double a) {
        a = Math.min(1, Math.max(0,a));
        return a*a*(3-2*a);
    }

    private static void line(Tessellator t, double x, double y, double X, double Y, double width, int c, double a) {
        double dx = X-x, dy = Y-y, d = Math.sqrt(dx*dx+dy*dy);
        if (d < .01) return;
        double u = dy*width/d, v = -dx*width/d;
        t.setColorRGBA_I(c, (int)Math.min(255,a));
        t.addVertex(x-u,y-v,0); t.addVertex(x+u,y+v,0);
        t.addVertex(X+u,Y+v,0); t.addVertex(X-u,Y-v,0);
    }

    private static void arc(Tessellator t, double x, double y, double r, double w, int count, double start,
        double amount, int stride, int c, double alpha) {
        double angle = amount*TAU/count, cos = Math.cos(angle), sin = Math.sin(angle);
        double u = Math.cos(start), v = Math.sin(start);
        t.setColorRGBA_I(c,(int)Math.min(255,alpha));
        for (int i = 0; i < count; i++) {
            double a = u*cos-v*sin, b = u*sin+v*cos;
            if (i%stride == 0) {
                t.addVertex(x+u*(r-w),y+v*(r-w),0);
                t.addVertex(x+u*(r+w),y+v*(r+w),0);
                t.addVertex(x+a*(r+w),y+b*(r+w),0);
                t.addVertex(x+a*(r-w),y+b*(r-w),0);
            }
            u = a; v = b;
        }
    }

    private static void spark(Tessellator t, double x, double y, double size, double alpha) {
        for (int k = 0; k < 2; ++k) {
            double w = k == 0 ? size : .53, h = k == 0 ? .53 : size;
            t.setColorRGBA_I(PEARL,(int)(210*alpha));
            t.addVertex(x-w,y,0); t.addVertex(x,y-h,0); t.addVertex(x+w,y,0); t.addVertex(x,y+h,0);
        }
    }

    static void draw(Tessellator t, double phase, double time, double detail, double fade) {
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glPushMatrix();
        try {
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        for (int[] path : BRANCHES) {
            double f = ease((phase-path[0]*.01)*3.3);
            if (f <= 0) continue;
            for (int i = 1; i < path.length-2; i += 2) {
                double start = (path.length-3)*.5*f-(i-1)*.5;
                if (start <= 0) break;
                double x=path[i], y=path[i+1], X=x+(path[i+2]-x)*Math.min(1,start);
                double Y=y+(path[i+3]-y)*Math.min(1,start);
                line(t,x,y,X,Y,2,ROSE,34*f*fade);
                line(t,x,y,X,Y,.55,PEARL,168*f*fade);
                if (start < 1) spark(t,X,Y,4,f*fade*Math.sin(start*Math.PI));
            }
        }
        for (int i = 0; i < NODES.length; i++) {
            int[] node = NODES[i];
            double f = ease((phase-node[3]*.01)/.35);
            if (f <= .005) continue;
            double x=node[0], y=node[1], r=node[2]*(.12+.88*f);
            double spin = (i%2 == 0 ? -.011 : .011)*time+i;
            int n = detail > .35 ? (node[2] > 24 ? 64 : 36) : 24;
            double pulse = .91+.09*Math.sin(time*.135+i);
            double glow = f*pulse*fade;
            arc(t,x,y,r,3.8,n,spin,f,1,LILAC,25*glow);
            arc(t,x,y,r,1.84,n,spin,f,1,ROSE,51*glow);
            for (int ring = 0; ring < RINGS.length; ring++) {
                if (node[2] < 21 && (ring == 3 || ring == 5)) continue;
                double value = ring%2 == 0 ? 197 : 126;
                arc(t,x,y,r*RINGS[ring],ring == 0 ? .74 : .47,n,spin,f,1,
                    ring%2 == 0 ? PEARL : ROSE, value*glow);
            }
            if (detail > .15 && node[2] > 16) {
                arc(t,x,y,r*.825,.43,96,-spin,f,3,PEARL,132*glow);
                arc(t,x,y,r*.525,.72,48,spin*2,f,4,ROSE,96*glow);
                double sx=x+r*Math.cos(spin), sy=y+r*Math.sin(spin);
                spark(t,sx,sy,3.9,glow);
            }
            spark(t,x,y,(i == 1 ? 9 : 3)*f,glow);
            if (phase > .89) {
                double wave = (phase-.89)/.11;
                arc(t,x,y,r*(.74+.38*wave),1.35,n,0,1,1,PEARL,Math.sin(wave*Math.PI)*117*fade);
            }
        }
        t.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }
}
