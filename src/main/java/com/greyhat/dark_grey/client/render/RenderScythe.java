package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityScythe;

public class RenderScythe extends Render {
    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        EntityScythe sweep = (EntityScythe) entity;
        EntityLivingBase owner = sweep.getSweepOwner();
        if (owner != null && !owner.isDead) {
            x += owner.lastTickPosX + (owner.posX - owner.lastTickPosX)*pt
                - (entity.lastTickPosX + (entity.posX - entity.lastTickPosX)*pt);
            z += owner.lastTickPosZ + (owner.posZ - owner.lastTickPosZ)*pt
                - (entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ)*pt);
            y += owner.boundingBox.minY + (owner.lastTickPosY - owner.posY)*(1-pt) + 1.18
                - (entity.lastTickPosY + (entity.posY - entity.lastTickPosY)*pt);
        }
        double t = sweep.ticksExisted + pt;
        double fade = ease(t/3.4) * ease((20-t)/4);
        if (fade < .001) return;
        double angle = TAU * ease(t/20);
        push(x, y, z);
        try {
            begin();
            // Taper the afterglow in both width and opacity along the orbit.
            double span = Math.min(angle, 2.25);
            for (int i = 0; i < 36; i++) {
                double a = i/36., b = (i+1)/36.;
                double from = angle-span*a, to = angle-span*b;
                for (int lane = 0; lane < 3; lane++) {
                    double r = 4.08 + lane*.35;
                    double w = lane == 0 ? .39 : .075;
                    int rgb = lane == 0 ? 0xdb103c : lane == 1 ? 0xff735e : 0xc12450;
                    double k = fade*(lane==0 ? .32 : .84);
                    color(rgb,k*(1-a)*(1-a));
                    edge(from,r,w*(1-a));
                    edge(from,r,-w*(1-a));
                    color(rgb,k*(1-b)*(1-b));
                    edge(to,r,-w*(1-b));
                    edge(to,r,w*(1-b));
                }
                if ((i & 1) == 0) {
                    double r = 4 + .85*Math.sin(i*12.7);
                    star(r*Math.cos(from), .56*Math.sin(2*from)+.4*Math.cos(3.9*i+t*.17),
                        r*Math.sin(from), .11*(1-a), from, 0xff715a, fade*(1-a));
                }
            }
            // 两条离散刃痕跟随刀锋，不额外绘制镰柄。
            for(int band=1;band<=2;band++) for(int j=0;j<21;j++) {
                double u=j/21.,a=angle-.17-band*.29-u*.72;
                if(a<0) continue;
                double r=4.77-band*.235-.27*u*u;
                double h=.34*Math.sin(a*2)+.12+band*.098;
                double w=(.072-.042*u)*(1-.13*band);
                BlockFx.column(T,r*Math.cos(a),h-w,r*Math.sin(a),w,w,h+w,
                    band==1?0xec2449:0x931b48,fade*(1-u)*.72,true);
            }
            T.draw();
            blade(angle,fade);
        } finally {
            pop();
        }
    }

    private static void edge(double angle, double r, double w) {
        v((r+w)*Math.cos(angle), .34*Math.sin(angle*2)+w*.68+.12, (r+w)*Math.sin(angle));
    }

    // 只保留身外横扫的弯刃，内侧暗钢，外侧一道灼红刃口。无悬空握柄。
    private static void blade(double angle,double fade) {
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        for(int i=0;i<20;i++) {
            double u=i/20.,w=(i+1)/20.;
            for(int strip=0;strip<3;strip++) {
                color(strip==0?0x361527:strip==1?0xa5223c:0xffdfcc,fade);
                bevel(angle,u,strip); bevel(angle,w,strip);
                bevel(angle,w,strip+1); bevel(angle,u,strip+1);
            }
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        for(int i=0;i<20;i++){
            double u=i/20.,w=(i+1)/20.;
            color(0xff3448,fade*.77);
            bevel(angle,u,3); bevel(angle,w,3);
            color(0xff2240,0);
            bevel(angle,w,4); bevel(angle,u,4);
        }
        T.draw();
    }

    private static void bevel(double angle,double f,int lane) {
        double a=angle-.55+.90*f;
        double taper=Math.pow(Math.max(0,Math.sin(Math.PI*f)),.72);
        double side=lane==0?-.74:lane==1?-.29:lane==2?-.09:lane==3?0:.2;
        double radius=4.74-.88*Math.pow((f-.49)*2,2)+side*taper;
        double up=.34*Math.sin(2*a)+.12+(.33*f-.16)-.65*side*taper;
        v(radius*Math.cos(a),up,radius*Math.sin(a));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
