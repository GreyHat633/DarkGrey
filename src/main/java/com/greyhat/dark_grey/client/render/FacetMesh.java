package com.greyhat.dark_grey.client.render;

import java.util.Arrays;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** Immutable after construction. Coordinates are in model pixels, one batch per moving part. */
final class FacetMesh {
    private double[] xyz = new double[384];
    private int[] colors = new int[32];
    private int faces;

    static int shade(int color, double light) {
        int r = (int)Math.min(255,(color>>16 & 255)*light);
        int g = (int)Math.min(255,(color>>8 & 255)*light);
        int b = (int)Math.min(255,(color & 255)*light);
        return (r<<16)|(g<<8)|b;
    }

    void face(int rgb, double... p) {
        if (p.length != 12) throw new IllegalArgumentException("Expected one quad");
        if (faces == colors.length) {
            xyz = Arrays.copyOf(xyz,xyz.length*2);
            colors = Arrays.copyOf(colors,colors.length*2);
        }
        System.arraycopy(p,0,xyz,faces*12,12);
        colors[faces++] = rgb;
    }

    void box(int rgb,double x,double y,double z,double w,double h,double d) {
        double u=x+w, v=y+h, q=z+d;
        face(rgb,x,y,z,x,v,z,u,v,z,u,y,z);
        face(shade(rgb,.93),u,y,q,u,v,q,x,v,q,x,y,q);
        face(shade(rgb,.79),x,y,q,x,v,q,x,v,z,x,y,z);
        face(shade(rgb,.88),u,y,z,u,v,z,u,v,q,u,y,q);
        face(shade(rgb,1.14),x,v,z,x,v,q,u,v,q,u,v,z);
        face(shade(rgb,.63),x,y,q,x,y,z,u,y,z,u,y,q);
    }

    static void push() {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_POLYGON_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
    }

    void draw() { draw(1); }

    void draw(double alpha) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setBrightness(0xF000F0);
        int j = 0;
        for (int i=0;i<faces;i++) {
            t.setColorRGBA_I(colors[i],(int)(255*Math.min(1,Math.max(0,alpha))));
            for (int k=0;k<4;k++,j+=3) t.addVertex(xyz[j],xyz[j+1],xyz[j+2]);
        }
        t.draw();
    }
}
