package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** Local XY geometry, +Z is the beam axis. Append to the caller's quad batch. */
final class AstralFx {
    static final double TAU = 2 * Math.PI;
    static final Tessellator T = Tessellator.instance;

    private AstralFx() {}

    static double ease(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    static void push(double x, double y, double z) {
        push(x,y,z,false);
    }

    static void pushSmooth(double x,double y,double z) {
        push(x,y,z,true);
    }

    private static void push(double x,double y,double z,boolean smooth) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
            | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT | (smooth ? GL11.GL_LIGHTING_BIT : 0));
        if (smooth) GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
    }

    static void pop() {
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    static void begin() {
        T.startDrawingQuads();
        T.setBrightness(0xF000F0);
    }

    static void color(int rgb, double alpha) {
        T.setColorRGBA_I(rgb, (int) (255 * Math.min(1, Math.max(0, alpha))));
    }

    static void v(double x, double y, double z) {
        T.addVertex(x, y, z);
    }

    // Flat annulus with separate inner and outer intensity, also used for glows.
    static void ring(double x, double y, double z, double in, double out, int n, int rgb, double a, double b) {
        double c = 1, s = 0, ca = Math.cos(TAU / n), sa = Math.sin(TAU / n);
        for (int i = 0; i < n; i++) {
            double u = c * ca - s * sa, w = c * sa + s * ca;
            color(rgb, a);
            v(x + in*c, y + in*s, z);
            v(x + in*u, y + in*w, z);
            color(rgb, b);
            v(x + out*u, y + out*w, z);
            v(x + out*c, y + out*s, z);
            c = u;
            s = w;
        }
    }

    static void kite(double x, double y, double z, double angle, double length, double width,
        int rgb, double alpha) {
        double c = Math.cos(angle), s = Math.sin(angle);
        color(rgb, alpha);
        v(x + length*c, y + length*s, z);
        v(x - width*s, y + width*c, z);
        v(x - length*c, y - length*s, z);
        v(x + width*s, y - width*c, z);
    }

    static void star(double x, double y, double z, double r, double angle, int rgb, double alpha) {
        kite(x, y, z, angle, r, r * .13, rgb, alpha);
        kite(x, y, z, angle + Math.PI / 2, r * .76, r * .13, rgb, alpha);
    }

    static void tube(double x, double z, double end, double r, double top, int n, int rgb, double a, double b) {
        double c = 1, s = 0, ca = Math.cos(TAU / n), sa = Math.sin(TAU / n);
        for (int i = 0; i < n; i++) {
            double u = c * ca - s * sa, w = c * sa + s * ca;
            color(rgb, a);
            v(x + r*c, r*s, z);
            v(x + r*u, r*w, z);
            color(rgb, b);
            v(x + top*u, top*w, end);
            v(x + top*c, top*s, end);
            c = u;
            s = w;
        }
    }
}
