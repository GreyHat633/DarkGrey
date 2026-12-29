package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.entity.EntityStarBullet;

public final class RenderStarBullet extends Render {
    @Override
    public void doRender(Entity e,double x,double y,double z,float yaw,float pt) {
        int palette=((EntityStarBullet)e).palette();
        double time=e.ticksExisted+pt;
        double r=palette==2?.257:.186;
        boolean near=x*x+y*y+z*z<32*32;
        NovaPlanet.draw(x,y,z,r,time*3,palette,near);
        if(!near) return;
        push(x,y,z);
        try {
            GL11.glRotated(Math.toDegrees(Math.atan2(-e.motionX,-e.motionZ)),0,1,0);
            GL11.glRotated(Math.toDegrees(Math.atan2(e.motionY,
                Math.sqrt(e.motionX*e.motionX+e.motionZ*e.motionZ))),1,0,0);
            double len=Math.min(1.42,time*.96);
            begin();
            tube(0,0,len,r,.01,8,palette==2?0xff6026:palette==1?0xe884ff:0x57dfff,.55,0);
            tube(0,0,len*.76,.52*r,0,8,0xfffaeb,.7,0);
            T.draw();
        } finally {
            pop();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
