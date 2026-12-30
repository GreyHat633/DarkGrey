package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.Arrays;
import net.minecraft.client.renderer.entity.RenderManager;
import org.lwjgl.opengl.GL11;

/** Suspended Clockhand. Flat enamel and gold silhouettes with a shallow bevel.
 * All coordinates below are in the caster's world axes, never camera-local or HUD positions. */
final class ClockworkFx {
    private static final int INK=0x18142d, NIGHT=0x252047, BRONZE=0x754227, AMBER=0xcf8739;
    private static final int GOLD=0xf3c35f, CREAM=0xffebad, IVORY=0xfff3cc, LILAC=0x9b84ed, MINT=0x86f1eb;
    private static final String[] HOURS={"XII","I","II","III","IV","V","VI","VII","VIII","IX","X","XI"};
    private static final Art DARK=face(false,false), PALE=face(true,false), DISTANT=face(false,true);
    private static final Art LONG=hand(false), SHORT=hand(true), JEWEL=jewel();
    private static final Art WHEEL=wheel(16,false), PINION=wheel(10,false), SIMPLE=wheel(10,true);
    private static final Art GLINT=glint();
    private static final Pose POSE=new Pose();

    private ClockworkFx() {}

    /** A unit drawing baked once. Even the numerals are vector quads, independent of the font pack. */
    private static final class Art {
        double[] xy=new double[512];
        int[] rgb=new int[64];
        float[] opacity=new float[64];
        int count;

        void quad(int tint,double alpha,double x0,double y0,double x1,double y1,
            double x2,double y2,double x3,double y3) {
            if(count==rgb.length) {
                xy=Arrays.copyOf(xy,xy.length*2);
                rgb=Arrays.copyOf(rgb,rgb.length*2);
                opacity=Arrays.copyOf(opacity,opacity.length*2);
            }
            rgb[count]=tint;
            opacity[count]=(float)alpha;
            int i=count++*8;
            xy[i]=x0;xy[i+1]=y0;xy[i+2]=x1;xy[i+3]=y1;
            xy[i+4]=x2;xy[i+5]=y2;xy[i+6]=x3;xy[i+7]=y3;
        }

        void stroke(int tint,double x,double y,double u,double w,double width) {
            double k=width*.5/Math.hypot(u-x,w-y),dx=(y-w)*k,dy=(u-x)*k;
            quad(tint,1,x+dx,y+dy,u+dx,w+dy,u-dx,w-dy,x-dx,y-dy);
        }

        void band(int n,double in,double out,int tint,double alpha) {
            double x=1,y=0,c=Math.cos(TAU/n),s=Math.sin(TAU/n);
            for(int i=0;i<n;i++) {
                double u=x*c-y*s,v=y*c+x*s;
                quad(tint,alpha,in*x,in*y,out*x,out*y,out*u,out*v,in*u,in*v);
                x=u;y=v;
            }
        }

        void diamond(int tint,double x,double y,double a,double length,double width) {
            double c=Math.cos(a),s=Math.sin(a);
            quad(tint,1,x+c*length,y+s*length,x-width*s,y+width*c,x-c*length,y-s*length,x+width*s,y-width*c);
        }

        void tooth(int tint,double a,double inner,double outer,double base,double tip) {
            double c=Math.cos(a),s=Math.sin(a);
            quad(tint,1,inner*c+s*base,inner*s-c*base,outer*c+s*tip,outer*s-c*tip,
                outer*c-s*tip,outer*s+c*tip,inner*c-s*base,inner*s+c*base);
        }
    }

    // Tangent x and outward y keep the hour inscriptions aligned to the chapter ring.
    private static void pen(Art art,int ink,double c,double s,double x,double y,double u,double v,double w) {
        art.stroke(ink,c*y+s*x,s*y-c*x,c*v+s*u,s*v-c*u,w);
    }

    private static void numeral(Art art,int ink,double c,double s,String label) {
        double total=0;
        for(int j=0;j<label.length();j++) total+=label.charAt(j)=='I'?.043:.093;
        double x=-total*.5;
        for(int j=0;j<label.length();j++) {
            char letter=label.charAt(j);
            double w=letter=='I'?.043:.093;
            double a=x+.009,b=x+w-.009,mid=x+w*.5,low=.687,high=.858;
            if(letter=='I') pen(art,ink,c,s,mid,low,mid,high,.021);
            else if(letter=='V') {
                pen(art,ink,c,s,a,high,mid,low,.021);
                pen(art,ink,c,s,mid,low,b,high,.014);
            } else {
                pen(art,ink,c,s,a,high,b,low,.021);
                pen(art,ink,c,s,a,low,b,high,.013);
            }
            if(letter!='V') pen(art,ink,c,s,a-.005,low,b+.005,low,.012);
            if(letter=='I') pen(art,ink,c,s,a-.005,high,b+.005,high,.014);
            else {
                pen(art,ink,c,s,a-.008,high,a+.014,high,.014);
                pen(art,ink,c,s,b-.014,high,b+.008,high,.014);
            }
            x+=w;
        }
    }

