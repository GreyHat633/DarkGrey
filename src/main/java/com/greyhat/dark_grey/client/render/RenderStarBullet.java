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
        double r=palette==2?.275:.223;
        boolean near=x*x+y*y+z*z<32*32;
        double opacity=ease((com.greyhat.dark_grey.combat.SupernovaOrbit.LIFETIME-time)/7);
        net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getMinecraft();
        if (mc.gameSettings.thirdPersonView==0 && mc.renderViewEntity!=null && x*x+y*y+z*z<9) {
            net.minecraft.util.Vec3 look=mc.renderViewEntity.getLook(pt);
            double d=Math.max(.001,Math.sqrt(x*x+y*y+z*z));
            double align=(x*look.xCoord+y*look.yCoord+z*look.zCoord)/d;
            // 贴近准星时留出视野，但已发射的行星仍可看见。只在相机穿过球体时完全隐藏。
            double close = ease((align-.60)/.35)*ease((2.35-d)/1.65);
            opacity *= (1-.55*close)*ease((d-.18)/.37);
            r *= 1-.30*close;
        }
        if (opacity<.01) return;
        NovaPlanet.draw(x,y,z,r,time*1.6,palette,near,opacity);
        if(!near) return;
        push(x,y,z);
        GL11.glPushAttrib(GL11.GL_LIGHTING_BIT);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glRotated(Math.toDegrees(Math.atan2(-e.motionX,-e.motionZ)),0,1,0);
            GL11.glRotated(Math.toDegrees(Math.atan2(e.motionY,
                Math.sqrt(e.motionX*e.motionX+e.motionZ*e.motionZ))),1,0,0);
            double len=Math.min(1.38, .24+time*.35);
            // 彗尾从背光侧伸出，避免内核在正面盖住球体纹理。
            GL11.glTranslated(0,0,r*.78);
            begin();
            tube(0,0,len,r*.70,.01,10,palette==2?0xff6026:palette==1?0xe884ff:0x57dfff,.50*opacity,0);
            tube(0,0,len*.72,.24*r,0,8,0xffedbe,.52*opacity,0);
            T.draw();
        } finally {
            GL11.glPopAttrib();
            pop();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
