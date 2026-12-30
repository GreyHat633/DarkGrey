package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

import org.lwjgl.opengl.GL11;


import com.greyhat.dark_grey.api.BeyondStarOrbitMath;
import com.greyhat.dark_grey.api.BeyondStarSatelliteManager;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class BeyondStarOrbitRenderer {

    private static final int RENDER_ATTRIB_MASK = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
        | GL11.GL_CURRENT_BIT
        | GL11.GL_DEPTH_BUFFER_BIT
        | GL11.GL_TEXTURE_BIT
        | GL11.GL_TRANSFORM_BIT;
    private final Frustrum renderFrustum = new Frustrum();

    @SubscribeEvent
    public void onRenderWorldLast(net.minecraftforge.client.event.RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        float pt = event.partialTicks;

        double tx = net.minecraft.client.renderer.entity.RenderManager.renderPosX;
        double ty = net.minecraft.client.renderer.entity.RenderManager.renderPosY;
        double tz = net.minecraft.client.renderer.entity.RenderManager.renderPosZ;
        this.renderFrustum.setPosition(tx, ty, tz);

        GL11.glPushAttrib(RENDER_ATTRIB_MASK);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(-tx, -ty, -tz);
            for (Object obj : mc.theWorld.playerEntities) {
                if (obj instanceof EntityPlayer) {
                    EntityPlayer player = (EntityPlayer) obj;
                    if(player.getDistanceSq(tx,ty,tz)>64*64) continue;
                    BeyondStarSatelliteManager orbit = BeyondStarSatelliteManager.get(player);
                    if (orbit == null) continue;
                    int count = orbit.getCount();
                    if (count > 0) {
                        double fade = AstralFx.ease(orbit.fadeProgress(pt));
                        if (fade >= 1) continue;
                        for (int i = 0; i < count; i++) {
                            double[] pos = BeyondStarOrbitMath
                                .getOrbitPosition(player, i, count, player.ticksExisted, pt, true);
                            if (isVisible(pos[0], pos[1], pos[2])) {
                                RenderBeyondStarSatellite.star(pos[0],pos[1],pos[2],player.ticksExisted+pt+i*5,fade);
                            }
                        }
                    }
                }
            }
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private boolean isVisible(double x, double y, double z) {
        return renderFrustum.isBoundingBoxInFrustum(AxisAlignedBB.getBoundingBox(x-.64,y-.64,z-.64,x+.64,y+.64,z+.64));
    }
}
