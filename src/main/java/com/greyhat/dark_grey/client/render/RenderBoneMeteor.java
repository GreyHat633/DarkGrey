package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Broken marrow plates around a cold core. The stationary plume stretches up the fall axis. */
public final class RenderBoneMeteor extends Render {
    private final FacetMesh core=new FacetMesh();
    public RenderBoneMeteor() {
        shadowSize=.5F;
        core.box(0x4c92b8,-.55,-.57,-.55,1.1,1.14,1.1);
        for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) for(int k=-1;k<=1;k++) {
            if(i*i+j*j+k*k!=2) continue;
            double w=.51+.065*Math.sin(i*7+j*11+k*13);
            double x=i*.53,y=j*.56,z=k*.53;
            double a=i==0?.82:w, b=j==0?.85:w, d=k==0?.84:w;
            core.box((i+j+k)==0?0xab8c74:0xd3b790,x-a/2,y-b/2,z-d/2,a,b,d);
            core.box(0xffedbe,x*1.37-a*.35,y*1.37-b*.35,z*1.37-d*.35,a*.70,b*.70,d*.70);
        }
        for(int s=-1;s<=1;s+=2) {
            core.box(0x9ddfff,s*.71-.18,-.21,-.21,.36,.42,.42);
            core.box(0x9ddfff,-.21,-.21,s*.71-.18,.42,.42,.36);
            core.box(0xf4d6a2,-.26,s*.78-.2,-.26,.52,.4,.52);
        }
    }

    @Override public void doRender(Entity e,double x,double y,double z,float yaw,float partial) {
        double t=e.ticksExisted+partial, clock=t+e.getEntityId()*13.0;
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            GL11.glTranslated(x,y,z);
            GL11.glRotatef((float)(clock*6),.38f,1,.6f);
            core.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
        pushSmooth(x,y,z);
        try {
            GL11.glRotatef(-90,1,0,0);
            double h=Math.min(4.7,Math.max(.35,t*.72));
            begin();
            tube(0,-.29,h,.79,.08,20,RelicFx.ICE,.40,0);
            tube(0,-.12,h*.74,.93,.1,20,RelicFx.PEARL,.19,0);
            for(int i=0;i<9;i++) {
                double a=i*TAU/9+clock*.14;
                double px=Math.cos(a)*.77,py=Math.sin(a)*.77;
                for(int j=1;j<=5;j++) {
                    double f=j*.2,r=.81-.47*f;
                    double u=r*Math.cos(a-f*1.96),v=r*Math.sin(a-f*1.96);
                    RelicFx.line(px,py,(f-.2)*h,u,v,f*h,.115*(1.13-f),i%3==0?0xffb45e:0xa0ecff,
                        .62*(1.2-f),.62*(1-f));
                    px=u; py=v;
                }
                double q=(t*.095+i*.37)%1;
                RelicFx.shard(Math.cos(a)*(1+q*.39),Math.sin(a)*(1+q*.39),q*h,a,
                    .079*(1-q),.23*(1-q),RelicFx.PEARL,1-q);
            }
            T.draw();
        } finally { pop(); }
    }

    @Override protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
