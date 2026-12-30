package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.component.ComponentSuspendedClockhand;
import com.greyhat.dark_grey.event.SolarDashTracker;
import org.lwjgl.opengl.GL11;

/** Client-only history. No trail entities, per-frame particle spawning or position packets. */
public final class RelicTrails {
    private static final int STEPS=13;
    private final Map<EntityPlayer,Trace> traces=new WeakHashMap<>();
    private World scene;
    private static long clockTick;

    public static void register() {
        RelicTrails fx=new RelicTrails();
        FMLCommonHandler.instance().bus().register(fx);
        MinecraftForge.EVENT_BUS.register(fx);
    }

    private static final class Trace {
        final double[] x=new double[STEPS], y=new double[STEPS], z=new double[STEPS];
        final double[] heat=new double[STEPS];
        int count,age;
        boolean clock;
        void record(EntityPlayer p,boolean using,boolean dial) {
            double u=p.posX,h=p.boundingBox.minY+.91,v=p.posZ;
            if(clock!=dial || count>0 && (Math.abs(x[0]-u)+Math.abs(z[0]-v)+Math.abs(y[0]-h)>4)) {
                age=0; count=0;
            }
            clock=dial;
            age=using?age+1:0;
            int n=Math.min(STEPS-1,count);
            if(n>0) {
                System.arraycopy(x,0,x,1,n); System.arraycopy(y,0,y,1,n);
                System.arraycopy(z,0,z,1,n); System.arraycopy(heat,0,heat,1,n);
            }
            x[0]=u; y[0]=h; z[0]=v;
            double d=n==0?0:Math.hypot(x[1]-u,z[1]-v);
            heat[0]=using?ease((d-.15)/.57):0;
            count=n+1;
        }
    }

