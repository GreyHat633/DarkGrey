package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderPlayerEvent;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.item.ItemBloodBanner;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** 肩线固定。沿布长积分每段的弯曲角度，尾端随步幅、转身和落差摆动。 */
public final class BloodBannerRenderer {
    private static final ResourceLocation CLOTH =
        new ResourceLocation("dark_grey", "textures/entity/blood_banner.png");
    private final double[][] strip = new double[2][13 * 3];

    @SubscribeEvent
    public void armor(RenderPlayerEvent.SetArmorModel event) {
        if (ItemBloodBanner.isCape(event.stack)) event.result = 0;
    }

    @SubscribeEvent
    public void cape(RenderPlayerEvent.Specials.Pre event) {
        EntityPlayer player = event.entityPlayer;
        if (!ItemBloodBanner.isCape(player.getCurrentArmor(2))) return;
        event.renderCape = false;
        if (player.isInvisible() || player.isPlayerSleeping()) return;
        Minecraft mc = Minecraft.getMinecraft();
        double dist = mc.renderViewEntity == null ? 0 : mc.renderViewEntity.getDistanceSqToEntity(player);
        if (dist > 64 * 64) return;
        float partial = event.partialRenderTick;
        double age = player.ticksExisted + partial;
        double stride = player.prevLimbSwingAmount + (player.limbSwingAmount - player.prevLimbSwingAmount) * partial;
        double dx = player.posX - player.prevPosX, dz = player.posZ - player.prevPosZ;
        double speed = Math.min(1, Math.max(stride * .86, Math.sqrt(dx * dx + dz * dz) * 3.25));
        double turn = MathHelper.wrapAngleTo180_float(player.renderYawOffset - player.prevRenderYawOffset);
        double fall = Math.max(-.25, Math.min(.48, player.prevPosY - player.posY));
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT
            | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            event.renderer.modelBipedMain.bipedBody.postRender(.0625F);
            GL11.glTranslated(0, .006, .145);
            mc.getTextureManager().bindTexture(CLOTH);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .45F);
            GL11.glColor4f(1, 1, 1, 1);
            cloth(Tessellator.instance, age, speed, Math.max(-1, Math.min(1, turn / 24)), fall,
                player.isSneaking(), player.isRiding(), dist > 24 * 24);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    void cloth(Tessellator mesh, double age, double speed, double turn, double fall,
        boolean crouch, boolean riding, boolean far) {
        int rows = far ? 12 : 24;
        int columns = far ? 6 : 12;
        double length = 1.77;
        double y = 0, z = 0;
        // 固定相位速度，疾跑只增大起伏和抬升，避免加减速瞬间抖动。
        double phase = age * .245;
        double lift = .735 + .58 * speed + .40 * fall + (riding ? .22 : 0);
        if (crouch) lift = Math.max(.43, lift - .37);
        mesh.startDrawingQuads();
        for (int i = 0; i <= rows; i++) {
            double u = (double) i / rows;
            double wave = Math.sin(phase - u * 9);
            double bend = lift + (.105 + .32 * speed) * wave * u + .17 * Math.cos(3.8 * u);
            if (i > 0) {
                y += Math.cos(bend) * length / rows;
                z += Math.sin(bend) * length / rows;
            }
            double shift = u * u * (.32 * turn + (.04 + .105 * speed) * Math.sin(age * .128 - u * 5));
            double half = .425 + .22 * Math.sin(u * 2.29) - .06 * speed * u;
            double[] next = strip[i & 1];
            double[] prev = strip[1 - (i & 1)];
            for (int j = 0; j <= columns; j++) {
                double x = 2. * j / columns - 1;
                double ripple = u * (.026 + .057 * speed) * Math.sin(4.5 * x + phase - u * 8);
                double fold = (.014 + .013 * u) * Math.sin(9 * x + u * 3) + ripple;
                int k = 3 * j;
                next[k] = shift + half * x;
                next[k + 1] = y - fold * Math.sin(bend) * u + .105 * turn * x * u;
                next[k + 2] = z + fold * Math.cos(bend) + .045 * x * x * u;
                if (i == 0 || j == 0) continue;
                double a = (j - 1.) / columns, b = (double) j / columns, v = (i - 1.) / rows;
                int light = (int) (232 + 17 * Math.cos(x * 9 + u * 3) + 6 * wave);
                mesh.setColorOpaque(light, light, light);
                vertex(mesh, prev, k - 3, a, v);
                vertex(mesh, prev, k, b, v);
                vertex(mesh, next, k, b, u);
                vertex(mesh, next, k - 3, a, u);
            }
        }
        mesh.draw();
    }

    private static void vertex(Tessellator mesh, double[] row, int k, double x, double y) {
        mesh.addVertexWithUV(row[k], row[k + 1], row[k + 2], x, y);
    }
}