    private static Art face(boolean pale,boolean far) {
        Art a=new Art();
        int n=far?28:56;
        a.band(n,0,.62,INK,.56);
        a.band(n,.62,.966,pale?0xf4dfab:INK,.97);
        a.band(n,.964,1.015,BRONZE,1);
        a.band(n,.973,1,CREAM,1);
        a.band(n,.607,.633,GOLD,.97);
        if(!far) {
            a.band(n,.583,.595,IVORY,.86);
            a.band(n,.898,.912,pale?BRONZE:AMBER,1);
        }
        int ink=pale?NIGHT:CREAM;
        for(int i=0;i<12;i++) {
            double p=Math.PI*.5-i*TAU/12,c=Math.cos(p),s=Math.sin(p);
            if(!far) {
                numeral(a,ink,c,s,HOURS[i]);
                for(int j=1;j<=4;j++) {
                    double q=p-j*TAU/60;
                    a.diamond(ink,.941*Math.cos(q),.941*Math.sin(q),q,.017,.009);
                }
                double q=p-TAU/24;
                a.diamond(ink,.769*Math.cos(q),.769*Math.sin(q),q,.044,.014);
                a.diamond(ink,.769*Math.cos(q),.769*Math.sin(q),q+Math.PI*.5,.024,.01);
            } else a.diamond(GOLD,.782*c,.782*s,p,.093,.034);
            a.diamond(ink,.937*c,.937*s,p,.039,.022);
            if((i%3)==0) a.diamond(CREAM,.54*c,.54*s,p,.076,.026);
        }
        for(int i=0;i<4;i++) {
            double p=i*TAU/8;
            a.diamond(i%2==0?GOLD:AMBER,0,0,p,i%2==0?.276:.18,.038);
        }
        return a;
    }

    /** Long pierced spear and short, forked counterweight. Both rotate counter-clockwise. */
    private static Art hand(boolean hour) {
        Art a=new Art();
        double l=hour?.53:.835,w=hour?.077:.047;
        a.stroke(BRONZE,-.18,0,l*.83,0,w*.88);
        a.stroke(IVORY,-.18,0,l*.83,0,w*.43);
        a.diamond(GOLD,-.19,0,0,.09,.046);
        a.diamond(INK,-.19,0,0,.041,.018);
        a.diamond(AMBER,l*.61,0,0,l*.31,w);
        a.diamond(CREAM,l*.62,0,0,l*.26,.8*w);
        a.diamond(NIGHT,l*.61,0,0,l*.145,.38*w);
        a.diamond(IVORY,l*.90,0,0,l*.14,w*.82);
        return a;
    }

    private static Art jewel() {
        Art a=new Art();
        a.band(12,0,.103,BRONZE,1);
        a.band(12,.056,.087,IVORY,1);
        a.diamond(MINT,0,0,0,.063,.063);
        a.diamond(IVORY,-.012,.019,0,.026,.018);
        return a;
    }

    private static Art glint() {
        Art a=new Art();
        a.diamond(IVORY,0,0,0,.84,.095);
        a.diamond(CREAM,0,0,Math.PI*.5,1.18,.092);
        a.diamond(0xffffff,0,0,0,.21,.19);
        return a;
    }

