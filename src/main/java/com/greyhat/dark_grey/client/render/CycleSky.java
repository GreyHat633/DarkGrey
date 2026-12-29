package com.greyhat.dark_grey.client.render;

import java.util.Random;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** 星空仅绘制在没有写入场景深度的像素上。静态星位和云带不随帧重新生成。 */
final class CycleSky {
    private static final int W = 112, H = 32;
    private static final double TAU = Math.PI * 2;
    private static final Point[] DOME = new Point[(W+1)*(H+1)];
    private static final Point[] STARS = new Point[2600];

    private static final class Point {
        final double x, y, z, cos, sin, up, side, radius;
        final int color;
        Point(double azimuth, double h, double r, int c) {
            sin = Math.sin(azimuth);
            cos = Math.cos(azimuth);
            up = Math.sqrt(Math.max(0, 1 - h*h));
            side = h;
            x = sin * up * 14;
            z = cos * up * 14;
            y = h * 14;
            color = c;
            radius = r;
        }
        void vertex(Tessellator t, double u, double v) {
            t.addVertex(x + cos*u - sin*side*v, y + up*v, z - sin*u - cos*side*v);
        }
    }

    static {
        Random random = new Random(0x7cc12eL);
        for (int j = 0; j <= H; j++) {
            double h = Math.sin(-.52 + (Math.PI*.5 + .52) * j/H);
            for (int i = 0; i <= W; i++) {
                double a = TAU*i/W;
                double cloud = 0;
                // Several sine octaves on the sphere avoid a seam at the north pole.
                double x = Math.cos(a) * Math.sqrt(1-h*h), z = Math.sin(a) * Math.sqrt(1-h*h);
                for (int k = 1; k <= 8; k *= 2) {
                    cloud += Math.sin((x*5 + h*9 + z*3)*k + Math.cos((z*8 - h*3)*k)*1.8)
                        * Math.cos((z*7 - h*5 + x*2)*k)/k;
                }
                double d = h-.37-.31*x+.14*z + .08*cloud;
                double mist = Math.exp(-d*d*18) * (.62 + cloud*.27) + .11*(1+cloud);
                int color = ((int)(6+mist*38)<<16) | ((int)(9+mist*34)<<8) | (int)(29+mist*75);
                DOME[j*(W+1)+i] = new Point(a,h,0,color);
            }
        }
        for (int i = 0; i < STARS.length; i++) {
            double a = random.nextDouble()*TAU, h = random.nextDouble()*1.24-.24;
            double r = .011 + Math.pow(random.nextDouble(), 5)*.021;
            int color = i%7 == 0 ? 0xffcdde : i%3 == 0 ? 0x9bc3ff : 0xedeaff;
            STARS[i] = new Point(a, h, r, color);
        }
    }

    private static double gradient(Point p, double phase, double delay) {
        double f = (phase - .235*(1-p.side) - delay)/.63;
        f = Math.max(0,Math.min(1,f));
        return f*f*(3-2*f);
    }

    private static void sky(Tessellator t, Point p, double phase, double fade) {
        double opacity = gradient(p,phase,0)*fade;
        t.setColorRGBA_I(p.color,(int)(254*opacity*Math.min(1,Math.max(0,(p.side+.47)*2.9))));
        p.vertex(t,0,0);
    }

    private static void flare(Tessellator t, Point p, double length, int a) {
        for (int i = 0; i < 4; i++) {
            double h = i < 2 ? .014 : 0, v = i < 2 ? 0 : .014;
            double sign = i%2 == 0 ? 1 : -1;
            t.setColorRGBA_I(0xfffaff,a);
            p.vertex(t,-h,-v);
            p.vertex(t,h,v);
            t.setColorRGBA_I(p.color,0);
            p.vertex(t,sign*v*length*64,sign*h*length*84);
            p.vertex(t,sign*v*length*64,sign*h*length*84);
        }
    }

    static void draw(Tessellator t, double phase, double time, double detail, double fade) {
        GL11.glPushAttrib(GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_VIEWPORT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthRange(1,1);
            GL11.glRotated(time*.017,0,1,0);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            t.startDrawingQuads();
            t.setBrightness(0xf000f0);
            for (int j = 0; j < H; j++) {
                for (int i = 0; i < W; i++) {
                    int q = j*(W+1) + i;
                    sky(t,DOME[q],phase,fade); sky(t,DOME[q+1],phase,fade);
                    sky(t,DOME[q+W+2],phase,fade); sky(t,DOME[q+W+1],phase,fade);
                }
            }
            t.draw();
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            t.startDrawingQuads();
            t.setBrightness(0xf000f0);
            for (int i = 0; i < (int)(600+detail*2000); i++) {
                Point p = STARS[i];
                double r = p.radius;
                double bright = fade*gradient(p,phase,r > .026 ? 0 : .073)*(.75 + .25*Math.sin(time*.077 + i*3.9));
                t.setColorRGBA_I(p.color, (int)(250*bright));
                p.vertex(t,-r,0); p.vertex(t,0,-r); p.vertex(t,r,0); p.vertex(t,0,r);
                if (r < .023) continue;
                for (int n = 0; n < 8; n++) {
                    double u = n*TAU/8, v = (n+1)*TAU/8;
                    double h = r * (i%3 == 0 ? 12 : 5);
                    t.setColorRGBA_I(p.color,(int)(72*bright));
                    p.vertex(t,0,0);
                    t.setColorRGBA_I(p.color,0);
                    p.vertex(t,Math.sin(u)*h,Math.cos(u)*h);
                    p.vertex(t,Math.sin(v)*h,Math.cos(v)*h);
                    p.vertex(t,0,0);
                }
                if (i%3 == 0) {
                    flare(t,p,r*12*bright,(int)(242*bright));
                }
            }
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
