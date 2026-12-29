package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** 本地晶体箭、浮游炮口和沿真实轨迹弯曲的光带。 */
final class ItanisLight {
    static final int SAVED = GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT
        | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_VIEWPORT_BIT | GL11.GL_TEXTURE_BIT;
    private static final double TAU = Math.PI * 2;
    private static final int IVORY = 0xfff8dd, GOLD = 0xffc659;

    static void setup() {
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    private static int light(int slot, boolean piercing) {
        return piercing ? 0xff3145 : slot >= 0 ? 0xffa426 : 0x49dcff;
    }

    private static void v(Tessellator t, double u, double r, double z, int rgb, double a) {
        t.setColorRGBA_I(rgb, (int) Math.min(255, Math.max(0, a)));
        t.addVertex(Math.cos(u) * r, Math.sin(u) * r, z);
    }

    private static void band(Tessellator t, double u, double end, double z, double r, double h, int c, double a) {
        v(t, u, r-h, z, c, a);
        v(t, end, r-h, z, c, a);
        v(t, end, r+h, z, c, a);
        v(t, u, r+h, z, c, a);
    }

    static void arrow(Tessellator t, double time, int slot, boolean hover, boolean piercing,
        boolean locked, double detail) {
        int color = light(slot, piercing);
        int edge = piercing ? 0x250f29 : slot >= 0 ? 0x99421b : 0x254877;
        int core = piercing ? 0xff7860 : IVORY;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        for (int i = 0; i < 4; i++) {
            double u = i * TAU / 4, n = u + TAU / 4;
            // 四棱箭杆与双重刃面
            v(t,u,.027,-.92,edge,185); v(t,n,.027,-.92,color,205);
            v(t,n,.042,.42,core,255); v(t,u,.042,.42,GOLD,245);
            v(t,u,0,1.04,core,255); v(t,u,.16,.27,GOLD,255);
            v(t,n,.088,.48,edge,255); v(t,n,0,1.04,core,255);
            v(t,u,0,.96,core,255); v(t,u,.119,.39,color,255);
            v(t,u,.033,.21,edge,255); v(t,u,0,.5,core,255);
            for (int k = 0; k < 3; k++) {
                double z = -.24 - k * .19;
                v(t,u,.02,z,core,255); v(t,u,.112 + k*.014,z-.28,GOLD,240);
                v(t,u,.16,z-.41,color,70); v(t,u,.022,z-.2,edge,220);
            }
        }
        t.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        for (int i = 0; i < 4; i++) {
            double u = i * TAU / 4;
            v(t,u,0,1.18,core,125); v(t,u,.29,.27,color,0);
            v(t,u,.14,-1.25,color,0); v(t,u,0,-.97,color,100);
            v(t,u,0,1.07,IVORY,235); v(t,u,.169,.266,GOLD,230);
            v(t,u,.145,.308,color,140); v(t,u,0,.98,IVORY,230);
        }
        // 双层刻度环、星芒与追踪螺旋
        int steps = detail > .4 ? 48 : 24;
        double spin = time * .044;
        if (hover || locked || piercing) {
            double r = hover ? .32 + .012 * Math.sin(time * .21) : .175;
            double z = hover ? -.27 : .19;
            for (int i = 0; i < steps; i++) {
                double u = spin + TAU * i / steps, n = u + TAU / steps;
                band(t,u,n,z,r,.009,GOLD,220);
                band(t,u,n,z,r,.038,color,38);
                if (i % (steps / 4) < steps / 6) band(t,-u,-n,z-.095,r*.8,.007,core,190);
                if (i % (steps / 4) == 0) {
                    v(t,u,r*.68,z,core,235); v(t,u-.1,r,z,GOLD,225);
                    v(t,u,r*1.37,z,color,145); v(t,u+.1,r,z,GOLD,225);
                } else if (hover && i % 2 == 0) {
                    band(t,u,u+.035,z,r+.039,.016,IVORY,190);
                }
            }
        }
        if (detail > 0) {
            int bands = hover ? 1 : 2;
            for (int i = 0; i < steps; i++) {
                double f = (double) i / steps, g = (i+1.) / steps;
                double u = f * TAU * 1.28 - spin * 2, n = g * TAU * 1.28 - spin * 2;
                double h = hover ? .35 : .225;
                for (int j = 0; j < bands; j++, u += Math.PI, n += Math.PI) {
                    int c = j == 0 ? color : GOLD;
                    double alpha = 180 * Math.sin(f * Math.PI);
                    v(t,u,h*f,.53-1.89*f,c,alpha); v(t,n,h*g,.53-1.89*g,c,alpha);
                    v(t,n,h*g+.016,.53-1.89*g,core,alpha); v(t,u,h*f+.016,.53-1.89*f,core,alpha);
                }
            }
        }
        t.draw();
    }

    // Camera-facing ribbons join consecutive samples. The tail fades to zero at both edges.
    static void trail(Tessellator t, double[] p, int count, double ox, double oy, double oz,
        double cx, double cy, double cz, double time, int slot, boolean piercing, double detail) {
        int color = light(slot, piercing);
        double size = piercing ? .37 : slot == -2 ? .13 : .21;
        count = Math.min(count, detail > .4 ? 7 : 4);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        t.startDrawingQuads();
        t.setBrightness(0xf000f0);
        double x = 0, y = 0, z = 0, ux = 0, uy = 0, uz = 0;
        for (int i = 0; i < count; i++) {
            double X = p[3*i]-ox, Y = p[3*i+1]-oy, Z = p[3*i+2]-oz;
            double a = (Y-y)*(cz+z) - (Z-z)*(cy+y), b = (Z-z)*(cx+x) - (X-x)*(cz+z);
            double c = (X-x)*(cy+y) - (Y-y)*(cx+x);
            double len = Math.sqrt(a*a + b*b + c*c);
            if (len < .00001) continue;
            if (a*ux + b*uy + c*uz < 0) len = -len;
            a /= len; b /= len; c /= len;
            if (ux == 0 && uy == 0 && uz == 0) { ux=a; uy=b; uz=c; }
            double f = 1 - (double)i/count, g = 1 - (i+1.)/count;
            for (int layer = 0; layer < 3; layer++) {
                double width = size * (layer == 2 ? .145 : layer == 0 ? 1 : -1);
                double inner = layer == 2 ? -width : 0;
                int rgb = layer == 2 ? IVORY : color;
                t.setColorRGBA_I(rgb, (int)(168*f*f));
                t.addVertex(x+ux*inner*f,y+uy*inner*f,z+uz*inner*f);
                t.setColorRGBA_I(rgb, (int)(168*g*g));
                t.addVertex(X+a*inner*g,Y+b*inner*g,Z+c*inner*g);
                t.setColorRGBA_I(rgb, layer == 2 ? (int)(172*g*g) : 0);
                t.addVertex(X+a*width*g,Y+b*width*g,Z+c*width*g);
                t.setColorRGBA_I(rgb, layer == 2 ? (int)(172*f*f) : 0);
                t.addVertex(x+ux*width*f,y+uy*width*f,z+uz*width*f);
            }
            if (detail > .3) {
                double k = size * Math.sin(i*2.2 + time*.25);
                t.setColorRGBA_I(GOLD,(int)(200*f));
                t.addVertex(x+ux*k,y+uy*k,z+uz*k);
                t.addVertex(x+ux*(k+.036),y+uy*(k+.036),z+uz*(k+.036));
                t.setColorRGBA_I(color,0);
                t.addVertex(X+a*k,Y+b*k,Z+c*k);
                t.addVertex(X+a*(k-.04),Y+b*(k-.04),Z+c*(k-.04));
            }
            x=X; y=Y; z=Z; ux=a; uy=b; uz=c;
        }
        t.draw();
    }
}
