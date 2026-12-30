package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;

/** Axis-aligned fragments appended to the current batch, in world coordinates. */
final class BlockFx {
    private BlockFx() {}

    static void tile(Tessellator m,double x,double y,double z,double w,double d,int rgb,double alpha) {
        if(alpha<=0 || w<=0 || d<=0) return;
        m.setColorRGBA_I(rgb,(int)(255*Math.min(1,alpha)));
        m.addVertex(x-w,y,z-d); m.addVertex(x-w,y,z+d);
        m.addVertex(x+w,y,z+d); m.addVertex(x+w,y,z-d);
    }

    static void column(Tessellator m,double x,double lo,double z,double w,double d,double hi,
                       int rgb,double alpha,boolean bottom) {
        if(hi<=lo || alpha<=0 || w<=0 || d<=0) return;
        int a=(int)(255*Math.min(1,alpha));
        if(bottom) tile(m,x,lo,z,w,d,FacetMesh.shade(rgb,.56),alpha);
        m.setColorRGBA_I(FacetMesh.shade(rgb,.74),a);
        for(int s=-1;s<=1;s+=2) {
            double p=x+w*s;
            m.addVertex(p,lo,z-d); m.addVertex(p,lo,z+d);
            m.addVertex(p,hi,z+d); m.addVertex(p,hi,z-d);
        }
        m.setColorRGBA_I(rgb,a);
        for(int s=-1;s<=1;s+=2) {
            double p=z+d*s;
            m.addVertex(x-w,lo,p); m.addVertex(x+w,lo,p);
            m.addVertex(x+w,hi,p); m.addVertex(x-w,hi,p);
        }
        tile(m,x,hi,z,w,d,FacetMesh.shade(rgb,1.16),alpha);
    }
}
