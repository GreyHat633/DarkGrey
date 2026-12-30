package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.entity.EntityUndergroundSunOrb;

public class RenderUndergroundSunOrb extends Render {

    private static final ResourceLocation ORB_TEXTURE = new ResourceLocation(
        DarkGrey.MODID,
        "textures/entity/underground_sun_eye.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (!(entity instanceof EntityUndergroundSunOrb)) return;
        EntityUndergroundSunOrb orb = (EntityUndergroundSunOrb) entity;

        double renderX = x;
        double renderY = y + 0.3D;
        double renderZ = z;

        if (orb.getOrbState() == EntityUndergroundSunOrb.STATE_FOLLOWING) {
            Entity owner = orb.getOwnerEntity();
            if (owner != null) {
                long time = orb.worldObj.getTotalWorldTime();
                double rad = orb.getOrbitAngleRadians(partialTicks);

                double offsetX = Math.cos(rad) * orb.getOrbitRadius();
                double offsetZ = Math.sin(rad) * orb.getOrbitRadius();
                double offsetY = orb.getOrbitHeight() + Math.sin((time + partialTicks) * 0.1) * 0.2;

                double interpOwnerX = owner.lastTickPosX + (owner.posX - owner.lastTickPosX) * partialTicks;
                double interpOwnerY = owner.lastTickPosY + (owner.posY - owner.lastTickPosY) * partialTicks;
                double interpOwnerZ = owner.lastTickPosZ + (owner.posZ - owner.lastTickPosZ) * partialTicks;

                renderX = interpOwnerX - this.renderManager.renderPosX + offsetX;
                renderY = interpOwnerY - this.renderManager.renderPosY + offsetY;
                renderZ = interpOwnerZ - this.renderManager.renderPosZ + offsetZ;
            }
        }

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT
            | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(renderX, renderY, renderZ);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(-renderManager.playerViewX, 1, 0, 0);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            bindEntityTexture(entity);
            // 眼睛始终保持水平。外围金焰随呼吸起伏，瞳孔使用普通透明度混合保留暗部。
            double pulse = Math.sin((entity.ticksExisted + partialTicks) * 0.16);
            double half = orb.getOrbState() == EntityUndergroundSunOrb.STATE_FLYING ? 0.39 : 0.34;
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            sprite(half * (1.16 + 0.04 * pulse), 0xFFAD46, (int) (66 + 16 * pulse));
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            sprite(half, 0xFFFFFF, 255);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            double age=entity.ticksExisted+partialTicks;
            boolean flying=orb.getOrbState()==EntityUndergroundSunOrb.STATE_FLYING;
            AstralFx.begin();
            eye(half,age,flying,renderX*renderX+renderY*renderY+renderZ*renderZ<32*32);
            Tessellator.instance.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // 保留旧金箔底图。仅覆盖虹膜内部，瞳孔会随飞行收紧。
    static void eye(double r,double t,boolean flying,boolean near) {
        Tessellator m=Tessellator.instance;
        double unit=r/64, pupil=flying?3.2:5.0+1.6*Math.sin(t*.15);
        for(int y=-9;y<=9;y++) {
            int w=(int)Math.sqrt(90-y*y);
            int color=Math.abs(y)>7?0x47335e:y<0?0x9e7ab0:0x574373;
            BlockFx.column(m,-unit,(y+1)*unit,0,(w+.5)*unit,.0002,(y+2)*unit,color,1,false);
            if(Math.abs(y)<=pupil) {
                double b=Math.floor(Math.sqrt(pupil*pupil-y*y))+.5;
                BlockFx.column(m,-unit,(y+1)*unit,-.001,b*unit,.0002,(y+2)*unit,0x130d21,1,false);
            }
        }
        BlockFx.column(m,-3*unit,3*unit,-.002,1.45*unit,.0002,5.8*unit,0xfffbf8,.96,false);
        if(!near) return;
        for(int i=0;i<16;i++) {
            double a=i*Math.PI/8-.03,f=.5+.5*Math.sin(i*2.37+t*.22);
            for(int k=0;k<5;k++) {
                double d=(.83+k*.054+.045*f)*r;
                double q=a+Math.sin(k*1.35-t*.28+i)*.052;
                double x=Math.rint(Math.cos(q)*d/unit)*unit,y=Math.rint(Math.sin(q)*d/unit)*unit;
                double b=(2.4-.31*k)*unit;
                BlockFx.column(m,x,y-b,0,b,.0002,y+b,k<2?0xf69a18:0xffdf70,(1-k*.155)*(.43+f*.47),false);
            }
        }
    }

    private static void sprite(double r, int color, int alpha) {
        Tessellator m = Tessellator.instance;
        m.startDrawingQuads();
        m.setBrightness(0xF000F0);
        m.setColorRGBA_I(color, alpha);
        m.addVertexWithUV(-r, -r, 0, 0, 1);
        m.addVertexWithUV(r, -r, 0, 1, 1);
        m.addVertexWithUV(r, r, 0, 1, 0);
        m.addVertexWithUV(-r, r, 0, 0, 0);
        m.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ORB_TEXTURE;
    }
}
