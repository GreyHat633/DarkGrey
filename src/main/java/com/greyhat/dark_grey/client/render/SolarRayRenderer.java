package com.greyhat.dark_grey.client.render;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class SolarRayRenderer {

    public static final SolarRayRenderer INSTANCE = new SolarRayRenderer();

    private static final ResourceLocation CIRCLE_TEXTURE = new ResourceLocation(
        "dark_grey",
        "textures/particles/solar_ray_circle.png");

    public static class ClientCastData {

        public final int entityId;
        public byte phaseId;
        public int currentTicks;
        public long startWorldTime;
        public float[] beamVisualTicks = new float[4];
        public float[] beamLengths = new float[4];
        public boolean isFused;

        public ClientCastData(int entityId, byte phaseId, int currentTicks) {
            this.entityId = entityId;
            this.phaseId = phaseId;
            this.currentTicks = currentTicks;
            this.startWorldTime = Minecraft.getMinecraft().theWorld != null
                ? Minecraft.getMinecraft().theWorld.getTotalWorldTime()
                : 0L;
            for (int i = 0; i < 4; i++) {
                this.beamLengths[i] = 32.0f;
            }
        }
    }

    private final Map<Integer, ClientCastData> activeCasts = new ConcurrentHashMap<>();

    private SolarRayRenderer() {}

    public void updateCast(int entityId, byte phaseId, int currentTicks, boolean isEnd) {
        if (isEnd) {
            activeCasts.remove(entityId);
        } else {
            ClientCastData data = activeCasts.get(entityId);
            if (data == null) {
                data = new ClientCastData(entityId, phaseId, currentTicks);
                activeCasts.put(entityId, data);
            } else {
                data.phaseId = phaseId;
                data.currentTicks = currentTicks;
            }
            data.isFused = (phaseId == 3);
        }
    }

    public void triggerPulse(int entityId, boolean isFused, float[] lengths) {
        ClientCastData data = activeCasts.get(entityId);
        if (data != null) {
            data.isFused = isFused;
            for (int i = 0; i < 4; i++) {
                data.beamVisualTicks[i] = 6.0f; // Visual beam duration in ticks
                if (lengths != null && i < lengths.length) {
                    data.beamLengths[i] = lengths[i];
                }
            }
        }
    }

    public boolean isPlayerFused(int entityId) {
        ClientCastData data = activeCasts.get(entityId);
        return data != null && data.isFused && data.phaseId == 3;
    }

    public void clearAll() {
        activeCasts.clear();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.isGamePaused()) return;

        Iterator<Map.Entry<Integer, ClientCastData>> it = activeCasts.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ClientCastData> entry = it.next();
            ClientCastData data = entry.getValue();
            data.currentTicks++;

            for (int i = 0; i < 4; i++) {
                if (data.beamVisualTicks[i] > 0) {
                    data.beamVisualTicks[i] -= 1.0f;
                }
            }

            Entity entity = mc.theWorld.getEntityByID(data.entityId);
            if (entity == null || entity.isDead) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || activeCasts.isEmpty()) {
            return;
        }

        double interpCamX = mc.thePlayer.lastTickPosX
            + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * event.partialTicks;
        double interpCamY = mc.thePlayer.lastTickPosY
            + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * event.partialTicks;
        double interpCamZ = mc.thePlayer.lastTickPosZ
            + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * event.partialTicks;

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();

        try {
            GL11.glTranslated(-interpCamX, -interpCamY, -interpCamZ);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE); // Additive blending for brilliant glow
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_TEXTURE_2D);

            for (ClientCastData cast : activeCasts.values()) {
                Entity casterEntity = mc.theWorld.getEntityByID(cast.entityId);
                if (!(casterEntity instanceof EntityLivingBase)) continue;
                EntityLivingBase caster = (EntityLivingBase) casterEntity;

                renderSolarCast(caster, cast, event.partialTicks);
            }
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void renderSolarCast(EntityLivingBase caster, ClientCastData cast, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        Tessellator tessellator = Tessellator.instance;

        double interpX = caster.lastTickPosX + (caster.posX - caster.lastTickPosX) * partialTicks;
        double interpY = caster.lastTickPosY + (caster.posY - caster.lastTickPosY) * partialTicks;
        double interpZ = caster.lastTickPosZ + (caster.posZ - caster.lastTickPosZ) * partialTicks;

        float yaw = caster.prevRotationYaw + (caster.rotationYaw - caster.prevRotationYaw) * partialTicks;
        float pitch = caster.prevRotationPitch + (caster.rotationPitch - caster.prevRotationPitch) * partialTicks;

        float fYaw = -yaw * 0.017453292F - (float) Math.PI;
        float fPitch = -pitch * 0.017453292F;
        float cPitch = -MathHelper.cos(fPitch);

        Vec3 forward = Vec3
            .createVectorHelper(MathHelper.sin(fYaw) * cPitch, MathHelper.sin(fPitch), MathHelper.cos(fYaw) * cPitch)
            .normalize();

        Vec3 right;
        if (Math.abs(forward.xCoord) < 1e-4 && Math.abs(forward.zCoord) < 1e-4) {
            right = Vec3.createVectorHelper(1, 0, 0);
        } else {
            right = Vec3.createVectorHelper(-forward.zCoord, 0, forward.xCoord)
                .normalize();
        }
        Vec3 up = right.crossProduct(forward)
            .normalize();

        // Eye anchor at exact eye height
        double anchorX = interpX;
        double anchorY = interpY + caster.getEyeHeight();
        double anchorZ = interpZ;

        float animTime = cast.currentTicks + partialTicks;

        if (cast.phaseId == 0) {
            // PREPARING (0-40 ticks): 4 small circles appear and scale up
            float prepProgress = MathHelper.clamp_float((float) cast.currentTicks / 40.0f, 0.0f, 1.0f);
            float haloAlpha = 0.4f + 0.5f * prepProgress;
            float scaleProgress = (float) Math.pow(prepProgress, 0.5);

            double s = 1.15;
            double[] baseOffsets = new double[] { -1.5 * s, -0.5 * s, 0.5 * s, 1.5 * s };

            mc.getTextureManager()
                .bindTexture(CIRCLE_TEXTURE);

            for (int i = 0; i < 4; i++) {
                double curRight = baseOffsets[i];

                double circleX = anchorX + forward.xCoord * 1.5 + right.xCoord * curRight;
                double circleY = anchorY + forward.yCoord * 1.5 + right.yCoord * curRight;
                double circleZ = anchorZ + forward.zCoord * 1.5 + right.zCoord * curRight;

                Vec3 center = Vec3.createVectorHelper(circleX, circleY, circleZ);
                float rotDir = (i % 2 == 0) ? 1.0f : -1.0f;
                drawTexturedQuad3D(
                    tessellator,
                    center,
                    right,
                    up,
                    0.55f * scaleProgress,
                    animTime * 2.5f * rotDir,
                    1.0f,
                    0.85f,
                    0.35f,
                    haloAlpha);
            }

        } else if (cast.phaseId == 1 || cast.phaseId == 2) {
            // ARRAY_ACTIVE (40-100 ticks) or AGGREGATING (100-200 ticks)
            double s = 1.15;
            double[] baseOffsets = new double[] { -1.5 * s, -0.5 * s, 0.5 * s, 1.5 * s };

            double progress = 0.0;
            if (cast.phaseId == 2) {
                int aggTicks = cast.currentTicks - 100;
                progress = MathHelper.clamp_double((double) aggTicks / 100.0, 0.0, 1.0);
                progress = progress * progress * (3.0 - 2.0 * progress);
            }

            mc.getTextureManager()
                .bindTexture(CIRCLE_TEXTURE);

            for (int i = 0; i < 4; i++) {
                double curRight = baseOffsets[i] * (1.0 - progress);

                double circleX = anchorX + forward.xCoord * 1.5 + right.xCoord * curRight;
                double circleY = anchorY + forward.yCoord * 1.5 + right.yCoord * curRight;
                double circleZ = anchorZ + forward.zCoord * 1.5 + right.zCoord * curRight;

                Vec3 center = Vec3.createVectorHelper(circleX, circleY, circleZ);
                float rotDir = (i % 2 == 0) ? 1.0f : -1.0f;
                float pulse = 0.85f + 0.15f * MathHelper.sin((animTime + i * 1.5f) * 0.4f);
                drawTexturedQuad3D(
                    tessellator,
                    center,
                    right,
                    up,
                    0.55f * pulse,
                    animTime * 2.5f * rotDir,
                    1.0f,
                    0.85f,
                    0.35f,
                    0.9f);

                // Render continuous Ray Beam
                float beamAlpha = 0.55f + 0.15f * MathHelper.sin((animTime + i * 1.5f) * 0.4f);
                float beamLen = cast.beamLengths[i] > 0 ? cast.beamLengths[i] : 32.0f;

                renderBeam(
                    tessellator,
                    circleX,
                    circleY,
                    circleZ,
                    forward,
                    beamLen,
                    0.15f,
                    1.0f,
                    0.9f,
                    0.4f,
                    beamAlpha);
            }

        } else if (cast.phaseId == 3) {
            // FUSED (200-400 ticks): Giant Halo + Blinding Continuous Solar Death Ray
            double fusedX = anchorX + forward.xCoord * 1.5;
            double fusedY = anchorY + forward.yCoord * 1.5;
            double fusedZ = anchorZ + forward.zCoord * 1.5;

            // 1. Giant Solar Halo Array
            mc.getTextureManager()
                .bindTexture(CIRCLE_TEXTURE);
            Vec3 center = Vec3.createVectorHelper(fusedX, fusedY, fusedZ);

            // Outer golden ring
            float outerPulse = 1.35f + 0.08f * MathHelper.sin(animTime * 0.5f);
            drawTexturedQuad3D(tessellator, center, right, up, outerPulse, animTime * 1.8f, 1.0f, 0.8f, 0.2f, 0.95f);

            // Inner counter-rotating sun core
            drawTexturedQuad3D(tessellator, center, right, up, 0.85f, -animTime * 3.2f, 1.0f, 1.0f, 0.7f, 1.0f);

            // 2. Continuous Massive Solar Death Ray
            float maxLen = cast.beamLengths[0] > 0 ? cast.beamLengths[0] : 32.0f;

            // Outer solar corona sheath (Deep orange/red-gold, thick)
            float coronaPulse = 0.85f + 0.05f * MathHelper.sin(animTime * 0.8f);
            renderBeam(tessellator, fusedX, fusedY, fusedZ, forward, maxLen, coronaPulse, 1.0f, 0.35f, 0.05f, 0.85f);

            // Inner blazing core beam (Bright gold/white, thick core)
            float corePulse = 0.38f + 0.03f * MathHelper.cos(animTime * 1.2f);
            renderBeam(tessellator, fusedX, fusedY, fusedZ, forward, maxLen, corePulse, 1.0f, 0.95f, 0.8f, 1.0f);
        }
    }

    private void drawTexturedQuad3D(Tessellator tess, Vec3 center, Vec3 right, Vec3 up, float radius, float angleDeg,
        float r, float g, float b, float a) {
        float rad = (float) Math.toRadians(angleDeg);
        float cos = MathHelper.cos(rad);
        float sin = MathHelper.sin(rad);

        tess.startDrawingQuads();
        tess.setColorRGBA_F(r, g, b, a);

        float[][] corners = { { -1, -1 }, { -1, 1 }, { 1, 1 }, { 1, -1 } };
        float[][] uvs = { { 0, 0 }, { 0, 1 }, { 1, 1 }, { 1, 0 } };

        for (int i = 0; i < 4; i++) {
            float lx = corners[i][0] * radius;
            float ly = corners[i][1] * radius;

            float rx = lx * cos - ly * sin;
            float ry = lx * sin + ly * cos;

            double px = center.xCoord + right.xCoord * rx + up.xCoord * ry;
            double py = center.yCoord + right.yCoord * rx + up.yCoord * ry;
            double pz = center.zCoord + right.zCoord * rx + up.zCoord * ry;

            tess.addVertexWithUV(px, py, pz, uvs[i][0], uvs[i][1]);
        }
        tess.draw();
    }

    private void renderBeam(Tessellator tess, double sx, double sy, double sz, Vec3 dir, float length, float radius,
        float r, float g, float b, float a) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);

        double ex = sx + dir.xCoord * length;
        double ey = sy + dir.yCoord * length;
        double ez = sz + dir.zCoord * length;

        // Calculate perpendicular vectors to beam direction
        Vec3 perp1;
        if (Math.abs(dir.yCoord) < 0.9) {
            perp1 = Vec3.createVectorHelper(-dir.zCoord, 0, dir.xCoord)
                .normalize();
        } else {
            perp1 = Vec3.createVectorHelper(1, 0, 0)
                .normalize();
        }
        Vec3 perp2 = dir.crossProduct(perp1)
            .normalize();

        int segments = 8;
        tess.startDrawingQuads();
        tess.setColorRGBA_F(r, g, b, a);

        for (int i = 0; i < segments; i++) {
            double angle1 = (i * 2.0 * Math.PI) / segments;
            double angle2 = ((i + 1) * 2.0 * Math.PI) / segments;

            double cos1 = Math.cos(angle1) * radius;
            double sin1 = Math.sin(angle1) * radius;
            double cos2 = Math.cos(angle2) * radius;
            double sin2 = Math.sin(angle2) * radius;

            double p1x = sx + perp1.xCoord * cos1 + perp2.xCoord * sin1;
            double p1y = sy + perp1.yCoord * cos1 + perp2.yCoord * sin1;
            double p1z = sz + perp1.zCoord * cos1 + perp2.zCoord * sin1;

            double p2x = sx + perp1.xCoord * cos2 + perp2.xCoord * sin2;
            double p2y = sy + perp1.yCoord * cos2 + perp2.yCoord * sin2;
            double p2z = sz + perp1.zCoord * cos2 + perp2.zCoord * sin2;

            double p3x = ex + perp1.xCoord * cos2 + perp2.xCoord * sin2;
            double p3y = ey + perp1.yCoord * cos2 + perp2.yCoord * sin2;
            double p3z = ez + perp1.zCoord * cos2 + perp2.zCoord * sin2;

            double p4x = ex + perp1.xCoord * cos1 + perp2.xCoord * sin1;
            double p4y = ey + perp1.yCoord * cos1 + perp2.yCoord * sin1;
            double p4z = ez + perp1.zCoord * cos1 + perp2.zCoord * sin1;

            tess.addVertex(p1x, p1y, p1z);
            tess.addVertex(p2x, p2y, p2z);
            tess.addVertex(p3x, p3y, p3z);
            tess.addVertex(p4x, p4y, p4z);
        }

        tess.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world != null && event.world.isRemote) {
            clearAll();
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        clearAll();
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        clearAll();
    }
}
