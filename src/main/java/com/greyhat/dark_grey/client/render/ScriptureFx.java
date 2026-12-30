package com.greyhat.dark_grey.client.render;

import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

/** Page, talisman and seals share the same small, untextured glyph meshes. */
final class ScriptureFx {
    private static final int PEARL=0xfff2c4, CYAN=0x61f9ff, VIOLET=0x996eff, RED=0xf33d5c;
    private static void quad(double x,double y,double z,double w,double h,int rgb,double alpha){
        color(rgb,alpha);
        v(x-w,y-h,z);v(x+w,y-h,z);v(x+w,y+h,z);v(x-w,y+h,z);
    }
    private static void sigil(double x,double y,double r,double turn,int c,double alpha,int variant) {
        double co=Math.cos(turn),si=Math.sin(turn);
        RelicFx.line(x-co*r,y-si*r,.032,x+co*r,y+si*r,.032,.077*r,c,alpha,alpha);
        for(int i=-1;i<=1;i++){
            double dx=x+i*co*r*.55,dy=y+i*si*r*.55;
            double u=((variant>>(i+1))&1)==0?.34:-.34;
            RelicFx.line(dx-si*r*.38,dy+co*r*.38,.033,
                dx+(co*u+si*.38)*r,dy+(si*u-co*.38)*r,.033,.074*r,c,alpha,alpha);
        }
    }
    static void flight(Entity e,double t,boolean curse){
        double phase=e.getEntityId()*.93, clock=t*.34+phase;
        int blue=curse?RED:CYAN,back=curse?0x931132:VIOLET;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        GL11.glPushMatrix();
        GL11.glRotated(Math.toDegrees(Math.atan2(e.motionX,e.motionZ)),0,1,0);
        GL11.glRotated(-Math.toDegrees(Math.atan2(e.motionY,Math.hypot(e.motionX,e.motionZ))),1,0,0);
        double len=curse?Math.min(1.45,t*.10):Math.min(3.45,t*.4);
        begin();
        for(int s=-1;s<=1;s+=2){
            double x=0,y=0,z=0;
            for(int i=1;i<=18;i++){
                double a=i/18.,u=clock-5*a,rad=.11+a*.2;
                double nx=s*rad*Math.cos(u),ny=s*rad*Math.sin(u),nz=-len*a;
                RelicFx.line(x,y,z,nx,ny,nz,.054*(1-a)+.01,s==1?blue:back,.68*(1-a),.55*(1-a));
                if(i%4==0)RelicFx.shard(nx,ny,nz,u,.055,.11,PEARL,.8*(1-a));
                x=nx;y=ny;z=nz;
            }
        }
        T.draw();
        GL11.glPopMatrix();
        RelicFx.faceCamera();
        GL11.glRotated((curse?9:21)*Math.sin(clock),0,0,1);
        GL11.glRotated(23*Math.cos(clock*.73),0,1,0);
        double w=curse?.185:.325;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        quad(0,0,0,w+.028,.485,curse?0x300823:0x111242,.97);
        quad(0,0,.005,w,.46,curse?0xc99a59:0x4db6e0,.99);
        quad(0,0,.01,w-.024,.434,curse?0xffe3a2:0x142655,1);
        if(curse){
            quad(0,.344,.022,.112,.049,0xac1c3c,1);
            sigil(0,-.036,.258,Math.PI*.5,0x870c29,.99,5);
            quad(0,-.371,.03,.052,.042,0xc3173a,.98);
        }else{
            for(int i=0;i<4;i++){
                quad(-.08,.36-i*.05,.022,.148-i%2*.045,.011,PEARL,.91);
                quad(.155,-.36+i*.05,.022,.091-i%2*.045,.011,CYAN,.91);
            }
            ring(0,0,.022,.153,.18,12,PEARL,.9,.78);
            kite(0,0,.026,0,.245,.095,CYAN,1);
            kite(0,0,.028,Math.PI*.5,.12,.047,0x171239,1);
            quad(-.188,-.312,.03,.057,.061,VIOLET,.96);
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        ring(0,0,-.035,.32,.73,16,back,.33,0);
        star(0,0,.05,.105,clock*.28,blue,.99);
        for(int i=0;i<6;i++){
            double a=clock*.52+i*TAU/6;
            star(Math.cos(a)*.45,Math.sin(a)*.52,.09,.068+.022*Math.sin(clock+i),a,blue,.84);
        }
        T.draw();
    }

    static void curse(double t,double fade,boolean full,boolean far){
        double f=ease((t-4)/13),in=1-ease(t/4),r=25*f+5.6*in;
        int rim=full?0xffc266:0xff4268, ghost=full?0xff8392:0xe2edf5;
        int count=far?16:32;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        begin();
        for(int i=0;i<count;i++){
            double a=TAU*i/count+.04*t+.14*in,c=Math.cos(a),s=Math.sin(a);
            double radius=r*(.93+.07*Math.cos(2.4*i)),y=1.15+.33*Math.sin(i*4.18+t*.49)+f*(i%4)*.27;
            double alpha=fade*(.51+.27*Math.sin(i*3+t*.28));
            double x=c*radius,z=s*radius;
            BlockFx.column(T,x,y,z,.18,.18,y+.32,ghost,alpha,true);
            BlockFx.column(T,x,y+.075,z,.187,.187,y+.183,0x440623,fade*.68,true);
            for(int sign=-1;sign<=1;sign+=2){
                double ex=x+c*.185+s*sign*.075,ez=z+s*.185-c*sign*.075;
                BlockFx.column(T,ex,y+.104,ez,.034,.034,y+.166,rim,fade,true);
            }
            for(int j=1;j<=4;j++){
                double back=(t<4?1:-1)*j*(.14+.10*f);
                double drift=.13*Math.sin(a*7+j+t*.5);
                double h=y-.125*j;
                BlockFx.column(T,x+c*back+s*drift,h,z+s*back-c*drift,.16-.025*j,.16-.025*j,h+.18,
                    j>2?RED:ghost,alpha*(1-.17*j),true);
            }
        }
        T.draw();
        GL11.glRotated(-90,1,0,0);
        begin();ring(0,0,.08,r*.74,r,64,0x230721,.04*fade,.58*fade);T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        ring(0,0,.09,r*.9,r,72,RED,.02*fade,.69*fade);
        ring(0,0,.11,r,r+.13,72,rim,.91*fade,.53*fade);
        double core=1.2+f*3.5;
        ring(0,0,.19,core-.09,core,32,rim,fade,.49*fade);
        star(0,0,.17,core,t*.12,rim,.32*fade);
        if(full)ring(0,0,.17,r*.67,r*.68,48,0xff5b4c,.77*fade,.11*fade);
        for(int i=0;i<count;i++){
            double a=TAU*i/count-t*.034;
            sigil(r*.83*Math.cos(a),r*.83*Math.sin(a),.24+.57*f,a,rim,fade,i);
            if(i%2==0)star(Math.cos(a)*core,Math.sin(a)*core,.2,.22,a,ghost,fade);
        }
        T.draw();
    }

    // Horizontal XY plane with positive Z up. Fade the inner wash before the outer runes.
    static void impact(double t,double alpha,boolean far){
        double q=ease(t/11),r=25*q;
        GL11.glRotated(-90,1,0,0);
        begin();
        ring(0,0,0,r*.71,r,64,VIOLET,0,.22*alpha);
        ring(0,0,.01,Math.max(0,r-.16),r,72,CYAN,.87*alpha,.21*alpha);
        ring(0,0,.03,.82*r,.826*r,64,PEARL,.36*alpha,.62*alpha);
        double inner=8*ease(t/6);
        ring(0,0,.01,inner*.90,inner,40,CYAN,0,.52*alpha);
        star(0,0,.05,inner,.34+t*.046,0x7b65ff,alpha*.31);
        star(0,0,.06,inner*.65,-.34+t*.046,CYAN,alpha*.31);
        int n=far?12:24;
        for(int i=0;i<n;i++){
            double a=TAU*i/n+t*.018,c=Math.cos(a),s=Math.sin(a);
            sigil(.91*r*c,.91*r*s,.89*q,a,(i&1)==0?CYAN:PEARL,alpha*.84,i);
            double d=(.29+.67*((i*17)%29)/29.)*r;
            double h=(.6+((i*5)%9)*.46)*Math.sin(Math.PI*Math.min(1,t/24));
            RelicFx.shard(c*d,s*d,h,a,.17,.58,i%3==0?PEARL:VIOLET,.79*alpha);
            if(!far){
                double x=c*d,y=s*d,l=.22;
                color(CYAN,alpha*.43);v(x-s*l,y+c*l,h);v(x+s*l,y-c*l,h);
                color(VIOLET,.03*alpha);v(x+s*l,y-c*l,-.1);v(x-s*l,y+c*l,-.1);
            }
            // Loose pages turn at different rates as the seal unwinds.
            double b=a-t*.084,px=Math.cos(b)*(.36*r+1),py=Math.sin(b)*(.36*r+1);
            double dx=.29*Math.cos(i+t*.26),dy=.29*Math.sin(i+t*.26);
            color(i%3==0?PEARL:0x82aaff,.68*alpha);
            v(px-dx,py-dy,h-.32);v(px+dx,py+dy,h-.45);v(px+dx+.12,py+dy,h+.37);v(px-dx+.12,py-dy,h+.45);
        }
        for(int i=0;i<8;i++){
            double a=i*TAU/8-t*.075;
            RelicFx.shard(Math.sin(a)*1.8,Math.cos(a)*1.8,1.1,a,.16,
                1.5+1.6*Math.sin(t*.1+i*.65)*alpha,CYAN,alpha*.63);
        }
        T.draw();
    }
}
