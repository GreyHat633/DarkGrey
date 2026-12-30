package com.greyhat.dark_grey.client.render;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.combat.FrostPath;
import static com.greyhat.dark_grey.combat.FrostPath.*;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

/** Local axes: Z follows the original attack, X traces the edge, Y is the aperture. */
final class FrostRift {
    private static final int WHITE=0xf6ffff, BLUE=0x338aff, ICE=0x81eaff;
    private static double hash(int i) { return ((i*7919+1931)&1023)/1024.; }
    static void draw(FrostEffects.Motion m,float pt,World world,double x,double y,double z) {
        FrostPath path=m.message.path;
        double age=m.age(pt);
        if(m.phase==RAISE) {
            pushSmooth(path.x-x,path.y-y,path.z-z);
            try {
                begin();
                for(int i=0;i<22;i++){
                    double u=ease(age/LIFT),a=i*2.4+u*1.2,r=.49+(1-u)*.7;
                    kite(r*Math.cos(a),-.9+u*2.3*hash(i),r*Math.sin(a),TAU/4,.13,.017,ICE,.73*u);
                }
                T.draw();
            } finally {pop();}
            return;
        }
        if(m.phase==RETURN) {
            if(m.echo==null || age>=12) return;
            path=m.echo.message.path;
        }
        double px=path.x-x,py=path.y-y,pz=path.z-z;
        if(px*px+py*py+pz*pz>96*96 || path.length<.01) return;
        boolean cut=m.phase==CUT;
        pushSmooth(px,py,pz);
        try {
            GL11.glRotated(Math.toDegrees(Math.atan2(path.dx,path.dz)),0,1,0);
            GL11.glRotated(-Math.toDegrees(Math.atan2(path.dy,Math.hypot(path.dx,path.dz))),1,0,0);
            GL11.glRotatef(cut?45:12,0,0,1);
            if(cut) tear(age,path.length);
            else stroke(m.phase,age,path.length);
        } finally {pop();}
        if(m.phase==DRAW || m.phase==BREAK && m.echo!=null) {
            FrostEffects.Motion initial=m.phase==DRAW?m:m.echo;
            double a=initial.age(pt);
            if(a>=WINDOW || initial.message.marks==null) return;
            for(int id:initial.message.marks) {
                Entity e=world.getEntityByID(id);
                if(e==null || e.isDead || e.isInvisible()) continue;
                double u=e.lastTickPosX+(e.posX-e.lastTickPosX)*pt-x;
                double v=e.lastTickPosY+(e.posY-e.lastTickPosY)*pt-e.yOffset+e.height+.26-y;
                double w=e.lastTickPosZ+(e.posZ-e.lastTickPosZ)*pt-z;
                pushSmooth(u,v+.04*Math.sin(a*.21),w);
                try {
                    GL11.glRotated(Math.toDegrees(Math.atan2(u,w)),0,1,0);
                    begin();
                    double f=ease((WINDOW-a)/7);
                    ring(0,0,0,.159,.194,4,ICE,f,.68*f);
                    kite(0,0,0,TAU/4,.11,.038,WHITE,f);
                    star(0,.19,0,.052,0,ICE,f);
                    T.draw();
                } finally {pop();}
            }
        }
    }
    private static void strip(double x,double y,double z,double xx,double yy,double zz,double w,double w2,
                              int rgb,double a,double b) {
        color(rgb,a);v(x,y-w,z);v(x,y+w,z);
        color(rgb,b);v(xx,yy+w2,zz);v(xx,yy-w2,zz);
    }
    static void stroke(int phase,double age,double length) {
        double f=phase==DRAW?ease((WINDOW-age)/10):phase==RETURN?ease(1-age/9):1;
        double hit=phase==DRAW?ease(1-age/7):phase==RETURN?ease(1-age/8):.36;
        begin();
        for(int j=0;j<9;j++) {
            double d=(j-4)*SCAR_RADIUS/4;
            for(int i=0;i<18;i++) {
                double a=i/18.,b=(i+1)/18.;
                double xa=d*(.66+.34*Math.sin(a*Math.PI)),xb=d*(.66+.34*Math.sin(b*Math.PI));
                double ya=.026*Math.sin(age*.21+a*14+j)+d*.042;
                double yb=.026*Math.sin(age*.21+b*14+j)+d*.042;
                double strength=f*(j==4?.92:j==0||j==8?.55:.14+.12*Math.sin(age*.16+j));
                double alpha=strength*ease((a+.02)*6)*ease((1-a)*6);
                double beta=strength*ease(b*6)*ease((1-b+.02)*6);
                strip(xa,ya,a*length,xb,yb,b*length,.026+hit*.035,.022+hit*.035,
                    j==4?WHITE:ICE,alpha,beta);
                strip(xa,ya,a*length,xb,yb,b*length,.19,.19,BLUE,.23*alpha,.23*beta);
                color(BLUE,f*(.025+.045*hit));v(xa,ya,a*length);v(xb,yb,b*length);
                v(xb+.25,yb+.01,b*length);v(xa+.25,ya+.01,a*length);
            }
        }
        for(int i=0;i<35;i++) {
            double u=(hash(i)+age*.003)%1;
            star((hash(i*9)-.5)*2.9,.18*Math.sin(i+age*.12),length*u,.065+hit*.08,age*.06+i,ICE,
                f*(.35+.3*Math.sin(age*.26+i)));
        }
        T.draw();
        if(phase==BREAK || phase==RETURN) {
            for(int i=0;i<3;i++) {
                double elapsed=age+(phase==RETURN?BURST:0)-i*STEP;
                if(elapsed>=0 && elapsed<10) burst(fraction(i)*length,radius(i),elapsed);
            }
            if(phase==RETURN) for(int i=0;i<4;i++) burst((i+.5)*length/4,SCAR_RADIUS,age);
        }
    }
    private static void burst(double z,double radius,double age) {
        double k=Math.min(1,age/10),r=radius*(1-Math.pow(1-k,3)),a=1-ease(k);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(0,0,z);
            for(int i=0;i<3;i++) {
                GL11.glRotated(i==0?0:68,i==1?1:0,i==2?1:0,0);
                begin();
                ring(0,0,0,r*.79,r,32,BLUE,0,.36*a);
                ring(0,0,0,r,r+.054,32,ICE,.85*a,0);
                for(int j=0;j<10;j++) {
                    double u=j*TAU/10+i*2.17,off=r*(.34+.64*hash(i*14+j));
                    kite(Math.cos(u)*off,Math.sin(u)*off,0,u,.07+radius*.2*a,.03+.018*a,j%3==0?WHITE:ICE,.83*a);
                }
                if(i==0) star(0,0,0,radius*a,.37,WHITE,a*.78);
                T.draw();
            }
        } finally {GL11.glPopMatrix();}
    }
    // A dark folded interior behind the bright bevel gives the tear thickness even in daylight.
    private static double fracture(double u,int i,double t) {
        return (.12*Math.sin(12*u+.025*t)+.105*(hash(i*7)-.5))*Math.sin(Math.PI*u);
    }
    static void tear(double age,double length) {
        double open=(.12+.88*ease(age/4))*ease((RIFT-age)/9);
        double flash=ease(1-age/9)+ease(1-Math.abs(age-RIFT)/9);
        double far=length*(.42+.58*ease(age/2.8));
        if(open>0) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            for(int i=0;i<36;i++) {
                double a=i/36.,b=(i+1)/36.;
                double wa=Math.sin(a*Math.PI)*open,wb=Math.sin(b*Math.PI)*open;
                double ya=fracture(a,i,age),yb=fracture(b,i+1,age);
                double x=.22*Math.sin(9*a),xx=.22*Math.sin(9*b);
                strip(x,ya,far*a,xx,yb,far*b,wa*.43,wb*.43,0x061435,.84*wa,.84*wb);
            }
            T.draw();
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            begin();
            for(int i=0;i<36;i++) {
                double a=i/36.,b=(i+1)/36.;
                double wa=Math.sin(a*Math.PI)*open,wb=Math.sin(b*Math.PI)*open;
                double ya=fracture(a,i,age),yb=fracture(b,i+1,age);
                double x=.22*Math.sin(9*a),xx=.22*Math.sin(9*b);
                for(int s=-1;s<=1;s+=2) {
                    double h=ya+s*wa*.43,hh=yb+s*wb*.43;
                    strip(x,h,far*a,xx,hh,far*b,.28,.28,BLUE,.24*wa,.24*wb);
                    strip(x,h,far*a,xx,hh,far*b,.047,.047,WHITE,.86*wa,.86*wb);
                    strip(x+s*wa*.6,h*.64,far*a,xx+s*wb*.6,hh*.64,far*b,.03,.03,ICE,.5*wa,.5*wb);
                    color(0x399aff,.12*wa);v(x,h,far*a);v(xx,hh,far*b);
                    color(BLUE,0);v(s*CUT_RADIUS*wb,hh*.15,far*b);v(s*CUT_RADIUS*wa,h*.15,far*a);
                }
            }
            // Transverse 45 degree slashes read from behind the attack, even when looking down its axis.
            for(int j=0;j<5;j++) {
                double q=(.28+.165*j),z=far*q,span=CUT_RADIUS*open*(j==2?1:.72);
                double opacity=open*(j==2?1:.4);
                for(int i=0;i<24;i++) {
                    double a=i/12.-1,b=(i+1)/12.-1;
                    double h=.18*Math.sin(a*3.2+j)+.1*(hash(i+17*j)-.5);
                    double hh=.18*Math.sin(b*3.2+j)+.1*(hash(i+1+17*j)-.5);
                    double w=1-a*a,ww=1-b*b;
                    double d=z-w*.58,dd=z-ww*.58;
                    strip(a*span,h,d,b*span,hh,dd,.32*w,.32*ww,BLUE,.27*opacity,.27*opacity);
                    strip(a*span,h,d,b*span,hh,dd,.046*w,.046*ww,WHITE,.92*opacity,.92*opacity);
                    strip(a*span,h-.16*w,d,b*span,hh-.16*ww,dd,.026*w,.026*ww,ICE,.46*opacity,.46*opacity);
                }
            }
            T.draw();
        }
        begin();
        // 裂缝局部坐标已倾斜 45 度。末段先吸回两侧冰片，再沿闭合线闪光。
        double close=ease((age-RIFT+14)/14);
        double density=RenderRedSunFireball.density();
        int arms=density>.4?12:6;
        for(int j=0;j<arms;j++) {
            double z=far*(.16+.74*hash(j*17)),side=j%2==0?1:-1;
            double branch=(.56+1.54*hash(j*79))*(.9+.1*Math.sin(j+age*.19));
            double phase=ease((age-hash(j*7)*4)/6);
            for(int k=0;k<9;k++) {
                double q=(k+1)/9.,w=.051-.028*q;
                double x=side*branch*q*phase*(1-close);
                double y=side*(.15+q*.71+Math.round(Math.sin(j+k*1.4)*1.1)*.081)*(1-close);
                double depth=z+Math.round(q*5)*.13;
                BlockFx.column(T,x,y-w,depth,w+.052,w+.032,y+w,
                    k%3==0?WHITE:BLUE,phase*open*(.78-q*.35),true);
            }
            for(int k=0;k<3;k++) {
                double d=(.55+.27*k)*branch+.37*Math.sin(j+age*.07);
                double x=d*side*(1-close),y=(.38+.62*hash(41*j+k)+.16*Math.sin(age*.22+k))*(1-close);
                double w=(.046+.055*hash(j*17+k))*(1-.65*close);
                BlockFx.column(T,x,y*side-w,z+.21*k,w,w,y*side+w, k==0?WHITE:ICE,phase*open,true);
            }
        }
        for(int i=0;i<(int)(34+36*density);i++) {
            double u=(hash(i*11)+age*.005)%1,side=i%2==0?-1:1;
            double x=side*(.38+hash(13*i)*3)*(.38+.62*open)*(1-close);
            double y=Math.sin(i*2+age*.06)*(.15+hash(i*5))*(open+flash*.93)*(1-close);
            double z=far*(.12+.85*u);
            double a=(.3+.67*Math.sin(Math.PI*u))*(.75*open+flash);
            kite(x,y,z,.38*Math.cos(age*.06+i),(.07+flash*.26)*(.6+hash(i*7)),.026,ICE,a);
            if(i%9==0) star(x,y,z,.16+flash*.35,.01*age,WHITE,a);
        }
        if(flash>0) for(int j=0;j<5;j++) {
            double z=far*(.23+j*.17);
            kite(0,0,z,0,CUT_RADIUS,.22*flash,ICE,flash*.66);
            kite(0,0,z,0,CUT_RADIUS,.085*flash,WHITE,flash);
        }
        T.draw();
    }
    static void speed(int x,int y,double age) {
        pushSmooth(x,y,0);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            begin();
            for(int i=0;i<38;i++) {
                double t=(i+hash(i)*.7)*TAU/38,c=x*Math.cos(t),s=y*Math.sin(t);
                double k=.64+.23*hash(i*7)+age*.037;
                color(ICE,0);v(c*k,s*k,0);v(c*k+.7,s*k+.7,0);
                color(ICE,.53*ease(1-age/7));v(c*1.32+1.4,s*1.32+1.4,0);v(c*1.32,s*1.32,0);
            }
            T.draw();
        } finally {pop();}
    }
}
