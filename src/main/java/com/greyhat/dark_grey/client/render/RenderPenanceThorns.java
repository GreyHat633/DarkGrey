package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.entity.EntityPenanceThorns;

/** 沿地面绽开后向上挑起的金刺。亮面、刃脊、外晕都沿同一条曲线。 */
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

    static void draw(Tessellator mesh, double radius, double age, double life, double detail) {
        double time = 20*age/life, fade = 1-ease((time-13)/7);
        if (time < 0 || fade <= 0) return;
        int segments = detail > .45 ? 14 : 9;
        for (int layer=0;layer<2;layer++) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,layer == 0 ? GL11.GL_ONE_MINUS_SRC_ALPHA : GL11.GL_ONE);
            mesh.startDrawingQuads();
            mesh.setBrightness(0xf000f0);
            for (int i=0;i<32;i++) {
                boolean longRay = (i&1) == 0;
                double delay = longRay ? (i%3)*.22 : .95+(i%5)*.21;
                double grow = 1-Math.pow(1-ease((time+.45-delay)/5.4),2);
                if (grow < .001) continue;
                double theta = TAU*i/32+.033*Math.sin(i*2.51);
                double dx = Math.cos(theta), dz = Math.sin(theta);
                double length = radius * (longRay ? .975+.025*Math.cos(i*2.7) : .55+.16*Math.sin(i*2.1));
                double height = (longRay ? 1.62+.68*Math.cos(i*1.86) : .71+.39*Math.sin(i*1.32))
                    * Math.min(1,radius/3.5);
                double width = Math.min(.135,radius*.027) * (longRay ? 1 : .68);
                double bend = .21*Math.cos(i*1.77);
                double end = grow*(.65+.35*fade);
                double intensity = fade*ease(grow*3);
                double x=dx*.15, z=dz*.15, y=.09, w=width*.7;
                for (int j=1;j<=segments;j++) {
                    double u = end*j/segments;
                    double r = .15+(length-.15)*u;
                    double k = bend*u*u;
                    double X = dx*r-dz*k, Z = dz*r+dx*k;
                    double Y = .09 + height*(.18*u+.3*u*u+.52*u*u*u)*fade;
                    double W = width*(.70+.55*Math.sin(Math.PI*u))*(1-u*u);
                    if (j==segments) W=0;
                    double a=intensity*(1-.16*u);
                    if (layer==0) {
                        // 菱形截面，即使从侧面或高空俯视也能看清尖端。
                        face(mesh,x,y,z,X,Y,Z,dx,dz,w,W,-1,0,0,1,0xe89431,0xfffccc,242*a);
                        face(mesh,x,y,z,X,Y,Z,dx,dz,w,W,0,1,1,0,0xffffeb,0xffbb42,252*a);
                        face(mesh,x,y,z,X,Y,Z,dx,dz,w,W,-1,0,0,-1,0xffc458,0xc8751c,211*a);
                        face(mesh,x,y,z,X,Y,Z,dx,dz,w,W,0,-1,1,0,0xe69329,0xffdd77,216*a);
                    } else {
                        double brightness = a*(.22+.68*ease(u*2.1))*(.86+.14*Math.cos(time*.57-i));
                        for (int sign=-1;sign<=1;sign+=2) {
                            face(mesh,x,y,z,X,Y,Z,dx,dz,w,W,0,0,3.15*sign,0,0xffed96,0xffbf39,119*brightness,true);
                            face(mesh,x,y,z,X,Y,Z,dx,dz,w,W,0,0,0,3.15*sign,0xffed96,0xffbf39,122*brightness,true);
                        }
                    }
                    x=X; y=Y; z=Z; w=W;
                }
            }
            if (layer==1 && time < 8) {
                double f = time/8, r = radius*(1-Math.pow(1-f,3));
                for (int i=0;i<80;i++) {
                    double a=i*TAU/80, b=(i+1)*TAU/80;
                    double inner = Math.max(0,r-.65);
                    mesh.setColorRGBA_I(0xffbf44,0);
                    mesh.addVertex(Math.cos(a)*inner,.06,Math.sin(a)*inner);
                    mesh.addVertex(Math.cos(b)*inner,.06,Math.sin(b)*inner);
                    mesh.setColorRGBA_I(0xffefb4,(int)(158*(1-f)));
                    mesh.addVertex(Math.cos(b)*r,.09,Math.sin(b)*r);
                    mesh.addVertex(Math.cos(a)*r,.09,Math.sin(a)*r);
                }
            }
            mesh.draw();
        }
    }

    private static void face(Tessellator m,double x,double y,double z,double X,double Y,double Z,
        double dx,double dz,double w,double W,double s,double h,double S,double H,int color,int edge,double alpha) {
        face(m,x,y,z,X,Y,Z,dx,dz,w,W,s,h,S,H,color,edge,alpha,false);
    }

    private static void face(Tessellator m,double x,double y,double z,double X,double Y,double Z,
        double dx,double dz,double w,double W,double s,double h,double S,double H,int color,int edge,double alpha,boolean glow) {
        m.setColorRGBA_I(color,(int)alpha);
        m.addVertex(x-dz*s*w,y+h*w,z+dx*s*w);
        m.addVertex(X-dz*s*W,Y+h*W,Z+dx*s*W);
        m.setColorRGBA_I(edge,glow ? 0 : (int)alpha);
        m.addVertex(X-dz*S*W,Y+H*W,Z+dx*S*W);
        m.addVertex(x-dz*S*w,y+H*w,z+dx*S*w);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
