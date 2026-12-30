package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.entity.EntityWolfsbaneBullet;

/** 弹体沿自身速度轴绘制，底火朝后。近镜头渐隐不改变服务端的出膛点。 */
public final class GunRoundRenderer extends Render {
    public static final int BONE=0, WOLF=1, SOLAR=2;
    private final int kind;
    public GunRoundRenderer(int kind) { this.kind=kind; }

    @Override
    public void doRender(Entity e,double x,double y,double z,float yaw,float pt) {
        double dist=x*x+y*y+z*z;
        boolean first=Minecraft.getMinecraft().gameSettings.thirdPersonView==0;
        double alpha=first?ease((Math.sqrt(dist)-.52)/.8):1;
        if(alpha<.005) return;
        boolean heavy=e instanceof EntityWolfsbaneBullet && ((EntityWolfsbaneBullet)e).isHeavyStrike();
        int tint=kind==BONE?0xffe0ae:kind==SOLAR?0xff8c23:heavy?0xff3251:0x58deff;
        int hull=kind==BONE?0xe8cb9e:kind==SOLAR?0xa83917:0x5e759a;
        double r=kind==BONE?.145:heavy?.075:.054;
        int n=dist<24*24?8:5;
        push(x,y,z);
        try {
            GL11.glRotated(Math.toDegrees(Math.atan2(e.motionX,e.motionZ)),0,1,0);
            GL11.glRotated(-Math.toDegrees(Math.atan2(e.motionY,Math.hypot(e.motionX,e.motionZ))),1,0,0);
            GL11.glRotated((e.ticksExisted+pt)*24,0,0,1);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(alpha>.98);
            begin();
            ring(0,0,-1.65*r,0,.94*r,n,tint,alpha,alpha);
            tube(0,-1.65*r,-1.24*r,.94*r,r,n,0xffba5a,alpha,alpha);
            tube(0,-1.24*r,.48*r,.88*r,.88*r,n,hull,alpha,alpha);
            tube(0,.48*r,.89*r,r,.92*r,n,tint,alpha,alpha);
            tube(0,.89*r,2.56*r,.92*r,0,n,0xfff3cf,alpha,alpha);
            T.draw();
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            double len=Math.min(Math.max(0,e.ticksExisted+pt)*.74, kind==BONE?.83:1.14);
            if(first) len=Math.min(len, Math.max(0,Math.sqrt(dist)-.8-1.65*r));
            if(len>.01) {
                begin();
                tube(0,-1.65*r,-1.65*r-len,1.07*r,.015*r,n,tint,.61*alpha,0);
                tube(0,-1.65*r,-1.65*r-len*.73,.56*r,.01*r,n,0xfff6d6,.89*alpha,0);
                T.draw();
            }
        } finally { pop(); }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return null; }
}
