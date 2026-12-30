package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.entity.EntityIgnisField;
import static com.greyhat.dark_grey.client.render.AstralFx.*;
import org.lwjgl.opengl.GL11;

/** Client-only, grouped into opaque basalt and ember passes. No particle entities per trail. */
final class IgnisFx {
    private static final int WHITE=0xfff5c8,GOLD=0xffbc38,EMBER=0xff5214,RUBY=0xbe2420;
    private static final int[] LETTERS={0x5f55,0x7247,0x2f25,0x5772,0x7a67,0x5656,0x7257,0x7471};
    private static void column(double x,double y,double z,double w,double h,int c,double a){
        BlockFx.column(T,x,y,z,w,w,y+h,c,a,true);
    }
    // 3 x 5 runes, individually oriented toward the seal's centre.
    private static void rune(double a,double radius,double u,int glyph,int c,double opacity){
        double cs=Math.cos(a),sn=Math.sin(a);
        color(c,opacity);
        for(int bit=0;bit<15;bit++){
            if((glyph&(1<<bit))==0)continue;
            for(int j=0;j<4;j++){
                double d=radius+(bit/3-2+(j==1||j==2?.48:-.48))*u;
                double w=(bit%3-1+(j<2?.48:-.48))*u;
                v(cs*d-sn*w,sn*d+cs*w,.06);
            }
        }
    }
    static void glyphs(double t,double alpha,double first,double second,double third,boolean far){
        GL11.glPushMatrix();
        GL11.glTranslated(0,69.8,0);
        GL11.glRotated(-90,1,0,0);
        begin();
        for(int tier=0;tier<3;tier++){
            double q=tier==0?first:tier==1?second:third;
            if(q<.01)continue;
            double a=t*(tier==1?-.009:tier==2?.017:.005);
            double radius=(tier==1?42:tier==0?30:19)*q;
            int n=tier==1?32:tier==0?24:16;
            int c=tier==1?EMBER:tier==2?WHITE:GOLD;
            for(int i=0;i<n;i++){
                double turn=a+i*TAU/n;
                if(!far || i%2==0)rune(turn,radius,q*(tier==1?.73:.54),LETTERS[(i+tier*3)&7],c,.96*alpha*q);
                double b=turn+Math.PI/n;
                kite(Math.cos(b)*radius,Math.sin(b)*radius,.09,b,(i%4==0?3.4:1.31)*q,.31*q,WHITE,.88*alpha);
            }
            for(int i=0;i<3;i++){
                int sides=tier==0?3:tier==1?4:6;
                double r=radius*.86;
                for(int j=0;j<sides;j++){
                    double b=a+i*TAU/(sides*3)+j*TAU/sides,e=b+TAU/sides;
                    RelicFx.line(r*Math.cos(b),r*Math.sin(b),.01,r*Math.cos(e),r*Math.sin(e),.01,.12*q,
                        c,.65*alpha,.18*alpha);
                }
            }
        }
        for(int i=0;i<12;i++){
            double a=i*TAU/12+t*.022,d=first*(5.6+third*3.8);
            kite(d*Math.cos(a),d*Math.sin(a),.04,a,d*.79,d*.15,i%2==0?WHITE:EMBER,alpha*.47);
        }
        T.draw();GL11.glPopMatrix();
    }