    private static Art wheel(int teeth,boolean far) {
        Art a=new Art();
        double base=.72*Math.PI/teeth,tip=.38*Math.PI/teeth;
        for(int i=0;i<teeth;i++) {
            double p=i*TAU/teeth;
            a.tooth(BRONZE,p,.812,1,base,tip);
            a.tooth(i%2==0?GOLD:0xe3ac55,p,.83,.974,base*.81,tip*.85);
            if(!far) a.tooth(CREAM,p,.938,.969,tip*.95,tip*.85);
        }
        for(int i=0;i<(teeth==16?8:5);i++) {
            double p=i*TAU/(teeth==16?8:5);
            a.tooth(BRONZE,p,.18,.71,.078,.049);
            a.tooth(GOLD,p,.195,.72,.057,.029);
            if(!far) {
                a.tooth(CREAM,p,.22,.64,.017,.011);
                a.diamond(AMBER,.55*Math.cos(p),.55*Math.sin(p),p,.1,.056);
                a.diamond(INK,.55*Math.cos(p),.55*Math.sin(p),p,.061,.02);
            }
        }
        int n=far?20:teeth*2;
        a.band(n,.63,.867,BRONZE,1);
        a.band(n,.664,.839,GOLD,1);
        a.band(n,.695,.799,NIGHT,.96);
        a.band(n,.826,.854,IVORY,.98);
        a.band(16,.095,.277,BRONZE,1);
        a.band(16,.12,.251,GOLD,1);
        a.band(16,.185,.224,INK,.92);
        if(!far) {
            for(int i=0;i<teeth;i++) {
                double p=i*TAU/teeth;
                a.diamond(i%2==0?CREAM:LILAC,.746*Math.cos(p),.746*Math.sin(p),p,.03,.049);
            }
        }
        return a;
    }

    /** The center is always world-relative. Only the face tilts towards the observer, so a
     * camera turn cannot move the field. The local right axis keeps the lettering readable. */
    private static final class Pose {
        double x,y,z,rx,ry,rz,ux,uy,uz,nx,ny,nz;
        double eyeX,eyeY,eyeZ,lookX,lookY,lookZ;
        boolean first;

        void origin(double x,double y,double z,boolean own) {
            eyeX=x;eyeY=y;eyeZ=z;first=own;
            double a=Math.toRadians(RenderManager.instance.playerViewY);
            double b=Math.toRadians(RenderManager.instance.playerViewX);
            lookX=-Math.sin(a)*Math.cos(b);lookY=-Math.sin(b);lookZ=Math.cos(a)*Math.cos(b);
        }

        double place(double px,double py,double pz,double tilt,double pitch,double radius) {
            x=px; y=py; z=pz;
            double dx=x+eyeX,dy=y+eyeY,dz=z+eyeZ;
            double flat=Math.hypot(dx,dz),distance=Math.hypot(flat,dy);
            if(distance<.15) return 0;
            double depth=dx*lookX+dy*lookY+dz*lookZ;
            if(depth < -radius*1.1) return 0;
            double visible=ease((distance-radius*.75)/.93);
            if(first) {
                double off=Math.sqrt(Math.max(0,distance*distance-depth*depth));
                visible*=.87*ease((off-radius*.55-.052*depth)/(.38+radius*.54));
            }
            if(visible<=.002) return 0;
            axes(Math.atan2(dx,dz)+tilt,Math.atan2(dy,flat)+pitch);
            return visible;
        }

        void axes(double a,double b) {
            double c=Math.cos(a),s=Math.sin(a),h=Math.sin(b),k=Math.cos(b);
            rx=-c;ry=0;rz=s;
            ux=-s*h;uy=k;uz=-c*h;
            nx=-s*k;ny=-h;nz=-c*k;
        }

        void draw(Art art,double r,double angle,double alpha,double layer) {
            if(alpha<.004 || r<.001) return;
            double c=Math.cos(angle)*r,s=Math.sin(angle)*r;
            double ax=rx*c+ux*s,ay=ry*c+uy*s,az=rz*c+uz*s;
            double bx=ux*c-rx*s,by=uy*c-ry*s,bz=uz*c-rz*s;
            double px=x+nx*layer,py=y+ny*layer,pz=z+nz*layer;
            int at=0;
            for(int i=0;i<art.count;i++) {
                color(art.rgb[i],alpha*art.opacity[i]);
                for(int j=0;j<4;j++) {
                    double u=art.xy[at++],w=art.xy[at++];
                    v(px+ax*u+bx*w,py+ay*u+by*w,pz+az*u+bz*w);
                }
            }
        }

        void sparkle(double r,double p,double size,double a) {
            double ox=x,oy=y,oz=z,c=r*Math.cos(p),s=r*Math.sin(p);
            x+=rx*c+ux*s; y+=ry*c+uy*s; z+=rz*c+uz*s;
            draw(GLINT,size,.08,a,r*.058);
            x=ox;y=oy;z=oz;
        }
    }

    private static void clock(double r,double t,double opacity,int index,boolean far) {
        if(opacity<.005) return;
        Pose p=POSE;
        double phase=t*.046+index*2.71;
        p.draw(far?DISTANT:(index%2==0?DARK:PALE),r,0,opacity,0);
        // Advance backwards in a short, smooth step, like a ratchet.
        double beat=t/5, step=Math.floor(beat);
        double minute=(step+ease((beat-step)/.54))*TAU/12+index*1.7;
        p.draw(SHORT,r,minute/12+index*.97+1.07,opacity,r*.012);
        p.draw(LONG,r,minute,opacity,r*.021);
        p.draw(JEWEL,r,0,opacity,r*.036);
        if(!far) p.sparkle(r*.982,phase,.098*r,opacity*(.59+.38*Math.cos(phase*2)));
    }

