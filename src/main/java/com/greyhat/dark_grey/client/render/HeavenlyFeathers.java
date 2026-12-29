package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** 所有羽毛在一次绘制中完成。固定相位决定飘移和翻面的方向，远处只保留大羽片。 */
final class HeavenlyFeathers {
    private static final int MAX = 72;
    private static final double[] X = new double[MAX], Z = new double[MAX], OFFSET = new double[MAX];
    static {
        for (int i=0; i<MAX; i++) {
            double a=2.399963*i;
            double r=2.6+9.8*Math.sqrt((i*.754877666)%1);
            X[i]=r*Math.sin(a);
            Z[i]=r*Math.cos(a);
            OFFSET[i]=(i*.6180339887)%1;
        }
    }

    private static double ease(double a) {
        a=Math.max(0,Math.min(1,a));
        return a*a*(3-2*a);
    }

    static void draw(Tessellator m, double x,double y,double z, double viewAngle,
        double elapsed, double phase, double fade, double detail) {
        int count=(int)(MAX*detail);
        if (count==0 || fade<=0) return;
        double ca=Math.cos(viewAngle), sa=Math.sin(viewAngle);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        m.startDrawingQuads();
        m.setBrightness(0xf000f0);
        for (int i=0;i<count;i++) {
            double period=80+6*(i%6);
            double t=elapsed/period-OFFSET[i]*.69;
            if (t<0) continue;
            t-=Math.floor(t);
            double cycle=elapsed*.073+i*1.93;
            double px=x+X[i]+.86*Math.sin(cycle);
            double py=y+12.8-13.3*t+.28*Math.cos(cycle*1.55);
            double pz=z+Z[i]+.68*Math.sin(cycle*1.17);
            double d=px*px+py*py+pz*pz;
            double alpha=fade*ease(phase*3)*ease(t*8)*ease((1-t)*6)*ease((d-.55)/4);
            if (alpha<.008) continue;
            double length=(.47+.068*(i%6))*(1+Math.min(1,d/650)*.60);
            double angle=.84*Math.sin(.8*cycle)+.32*Math.cos(1.61*cycle);
            double flip=.2+.8*Math.abs(Math.sin(cycle*1.2));
            double c=Math.cos(angle),s=Math.sin(angle);
            // 纵向弯曲的羽轴，两侧羽片错开切口。外沿逐渐变透，根部露出金色细杆。
            for (int k=-1;k<=1;k+=2) {
                for (int j=0;j<7;j++) {
                    double u=j/7.0, v=(j+1)/7.0;
                    double U=u+(j>0 && (j+(k+1)/2)%3==0 ? .034 : 0);
                    double w=k*.158*flip*(k<0 ? .84 : 1);
                    double a=w*Math.pow(Math.max(0,Math.sin(U*Math.PI)),.75);
                    double b=w*Math.pow(Math.max(0,Math.sin(v*Math.PI)),.75);
                    int edge=k<0 ? 0xffd9ea : 0xc4ccff;
                    vertex(m,px,py,pz,ca,sa,c,s,length,u,0,0xfffaee,202*alpha);
                    vertex(m,px,py,pz,ca,sa,c,s,length,U+.55*Math.abs(a),a,edge,93*alpha);
                    vertex(m,px,py,pz,ca,sa,c,s,length,v+.55*Math.abs(b),b,edge,108*alpha);
                    vertex(m,px,py,pz,ca,sa,c,s,length,v,0,0xfffaee,202*alpha);
                }
            }
            for (int j=-1;j<5;j++) {
                double u=j/5.,v=u+.2;
                vertex(m,px,py,pz,ca,sa,c,s,length,u,-.012,0xffe2a6,183*alpha);
                vertex(m,px,py,pz,ca,sa,c,s,length,u,.012,0xffffef,195*alpha);
                vertex(m,px,py,pz,ca,sa,c,s,length,v,.012,0xffffef,195*alpha);
                vertex(m,px,py,pz,ca,sa,c,s,length,v,-.012,0xffe2a6,183*alpha);
            }
        }
        m.draw();
    }

    private static void vertex(Tessellator m,double x,double y,double z,double ca,double sa,double c,double s,
        double length,double u,double w,int color,double alpha) {
        double dx=length*(w+.3*u*(1-u)),dy=length*(u-.5);
        double side=c*dx-s*dy;
        m.setColorRGBA_I(color,(int)alpha);
        m.addVertex(x+ca*side,y+dx*s+dy*c,z+sa*side);
    }
}
