package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

public final class DepthRenderer extends Render {
    private static final ResourceLocation FLASK=new ResourceLocation("dark_grey","textures/items/fission_flask.png");
    private static final int GOLD=0xffbd44, FIRE=0xff5416, SUN=0xffefa1, ICE=0x65f6ff;
    protected ResourceLocation getEntityTexture(Entity e){return null;}
    private static void normal(){GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);}
    private static void glow(){GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);}
    private static void box(double x,double y,double z,double r,double h,int rgb,double a){
        BlockFx.column(T,x,y,z,r,r,y+h,rgb,a,true);
    }
    private static void aim(double x,double y,double z){
        GL11.glRotated(Math.toDegrees(Math.atan2(x,z)),0,1,0);
        GL11.glRotated(-Math.toDegrees(Math.atan2(y,Math.hypot(x,z))),1,0,0);
    }
    public void doRender(Entity e,double x,double y,double z,float yaw,float pt){
        double time=e.ticksExisted+pt;
        pushSmooth(x,y,z);
        try{
            if(e instanceof EntityIgnisField)ignis((EntityIgnisField)e,pt,x*x+y*y+z*z>72*72);
            else if(e instanceof EntityTideBubble && ((EntityTideBubble)e).isSpine()){
                normal();aim(e.motionX,e.motionY,e.motionZ);begin();
                for(int i=0;i<9;i++){
                    double r=i==8?.022:i<2?.07:.042;
                    box(0,-r,(i-4)*.078,r,r*2,i<2?0x8f193a:i<6?0xe0bb98:0xfff5da,1);
                }
                for(int i=-1;i<=1;i+=2)box(.072*i,-.026,-.24,.036,.052,0xef4553,1);
                T.draw();
            }
            else if(e instanceof EntityTideBubble) {
                normal(); RelicFx.faceCamera(); begin();
                double r=.16+.014*Math.sin(time*.48);
                box(0,-.054,0,.054,.108,0xffbcec,.95);
                box(0,-r,0,r,r*2,0x278dba,.24);
                for(int i=0;i<16;i++){
                    double a=Math.PI*i/8, s=Math.sin(a), c=Math.cos(a);
                    box(c*r,s*r-.02,r*.96,.02,.04,i<7?0x8ffffb:0x7775ed,.82);
                }
                box(-r*.45,r*.35,r*1.02,.028,.054,0xf8ffff,.98);
                box(-r*.12,r*.64,r*1.02,.017,.032,0xe0ffff,.9);
                T.draw();
            }
            else if(e instanceof EntityRelicWave)wave((EntityRelicWave)e,pt,x*x+y*y+z*z>1024);
            else if(e instanceof EntityDepthBeam)beam((EntityDepthBeam)e,pt,x*x+y*y+z*z);
            else if(e instanceof EntityCorrosiveRain)cloud((EntityCorrosiveRain)e,pt);
            else if(e instanceof EntityCastAnchor){
                Entity p=((EntityCastAnchor)e).getThrower();
                if(p!=null){
                    double dx=p.posX-e.posX,dy=p.boundingBox.minY+1-e.posY,dz=p.posZ-e.posZ;
                    int n=Math.min(104,(int)(Math.sqrt(dx*dx+dy*dy+dz*dz)*3));
                    normal();begin();
                    for(int i=1;i<n;i++){
                        double f=i/(double)n;
                        box(dx*f,dy*f-.4*Math.sin(f*Math.PI),dz*f,.045,.11,i%2==0?ICE:0x274678,.82);
                    }T.draw();
                }
                AnchorModel.INSTANCE.cast((EntityCastAnchor)e,p,time);
            }else if(e instanceof EntityFissionFlask)sprite(FLASK,.32,time*-20,1);
            else if(e instanceof EntitySwampGrenade){
                normal();GL11.glRotated(time*37,1,0,0);begin();
                box(0,-.16,0,.16,.32,0x2f4327,1);
                box(0,-.045,0,.18,.09,0xbaff34,1);box(0,.16,0,.08,.08,0xac822e,1);T.draw();
            }else if(e instanceof EntityAbyssPage || e instanceof EntityDefilementSeal){
                ScriptureFx.flight(e,time,e instanceof EntityDefilementSeal);
            }else{
                aim(e.motionX,e.motionY,e.motionZ);normal();begin();
                tube(0,-.62,.4,.052,.052,6,0x923718,1,1);
                tube(0,.23,.56,.16,0,4,GOLD,1,1);
                tube(0,-.6,-.41,.124,.05,4,FIRE,1,1);T.draw();glow();begin();
                for(int i=0;i<12;i++){double a=time*.15+i*2.4;
                    box(.15*Math.sin(a),.15*Math.cos(a),.31-i*.089,.036,.07,i%2==0?FIRE:GOLD,.7);}
                tube(0,-.81,.44,.18,.09,8,FIRE,.03,.59);T.draw();
            }
        }finally{pop();}
    }
    private void sprite(ResourceLocation icon,double r,double turn,double alpha){
        GL11.glPushMatrix();RelicFx.faceCamera();GL11.glRotated(turn,0,0,1);
        normal();GL11.glEnable(GL11.GL_TEXTURE_2D);Minecraft.getMinecraft().getTextureManager().bindTexture(icon);
        begin();color(0xffffff,alpha);T.addVertexWithUV(-r,-r,0,0,1);T.addVertexWithUV(r,-r,0,1,1);
        T.addVertexWithUV(r,r,0,1,0);T.addVertexWithUV(-r,r,0,0,0);T.draw();
        GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glPopMatrix();glow();
    }
    private static void cloud(EntityCorrosiveRain e,float pt){
        normal();begin();
        double t=e.age+pt,a=ease(t/4)*ease((101-t)/7);
        for(int i=0;i<20;i++){
            int k=i+e.getEntityId();
            double h=.38+.28*Math.sin(k*2.31+t*.08);
            box(i%4-1.5,0,i/4-2,.51,.47+h,i%3==0?0x272137:0x39364a,.91*a);
            box(i%4-1.5,-.045,i/4-2,.46,.09,0x53d992,(.18+.14*Math.cos(t*.3+i))*a);
        }
        for(int i=0;i<82;i++){
            double k=i+e.getEntityId()*7,x=Math.sin(k*5.13)*1.95,z=Math.cos(k*9.33)*2.42;
            double r=(i*.37+t*(.072+i%5*.004))%1;
            box(x,-12*r,z,.027,.35+i%3*.08,i%4==0?0xc0ff64:0x45f2af,a*.7);
            if(r>.85)box(x,.05-12,z,.073,.093,0xc4ff69,a*(1-r)*5);
        }T.draw();
    }
    private void wave(EntityRelicWave e,float pt,boolean far){
        int k=e.kind;double t=e.age+pt,fade=ease((e.life()-t)/5);
        if(k==4 || k==5){
            if(t<9)return;
            double a=e.heading+EntityRelicWave.angle(k,t);
            double b=ease(t-9)*fade;begin();
            for(int i=0;i<42;i++){
                double s=t-i*.056;if(s<10)continue;
                double h=e.heading+EntityRelicWave.angle(k,s),r=3.82;
                box(-Math.sin(h)*r,.05*Math.sin(i),Math.cos(h)*r,.11,.12,ICE,b*(1-i/43.)*.56);
            }T.draw();
            GL11.glTranslated(-Math.sin(a)*3.08,0,Math.cos(a)*3.08);
            AnchorModel.INSTANCE.echo(a,b);return;
        }
        if(k<2){ScriptureFx.curse(t,fade,k==EntityRelicWave.CURSE_FULL,far);return;}
        if(k==EntityRelicWave.PAGE){ScriptureFx.impact(t,fade,far);return;}
                if(k==3 && t<5)return;
        double q=ease((t-(k==3?5:0))/12);
        double r=(k==3?15:k==7?4:k==8?5:k==9?3:2.4)*q;
        int c=k==8?0xce58ff:k==9?0xaeff50:k==2?0x4574ff:ICE;
        begin();
        for(int i=0;i<64;i++){
            double a=i*TAU/64;
            box(Math.cos(a)*r,Math.sin(Math.PI*q)*(.24+i%4*.32),Math.sin(a)*r,.045+.046*(i%3),.12+i%3*.13,i%5==0?0xffffff:c,fade*.66);
        }T.draw();GL11.glRotatef(90,1,0,0);begin();
        ring(0,0,0,r*.69,r,48,c,0,fade*.6);ring(0,0,0,r,r+.13,48,c,fade,.1*fade);T.draw();
    }
    private static void beam(EntityDepthBeam b,float pt,double distanceSq){
        aim(b.dx,b.dy,b.dz);
        if(b.kind==1 || b.kind==2){
            HeatCannonFx.beam(b,pt,distanceSq);
            return;
        }
        double t=b.age+pt,a=ease((b.life()-t)/4),r=b.radius(),len=b.length();
        int c=0xc78dff;
        begin();
        tube(0,.8,len,.11*r,.13*r,8,SUN,.66*a,.83*a);
        tube(0,1,len,.34*r,.43*r,12,c,.23*a,.53*a);
        tube(0,1.1,len,r,r,16,c,.09*a,.15*a);
        for(int i=0;i<8;i++){
            double d=1.3+((t*.05+i/8.)%1)*(len-1.3);
            ring(0,0,d,r*.89,r,12,c,a*.32,0);
        }
        for(int i=0;i<40;i++){
            double theta=i*2.4+t*.17,d=1.4+((t*.06+i*.38197)%1)*(len-1.4);
            double x=Math.sin(theta)*r*.67,y=Math.cos(theta)*r*.67;
            BlockFx.column(T,x,y,d,.044,.63,y+.078,i%3==0?SUN:c,a*.69,true);
        }T.draw();
    }
    private static void seal(double y,double r,double rot,double alpha,int tint){
        if(alpha<=0)return;
        GL11.glPushMatrix();GL11.glTranslated(0,y,0);GL11.glRotated(rot,0,1,0);GL11.glRotatef(90,1,0,0);
        begin();
        ring(0,0,0,r*.76,r,64,tint,.04*alpha,.21*alpha);
        for(double frac:new double[]{.51,.79,.94,1})
            ring(0,0,0,r*frac-.22,r*frac+.09,64,frac==1?SUN:tint,alpha*.79,alpha*.48);
        ring(0,0,0,r*.72-.13,r*.72+.12,4,GOLD,.51*alpha,.55*alpha);
        for(int i=0;i<8;i++){
            double th=TAU*i/8;
            double x=Math.cos(th)*r*.67,z=Math.sin(th)*r*.67;
            ring(x,z,0,r*.08,r*.09,12,tint,alpha,.65*alpha);
            star(x,z,0,r*.067,th,SUN,alpha);
            kite(0,0,0,th,r*.51,.38,GOLD,.45*alpha);
        }
        for(int i=0;i<80;i++){
            double a=TAU*i/80,c=Math.cos(a),s=Math.sin(a);
            double length=i%5==0?.054:.025;
            color(i%5==0?SUN:tint,alpha*.94);
            for(int j=0;j<4;j++){
                double d=r*(.86+(j==1||j==2?length:-length)),w=j<2?.26:-.26;
                v(d*c-w*s,d*s+w*c,.02);
            }
        }
        ring(0,0,0,r*.08,r*.27,16,FIRE,.58*alpha,.04*alpha);
        star(0,0,0,r*.31,0,SUN,.86*alpha);T.draw();GL11.glPopMatrix();
    }
    private static void ignis(EntityIgnisField field,float pt,boolean far){
        double t=field.age+pt,fade=ease((1330-t)/24);
        if(t<100){
            begin();for(int i=0;i<45;i++){
                double a=t*.08+i*2.4,h=(t*.028+i*.318)%1;
                box(Math.cos(a)*1.27,h*2.5,Math.sin(a)*1.27,.047,.13,i%2==0?GOLD:FIRE,.65*(1-h));
            }T.draw();return;
        }
        double f=ease((t-100)/20),g=ease((t-500)/23),h=ease((t-1200)/28);
        seal(70,35*f,t*.21,f*fade,GOLD);
        if(g>0)seal(72,45*g,-t*.14,g*fade,FIRE);
        if(h>0)seal(67,35*h,-t*.35,h*fade,SUN);
        IgnisFx.glyphs(t,fade,f,g,h,far);
        IgnisFx.falls(field,pt,far);
        if(t>=1200)IgnisFx.finale(t,fade,far);
    }
}
