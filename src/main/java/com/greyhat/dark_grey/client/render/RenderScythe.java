package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityScythe;

public class RenderScythe extends Render {
    private static final ResourceLocation BLADE =
        new ResourceLocation("dark_grey", "textures/items/calamity_scythe_equipped.png");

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
            T.draw();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            bindEntityTexture(sweep);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            for (int k = 2; k >= 0; k--) {
                double theta = angle - k*Math.min(.18,angle/3);
                double c = Math.cos(theta), s = Math.sin(theta);
                double r = 3.94 + .12*Math.sin(theta*2);
                double cy = .34*Math.sin(2*theta);
                double size = 1.28*(.68+.32*fade);
                color(k == 0 ? 0xffebe5 : 0xff3159,fade*(k==0 ? .98 : .25/k));
                corner(c,s,r,cy,size,0,0);
                corner(c,s,r,cy,size,1,0);
                corner(c,s,r,cy,size,1,1);
                corner(c,s,r,cy,size,0,1);
            }
            T.draw();
        } finally {
            pop();
        }
    }

    private static void edge(double angle, double r, double w) {
        v((r+w)*Math.cos(angle), .34*Math.sin(angle*2)+w*.68+.12, (r+w)*Math.sin(angle));
    }

    // Lean the blade across its path so it reads from above as well as from eye level.
    private static void corner(double c, double s, double r, double y, double size, int u, int v) {
        double along = (1-2*u)*size, up = (1-2*v)*size;
        r += .46*up + .15*along;
        T.addVertexWithUV(r*c-along*s, y+.85*up, r*s+along*c, u, v);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return BLADE;
    }
}
