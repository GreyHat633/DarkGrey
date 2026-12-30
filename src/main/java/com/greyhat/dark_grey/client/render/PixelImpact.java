package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;
import static com.greyhat.dark_grey.client.render.BlockFx.*;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

/** 确认命中时才播放。每组目标一次提交，远处仅保留轮廓。 */
final class PixelImpact {
    private PixelImpact() {}

    static void draw(WeaponBurstMessage m,double x,double y,double z,double t) {
        push(x,y,z);
        try {
            double detail=RenderRedSunFireball.density();
            boolean near=x*x+y*y+z*z<24*24;
            begin();
            for(int i=0;i<m.count;i++) {
                int k=4*i;
                double u=m.data[k],v=m.data[k+1],w=m.data[k+2],s=m.data[k+3];
                if(m.kind==WeaponBurstMessage.ASH_DETONATION) collapse(u,v,w,t,s);
                else if(m.kind==WeaponBurstMessage.PARRY_GLASS) glass(u,v,w,t,s);
                else slash(u,v,w,t,s);
                int count=near?(int)(detail*(m.count>8?5:14)):2;
                for(int n=0;n<count;n++) {
                    double a=n*2.4+k,rad=s*(.25+ease(t)*(1+.53*Math.sin(5*a)));
                    double dx=u+rad*Math.cos(a),dz=w+.62*rad*Math.sin(a);
                    double dy=v+s*(Math.sin(a*3)*t+.9*t-1.12*t*t);
                    double r=(.028+.034*(n%3))*s*(1-t*.62);
                    int c=m.kind==WeaponBurstMessage.SCYTHE_HIT?(n%3==0?0xff9268:0xbb113e):
                        n%3==0?0x9864ff:0x71d2ff;
                    column(T,dx,dy-r,dz,r,r,dy+1.5*r,c,1-ease(t),true);
                }
            }
            T.draw();
        } finally {pop();}
    }

    private static void collapse(double x,double y,double z,double t,double r) {
        double pull=1-ease((t-.12)/.49),a=ease(t*8)*(1-ease((t-.52)/.48));
        double size=r*(.18+.92*pull+.63*Math.sin(Math.PI*ease((t-.56)/.44)));
        for(int s=-1;s<=1;s+=2) for(int j=1;j<=7;j++) {
            double d=s*j*size/8,b=size*(j<3?.096:.061);
            int c=j<3?0xf4ffff:j<6?0x79cfff:0x975aff;
            column(T,x+d,y-b,z,b,b,y+b,c,a,true);
            column(T,x,y-b,z+d,b,b,y+b,c,a,true);
            column(T,x,y+1.26*d-b,z,b,b,y+1.26*d+b,c,a,true);
        }
        for(int j=0;j<12;j++) {
            double ang=j*TAU/12+t*2.7,d=r*(1.34*pull+.08);
            double q=y+r*.5*pull*Math.sin(ang*2);
            column(T,x+d*Math.cos(ang),q-.06,z+d*Math.sin(ang),.05,.05,q+.06,0x866aff,a,true);
        }
    }

    private static void glass(double x,double y,double z,double t,double r) {
        double a=1-ease((t-.22)/.78);
        for(int i=0;i<9;i++) {
            double ang=TAU*i/9;
            for(int j=0;j<6;j++) {
                double k=.13*j+.39*ease(t),h=ang+.13*(j%2);
                double dx=x+r*Math.cos(h)*k,dz=z+r*Math.sin(h)*k;
                double dy=y+r*(j-2.4)*.17*Math.sin(ang*2.1);
                double b=.039*r*(1.54-.16*j);
                column(T,dx,dy-b,dz,b,b,dy+b,j<2?0xf3fdff:j%2==0?0x779eff:0xb673ff,a,true);
            }
        }
    }

    private static void slash(double x,double y,double z,double t,double r) {
        double a=1-ease(t);
        for(int i=-6;i<=6;i++) {
            double s=i*r/7,h=y+.43*s,b=r*(.085-.007*Math.abs(i));
            column(T,x+s,h-b,z,b,b,h+b,i%3==0?0xffc4a0:0xed2347,a,true);
            column(T,x,h-b,z-s,b,b,h+b,0xb7113b,a,true);
        }
    }
}
