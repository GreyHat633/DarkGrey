package com.greyhat.dark_grey.client.render;

import java.util.Arrays;

/**
 * Construction-time model grid. Coordinates describe pixel centres relative
 * to the existing wrist pivot. Zero is air, and box endpoints are inclusive.
 * Only the merged outer quads survive in the renderer.
 */
final class VoxelGrid {
    private final int[] min, size, stride, cells;
    private final double step;
    private static final double[] SHADE = {.86, .95, .60, 1.12, .89, 1};

    VoxelGrid(double step, int x0,int x1,int y0,int y1,int z0,int z1) {
        this.step=step;
        min=new int[]{x0,y0,z0};
        size=new int[]{x1-x0+1,y1-y0+1,z1-z0+1};
        stride=new int[]{1,size[0],size[0]*size[1]};
        cells=new int[stride[2]*size[2]];
    }

    void pixel(int color, int x, int y, int z) {
        cells[index(x,y,z)]=color;
    }

    private int index(int x,int y,int z) {
        x-=min[0];
        y-=min[1];
        z-=min[2];
        if(x<0 || y<0 || z<0 || x>=size[0] || y>=size[1] || z>=size[2])
            throw new IllegalArgumentException("Pixel outside model grid");
        return x+y*stride[1]+z*stride[2];
    }

    void box(int color, int x0,int y0,int z0, int x1,int y1,int z1) {
        int x=Math.min(x0,x1), length=Math.abs(x1-x0)+1;
        index(x+length-1,y1,z1);
        for(int z=Math.min(z0,z1);z<=Math.max(z0,z1);z++)
            for(int y=Math.min(y0,y1);y<=Math.max(y0,y1);y++) {
                int from=index(x,y,z);
                Arrays.fill(cells,from,from+length,color);
            }
    }

    // At each cut through the model, group visible pixels into flat patches.
    void bake(FacetMesh out) {
        for(int axis=0;axis<3;axis++) {
            int u=(axis+1)%3, v=(axis+2)%3, width=size[u], height=size[v];
            int[] mask=new int[width*height];
            for(int sign=-1;sign<=1;sign+=2) {
                double light=SHADE[axis*2+(sign>0?1:0)];
                for(int layer=0;layer<size[axis];layer++) {
                    boolean border=layer+sign<0 || layer+sign>=size[axis];
                    for(int y=0;y<height;y++) {
                        int at=layer*stride[axis]+y*stride[v];
                        for(int x=0;x<width;x++,at+=stride[u])
                            mask[y*width+x]=border || cells[at+sign*stride[axis]]==0 ? cells[at] : 0;
                    }
                    for(int i=0;i<mask.length;i++) {
                        int color=mask[i];
                        if(color==0) continue;
                        int x=i%width, y=i/width, w=1, h=1;
                        while(x+w<width && mask[i+w]==color) w++;
                        rows: while(y+h<height) {
                            for(int k=0;k<w;k++)
                                if(mask[i+h*width+k]!=color) break rows;
                            h++;
                        }
                        for(int k=0;k<h;k++)
                            Arrays.fill(mask,i+k*width,i+k*width+w,0);
                        double[] p=new double[12];
                        for(int k=0;k<4;k++) {
                            int corner=sign>0 ? k : (4-k)%4;
                            p[3*k+axis]=(min[axis]+layer+sign*.5)*step;
                            p[3*k+u]=(min[u]+x-.5+(corner==1 || corner==2?w:0))*step;
                            p[3*k+v]=(min[v]+y-.5+(corner>=2?h:0))*step;
                        }
                        out.face(FacetMesh.shade(color,light),p);
                    }
                }
            }
        }
    }
}
