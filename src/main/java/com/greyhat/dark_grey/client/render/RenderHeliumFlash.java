package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityHeliumFlash;

/** 每格一团星云，爆开后留下向外扩散的星屑。 */
public final class RenderHeliumFlash extends Render {
    private static final ResourceLocation GAS = new ResourceLocation("dark_grey", "textures/effects/kingdom_nebula.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityHeliumFlash)) return;
        EntityHeliumFlash e = (EntityHeliumFlash) entity;
        double age = entity.ticksExisted + partial;
        if (e.solar) {
            y += e.diameter * 0.5;
            if (e.impactDistance() < 0) {
                RenderRedSunFireball.drawSun(x, y, z, e.diameter * 0.5, age * 1.6, 0.84, false);
                return;
            }
        }
        double density = RenderRedSunFireball.density();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
            | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_LIGHTING_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(false);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            Minecraft.getMinecraft().getTextureManager().bindTexture(GAS);
            if (e.solar) {
                double since = age - Math.ceil(e.impactDistance() / e.speed);
                solarBurst(e, x, y, z, age, Math.max(0, since), density);
            } else {
                dust(e,x,y,z,age,density);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void dust(EntityHeliumFlash e,double x,double y,double z,double t,double density) {
        // 把整条粉尘投到相同的相机基底。三条轨道共用一次星云和一次星芒绘制。
        net.minecraft.client.renderer.entity.RenderManager rm=net.minecraft.client.renderer.entity.RenderManager.instance;
        double ay=Math.toRadians(rm.playerViewY),ax=Math.toRadians(rm.playerViewX);
        double cy=Math.cos(ay),sy=Math.sin(ay),cx=Math.cos(ax),sx=Math.sin(ax);
        Tessellator m=Tessellator.instance;
        GL11.glPushMatrix();
        try {
            RelicFx.faceCamera();
            for(int pass=0;pass<2;pass++) {
                if(pass==0) GL11.glEnable(GL11.GL_TEXTURE_2D);
                else GL11.glDisable(GL11.GL_TEXTURE_2D);
                m.startDrawingQuads();m.setBrightness(0xf000f0);
                for(int lane=0;lane<e.lanes;lane++) for(int n=0;n<e.nodes(lane);n++) {
                    double since=t-e.delay-e.step*n;
                    double reveal=MartyrCloudMesh.ease((t-n*Math.min(.65,e.delay*.45/e.length))/2);
                    if(since>=EntityHeliumFlash.FADE || reveal<=0) continue;
                    double d=Math.min(e.reach[lane],n+1);
                    double px=x+e.dx[lane]*d,py=y+e.dy[lane]*d,pz=z+e.dz[lane]*d;
                    double distance=Math.sqrt(px*px+py*py+pz*pz);
                    if(distance<.12 || distance>64) continue;
                    double alignment=Math.abs(px*e.dx[0]+py*e.dy[0]+pz*e.dz[0])/distance;
                    double axial=MartyrCloudMesh.ease((alignment-.77)/.18);
                    double fade=reveal*Math.min(1,distance/2.4)*(e.enhanced?.67:1)*(1-.71*axial);
                    if(since<0) fade*=1-.60*axial*MartyrCloudMesh.ease((distance-6)/4);
                    double w=cy*pz-sy*px;
                    cloud(m,pass,cy*px+sy*pz,cx*py+sx*w,cx*w-sx*py,t,since,lane,n,fade,
                        distance>24?density*.3:density,e.enhanced,e.scorch,e.radius);
                }
                m.draw();
            }
        } finally {GL11.glPopMatrix();}
    }

    static void cloud(Tessellator m,int pass,double x,double y,double z,double age,double since,
                      int lane,int n,double fade,double density,boolean enhanced,boolean scorch,double radius) {
        double t=MartyrCloudMesh.clamp(since/EntityHeliumFlash.FADE);
        double burst=1-Math.pow(1-t,3),size=.48+burst*.52;
        double a=n*2.417+lane*.72+age*.068;
        x+=.087*Math.cos(a);y+=.109*Math.sin(a);
        int color=enhanced?(lane==0?0xad79ff:lane==1?0x658eff:0xff6fc5):0x6b9cff;
        int hot=scorch?0xffcf5e:0xd6faff;
        double light=fade*(1-t)*(since<0?.65+.14*Math.cos(a):1);
        if(pass==0) {
            for(int i=0;i<(density>.4?3:2);i++) {
                double ang=i==1?-a:a+i*2.1;
                double u=Math.cos(ang)*size*(1.04-.14*i),v=Math.sin(ang)*size*(1.04-.14*i);
                double ox=x+.18*size*Math.sin(ang+i),oy=y+.20*size*Math.cos(ang*2+i);
                m.setColorRGBA_I(i==0?color:i==1?0x976aff:hot,(int)(165*light));
                m.addVertexWithUV(ox-u+v,oy-v-u,z,0,1);
                m.addVertexWithUV(ox+u+v,oy+v-u,z,1,1);
                m.addVertexWithUV(ox+u-v,oy+v+u,z,1,0);
                m.addVertexWithUV(ox-u-v,oy-v+u,z,0,0);
            }
            return;
        }
        double flare=since<0?Math.max(0,1+since/4):Math.max(0,1-since/5);
        star(m,x,y,z,.042+size*.45*flare,hot,(int)(241*light));
        if(since>=0) {
            int steps=density>.4?14:7;
            for(int i=0;i<steps;i++) {
                double f=i/(double)steps,r=radius*(.11+.89*burst),ang=f*AstralFx.TAU;
                double dx=Math.rint(Math.cos(ang)*r*16)/16,dy=Math.rint(Math.sin(ang)*r*16)/16;
                star(m,x+dx,y+dy,z,.044+.053*flare,i%3==0?hot:color,(int)(202*light));
                for(int j=-1;j<=1;j+=2) {
                    double b=age*.31+4.5*f+j*Math.PI/2;
                    double q=r*(.12+.66*f);
                    double w=.019+.034*(1-f);
                    double u=x+q*Math.cos(b),v=y+q*Math.sin(b);
                    m.setColorRGBA_I(i%4==0?hot:color,(int)(185*light*(1-f*.53)));
                    m.addVertex(u-w,v-w,z);m.addVertex(u+w,v-w,z);m.addVertex(u+w,v+w,z);m.addVertex(u-w,v+w,z);
                }
            }
        } else for(int i=0;i<(int)(density*6);i++) {
            double b=a+2.4*i,d=.11+.32*MartyrCloudMesh.random(n*17+i);
            star(m,x+d*Math.cos(b),y+d*Math.sin(b),z,.033,i%2==0?color:hot,(int)(180*light));
        }
    }

    private static void solarBurst(EntityHeliumFlash e, double x, double y, double z, double age, double since,
        double density) {
        int seed=41;
        double distance = Math.sqrt(x * x + y * y + z * z);
        if (distance < 0.12 || since >= EntityHeliumFlash.FADE) return;
        double fade=Math.min(1,distance/2.4);
        double t = MartyrCloudMesh.clamp(since / EntityHeliumFlash.FADE);
        double burst = 1 - Math.pow(1 - t, 3);
        double size = e.radius;
        double a = seed + age * 0.064;
        int cool=0xff5824,hot=0xffce58;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotated(Math.toDegrees(Math.atan2(-x, -z)), 0, 1, 0);
            GL11.glRotated(Math.toDegrees(Math.asin(y / distance)), 1, 0, 0);

            Tessellator m = Tessellator.instance;
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            double light = fade * (1 - t);
            for (int i = 0; i < 3; i++) {
                double angle = i == 1 ? -a : a + i * 2.1;
                double r = size * (1.05 - 0.14 * i);
                m.setColorRGBA_I(i == 0 ? cool : hot, (int) (165 * light));
                double u = Math.cos(angle) * r, v = Math.sin(angle) * r;
                double ox = 0.22 * r * Math.sin(angle + i), oy = 0.27 * r * Math.cos(2 * angle + i);
                m.addVertexWithUV(ox-u+v, oy-v-u, 0, 0, 1);
                m.addVertexWithUV(ox+u+v, oy+v-u, 0, 1, 1);
                m.addVertexWithUV(ox+u-v, oy+v+u, 0, 1, 0);
                m.addVertexWithUV(ox-u-v, oy-v+u, 0, 0, 0);
            }
            m.draw();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            if (since >= 0) {
                double ring = e.radius * (0.13 + 0.87 * burst);
                for (int i = 0; i < 28; i++) {
                    double b = i * Math.PI / 14, c = (i + 1) * Math.PI / 14;
                    double inner = ring * (0.78 + 0.20 * t);
                    m.setColorRGBA_I(hot, (int) (196 * light * (1 - t)));
                    m.addVertex(Math.cos(b)*ring, Math.sin(b)*ring, 0);
                    m.addVertex(Math.cos(c)*ring, Math.sin(c)*ring, 0);
                    m.setColorRGBA_I(cool, 0);
                    m.addVertex(Math.cos(c)*inner, Math.sin(c)*inner, 0);
                    m.addVertex(Math.cos(b)*inner, Math.sin(b)*inner, 0);
                }
            }
            double flare = since < 0 ? Math.max(0, 1 + since / 4) : Math.max(0, 1 - since / 5);
            star(m, 0, 0, 0.04, size * (0.09 + 0.28 * flare), hot, (int) (214 * light));
            int limit = (int) (68 * density);
            for (int i = 0; i < limit; i++) {
                double b = a + 2.39996 * i;
                double f = MartyrCloudMesh.random(i + seed);
                double d = (0.22 + 0.83 * f) * (size * 0.65 + burst * e.radius * 0.95);
                double px = Math.cos(b) * d, py = Math.sin(b) * d - t * t * 0.42;
                double pulse = 0.55 + 0.45 * Math.sin(b + age * 0.31);
                star(m, px, py, d * Math.cos(i * 17) * 0.6, (0.015 + 0.047 * pulse) * 2,
                    i % 3 == 0 ? hot : cool, (int) (222 * light * pulse));
            }
            m.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void star(Tessellator m, double x, double y, double z, double r, int color, int alpha) {
        double w = r * 0.17;
        m.setColorRGBA_I(color, alpha);
        m.addVertex(x-r,y-w,z); m.addVertex(x+r,y-w,z); m.addVertex(x+r,y+w,z); m.addVertex(x-r,y+w,z);
        m.addVertex(x-w,y-r,z); m.addVertex(x+w,y-r,z); m.addVertex(x+w,y+r,z); m.addVertex(x-w,y+r,z);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return GAS; }
}
