package com.greyhat.dark_grey.item.meteor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.MathHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.component.ComponentMeteor;
import com.greyhat.dark_grey.item.ItemRPGWeapon;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class MeteorTrajectoryRenderer {

    private static final double TAU = Math.PI * 2;
    private static final Tessellator T = Tessellator.instance;
    private static World impactWorld;
    private static com.greyhat.dark_grey.client.render.MeteorDebris debris;
    private static long started;
    private static double px, py, pz, radius;
    private static int seed;
    private static boolean confirmed, paired;
    private MeteorTrajectoryPredictor.PredictionResult cached;
    private int predictedAt;
    private Vec3 velocity;
    private double fromX, fromY, fromZ;

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (!event.world.isRemote) return;
        if (impactWorld == event.world) { impactWorld = null; debris = null; }
        cached = null;
    }

    @SubscribeEvent
    public void landed(MeteorFlightTracker.LandingFx event) {
        EntityPlayer p = event.player;
        if (p == null || !p.worldObj.isRemote || p != Minecraft.getMinecraft().thePlayer) return;
        showLanding(p.worldObj,p.posX,p.boundingBox.minY,p.posZ,event.radius,false);
    }

    // Draw whichever arrives first. Suppress the matching prediction or confirmation only once.
    public static void showLanding(World world,double x,double y,double z,double range,boolean authoritative) {
        EntityPlayer viewer=Minecraft.getMinecraft().thePlayer;
        if(viewer==null || viewer.worldObj!=world || !world.isRemote) return;
        long now=viewer.ticksExisted;
        double dx=x-px,dy=y-py,dz=z-pz;
        if(impactWorld==world && !paired && confirmed!=authoritative && now>=started &&
           now-started<=10 && dx*dx+dy*dy+dz*dz<=9) {
            paired=true;
            return;
        }
        impactWorld=world;
        confirmed=authoritative;
        paired=false;
        started=now;
        seed=(int)(now%1009);
        px=x; py=y; pz=z; radius=range;
        debris=new com.greyhat.dark_grey.client.render.MeteorDebris(impactWorld,px,py,pz,radius);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (impactWorld != mc.theWorld) impactWorld = null;
        if (player == null || mc.theWorld == null) return;
        if (impactWorld != null) {
            double ticks = player.ticksExisted - started + event.partialTicks;
            if (ticks < 0 || ticks >= 26) impactWorld = null;
            else {
                debris.draw(px-RenderManager.renderPosX,py-RenderManager.renderPosY,pz-RenderManager.renderPosZ,ticks);
                setup();
                try {
                    GL11.glTranslated(px-RenderManager.renderPosX, py-RenderManager.renderPosY, pz-RenderManager.renderPosZ);
                    sparks(ticks, mc.gameSettings.particleSetting);
                    T.draw();
                } finally {
                    restore();
                }
            }
        }

        ItemStack stack = player.getCurrentEquippedItem();
        if (stack == null || !(stack.getItem() instanceof ItemRPGWeapon)) return;

        ItemRPGWeapon weapon = (ItemRPGWeapon) stack.getItem();
        ComponentMeteor meteorComponent = null;
        for (IRPGComponent comp : weapon.getAllComponents()) {
            if (comp instanceof ComponentMeteor) {
                meteorComponent = (ComponentMeteor) comp;
                break;
            }
        }

        if (meteorComponent == null || !meteorComponent.config.trajectoryPreview) return;
        if (!player.isUsingItem() || player.getItemInUse() != stack) return;

        int inUseCount = player.getItemInUseCount();
        int maxDuration = stack.getMaxItemUseDuration();
        int heldTicks = maxDuration - inUseCount;

        if (heldTicks < meteorComponent.config.tapThresholdTicks) return;

        float yaw = player.prevRotationYaw + MathHelper.wrapAngleTo180_float(player.rotationYaw - player.prevRotationYaw) * event.partialTicks;
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * event.partialTicks;

        Vec3 initialVelocity = MeteorLaunchMath.computeInitialVelocity(
            yaw,
            pitch,
            heldTicks,
            meteorComponent.config.tapThresholdTicks,
            meteorComponent.config.maxChargeTicks,
            meteorComponent.config.launchMinSpeed,
            meteorComponent.config.launchMaxSpeed,
            meteorComponent.config.minLaunchElevationDeg,
            meteorComponent.config.maxLaunchElevationDeg);

        // 同一游戏刻内没有转向或移动时复用碰撞预测，弧线和光点仍逐帧插值。
        if (cached == null || predictedAt != player.ticksExisted || fromX != player.posX
            || fromY != player.boundingBox.minY || fromZ != player.posZ
            || velocity.squareDistanceTo(initialVelocity) > 1.e-10) {
            predictedAt = player.ticksExisted;
            velocity = initialVelocity;
            fromX = player.posX;
            fromY = player.boundingBox.minY;
            fromZ = player.posZ;
            cached = MeteorTrajectoryPredictor.predict(player, velocity, meteorComponent.config.trajectoryPreviewMaxTicks);
        }
        int threshold = meteorComponent.config.tapThresholdTicks;
        double age = heldTicks - threshold + event.partialTicks;
        double power = Math.min(1, age / Math.max(1, meteorComponent.config.maxChargeTicks - threshold));
        renderPrediction(cached, player, event.partialTicks, age, power, meteorComponent.config.landingRadius);
    }

    private static void setup() {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT
            | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glDepthMask(false);
        T.startDrawingQuads();
        T.setBrightness(0xf000f0);
    }

    private static void restore() {
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void color(int rgb, double a) {
        T.setColorRGBA_I(rgb,(int)(255*Math.max(0, Math.min(1,a))));
    }

    private static void renderPrediction(MeteorTrajectoryPredictor.PredictionResult result, EntityPlayer player,
        float pt, double age, double power, double landingRadius) {
        int n = result.path.size();
        if (n < 2) return;
        double x = player.lastTickPosX+(player.posX-player.lastTickPosX)*pt;
        double y = player.boundingBox.minY+(player.lastTickPosY-player.posY)*(1-pt)+player.height*.61;
        double z = player.lastTickPosZ+(player.posZ-player.lastTickPosZ)*pt;
        double fade = Math.min(1,age/3);
        double right = Math.toRadians(RenderManager.instance.playerViewY);
        double rx = Math.cos(right), rz = Math.sin(right);
        setup();
        try {
            GL11.glTranslated(x-RenderManager.renderPosX, y-RenderManager.renderPosY, z-RenderManager.renderPosZ);
            // 第一段始终从插值后的胸前出发。按弧长布置流光，绝不挪动起点或终点。
            double ax=0, ay=0, az=0, distance=0;
            for (int i=1; i<n; i++) {
                Vec3 p=result.path.get(i);
                double bx=p.xCoord-x, by=p.yCoord-y, bz=p.zCoord-z;
                double dx=bx-ax, dy=by-ay, dz=bz-az;
                double len=Math.sqrt(dx*dx+dy*dy+dz*dz);
                if (len < .0001) continue;
                double t=0;
                int steps=Math.max(1,(int)Math.ceil(len/.42));
                for (int j=1; j<=steps; j++) {
                    double u=j/(double)steps;
                    double start=distance+len*t, end=distance+len*u;
                    stroke(ax+t*dx, ay+t*dy, az+t*dz, ax+u*dx, ay+u*dy, az+u*dz,
                        start,end,age,fade,power,rx,rz);
                    t=u;
                }
                distance+=len;
                ax=bx; ay=by; az=bz;
            }
            Vec3 hit=result.landingPoint;
            if (hit!=null) {
                target(hit.xCoord-x,hit.yCoord-y+.048,hit.zCoord-z,landingRadius,age,power,fade);
            }
            T.draw();
        } finally {
            restore();
        }
    }

    private static double pulse(double distance, double age) {
        double q = .5+.5*Math.cos(distance*1.23-age*.43);
        return q*q*q*q;
    }

    private static void stroke(double x,double y,double z,double bx,double by,double bz,
        double start,double end,double age,double alpha,double power,double rx,double rz) {
        // 随距离略微加粗，远端仍有可读宽度。内芯固定，外层的亮节才流动。
        double w=.023+.009*power+Math.min(.064,start*.001);
        double light=alpha*(.26+.74*Math.min(1,start/1.7));
        double u=pulse(start,age), v=pulse(end,age);
        for (int strip=-1;strip<=1;strip++) {
            double a=strip==0 ? -1 : strip, b=strip==0 ? 1 : strip*4.2;
            double ax=rx*w*a, az=rz*w*a, cx=rx*w*b, cz=rz*w*b;
            int edge=strip==0 ? 0xffb549 : 0xff4b10;
            color(edge,light*(strip==0 ? .78+.2*u : .24+.43*u));
            T.addVertex(x+ax,y,z+az);
            color(edge,light*(strip==0 ? .78+.2*v : .24+.43*v));
            T.addVertex(bx+ax,by,bz+az);
            color(0xffeda5,strip==0 ? light*(.47+.5*v) : 0);
            T.addVertex(bx+cx,by,bz+cz);
            color(0xffeda5,strip==0 ? light*(.47+.5*u) : 0);
            T.addVertex(x+cx,y,z+cz);
        }
    }

    private static void target(double x,double y,double z,double r,double age,double power,double fade) {
        for (int i=0;i<96;i++) {
            double a=i*TAU/96, b=(i+1)*TAU/96;
            double glow=.64+.20*power+.13*Math.sin(a*4-age*.17);
            arc(x,y,z,a,b,r-.32,r,0xff4610,0,fade*.42*glow);
            arc(x,y,z,a,b,r-.065,r,0xffbb42,fade*glow,fade*.74);
            if (i%24<17) {
                arc(x,y,z,a+age*.022,b+age*.022,.79*r,.81*r,0xff7122,fade*.25,fade*.60);
            }
            arc(x,y,z,a,b,.32,.45,0xffce66,fade,0);
        }
        for (int i=0;i<8;i++) {
            double a=i*TAU/8;
            double length=i%2==0 ? 1.32 : .76;
            color(0xffe383,fade);
            T.addVertex(x+.24*Math.cos(a),y,z+.24*Math.sin(a));
            T.addVertex(x+.53*Math.cos(a+.20),y,z+.53*Math.sin(a+.20));
            color(0xff771b,.56*fade);
            T.addVertex(x+length*Math.cos(a),y,z+length*Math.sin(a));
            T.addVertex(x+.53*Math.cos(a-.20),y,z+.53*Math.sin(a-.20));
            // 向内的短刻度和竖起的小火苗，低视角也能辨认落点轮廓。
            double c=Math.cos(a), s=Math.sin(a);
            double h=.32+.22*power+.12*Math.sin(age*.26+i*2.4);
            color(0xffce53,fade);
            T.addVertex(x+r*c-.10*s,y,z+r*s+.10*c);
            T.addVertex(x+r*c+.10*s,y,z+r*s-.10*c);
            color(0xff420d,0);
            T.addVertex(x+r*c,y+h,z+r*s);
            T.addVertex(x+r*c,y+h,z+r*s);
            arc(x,y,z,a-.025,a+.025,r-.56,r,0xffbb53,.2*fade,fade);
        }
    }

    private static void arc(double x,double y,double z,double a,double b,double r,double s,int rgb,double in,double out) {
        color(rgb,in);
        T.addVertex(x+r*Math.cos(a),y,z+r*Math.sin(a));
        T.addVertex(x+r*Math.cos(b),y,z+r*Math.sin(b));
        color(rgb,out);
        T.addVertex(x+s*Math.cos(b),y,z+s*Math.sin(b));
        T.addVertex(x+s*Math.cos(a),y,z+s*Math.sin(a));
    }

    private static double noise(int n) {
        double k=Math.sin(n*43.136)*24634.17;
        return k-Math.floor(k);
    }

    // 每次落地仅记录一个中心和种子。弹道解析求值，火星褪色后不再绘制。
    private void sparks(double age,int particles) {
        int count=(int)((particles==2 ? 12 : particles==1 ? 28 : 52)*Math.min(1,Config.particleDensity));
        for (int i=0;i<count;i++) {
            int key=seed+i*17;
            double t=age-noise(key)*4;
            if (t<0) continue;
            double duration=10+noise(key+1)*12;
            if (t>=duration) continue;
            double a=i*2.39996+.3*noise(key+2);
            double c=Math.cos(a), s=Math.sin(a);
            double speed=radius*(.44+.57*noise(key+3))/duration;
            double r0=.32+.75*noise(key+4);
            double r=r0+speed*t;
            double old=Math.max(0,t-1.35), tail=r0+speed*old;
            double y=.18+.026*t*(duration-t), vy=.18+.026*old*(duration-old);
            double heat=1-t/duration, w=(.023+.034*noise(key+5))*(.45+.55*heat);
            for (int layer=0;layer<2;layer++) {
                double width=layer==0?w*2.4:w;
                color(layer==0?0xff4008:heat>.38?0xffdb74:0xff8427,heat*(layer==0?.36:1.55));
                T.addVertex(r*c-s*width,y,r*s+c*width);
                T.addVertex(r*c+s*width,y,r*s-c*width);
                color(0xff490c,0);
                T.addVertex(tail*c+s*width*.25,vy,tail*s-c*width*.25);
                T.addVertex(tail*c-s*width*.25,vy,tail*s+c*width*.25);
            }
        }
    }
}
