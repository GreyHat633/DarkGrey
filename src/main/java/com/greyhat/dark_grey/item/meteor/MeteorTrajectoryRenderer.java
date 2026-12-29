package com.greyhat.dark_grey.item.meteor;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.component.ComponentMeteor;
import com.greyhat.dark_grey.item.ItemRPGWeapon;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class MeteorTrajectoryRenderer {

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.theWorld == null) return;

        ItemStack stack = player.getCurrentEquippedItem();
        if (stack == null || !(stack.getItem() instanceof ItemRPGWeapon)) return;

        ItemRPGWeapon weapon = (ItemRPGWeapon) stack.getItem();
        ComponentMeteor meteorComponent = null;
        for (IRPGComponent comp : weapon.getAllComponents()) {
            if (comp instanceof ComponentMeteor) {
                meteorComponent = (ComponentMeteor) comp;
                break;
            }
        }

        if (meteorComponent == null || !meteorComponent.config.trajectoryPreview) return;
        if (!player.isUsingItem() || player.getItemInUse() != stack) return;

        int inUseCount = player.getItemInUseCount();
        int maxDuration = stack.getMaxItemUseDuration();
        int heldTicks = maxDuration - inUseCount;

        if (heldTicks < meteorComponent.config.tapThresholdTicks) return;

        float yaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * event.partialTicks;
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * event.partialTicks;

        Vec3 initialVelocity = MeteorLaunchMath.computeInitialVelocity(
            yaw,
            pitch,
            heldTicks,
            meteorComponent.config.tapThresholdTicks,
            meteorComponent.config.maxChargeTicks,
            meteorComponent.config.launchMinSpeed,
            meteorComponent.config.launchMaxSpeed,
            meteorComponent.config.minLaunchElevationDeg,
            meteorComponent.config.maxLaunchElevationDeg);

        MeteorTrajectoryPredictor.PredictionResult prediction = MeteorTrajectoryPredictor
            .predict(player, initialVelocity, meteorComponent.config.trajectoryPreviewMaxTicks);

        renderPrediction(prediction, player, event.partialTicks, heldTicks, meteorComponent.config.maxChargeTicks);
    }

    private void renderPrediction(MeteorTrajectoryPredictor.PredictionResult result, EntityPlayer player,
        float partialTicks, int heldTicks, int maxChargeTicks) {
        if (result.path.isEmpty()) return;

        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase viewEntity = mc.renderViewEntity != null ? mc.renderViewEntity : player;

        double interpPosX = viewEntity.lastTickPosX + (viewEntity.posX - viewEntity.lastTickPosX) * partialTicks;
        double interpPosY = viewEntity.lastTickPosY + (viewEntity.posY - viewEntity.lastTickPosY) * partialTicks;
        double interpPosZ = viewEntity.lastTickPosZ + (viewEntity.posZ - viewEntity.lastTickPosZ) * partialTicks;

        float chargeProgress = Math.min(1.0F, (float) heldTicks / (float) maxChargeTicks);

        // Calculate view center eye emission origin
        Vec3 look = player.getLook(partialTicks);
        double eyeOriginX = interpPosX + look.xCoord * 0.45D;
        double eyeOriginY = interpPosY + player.getEyeHeight() + look.yCoord * 0.45D;
        double eyeOriginZ = interpPosZ + look.zCoord * 0.45D;

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(-interpPosX, -interpPosY, -interpPosZ);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE); // Additive luminous blending
            GL11.glDepthMask(false);

            int pathSize = result.path.size();

            // 1. Pass 1: Wider glowing outer aura (Crimson/Orange glow)
            GL11.glLineWidth(4.5F + chargeProgress * 2.0F);
            GL11.glBegin(GL11.GL_LINE_STRIP);

            // Starting vertex: strictly anchored at player's central eye/crosshair origin
            GL11.glColor4f(1.0F, 0.5F, 0.1F, 0.55F + chargeProgress * 0.25F);
            GL11.glVertex3d(eyeOriginX, eyeOriginY, eyeOriginZ);

            for (int i = 1; i < pathSize; i++) {
                Vec3 p = result.path.get(i);
                float t = (float) i / (float) Math.max(1, pathSize - 1);
                GL11.glColor4f(1.0F, 0.45F * (1.0F - t * 0.5F), 0.05F, 0.45F + chargeProgress * 0.25F);
                GL11.glVertex3d(p.xCoord, p.yCoord, p.zCoord);
            }
            GL11.glEnd();

            // 2. Pass 2: Sharp, bright core trajectory line (Golden-Yellow to Fiery Orange)
            GL11.glLineWidth(2.2F + chargeProgress * 1.0F);
            GL11.glBegin(GL11.GL_LINE_STRIP);

            // Starting vertex: high-brightness radiant spark at crosshair center
            GL11.glColor4f(1.0F, 1.0F, 0.7F, 0.95F);
            GL11.glVertex3d(eyeOriginX, eyeOriginY, eyeOriginZ);

            for (int i = 1; i < pathSize; i++) {
                Vec3 p = result.path.get(i);
                float t = (float) i / (float) Math.max(1, pathSize - 1);
                float r = 1.0F;
                float g = 0.95F - t * 0.45F;
                float b = 0.35F * (1.0F - t);
                float a = 0.85F + chargeProgress * 0.15F;
                GL11.glColor4f(r, g, b, a);
                GL11.glVertex3d(p.xCoord, p.yCoord, p.zCoord);
            }
            GL11.glEnd();

            // 3. Render impact target marker (Shockwave circles & crosshair at landing point)
            if (result.landingPoint != null) {
                Vec3 lp = result.landingPoint;
                double ly = lp.yCoord + 0.03D;

                // Outer ground shockwave ring
                drawGroundCircle(lp.xCoord, ly, lp.zCoord, 1.5D, 1.0F, 0.35F, 0.0F, 0.8F);
                // Inner ground ring
                drawGroundCircle(lp.xCoord, ly, lp.zCoord, 0.75D, 1.0F, 0.85F, 0.15F, 0.95F);

                // Central Crosshair
                GL11.glLineWidth(2.5F);
                GL11.glColor4f(1.0F, 0.9F, 0.25F, 0.95F);
                GL11.glBegin(GL11.GL_LINES);
                double crossSize = 0.9D;
                GL11.glVertex3d(lp.xCoord - crossSize, ly, lp.zCoord);
                GL11.glVertex3d(lp.xCoord + crossSize, ly, lp.zCoord);
                GL11.glVertex3d(lp.xCoord, ly, lp.zCoord - crossSize);
                GL11.glVertex3d(lp.xCoord, ly, lp.zCoord + crossSize);
                GL11.glEnd();
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void drawGroundCircle(double cx, double cy, double cz, double radius, float r, float g, float b, float a) {
        int segments = 36;
        GL11.glLineWidth(2.2F);
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < segments; i++) {
            double angle = i * (Math.PI * 2.0 / segments);
            GL11.glVertex3d(cx + Math.cos(angle) * radius, cy, cz + Math.sin(angle) * radius);
        }
        GL11.glEnd();
    }
}
