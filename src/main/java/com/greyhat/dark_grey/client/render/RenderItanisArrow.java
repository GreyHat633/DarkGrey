package com.greyhat.dark_grey.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.entity.EntityItanisArrow;
import com.greyhat.dark_grey.entity.EntityItanisArrow.ArrowState;

public class RenderItanisArrow extends Render {
    private static final ResourceLocation ARROW_TEXTURE =
        new ResourceLocation("dark_grey", "textures/entity/itanis_arrow.png");

    private final java.util.Map<EntityItanisArrow, Motion> poses = new java.util.WeakHashMap<>();

    static double smooth(double f) {
        f = Math.min(1, Math.max(0,f));
        return f*f*(3-2*f);
    }

    /** 只在阵列扩编时修改目标值，按游戏时间插值，帧率不影响过渡速度。 */
    static final class Motion {
        private int total;
        private double start, from, to;
        double at(int slot, int next, double tick) {
            double current = from+(to-from)*smooth((tick-start)/10);
            if (total != next) {
                from = current;
                to = EntityItanisArrow.formationSide(slot,next);
                if (total == 0) from = current = to*.64;
                total = next;
                start = tick;
            }
            return current;
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityItanisArrow a = (EntityItanisArrow) entity;
        ArrowState state = a.getArrowState();
        boolean hover = state == ArrowState.HOVERING;
        boolean pierce = state == ArrowState.PIERCING;
        int slot = a.getFormationSlot();
        double time = a.ticksExisted + partial + slot * 3.2;
        double detail = x * x + y * y + z * z > 2304 ? 0 : RenderRedSunFireball.density();
        double pitch = -Math.toDegrees(Math.atan2(a.motionY, Math.hypot(a.motionX, a.motionZ)));
        double heading = Math.toDegrees(Math.atan2(a.motionX, a.motionZ));
        double appear = hover ? smooth((a.ticksExisted+partial)/10.0) : 1;
        if (hover) {
            EntityLivingBase owner = a.getThrower();
            Entity ref = owner == null ? a : owner;
            heading = -ref.prevRotationYaw - MathHelper.wrapAngleTo180_float(ref.rotationYaw - ref.prevRotationYaw) * partial;
            pitch = ref.prevRotationPitch + (ref.rotationPitch - ref.prevRotationPitch) * partial;
            // 浮游时使用持弓者的连续插值坐标，不追逐每两刻一次的实体位置包。
            if (owner != null && slot >= 0) {
                Motion pose = poses.get(a);
                if (pose == null) {
                    pose = new Motion();
                    poses.put(a,pose);
                }
                double side = pose.at(slot,a.getFormationTotal(),a.ticksExisted+partial);
                double angle = Math.toRadians(-heading);
                double back = .56+.35*side*side;
                double ox = owner.lastTickPosX+(owner.posX-owner.lastTickPosX)*partial;
                double oy = owner.lastTickPosY+(owner.posY-owner.lastTickPosY)*partial;
                double oz = owner.lastTickPosZ+(owner.posZ-owner.lastTickPosZ)*partial;
                x = ox-renderManager.renderPosX-Math.cos(angle)*side*2.05+Math.sin(angle)*back;
                y = oy-renderManager.renderPosY+owner.boundingBox.minY-owner.posY+owner.height*.9
                    + 1.72-.91*side*side-.6*(1-appear);
                z = oz-renderManager.renderPosZ-Math.sin(angle)*side*2.05-Math.cos(angle)*back;
            }
        } else if (slot >= 0) {
            poses.remove(a);
        }
        GL11.glPushMatrix();
        GL11.glPushAttrib(ItanisLight.SAVED);
        try {
            ItanisLight.setup();
            GL11.glTranslated(x, y + (hover ? .044 * Math.sin(time * .15) : 0), z);
            Tessellator t = Tessellator.instance;
            if (!hover && a.samples > 0) {
                ItanisLight.trail(t, a.trail, a.samples, a.lastTickPosX + (a.posX - a.lastTickPosX) * partial,
                    a.lastTickPosY + (a.posY - a.lastTickPosY) * partial, a.lastTickPosZ + (a.posZ - a.lastTickPosZ) * partial,
                    x, y, z, time, slot, pierce, detail);
            }
            GL11.glRotated(heading, 0, 1, 0);
            GL11.glRotated(pitch, 1, 0, 0);
            GL11.glRotated(time * (hover ? 2 : 11), 0, 0, 1);
            double scale = pierce ? 1.55 : hover ? .78 : slot == -2 ? .72 : 1;
            GL11.glScaled(scale * appear, scale * appear, scale * appear);
            ItanisLight.arrow(t, time, slot, hover, pierce, a.getTargetEntityId() != 0, detail);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ARROW_TEXTURE;
    }
}
