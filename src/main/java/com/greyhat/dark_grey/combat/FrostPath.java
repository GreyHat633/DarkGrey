package com.greyhat.dark_grey.combat;

import net.minecraft.util.AxisAlignedBB;

/** World-space, immutable. Both the hit queries and the rendering use this same axis. */
public final class FrostPath {
    public static final int DRAW=1, BREAK=2, RETURN=3, RAISE=4, CUT=5, END=6;
    public static final int WINDOW=60, STEP=4, BURST=3*STEP, LIFT=8, RIFT=80, COOLDOWN=200;
    public static final double DASH_LENGTH=10, SCAR_RADIUS=1.5, CUT_LENGTH=18, CUT_RADIUS=3.5;
    public final double x,y,z,dx,dy,dz,length;

    public FrostPath(double x,double y,double z,double dx,double dy,double dz) {
        this.x=x; this.y=y; this.z=z;
        this.dx=dx; this.dy=dy; this.dz=dz;
        length=Math.sqrt(dx*dx+dy*dy+dz*dz);
    }
    public static double fraction(int i) { return (i+.5)/3; }
    public static int radius(int i) { return i+2; }
    public FrostPath point(double t) {
        return new FrostPath(x+t*dx,y+t*dy,z+t*dz,0,0,0);
    }
    public AxisAlignedBB bounds(double r) {
        return AxisAlignedBB.getBoundingBox(x-r,y-r,z-r,x+r,y+r,z+r).addCoord(dx,dy,dz);
    }
    private static double gap(double v,double a,double b) {
        return v<a?v-a:v>b?v-b:0;
    }
    public boolean hits(AxisAlignedBB box,double radius) {
        // Flat ends keep the 18-block strike from growing by two radii.
        if (length>0) {
            double dot=((box.minX+box.maxX)*.5-x)*dx+((box.minY+box.maxY)*.5-y)*dy+((box.minZ+box.maxZ)*.5-z)*dz;
            double extent=((box.maxX-box.minX)*Math.abs(dx)+(box.maxY-box.minY)*Math.abs(dy)
                +(box.maxZ-box.minZ)*Math.abs(dz))*.5;
            if (dot+extent<0 || dot-extent>length*length) return false;
        }
        // Minimise squared distance to the target's box along the line. A point is a spherical blast.
        double lo=0,hi=1;
        for(int i=0;i<19;i++) {
            double t=(lo+hi)*.5;
            double a=gap(x+dx*t,box.minX,box.maxX), b=gap(y+dy*t,box.minY,box.maxY), c=gap(z+dz*t,box.minZ,box.maxZ);
            if(a*a+b*b+c*c<=radius*radius+1e-8) return true;
            double slope=a*dx+b*dy+c*dz;
            if(slope==0) return false;
            if(slope<0) lo=t; else hi=t;
        }
        return false;
    }
}
