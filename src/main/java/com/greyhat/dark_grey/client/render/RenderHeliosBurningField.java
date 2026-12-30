package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;
import static com.greyhat.dark_grey.client.render.BlockFx.*;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import com.greyhat.dark_grey.entity.EntityHeliosBurningField;

/** 火场坐标与伤害箱共用施放时的方向和尺寸。 */
public final class RenderHeliosBurningField extends Render {
    @Override public void doRender(Entity entity,double x,double y,double z,float yaw,float partial) {
        EntityHeliosBurningField field=(EntityHeliosBurningField)entity;
        double t=entity.ticksExisted+partial;
        double fade=ease(t/4)*ease((field.lifetime()-t)/11);
        double d=x*x+y*y+z*z;
        if(fade<=0 || d>64*64) return;
        push(x,y+.027,z);
        try {
            GL11.glRotated(-entity.rotationYaw,0,1,0);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            draw(field.halfWidth(),field.halfLength(),t,fade,d<24*24?RenderRedSunFireball.density():0);
            T.draw();
        } finally { pop(); }
    }

    static void draw(double w,double l,double t,double fade,double detail) {
        int cols=(int)(4*w),rows=(int)(4*l);
        double pulse=1-ease((t%10)/6);
        for(int i=0;i<cols;i++) for(int j=0;j<rows;j++) {
            int k=i*67+j;
            double x=i*.5+.25-w,z=j*.5+.25-l;
            double n=MartyrCloudMesh.random(k),p=.5+.5*Math.sin(7*n+t*.35);
            boolean rim=i==0||j==0||i==cols-1||j==rows-1;
            tile(T,x,.001,z,.248,.248,n>.6?0x742026:0x411d29,fade*.76);
            if(rim || n>.35)
                tile(T,x,.009,z,n>.42?.24:.107,n>.42?.10:.24,p>.55?0xff8a21:0xf34417,fade*(.51+.38*pulse));
            if(i==0 || i==cols-1) tile(T,Math.copySign(w-.05,x),.018,z,.05,.25,0xffce68,fade);
            if(j==0 || j==rows-1) tile(T,x,.019,Math.copySign(l-.05,z),.25,.05,0xffce68,fade);
            if(detail==0 || MartyrCloudMesh.random(k+372)>(rim?.58:.23)*detail) continue;
            double h=fade*(.19+.42*p+.30*pulse)*(rim?1:.72);
            column(T,x,.02,z,.13,.12,h*.55,0xff5118,.82*fade,false);
            column(T,x+.03,h*.55,z,.088,.075,h*.81,0xff9826,.85*fade,false);
            column(T,x-.01,h*.81,z,.043,.049,h,0xffed95,.94*fade,false);
            double f=(n+t*.058)%1;
            column(T,x+.12*f,h+f,z,.032,.032,h+f+.07,0xffb137,fade*(1-f),true);
        }
    }
    @Override protected ResourceLocation getEntityTexture(Entity e) { return null; }
}
