package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.entity.EntityHydrothermalVent;
import java.util.Random;

public class RenderHydrothermalVent extends Render {

    private static final ResourceLocation WARNING_TEXTURE = new ResourceLocation(
        DarkGrey.MODID,
        "textures/particles/solar_ray_circle.png");
    private static final ResourceLocation WATER_TEXTURE = new ResourceLocation(
        "textures/blocks/water_flow.png");
    private static final ResourceLocation DROPLET_TEXTURE = new ResourceLocation(
        "textures/blocks/water_still.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (!(entity instanceof EntityHydrothermalVent)) return;
        EntityHydrothermalVent vent = (EntityHydrothermalVent) entity;

        float exactTicks = vent.ticksExisted + partialTicks;
        float h = (float) vent.getWaterHeight();

        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 0.05, z);
        
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_CULL_FACE);

        Tessellator tessellator = Tessellator.instance;

        // 1. Warning Runes (Ticks 0-10)
        if (exactTicks < 10.0F) {
            float alpha = 0.5F + 0.3F * MathHelper.sin(exactTicks * 0.8F);
            this.bindTexture(WARNING_TEXTURE);
            
            // Outer Rune (Orange-Red heat)
            GL11.glPushMatrix();
            GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(exactTicks * 5.0F, 0.0F, 0.0F, 1.0F);
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(1.0F, 0.18F, 0.02F, alpha);
            drawFlatQuad(tessellator, 0.85F);
            tessellator.draw();
            GL11.glPopMatrix();

            // Inner Rune (Gold, reverse spin)
            GL11.glPushMatrix();
            GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(-exactTicks * 8.0F, 0.0F, 0.0F, 1.0F);
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(1.0F, 0.65F, 0.08F, alpha * 0.9F);
            drawFlatQuad(tessellator, 0.55F);
            tessellator.draw();
            GL11.glPopMatrix();
        } 
        
        // 2. Eruption Simulation (Ticks 10-20)
        if (exactTicks >= 10.0F && exactTicks <= 20.0F) {
            float t = exactTicks - 10.0F; // 0.0 to 10.0
            float coreAlpha = 1.0F;
            if (t > 5.0F) coreAlpha = 1.0F - ((t - 5.0F) / 5.0F); // Fade out last 5 ticks

            // --- A. Main Flared Fountain Core ---
            this.bindTexture(WATER_TEXTURE);
            float vOffsetUp = -t * 0.4F;
            float vOffsetDown = t * 0.2F;
            
            // Draw a bottom steam/heat glow
            GL11.glPushMatrix();
            GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
            this.bindTexture(WARNING_TEXTURE);
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(1.0F, 0.48F, 0.16F, coreAlpha * 0.28F);
            drawFlatQuad(tessellator, 0.9F);
            tessellator.draw();
            GL11.glPopMatrix();

            // Inner Core Cylinder (Clean bright cyan, NO texture to avoid grayscale darkening)
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(0.8F, 0.95F, 1.0F, coreAlpha * 0.6F);
            drawFlowingCylinder(tessellator, 0.45F, 0.45F + (h * 0.05F), h, 0, 16);
            tessellator.draw();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            
            // Outer Water Layer (Vibrant Minecraft water blue)
            this.bindTexture(WATER_TEXTURE);
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(0.2F, 0.6F, 1.0F, coreAlpha * 0.45F);
            drawFlowingCylinder(tessellator, 0.65F, 0.95F + (h * 0.15F), h, vOffsetDown, 16);
            tessellator.draw();

            // --- B. Parabolic Droplets & Crown Splash ---
            this.bindTexture(DROPLET_TEXTURE);
            Random rand = new Random(entity.getEntityId());
            float viewY = this.renderManager.playerViewY;
            float viewX = this.renderManager.playerViewX;
            
            // Pre-calculate to reduce matrix operations
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(0.4F, 0.8F, 1.0F, coreAlpha * 0.9F);
            
            for (int i = 0; i < 40; i++) {
                float vX = (rand.nextFloat() - 0.5F) * 1.2F;
                float vZ = (rand.nextFloat() - 0.5F) * 1.2F;
                float vY = 0.8F + rand.nextFloat() * 1.5F;
                float gravity = 0.18F;
                
                float dropX = vX * t;
                float dropY = vY * t - 0.5F * gravity * t * t;
                float dropZ = vZ * t;
                
                if (dropY < 0.0F) continue; // Hit ground
                
                // Crown Splash Logic (Hit ceiling)
                if (dropY >= h) {
                    float excess = dropY - h;
                    dropY = h - excess * 0.3F; // Bounce down slightly
                    dropX += vX * excess * 1.5F; // Spread rapidly horizontal
                    dropZ += vZ * excess * 1.5F;
                }
                
                // Draw BillBoard droplet (Clear bright arc/drops)
                float dropSize = 0.04F + rand.nextFloat() * 0.06F;
                
                float minX = dropX - dropSize;
                float maxX = dropX + dropSize;
                float minZ = dropZ - dropSize;
                float maxZ = dropZ + dropSize;
                
                // Horizontal Quad
                tessellator.addVertexWithUV(minX, dropY, minZ, 0, 0);
                tessellator.addVertexWithUV(maxX, dropY, minZ, 1, 0);
                tessellator.addVertexWithUV(maxX, dropY, maxZ, 1, 1);
                tessellator.addVertexWithUV(minX, dropY, maxZ, 0, 1);
                
                // Vertical Quad (Cross)
                tessellator.addVertexWithUV(dropX, dropY - dropSize, minZ, 0, 0);
                tessellator.addVertexWithUV(dropX, dropY - dropSize, maxZ, 1, 0);
                tessellator.addVertexWithUV(dropX, dropY + dropSize, maxZ, 1, 1);
                tessellator.addVertexWithUV(dropX, dropY + dropSize, minZ, 0, 1);
            }
            tessellator.draw();
        }

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    private void drawFlatQuad(Tessellator tessellator, float radius) {
        tessellator.addVertexWithUV(-radius, -radius, 0, 0, 0);
        tessellator.addVertexWithUV(radius, -radius, 0, 1, 0);
        tessellator.addVertexWithUV(radius, radius, 0, 1, 1);
        tessellator.addVertexWithUV(-radius, radius, 0, 0, 1);
    }

    private void drawFlowingCylinder(Tessellator tessellator, float radiusBottom, float radiusTop, float h, float vOffset, int segments) {
        double angleStep = (Math.PI * 2) / segments;
        for (int i = 0; i < segments; i++) {
            double angle1 = i * angleStep;
            double angle2 = (i + 1) * angleStep;

            float x1_B = radiusBottom * (float)Math.cos(angle1);
            float z1_B = radiusBottom * (float)Math.sin(angle1);
            float x2_B = radiusBottom * (float)Math.cos(angle2);
            float z2_B = radiusBottom * (float)Math.sin(angle2);

            float x1_T = radiusTop * (float)Math.cos(angle1);
            float z1_T = radiusTop * (float)Math.sin(angle1);
            float x2_T = radiusTop * (float)Math.cos(angle2);
            float z2_T = radiusTop * (float)Math.sin(angle2);

            double u1 = (double) i / segments;
            double u2 = (double) (i + 1) / segments;

            tessellator.addVertexWithUV(x1_B, 0, z1_B, u1, h + vOffset);
            tessellator.addVertexWithUV(x2_B, 0, z2_B, u2, h + vOffset);
            tessellator.addVertexWithUV(x2_T, h, z2_T, u2, 0 + vOffset);
            tessellator.addVertexWithUV(x1_T, h, z1_T, u1, 0 + vOffset);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return WATER_TEXTURE;
    }
}
