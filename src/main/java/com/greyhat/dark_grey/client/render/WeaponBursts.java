package com.greyhat.dark_grey.client.render;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

import com.greyhat.dark_grey.entity.EntityKingdomArc;
import com.greyhat.dark_grey.entity.EntityMantleWave;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

/** 短时特效只占用客户端绘制队列，不加入世界实体列表。复用原来的岩柱和命中网格。 */
public final class WeaponBursts {
    public static final WeaponBursts INSTANCE = new WeaponBursts();
    private final ArrayDeque<Effect> active = new ArrayDeque<>();
    private final RenderKingdomArc arcRenderer = new RenderKingdomArc();
    private final RenderMantleWave pillarRenderer = new RenderMantleWave();
    private final Random random = new Random();
    private World scene;
    private EntityKingdomArc flash;
    private EntityMantleWave rock;

    private static final class Effect {
        final WeaponBurstMessage message;
        final long start;
        final EntityMantleWave wave;
        final MeteorDebris debris;
        Effect(WeaponBurstMessage message, long start, World world) {
            wave = message.kind==WeaponBurstMessage.MANTLE ? EntityMantleWave.visual(world,message) : null;
            debris=message.kind==WeaponBurstMessage.METEOR_LANDING?
                new MeteorDebris(world,message.x,message.y,message.z,message.data[0]):null;
            this.message = message;
            this.start = start;
        }
    }

    // Server time corrections must not age a wave or a landing out of the scene.
    private static long localClock(World world) {
        Entity viewer=Minecraft.getMinecraft().thePlayer;
        return viewer==null ? world.getTotalWorldTime() : viewer.ticksExisted;
    }