    // All active bodies, trails and impacts use two batches per field regardless of volley size.
    static void falls(EntityIgnisField field,float pt,boolean far){
        if(field.rain.isEmpty())return;
        for(int pass=0;pass<2;pass++){
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,pass==0?GL11.GL_ONE_MINUS_SRC_ALPHA:GL11.GL_ONE);
            begin();
            for(EntityIgnisField.Fall m:field.rain){
                if(m.impactAge>0){
                    if(pass==1)impact(field,m,pt,far);
                    continue;
                }
                if(m.meteor)meteor(field,m,pt,far,pass);
                else flame(field,m,pt,far,pass);
            }
            T.draw();
        }
    }

    private static void impact(EntityIgnisField field,EntityIgnisField.Fall m,float pt,boolean far){
        double t=(m.impactAge-1+pt)/m.fadeTicks(),fade=1-ease(t);
        double x=m.x-field.posX,z=m.z-field.posZ,y=m.y-field.posY,base=m.floorY-field.posY;
        double size=m.meteor?1.65:.48,spread=size*(.3+1.48*ease(t));
        double core=size*(1-t);
        column(x,base,z,core*.62,y-base+core*1.34,WHITE,fade*.84);
        column(x,y-core*.45,z,core,core*.94,EMBER,fade*.5);
        int n=m.meteor?(far?12:22):(far?6:10);
        for(int j=0;j<n;j++){
            double a=j*TAU/n+m.ticks*.27,dx=Math.cos(a),dz=Math.sin(a);
            double r=spread*(.83+.14*Math.sin(j*4.6)),w=size*(.07+.06*(1-t));
            double lift=size*(.3+.15*(j%5))*4*t*(1-t);
            column(x+r*dx,base+.055,z+r*dz,w,.10,j%3==0?GOLD:EMBER,.86*fade);
            if(!far || j%2==0)
                column(x+r*.73*dx,base+lift,z+r*.73*dz,w*.61,.09+size*(1-t)*.33,
                    j%4==0?WHITE:GOLD,fade);
        }
        // The tail burns away toward its tip while the ring opens.
        if(m.tail!=null && t<.7){
            for(int j=0;j<12;j++){
                int k=(m.ticks+11-j)%12*3;
                double f=(1-j/12.)*(1-t/.7);
                column(m.tail[k]-field.posX,m.tail[k+1]-field.posY,m.tail[k+2]-field.posZ,
                    .8*f,1.65*f,EMBER,.50*f);
            }
        }
    }

    private static void flame(EntityIgnisField field,EntityIgnisField.Fall m,float pt,boolean far,int pass){
        double x=m.lx+(m.x-m.lx)*pt-field.posX,y=m.ly+(m.y-m.ly)*pt-field.posY,z=m.lz+(m.z-m.lz)*pt-field.posZ;
        if(pass==0){column(x,y-.28,z,.30,.60,GOLD,1);return;}
        double dx=m.lx-m.x,dy=m.ly-m.y,dz=m.lz-m.z;
        int n=far?10:23;
        for(int i=0;i<n;i++){
            double k=i/(n-1.),a=i*2.4+(field.age+pt)*.34,q=.35*(.85+.35*Math.sin(i*3.4))*(1-k*.47);
            double length=Math.min(4.1,m.ticks-1+pt)*k;
            column(x+dx*length+q*Math.cos(a),y+dy*length,z+dz*length+q*Math.sin(a),.10,.38*(.5+k),
                i%3==0?GOLD:EMBER,.86*(1-k));
        }
    }

    private static void meteor(EntityIgnisField field,EntityIgnisField.Fall m,float pt,boolean far,int pass){
        double x=m.lx+(m.x-m.lx)*pt-field.posX,y=m.ly+(m.y-m.ly)*pt-field.posY,z=m.lz+(m.z-m.lz)*pt-field.posZ;
        double t=m.ticks+pt;
        double radius=1.85*(.57+.43*ease(t/7));
        if(pass==0){
            column(x,y-radius*.7,z,radius*.67,radius*1.4,0x86311d,1);
            int n=far?13:27;
            for(int i=0;i<n;i++){
                double h=(2*i+1.)/n-1,r=Math.sqrt(1-h*h)*radius*.78,ang=i*2.39996+t*.095;
                double width=radius*(far?.35:.23)*(1+.16*Math.sin(7*i));
                int rock=i%6==0?0xff9421:i%5==0?0xef4610:i%3==0?0x842c1a:i%2==0?0x3e1e25:0x231824;
                column(x+r*Math.cos(ang),y+h*radius*.74-width,z+r*Math.sin(ang),width,width*2,rock,1);
            }
            return;
        }
        int length=Math.min(12,m.ticks);
        if(m.tail!=null)for(int j=0;j<length;j++){
            int k=(m.ticks-1-j+12)%12*3;
            double q=(j+pt)/12.,w=(1-q)*radius;
            double dx=m.tail[k]-field.posX,dy=m.tail[k+1]-field.posY,dz=m.tail[k+2]-field.posZ;
            double a=j*1.84+t*.18;
            column(dx,dy,dz,w*.79,2.65,j<3?GOLD:EMBER,.33*(1-q));
            for(int i=0;i<(far?1:3);i++){
                double u=a+i*2.095,rad=radius*(.91+q*.42);
                column(dx+rad*Math.cos(u),dy+.41*i,dz+rad*Math.sin(u),.09+w*.13,1.95*(1-q)+.26,
                    i==0?WHITE:i==1?EMBER:GOLD,(.86-.25*i)*(1-q));
            }
        }
        for(int i=0;i<12;i++){
            double a=i*TAU/12+t*.076;
            column(x+radius*Math.cos(a),y-radius*.6,z+radius*Math.sin(a),.17,.95+.51*Math.sin(t*.34+i),
                i%3==0?WHITE:EMBER,.76);
        }
    }

    static void finale(double t,double fade,boolean far){
        double q=ease((t-1200)/100),drop=ease((t-1288)/12),ground=ease((t-1299)/12);
        begin();
        for(int i=0;i<84;i++){
            double a=2.4*i+t*.011,r=35*Math.sqrt((i+.5)/84)*(1-.84*q);
            double u=(t*.037+i*.381966)%1;
            column(r*Math.cos(a),69-u*(2+q*9),r*Math.sin(a),.1+.26*q,.65+u,i%3==0?WHITE:GOLD,q*fade);
        }
        T.draw();
        if(drop<=0)return;
        double base=70*(1-drop),strength=fade*ease(drop*4);
        // Staggered square shafts form the core. Leave openings between the perimeter curtains.
        begin();
        for(int i=0;i<(far?44:86);i++){
            double a=2.39996*i,r=i==0?0:Math.sqrt(i/(far?44.:86.))*34.2;
            double x=Math.cos(a)*r,z=Math.sin(a)*r;
            double width=i==0?3.7:i%6==0?1.14:.24+.31*Math.cos(i)*Math.cos(i);
            double lo=base+(1-drop)*(i%6)*1.4;
            int c=i%5==0?WHITE:i%3==0?GOLD:EMBER;
            column(x,lo,z,width,70-lo,c,strength*(i==0?.74:.21));
            double h=(t*.11+i*.619)%1;
            column(x,lo+(70-lo)*h,z,width*.72,Math.min(7.4,(70-lo)*(1-h)),WHITE,.56*strength);
        }
        for(int i=0;i<48;i++){
            double a=i*TAU/48+t*.004,c=Math.cos(a),s=Math.sin(a),r=34.65;
            double y=base+(70-base)*((t*.09+i*.719)%1);
            column(c*r,base,s*r,.42,70-base,i%4==0?GOLD:RUBY,strength*.22);
            column(c*r,y,s*r,.29,Math.min(5,70-y),GOLD,strength*.65);
            if(ground>0){
                double u=ground*(29+5*Math.cos(i*2.4));
                column(c*u,.1,s*u,.28+.24*(i%3),(.7+3.6*Math.abs(Math.sin(i*7)))*Math.sin(Math.PI*(t-1299)/32),
                    i%3==0?WHITE:EMBER,fade*.75);
            }
        }
        T.draw();
        GL11.glPushMatrix();GL11.glRotated(-90,1,0,0);begin();
        for(int j=0;j<4;j++){
            double u=(t*.072+j*.25)%1,z=base+(70-base)*u,r=34.75;
            ring(0,0,z,r-1.4,r,48,j%2==0?GOLD:EMBER,0,strength*.47);
            ring(0,0,z,6,7,12,WHITE,.55*strength,.08*strength);
        }
        if(ground>0){
            double r=35*ground;
            ring(0,0,.14,r*.64,r,72,EMBER,0,.48*fade);
            ring(0,0,.18,r*.97,r,72,WHITE,fade,.34*fade);
            for(int i=0;i<16;i++){
                double a=i*TAU/16;
                kite(Math.cos(a)*r*.54,Math.sin(a)*r*.54,.1,a,r*.43,.96,GOLD,fade*.52);
                rune(a,.82*r,.52,LETTERS[i%8],WHITE,fade*.86);
            }
        }
        T.draw();GL11.glPopMatrix();
    }
}
