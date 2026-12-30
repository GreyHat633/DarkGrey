package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.entity.EntityPenanceThorns;

/** 金晶沿地表向外生长，晶簇破裂时碎片沿原方向散落。 */
public final class RenderPenanceThorns extends Render {
    private static final double TAU = Math.PI * 2;

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityPenanceThorns)) return;
        EntityPenanceThorns field = (EntityPenanceThorns)entity;
        double age = field.ticksExisted + partial;
        if (age >= field.lifetime()) return;
        GL11.glPushAttrib(ItanisLight.SAVED);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x,y+.045,z);
            ItanisLight.setup();
            draw(Tessellator.instance,field.radius(),age,field.lifetime(),
                x*x+y*y+z*z > 40*40 ? 0 : RenderRedSunFireball.density());
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static double ease(double t) {
        t = Math.max(0,Math.min(1,t));
        return t*t*(3-2*t);
    }

    static void draw(Tessellator m,double radius,double age,double life,double detail) {
        if(age<0 || age>=life || radius<=0) return;
        double t=age*20/life,fade=1-ease((t-14)/6);
        int rays=detail>.4?24:16;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        m.startDrawingQuads();
        m.setBrightness(0xf000f0);
        for(int i=0;i<rays;i++) {
            double a=TAU*i/rays,dx=Math.cos(a),dz=Math.sin(a),n=MartyrCloudMesh.random(i+178);
            double end=radius*((i&1)==0?.956:.58+.22*n);
            double grow=ease((t+.4-n*1.5)/4.6);
            double breakUp=ease((t-11-2.5*n)/6.5);
            double height=(i%2==0?1.35+.95*n:.55+.72*n)*grow;
            double w=i%2==0?.19:.135;
            int steps=(int)Math.ceil(end*3.4);
            for(int j=1;j<=steps;j++) {
                double u=j/(double)steps;
                if(u>grow) break;
                double r=u*end,y=.052+u*u*.12;
                BlockFx.tile(m,r*dx,y,r*dz,.148,.148,j%3==0?0xffb53a:0xffea94,fade*.92);
                if(j%4==0) BlockFx.column(m,r*dx,.03,r*dz,.102,.102,y+.17*u*grow,0xffb52d,fade,false);
            }
            if(grow<.04) continue;
            int layers=detail>.40?8:5;
            for(int k=0;k<layers;k++) {
                double u=k/(double)layers;
                double r=end*(.77+.23*u)*grow;
                double size=w*(1-u*.78);
                double h=height*(1-breakUp);
                double lo=h*u,hi=h*(k+1)/layers;
                int color=k==layers-1?0xffffe0:k%3==0?0xffc54e:0xffe899;
                BlockFx.column(m,dx*r,lo,dz*r,size,size,hi,color,fade,false);
                if(detail>.4) BlockFx.column(m,dx*r-dz*size*.78,lo,dz*r+dx*size*.78,
                    size*.32,size*.32,hi,0xfffce1,fade,false);
            }
            if(breakUp<=0) continue;
            for(int k=0;k<(detail>.4?4:2);k++) {
                double r=end*(.81+.17*breakUp);
                double d=(k-1.5)*.33*breakUp;
                double y=Math.max(0,height*(.38+.19*k)+breakUp*(.76+.26*n)-3.6*breakUp*breakUp);
                double b=.078*(1-.54*breakUp);
                BlockFx.column(m,dx*r-d*dz,y,dz*r+d*dx,b,b,y+2*b,k%2==0?0xffb236:0xffffb4,fade,true);
            }
        }
        m.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        m.startDrawingQuads();
        m.setBrightness(0xf000f0);
        double r=radius*(1-Math.pow(1-ease(t/7),2));
        for(int i=0;i<64 && t<8;i++) {
            double a=i*TAU/64;
            BlockFx.tile(m,Math.rint(8*r*Math.cos(a))/8.,.08,Math.rint(8*r*Math.sin(a))/8.,
                .19,.19,0xffdd77,.65*(1-t/8));
        }
        m.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