    @SubscribeEvent public void unload(WorldEvent.Unload event) {
        if(event.world==scene) { traces.clear(); scene=null; }
    }

    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getMinecraft();
        if(scene!=mc.theWorld) { traces.clear(); scene=mc.theWorld; }
        if(scene==null || mc.thePlayer==null || mc.isGamePaused()) return;
        clockTick=scene.getTotalWorldTime();
        com.greyhat.dark_grey.combat.ClockStop.tick(scene);
        for(Object o:scene.playerEntities) {
            EntityPlayer p=(EntityPlayer)o;
            ItemStack stack=p.getHeldItem();
            if(stack==null || !(stack.getItem() instanceof IRPGItemContainer) || !p.isEntityAlive()
                || p.isInvisible() || p.isPlayerSleeping() || p.getDistanceSqToEntity(mc.thePlayer)>48*48) {
                traces.remove(p); continue;
            }
            String id=((IRPGItemContainer)stack.getItem()).getRpgItemId();
            boolean clock="suspended_clockhand".equals(id);
            boolean use=p==mc.thePlayer?p.isUsingItem():p.isUsingItem() || p.isEating();
            if(clock) {
                if(!use || !stack.hasTagCompound() || stack.getTagCompound().getInteger("SoulValue")
                    < ComponentSuspendedClockhand.MAX_SOUL_VALUE) { traces.remove(p); continue; }
            } else if(!"solar_flare_lance".equals(id)) { traces.remove(p); continue; }
            Trace tr=traces.get(p);
            if(tr==null) { tr=new Trace(); traces.put(p,tr); }
            tr.record(p,use && (clock || !SolarDashTracker.hasHit(p)),clock);
            if(clock && p==mc.thePlayer) tr.age=Math.max(1,stack.getMaxItemUseDuration()-p.getItemInUseCount());
        }
    }

    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if(scene==null || scene!=mc.theWorld || traces.isEmpty()) return;
        double pt=event.partialTicks;
        for(Object o:scene.playerEntities) {
            EntityPlayer p=(EntityPlayer)o;
            Trace tr=traces.get(p);
            if(tr==null || tr.count<2 || p.isInvisible()) continue;
            double cx=RenderManager.renderPosX,cy=RenderManager.renderPosY,cz=RenderManager.renderPosZ;
            boolean own=p==mc.renderViewEntity && mc.gameSettings.thirdPersonView==0;
            double x=lerp(tr.x,0,pt)-cx,y=lerp(tr.y,0,pt)-cy,z=lerp(tr.z,0,pt)-cz;
            if(tr.clock) {
                clocks(x,y,z,tr.age+pt,own,x*x+y*y+z*z>24*24);
            } else {
                pushSmooth(x,y,z);
                try {
                    begin();
                    lance(tr,pt,p.ticksExisted+pt,own);
                    T.draw();
                } finally { pop(); }
            }
        }
    }

    private static double lerp(double[] v,int i,double f) { return v[i+1]+(v[i]-v[i+1])*f; }

    private static void lance(Trace tr,double pt,double t,boolean own) {
        double x=lerp(tr.x,0,pt),y=lerp(tr.y,0,pt),z=lerp(tr.z,0,pt);
        for(int i=0;i<tr.count-2;i++) {
            double u=lerp(tr.x,i,pt)-x,h=lerp(tr.y,i,pt)-y,v=lerp(tr.z,i,pt)-z;
            double a=lerp(tr.x,i+1,pt)-x,b=lerp(tr.y,i+1,pt)-y,c=lerp(tr.z,i+1,pt)-z;
            double d=Math.hypot(u-a,v-c);
            if(d<.006 || d>3.1) continue;
            double power=lerp(tr.heat,i,pt), fade=1-i/11.,k=fade*fade*ease(d/.14);
            double rx=(v-c)/d,rz=(a-u)/d;
            for(int s=-1;s<=1;s+=2) {
                double side=s*(.21+power*.23),xx=side*rx,zz=side*rz;
                double hh=-.32+.089*Math.sin(t*.32-i*.7+s),w=(.09+.18*power)*fade;
                ribbon(u+xx,h+hh,v+zz,a+xx,b+hh,c+zz,w,RelicFx.FIRE,k*(.28+.44*power));
                ribbon(u+xx,h+hh,v+zz,a+xx,b+hh,c+zz,w*.24,RelicFx.GOLD,k*(.84+.15*power));
                RelicFx.shard(a+xx,b+hh+(1-fade)*.65,c+zz,i+t*.19,.024,.065,RelicFx.GOLD,k);
            }
            if(power>.04) ribbon(u,h+.03,v,a,b+.03,c,.29*fade,0xffbc49,k*power*.68);
        }
        double power=lerp(tr.heat,0,pt);
        if(power<.03) return;
        double dx=tr.x[0]-tr.x[1],dz=tr.z[0]-tr.z[1],len=Math.hypot(dx,dz);
        if(len<.01) return;
        dx/=len;dz/=len;
        // Flow around the shoulders. In first person keep only the peripheral streaks.
        for(int i=0;i<12;i++) {
            double q=(t*.106+i*.37)%1,a=i*2.4+t*.077;
            double s=Math.cos(a),c=Math.sin(a);
            if(own && Math.abs(s)<.6) continue;
            double r=.62+q*.34,along=.97-q*2.47;
            double u=dx*along+dz*s*r,h=c*r+(own?.56:0),v=dz*along-dx*s*r;
            double light=Math.sin(q*Math.PI)*power*(own?.42:.93);
            ribbon(u,h,v,u-dx*.82,h+.035,v-dz*.82,.037,RelicFx.GOLD,light);
            ribbon(u,h,v,u-dx*1.22,h+.035,v-dz*1.22,.088,RelicFx.FIRE,.51*light);
        }
    }

    private static void ribbon(double x,double y,double z,double u,double h,double v,double w,int rgb,double a) {
        color(rgb,a); v(x,y-w,z); v(x,y+w,z);
        color(rgb,a*.72); v(u,h+w*.88,v); v(u,h-w*.88,v);
    }

    private static void clocks(double x,double y,double z,double t,boolean own,boolean far) {
        ClockworkFx.draw(x,y,z,t,clockTick+t-Math.floor(t),own,far,-1);
    }

    private static void hand(double x,double y,double z,double r,double a,double k) {
        double c=Math.cos(a),s=Math.sin(a);
        kite(x+c*r*.35,y+s*r*.35,z,a,.55*r,.044*r,0xffcd7b,k);
        kite(x+c*r*.79,y+s*r*.79,z,a,.19*r,.083*r,0xfff2ba,k);
    }

    private static void dial(double x,double y,double z,double r,double t,double k,boolean far) {
        ring(x,y,z,.71*r,1.21*r,28,0x8352ff,.36*k,0);
        ring(x,y,z,.94*r,r,32,0xffc777,k,.23*k);
        ring(x,y,z,.74*r,.763*r,32,0xa5ebff,.78*k,.92*k);
        int n=far?12:36;
        for(int j=0;j<n;j++) {
            double a=j*TAU/n;
            boolean big=j%(n/12)==0;
            kite(x+Math.cos(a)*r*.86,y+Math.sin(a)*r*.86,z,a,r*(big?.11:.044),
                r*(big?.029:.014),big?0xffdaa1:0xb2a8ff,k);
        }
        // Increasing angle on the camera-facing XY plane is counter-clockwise.
        hand(x,y,z,r*.95,t*.155,k);
        hand(x,y,z,r*.68,t*.024+1.8,k);
        star(x,y,z,r*.18,t*.035,0xecfbff,k);
    }

    private static void gear(double x,double y,double z,double r,double a,double k) {
        ring(x,y,z,.56*r,.82*r,24,0x9970ed,.26*k,.69*k);
        ring(x,y,z,.77*r,.824*r,24,0xffc375,k,.33*k);
        ring(x,y,z,.17*r,.26*r,16,0xffe497,k,.73*k);
        for(int i=0;i<12;i++) {
            double p=a+i*TAU/12,c=Math.cos(p),s=Math.sin(p);
            double u=x+.84*r*c,v=y+.84*r*s;
            double dx=.14*r*c,dy=.14*r*s;
            color(0xf7bb69,k*.75);
            v(u-dx+dy,v-dy-dx,z); v(u+dx+dy*.67,v+dy-dx*.67,z);
            v(u+dx-dy*.67,v+dy+dx*.67,z); v(u-dx-dy,v-dy+dx,z);
            if((i&1)==0) kite(x+.40*r*c,y+.40*r*s,z,p,.26*r,.071*r,0xffcf98,.82*k);
        }
    }

    static void stopDial(double x,double y,double z,double age,double radius) {
        double a=ease(age*22)*(1-ease((age-.91)/.09));
        pushSmooth(x,y-.81,z);
        try {
            GL11.glRotatef(-90,1,0,0);
            begin();
            double wave=radius*ease(age*6);
            if(age<.167) ring(0,0,.06,.76*wave,wave,72,0x8fd6ff,0,.55*(1-age*6));
            ring(0,0,.03,.98*radius,radius,96,0x8068ed,.04*a,.44*a);
            for(int j=0;j<60;j++) {
                double p=j*TAU/60,k=j%5==0?.78:.32;
                kite(Math.cos(p)*(radius-k),Math.sin(p)*(radius-k),.08,p,k,.075,
                    j%5==0?0xffd79a:0x9feaff,a*(j<60*(1-age)?.8:.19));
            }
            dial(0,0,.025,3.35,-age*40,.61*a,false);
            gear(0,0,.08,1.33,age*2,.62*a);
            T.draw();
        } finally { pop(); }
    }

    static void shatter(double x,double y,double z,double age,double r) {
        // The existing glass burst also carries the gear fade for an immediate release at tick 100.
        double elapsed=age*21, distSq=x*x+y*y+z*z;
        ClockworkFx.draw(x,y-.13,z,100,clockTick+elapsed-Math.floor(elapsed),distSq<2.25,distSq>24*24,age);
        double f=1-ease(age),d=r*(1-(1-age)*(1-age));
        pushSmooth(x,y,z);
        try {
            RelicFx.faceCamera();
            begin();
            ring(0,0,0,.71*d,d,48,0xb79bff,0,.75*f);
            if(age<.32) dial(0,0,0,.64+d*.84,100+age*5,1-ease(age/.32),false);
            for(int i=0;i<42;i++) {
                double a=i*2.4,k=d*(.53+.45*Math.cos(i*22.76)),h=k*Math.sin(a)-age*age*1.36;
                kite(k*Math.cos(a),h,d*.43*Math.cos(i*3.1),a+age*7,.19*f,.052*f,
                    i%3==0?0xffcf77:0xc5e7ff,.85*f);
            }
            T.draw();
        } finally { pop(); }
    }
}
