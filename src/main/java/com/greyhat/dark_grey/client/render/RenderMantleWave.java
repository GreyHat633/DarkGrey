package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityMantleWave;

/** 沿地表裂开的熔岩与冷却岩壳。波前和石柱均为临时网格，不放置方块。 */
public final class RenderMantleWave extends Render {
    private static final double TAU = Math.PI * 2;
    private static final int N = 144;
    private static final double[] X = new double[N + 1], Z = new double[N + 1];
    private static final int[] BASALT = { 0x453742, 0x675663, 0x362E40, 0x564557, 0x302838, 0x493942 };
    static {
        for (int i = 0; i <= N; i++) {
            X[i] = Math.cos(TAU * i / N);
            Z[i] = Math.sin(TAU * i / N);
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityMantleWave)) return;
        EntityMantleWave e = (EntityMantleWave) entity;
        if (!e.pillar && (e.terrain == null || e.travel < 1)) return;
        double age = e.ticksExisted + partial;
        double fade = e.pillar ? clamp((e.PILLAR_TICKS - age) / 4) : clamp((e.travel + 5 - age) / 5);
        if (fade <= 0) return;
        double density = RenderRedSunFireball.density();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
            | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glDepthMask(e.pillar && fade == 1);
            Tessellator m = Tessellator.instance;
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            if (e.pillar) pillar(m, age, e.rise, fade, density);
            else front(m, e, age, fade, density);
            m.draw();
            if (!e.pillar && density > 0) {
                double dist2 = x * x + y * y + z * z;
                if (dist2 < 40 * 40) {
                    GL11.glDepthMask(fade==1);
                    m.startDrawingQuads();
                    m.setBrightness(0xF000F0);
                    rubble(m, e, age, fade, density * (dist2 < 24 * 24 ? 1 : 0.5));
                    m.draw();
                }
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private static double rand(int i) { return MartyrCloudMesh.random(i); }

    // Scan just the active annulus, on a half-block grid. Sample the same
    // surface as the original wave. A blocked cell never joins its neighbours.
    private static void front(Tessellator m, EntityMantleWave e, double age, double fade, double density) {
        double r=e.radius*clamp(age/e.travel);
        if(r<.01) return;
        double outer=2*(r+.27), inner=2*Math.max(0,r-.66);
        int n=(int)outer;
        for(int i=-n;i<=n;i++) {
            int end=(int)Math.sqrt(outer*outer-i*i);
            int start=(int)Math.ceil(Math.sqrt(Math.max(0,inner*inner-i*i)));
            for(int j=start;j<=end;j++) {
                double back=r-.5*Math.sqrt(i*i+j*j);
                double light=fade*smooth((back+.27)/.23)*smooth((.66-back)/.48);
                if(light<=.002) continue;
                for(int s=-1;s<=1;s+=2) {
                    if(j==0 && s==1) continue;
                    double x=i*.5,z=j*.5*s;
                    double y=e.terrain.height(x,z)-e.y0;
                    if(!Double.isFinite(y)) continue;
                    int seed=(i+40)*97+(j*s+40);
                    double noise=rand(seed);
                    double top=y+.052;
                    BlockFx.tile(m,x,top,z,.25,.25,noise>.5?0xb53516:0x963020,light*.91);
                    double dx=i==0?0:Math.copySign(.125,i), dz=j==0?0:s*.125;
                    boolean horizontal=Math.abs(i)<j;
                    BlockFx.tile(m,x+(horizontal?0:dx),top+.01,z+(horizontal?dz:0),
                        horizontal?.25:.125,horizontal?.125:.25,noise>.37?0xff9422:0xff621a,light);
                    if(noise>.22)
                        BlockFx.tile(m,x+dx,top+.017,z+dz,.125,.125,noise>.63?0xffed9b:0xffba36,light);
                    if(back>0 && rand(seed+271)<.15*density) {
                        double h=Math.sin(Math.PI*back/.66)*(.34+.49*noise);
                        block(m,x,top+h,z,.0625,seed,light,true);
                    }
                }
            }
        }
    }

    private static double smooth(double t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    /** 碎石锚定在地面，波经过时快速拱起、缓慢回落。仅画最近两圈，共用地表缓存。 */
    private static void rubble(Tessellator m, EntityMantleWave e, double age, double fade, double density) {
        final double spacing = 0.625;
        double phase = age * e.radius / (e.travel * spacing) - 0.5;
        int newest = (int) Math.floor(phase);
        for (int row = Math.max(0, newest - 1); row <= newest; row++) {
            double center = (row + 0.5) * spacing;
            if (center > e.radius) continue;
            int count = Math.min(72, (int) Math.ceil(center * 8.5));
            for (int j = 0; j < count; j++) {
                int seed = row * 257 + j;
                if (rand(seed + 851) > density) continue;
                double t = (phase - row - 0.20 * rand(seed + 31)) / 1.8;
                if (t <= 0 || t >= 1) continue;
                double lift = fade * (t < 0.28 ? smooth(t / 0.28) : smooth((1 - t) / 0.72));
                if (lift < 0.035) continue;
                int angle = (j * N / count + row * 19) % N;
                double r = center + (rand(seed + 79) - 0.5) * 0.18;
                double x = X[angle] * r, z = Z[angle] * r;
                x=Math.rint(x*8)/8.;
                z=Math.rint(z*8)/8.;
                double y=e.terrain.height(x,z)-e.y0;
                if(!Double.isFinite(y)) continue;
                double h=(.38+.48*rand(seed+509))*lift;
                double scale=Math.min(1,lift*3);
                double w=(seed%3==0?.25:.1875)*scale;
                double d=(seed%4==0?.25:.1875)*scale;
                double base=y+Math.min(.12,h*.32);
                BlockFx.column(m,x,y-.03,z,w,d,base,0xe95417,fade,false);
                BlockFx.column(m,x,base,z,w,d,y+h,BASALT[seed%6],fade,false);
                BlockFx.tile(m,x,y+h+.002,z,w*.84,d*.84,seed%3==0?0xb19b91:0x867b85,fade);
            }
        }
    }

    private static void pillar(Tessellator m, double age, double height, double fade, double density) {
        double t=clamp(age/8), sink=clamp((age-9)/9);
        double up=height*(2*t-t*t)*(1-sink*sink);
        if(up<.02) return;
        for(int ix=-2;ix<=2;ix++) for(int iz=-2;iz<=2;iz++) {
            int d=ix*ix+iz*iz;
            if(d>5 || d==0) continue;
            int seed=(ix+2)*5+iz+2;
            double a=fade*clamp(1.3+3*t-d*.64);
            BlockFx.tile(m,.375*ix,.04,.375*iz,.1875,.1875,d>2?0xe85819:0xffba37,a);
            if(d==1 || d==2)
                spire(m,ix*.5625,iz*.5625,.173,up*(.23+.37*rand(seed+26)),seed,a);
        }
        spire(m,0,0,.38,up*.96,0,fade);
        for(int i=0;i<(int)(24*density);i++) {
            double a=2.39996*i, f=clamp((age-rand(i)*3)/14);
            if(f<=0 || f>=1) continue;
            double distance=.32+f*(.52+rand(i+17)*.86);
            double y=4*f*(1-f)*Math.min(height,.52+rand(91+i)*1.48);
            block(m,Math.cos(a)*distance,y,Math.sin(a)*distance,.03+rand(i+313)*.08,
                i,fade*(1-f*f),i%3==0);
        }
    }

    private static void block(Tessellator m,double x,double y,double z,double r,int seed,double fade,boolean hot) {
        BlockFx.column(m,x,y-r,z,r,r,y+r,hot?0xff922e:BASALT[seed%6],fade,true);
    }

    private static void spire(Tessellator m,double x,double z,double w,double h,int seed,double fade) {
        BlockFx.column(m,x,-.035,z,w,w,h*.18,0xb13519,fade,false);
        BlockFx.column(m,x,h*.18,z,w,w,h*.74,BASALT[seed%6],fade,false);
        BlockFx.column(m,x,h*.74,z,w*.91,w*.91,h*.80,0xf97620,fade,false);
        BlockFx.column(m,x,h*.80,z,w*.87,w*.87,h,0x786877,fade,false);
        BlockFx.tile(m,x,h+.003,z,w*.57,w*.57,0xa79798,fade);
        for(int s=-1;s<=1;s+=2) {
            double d=w*.17*s;
            BlockFx.column(m,x+d,h*.15,z+w*s,w*.15,.014,h*.47,0xfc631e,fade,false);
            BlockFx.column(m,x,h*.47,z+w*s,w*.15,.014,h*.58,0xffac28,fade,false);
        }
    }


    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return null; }
}