    private static void charge(double age,double lit,boolean far) {
        // Clock faces and detached hands appear one after another. No full-field gears yet.
        int count=far?4:7;
        double f=ease(age/100);
        for(int i=0;i<count;i++) {
            double show=ease((age-i*12)/11);
            if(show<=0) break;
            double angle=i*TAU/count+age*.0103+.36;
            double d=2.22+.39*(i%3)+.39*f;
            double height=.57+Math.sin(i*3.87+age*.033)*.72+.43*(i%2);
            double size=(i%3==0?.76:i%3==1?.54:.40)*(.62+.38*show);
            double a=POSE.place(Math.sin(angle)*d,height,Math.cos(angle)*d,
                .20*Math.sin(age*.029+i),.095*Math.cos(i*1.9),size);
            clock(size,age,show*a*(.79+.16*lit),i,far);
            if(far || i%2!=0) continue;
            double b=angle+.43;
            double opacity=POSE.place(Math.sin(b)*2.12,1.07+.74*Math.sin(i*1.23-age*.04),Math.cos(b)*2.12,
                -.23,.19,.86)*ease((age-i*12-5)/12);
            POSE.draw(LONG,.91,age*.072-i,.83*opacity,0);
            POSE.draw(JEWEL,.70,0,.8*opacity,.027);
        }
    }

    // The full cast uses the player's bounding box expanded by eight blocks along each axis.
    // The four corners deliberately remain populated. Offsets are independent of yaw and pitch.
    private static void field(double age,double phase,boolean far,double exit) {
        double release=exit<0?0:ease(exit/.72);
        double flash=exit<0?1-ease((age-100)/12):1-release;
        int count=far?8:12;
        for(int i=0;i<count;i++) {
            boolean outer=i<8,corner=(i&1)!=0;
            double show=exit<0?ease((age-99.5-((i*5)%7)*.76)/8):1-release;
            if(show<.003) continue;
            double a=outer?TAU*i/8:TAU*(i-8)/4+.41;
            double c=Math.cos(a),s=Math.sin(a);
            double d=outer?(corner?7.26:6.12):3.62;
            double y=outer?(corner?2.45:.67):(i%2==0?3.68:1.92);
            double bob=Math.sin(phase*.031+i*2.27);
            y+=.24*bob+.35*release;
            double r=outer?(corner?.95:1.19):.60;
            double scale=exit<0?.62+.38*show:1-.19*release;
            r*=scale;
            double tilt=(corner?-.42:.36)+.14*bob;
            double pitch=.18*Math.sin(phase*.024+2*i);
            double turn=(corner?-1:1)*phase*.026+.37*i;
            double x=d*s,z=d*c;
            double opacity=show*(outer?.86:.68);
            double alpha=POSE.place(x,y,z,tilt,pitch,r)*opacity;
            POSE.axes(a+tilt,pitch);
            POSE.draw(far?SIMPLE:WHEEL,r,turn,alpha,0);
            if(far) continue;
            POSE.sparkle(.835*r,1.06+i+phase*.061,(.115+flash*.086)*r,.94*alpha);
            if(!outer) continue;
            // Pinions share their larger wheel's plane, pitch spacing and opposite tooth speed.
            double phi=corner?-.60:.67,ratio=10./16.,dist=r*.91*(1+ratio);
            double du=dist*Math.cos(phi),dv=dist*Math.sin(phi);
            double px=x+POSE.rx*du+POSE.ux*dv,py=y+POSE.uy*dv,pz=z+POSE.rz*du+POSE.uz*dv;
            double b=POSE.place(px,py,pz,tilt,pitch,r*ratio)*opacity;
            POSE.axes(a+tilt,pitch);
            double spin=phi+Math.PI+(phi-turn)/ratio+Math.PI/10.;
            POSE.draw(PINION,r*ratio,spin,b,.01);
        }
    }

    static void draw(double x,double y,double z,double age,double phase,boolean own,boolean far,double exit) {
        if(exit>=.72) return;
        pushSmooth(x,y,z);
        try {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            POSE.origin(x,y,z,own);
            begin();
            if(age>=100 || exit>=0) field(age,phase,far,exit);
            if(exit<0) charge(age,ease((age-92)/8),far);
            T.draw();
        } finally { pop(); }
    }
}
