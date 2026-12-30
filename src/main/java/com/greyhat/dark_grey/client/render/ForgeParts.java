package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.FacetMesh.shade;

/** Authored in model pixels, with the main grip at (0,0,0). All solid geometry is baked on registration. */
final class ForgeParts {
    final FacetMesh mesh=new FacetMesh();
    static final int INK=0x1b182b,STEEL=0x506080,SILVER=0xb0c5df,GOLD=0xe79d3e,
        SUN=0xffdf82,IVORY=0xeed3a6,BONE=0xa87f61,EMBER=0xff531e,WHITE=0xfff2d3;
    static final double TAU=Math.PI*2;
    private static final double[] LIGHT={1.08,1.26,.95,.68,.51,.64,.82,.94};

    // Eight sided, closed tapered ferrule along an arbitrary axis, including the ends.
    void rod(int rgb,double x,double y,double z,double X,double Y,double Z,double r,double end) {
        double dx=X-x,dy=Y-y,dz=Z-z,len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(len<1e-6) return;
        dx/=len; dy/=len; dz/=len;
        double q=Math.hypot(dx,dy),ax=q<1e-6?1:dy/q,ay=q<1e-6?0:-dx/q;
        double bx=-dz*ay,by=dz*ax,bz=dx*ay-dy*ax;
        double a=0,b=0,c=0,d=0,e=0,f=0;
        for(int i=0;i<=8;i++) {
            double angle=(i+.5)*TAU/8,co=Math.cos(angle),si=Math.sin(angle);
            double u=ax*co+bx*si,v=ay*co+by*si,w=bz*si;
            double l=x+u*r,m=y+v*r,n=z+w*r,h=X+u*end,j=Y+v*end,k=Z+w*end;
            if(i>0) {
                mesh.face(shade(rgb,LIGHT[(i+3)%8]),a,b,c,l,m,n,h,j,k,d,e,f);
                if(r>0) mesh.face(shade(rgb,.74),a,b,c,l,m,n,x,y,z,x,y,z);
                if(end>0) mesh.face(shade(rgb,1.06),d,e,f,h,j,k,X,Y,Z,X,Y,Z);
            }
            a=l;b=m;c=n;d=h;e=j;f=k;
        }
    }
    void shaft(int col,double a,double b,double r,double r2) { rod(col,0,a,0,0,b,0,r,r2); }
    void band(int col,double y,double r,double h) { shaft(col,y,y+h,r,r); }
    void grip(double low,double high,double r,int wrap,int trim) {
        band(INK,low,r*.96,high-low);
        int n=Math.max(4,(int)Math.round((high-low)/.7));
        double h=(high-low)/n;
        for(int i=0;i<n;i++) {
            double y=low+i*h;
            shaft(i%3==0?shade(wrap,1.2):wrap,y,y+h*.92,r,r*1.065);
            for(int s=-1;s<=1;s+=2){
                double z=s*r*.984;
                mesh.face(shade(wrap,1.43),-r*.37,y+.04,z,r*.37,y+h*.64,z,r*.37,y+h*.88,z,-r*.37,y+h*.26,z);
            }
        }
        band(trim,low-.23,r*1.27,.31);
        band(trim,high-.12,r*1.27,.31);
    }
    // Faceted cabochon with an octagonal girdle. No intersecting paper sprites.
    void stone(int col,double x,double y,double z,double rx,double ry,double rz) {
        for(int i=0;i<8;i++) {
            double a=TAU*i/8,b=TAU*(i+1)/8;
            double u=rx*Math.cos(a),v=ry*Math.sin(a),U=rx*Math.cos(b),V=ry*Math.sin(b);
            for(int s=-1;s<=1;s+=2) {
                double depth=rz*s;
                mesh.face(shade(col,LIGHT[i]),x+u,y+v,z,x+U,y+V,z,
                    x+U*.55,y+V*.55,z+depth*.74,x+u*.55,y+v*.55,z+depth*.74);
                mesh.face(shade(col,LIGHT[(i+7)%8]*1.18),
                    x+u*.55,y+v*.55,z+depth*.74,x+U*.55,y+V*.55,z+depth*.74,
                    x-rx*.12,y+ry*.14,z+depth,x-rx*.12,y+ry*.14,z+depth);
            }
        }
    }
    // Raised metal rim with a hollow centre, in the XY plane.
    void rim(double x,double y,double z,double rx,double ry,double r,int col,int steps) {
        for(int i=0;i<steps;i++) {
            double a=i*TAU/steps,b=(i+1)*TAU/steps;
            int tint=shade(col,.91+.27*Math.sin(a+.5));
            for(int k=0;k<4;k++) {
                double u=k*TAU/4,v=(k+1)*TAU/4,d=r*Math.cos(u),e=r*Math.cos(v);
                double h=z+r*Math.sin(u),j=z+r*Math.sin(v);
                mesh.face(shade(tint,k==1||k==2?.68:1.12),
                    x+(rx+d)*Math.cos(a),y+(ry+d)*Math.sin(a),h,
                    x+(rx+d)*Math.cos(b),y+(ry+d)*Math.sin(b),h,
                    x+(rx+e)*Math.cos(b),y+(ry+e)*Math.sin(b),j,
                    x+(rx+e)*Math.cos(a),y+(ry+e)*Math.sin(a),j);
            }
        }
    }
    // Double bevel, highlighted edge, recessed fuller and spine. Each station sets Y, half width, half depth.
    void blade(int metal,int edge,int channel,double... rows) {
        double[] xs={-1,-.85,-.53,-.30,.30,.53,.85,1};
        double[] zs={0,.39,.88,1,1,.88,.39,0};
        int[] colors={edge,shade(metal,1.2),shade(metal,.58),channel,shade(metal,.78),metal,shade(edge,.8)};
        for(int n=3;n<rows.length;n+=3) {
            double a=rows[n-3],w=rows[n-2],h=rows[n-1],b=rows[n],W=rows[n+1],H=rows[n+2];
            for(int i=0;i<colors.length;i++) for(int s=-1;s<=1;s+=2) {
                double x=xs[i],u=xs[i+1],z=zs[i]*s,v=zs[i+1]*s;
                mesh.face(colors[i],x*w,a,z*h,u*w,a,v*h,u*W,b,v*H,x*W,b,z*H);
            }
        }
    }
    void quillons(int dark,int trim,int stone,double y,double reach,double hook) {
        for(int s=-1;s<=1;s+=2) {
            double x=s*reach;
            rod(dark,0,y,0,x*.68,y+.16,0,.82,.46);
            rod(trim,x*.22,y+.54,0,x*.71,y+.46,0,.19,.22);
            rod(trim,x*.62,y+.1,0,x,y+hook,0,.66,.07);
            stone(stone,x*.65,y+.12,0,.49,.53,.60);
        }
        stone(trim,0,y,0,1.26,1.53,.86);
        for(int s=-1;s<=1;s+=2) stone(stone,0,y,.76*s,.66,.94,.38);
    }
}