    private void reset() {
        scene = null;
        flash = null;
        rock = null;
        active.clear();
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote && event.world == scene) reset();
    }

    // Local follow-up for the original batch of successfully cursed entity IDs.
    public void curseTarget(Entity e) {
        WeaponBurstMessage m=new WeaponBurstMessage();
        m.kind=WeaponBurstMessage.CURSE;
        m.x=e.posX; m.y=e.boundingBox.minY+e.height*.52; m.z=e.posZ;
        m.dimension=e.dimension;
        m.data=new float[]{Math.max(.38F,Math.min(1.6F,e.width*.85F))};
        m.count=1;
        accept(m);
    }

    public void accept(WeaponBurstMessage m) {
        World world = Minecraft.getMinecraft().theWorld;
        if (world == null || world.provider.dimensionId != m.dimension) return;
        if(m.kind==WeaponBurstMessage.DEPTH_TRACE){
            double x=m.data[0],y=m.data[1],z=m.data[2];
            int k=(int)m.data[3],samples=Math.max(2,(int)Math.min(45,Math.sqrt(x*x+y*y+z*z)*1.8));
            if(k<=2){
                // The player may disable particles. Draw this short shot from the same trace packet.
                enqueue(world,m);return;
            }
            for(int i=1;i<=samples;i++){
                double f=(double)i/samples;
                double spread=k==3?f*4:0;
                world.spawnParticle("reddust",m.x+x*f+(world.rand.nextDouble()-.5)*spread,
                    m.y+y*f+(world.rand.nextDouble()-.5)*spread,m.z+z*f+(world.rand.nextDouble()-.5)*spread,
                    k>=3?.21:.94,k==0?.27:k>=3?1:.69,k==0?1:k==4?.75:.13);
            }
            return;
        }
        if(m.kind==WeaponBurstMessage.METEOR_LANDING && Minecraft.getMinecraft().thePlayer!=null &&
            Minecraft.getMinecraft().thePlayer.getEntityId()==m.caster) {
            com.greyhat.dark_grey.item.meteor.MeteorTrajectoryRenderer.showLanding(
                world,m.x,m.y,m.z,m.data[0],true);
            return;
        }
        if (m.kind == WeaponBurstMessage.KINGDOM_POSE) {
            WeaponMotion.observe(world.getEntityByID(m.caster),m.count,m.duration);
            return;
        }
        if (m.kind == WeaponBurstMessage.STASIS) {
            com.greyhat.dark_grey.combat.ClockStop.mirror(world,m.targets);
            return;
        }
        if (m.kind == WeaponBurstMessage.MARTYR) {
            MartyrHud.warning(world,m);
            return;
        }
        if (m.kind == WeaponBurstMessage.RAIN) {
            LightRainRenderer.INSTANCE.accept(m);
            return;
        }
        if (m.kind == WeaponBurstMessage.CYCLE) {
            CycleConstellation.INSTANCE.sync(m);
            return;
        }
        if (m.kind == WeaponBurstMessage.SHARDS) {
            shards(world, m);
            return;
        }
        if (m.kind == WeaponBurstMessage.BONE || m.kind == WeaponBurstMessage.WOLF) {
            double density = RenderRedSunFireball.density();
            if (m.kind == WeaponBurstMessage.BONE) {
                particles(world, m, "hugeexplosion", (int) Math.ceil(2*density), .5, 0);
                particles(world, m, "largeexplode", (int)(15*density), 1.5, 0);
                particles(world, m, "flame", (int)(50*density), 1.5, .1);
                particles(world, m, "iconcrack_352", (int)(30*density), 1, .2);
            } else {
                particles(world, m, "largeexplode", (int)(20*density), 1, 2, 0);
                particles(world, m, "flame", (int)(50*density), .5, 2, .1);
            }
            return;
        }
        if (m.kind == WeaponBurstMessage.SUN) {
            double density = RenderRedSunFireball.density();
            double size = Math.max(0, Math.min(m.data[0], 24)) * density;
            double radius = Math.max(0, m.data[1]);
            particles(world, m, "hugeexplosion", Math.min(12, (int) (3 * size)), 1, 0.1);
            particles(world, m, "flame", Math.min(600, (int) (50 * size)), radius * 0.8, 0.3);
            particles(world, m, "lava", Math.min(180, (int) (15 * size)), radius * 0.5, 0.5);
            return;
        }
        if (m.kind == WeaponBurstMessage.METEOR)
            world.playSound(m.x, m.y, m.z, "random.explode", .5F, .8F + random.nextFloat()*.2F, false);
        enqueue(world,m);
    }
    private void enqueue(World world,WeaponBurstMessage m){
        if (world != scene) {
            reset();
            scene = world;
            flash = new EntityKingdomArc(world);
            flash.impact = true;
            rock = new EntityMantleWave(world);
            rock.pillar = true;
        }
        if (active.size() >= 128) active.removeFirst();
        active.addLast(new Effect(m, localClock(world), world));
    }

    private static void shot(WeaponBurstMessage m,double x,double y,double z,double t){
        double u=m.data[0],v=m.data[1],w=m.data[2],len=Math.sqrt(u*u+v*v+w*w);
        if(len<.02)return;
        double flat=Math.max(.001,Math.hypot(u,w)),alpha=1-t;
        int n=Math.max(2,Math.min(54,(int)Math.ceil(len*1.5)));
        AstralFx.pushSmooth(x,y,z);
        try{
            AstralFx.begin();
            for(int i=0;i<n;i++){
                double f=(i+.34+t*.4)/n,off=(1-f)*.21,sz=.018+.025*f;
                double px=u*f-w/flat*off,py=v*f-off*.76,pz=w*f+u/flat*off;
                double h=Math.min(1-f,.56/n);
                int c=i%4==0?0xffedff:m.data[3]==0?0xeb53ff:0xffb123;
                RelicFx.line(px,py,pz,px+u*h,py+v*h,pz+w*h,sz,c,.88*alpha,.4*alpha);
                BlockFx.column(AstralFx.T,px,py-sz,pz,sz,sz,py+sz,c,alpha,true);
            }
            AstralFx.T.draw();
        }finally{AstralFx.pop();}
    }

    private void shards(World w, WeaponBurstMessage m) {
        int count = (int)(30*RenderRedSunFireball.density());
        float[] p = m.data;
        String type = "iconcrack_" + (int)p[5];
        double x = m.x-.6*Math.sin(p[0])*Math.cos(p[1]), y = m.y-.15-.6*Math.sin(p[1]);
        double z = m.z+.6*Math.cos(p[0])*Math.cos(p[1]);
        for (int i = 0; i < count; i++) {
            double yaw = p[0]+(random.nextDouble()-.5)*p[2];
            double pitch = p[1]+(random.nextDouble()-.5)*Math.toRadians(12);
            double speed = .6+.6*random.nextDouble(), flat = speed*Math.cos(pitch);
            w.spawnParticle(type, x+(random.nextDouble()-.5)*.1, y+(random.nextDouble()-.5)*.1,
                z+(random.nextDouble()-.5)*.1, -Math.sin(yaw)*flat, -Math.sin(pitch)*speed, Math.cos(yaw)*flat);
            double a = p[0]+(random.nextDouble()-.5)*p[2], d = random.nextDouble()*p[3];
            w.spawnParticle("largesmoke", m.x-Math.sin(a)*d,
                m.y-.2+(random.nextDouble()-.5)*p[4]+random.nextGaussian()*.05, m.z+Math.cos(a)*d, 0, 0, 0);
        }
    }

    private void particles(World w, WeaponBurstMessage m, String type, int count, double spread, double speed) {
        particles(w,m,type,count,spread,spread,speed);
    }

    private void particles(World w, WeaponBurstMessage m, String type, int count, double spread, double height, double speed) {
        for (int i = 0; i < count; i++) {
            w.spawnParticle(type, m.x + random.nextGaussian() * spread, m.y + random.nextGaussian() * height,
                m.z + random.nextGaussian() * spread, random.nextGaussian() * speed,
                random.nextGaussian() * speed, random.nextGaussian() * speed);
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        if (active.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (scene != mc.theWorld) { reset(); return; }
        Entity camera = mc.renderViewEntity;
        if (camera == null) return;
        float t = event.partialTicks;
        double cx = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * t;
        double cy = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * t;
        double cz = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * t;
        long now = localClock(scene);
        for (Iterator<Effect> it = active.iterator(); it.hasNext();) {
            Effect effect = it.next();
            WeaponBurstMessage m = effect.message;
            long age = now - effect.start;
            boolean pillar = m.kind == WeaponBurstMessage.PILLAR;
            boolean impact = m.kind >= WeaponBurstMessage.CRUSH && m.kind <= WeaponBurstMessage.FLARE;
            boolean tracer=m.kind==WeaponBurstMessage.DEPTH_TRACE;
            int lifetime=tracer?3:effect.debris!=null ? 26 : m.contacts() ? (m.kind==WeaponBurstMessage.ASH_DETONATION?15:10) : impact ? RelicFx.duration(m) : effect.wave!=null ? effect.wave.travel+5 :
                (pillar ? EntityMantleWave.PILLAR_TICKS : EntityKingdomArc.FLASH_TICKS);
            if (age < 0 || age >= lifetime) {
                it.remove();
                continue;
            }
            double x = m.x - cx, y = m.y - cy, z = m.z - cz;
            if(tracer) {
                shot(m,x,y,z,(age+t)/lifetime);
            } else if(effect.debris!=null) {
                effect.debris.draw(x,y,z,age+t);
            } else if(m.contacts()) {
                if(x*x+y*y+z*z<56*56) PixelImpact.draw(m,x,y,z,(age+t)/lifetime);
            } else if (impact) {
                if (x*x+y*y+z*z < 80*80) RelicFx.effect(m,x,y,z,(age+t)/lifetime);
            } else if (effect.wave!=null) {
                effect.wave.ticksExisted=(int)age;
                pillarRenderer.doRender(effect.wave,x,y,z,0,t);
            } else if (pillar) {
                rock.ticksExisted = (int) age;
                for (int i = 0; i < m.data.length; i += 4) {
                    rock.rise = m.data[i + 3];
                    pillarRenderer.doRender(rock, x + m.data[i], y + m.data[i + 1], z + m.data[i + 2], 0, t);
                }
            } else {
                flash.ticksExisted = (int) age;
                flash.charged = m.kind == WeaponBurstMessage.CHARGED_HIT;
                flash.fx = m.data[0]; flash.fy = m.data[1]; flash.fz = m.data[2];
                arcRenderer.doRender(flash, x, y, z, 0, t);
            }
        }
    }
}
