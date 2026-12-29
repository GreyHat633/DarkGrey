package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.component.ComponentAshKingdom;

/** 只渲染手持模型。光带贴合 45 度剑脊，背包图标沿用原贴图。 */
public final class KingdomBladeRenderer extends RPGItemRenderer {
    private static final ResourceLocation MIST = new ResourceLocation("dark_grey", "textures/effects/kingdom_nebula.png");
    private static int wielder, nextClick;
    private static long swungAt = -1000;
    private static int side;
    private final ResourceLocation sword;

    public KingdomBladeRenderer(String texture) {
        super(texture);
        sword = new ResourceLocation("dark_grey", "textures/items/" + texture + ".png");
    }

    public static boolean press(EntityPlayer p, IRPGItemContainer item) {
        if (KingdomHud.INSTANCE.locked(p)) return false;
        if (wielder == p.getEntityId() && p.ticksExisted < nextClick && nextClick - p.ticksExisted <= 40) return false;
        for (Object part : item.getAllComponents()) {
            if (!(part instanceof ComponentAshKingdom)) continue;
            wielder = p.getEntityId();
            nextClick = p.ticksExisted + ((ComponentAshKingdom) part).swingTicks;
            swungAt = Minecraft.getSystemTime();
            side = side == 1 ? -1 : 1;
            break;
        }
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        if (!handleRenderType(item, type)) return;
        Minecraft mc = Minecraft.getMinecraft();
        long now = Minecraft.getSystemTime();
        double t = now % 60000L * 0.001;
        double age = (now - swungAt) / 260.0;
        double cut = type == ItemRenderType.EQUIPPED_FIRST_PERSON && age >= 0 && age < 1
            ? Math.sin(Math.PI * Math.sqrt(age)) * (1 - age) : 0;
        double pulse = 0.5 + 0.5 * Math.sin(3.1 * t);
        boolean local = type == ItemRenderType.EQUIPPED_FIRST_PERSON || data.length > 1 && data[1] == mc.thePlayer;
        double charge = local ? com.greyhat.dark_grey.client.event.KingdomChargeInput.INSTANCE.percent() / 100.0 : 0;
        CollapsePalette colors = CollapsePalette.at(charge);
        int setting = mc.gameSettings.particleSetting;
        double density = Math.min(1, Config.particleDensity) * (setting >= 2 ? 0 : setting == 1 ? 0.5 : 1);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            // 以握柄为轴摆动武器本身，不修改玩家或相机的旋转。
            if (cut > 0) {
                GL11.glTranslated(0.82, 0.18, 0);
                GL11.glRotated(side * 17 * cut, 0, 0, 1);
                GL11.glRotated(-11 * cut, 0, 1, 0);
                GL11.glTranslated(-0.82, -0.18, 0);
            }
            super.renderItem(type, item, data);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Tessellator m = Tessellator.instance;
            mc.getTextureManager().bindTexture(sword);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            m.setColorRGBA_I(colors.sword, (int) (149 + 48 * pulse + 48 * cut));
            for (double z : FACES) {
                m.addVertexWithUV(0, 0, z, 1, 1);
                m.addVertexWithUV(1, 0, z, 0, 1);
                m.addVertexWithUV(1, 1, z, 0, 0);
                m.addVertexWithUV(0, 1, z, 1, 0);
            }
            m.draw();
            mc.getTextureManager().bindTexture(MIST);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            for (double z : FACES) {
                for (int layer = 0; layer < 2; layer++) {
                    m.setColorRGBA_I(layer == 0 ? colors.veil : colors.stream,
                        (int) ((layer == 0 ? 110 : 168) + 24 * pulse + 48 * cut));
                    for (int i = 0; i < 24; ++i) {
                        double u = i / 24.0, v = (i + 1) / 24.0;
                        stream(m, layer, t, u, -1, z, charge);
                        stream(m, layer, t, u, 1, z, charge);
                        stream(m, layer, t, v, 1, z, charge);
                        stream(m, layer, t, v, -1, z, charge);
                    }
                }
            }
            m.draw();
            if (density <= 0) return;
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            for (int i = 0; i < (int) (22 * density); i++) {
                double f = (t * (0.19 + 0.03 * (i % 4)) + 0.61803 * i) % 1;
                double angle = i * 2.4 + t * 2.5;
                double along = 0.24 + f * 0.74;
                double r = (0.039 + 0.034 * (i % 3)) * (1 + 0.6 * charge) * Math.sin(angle);
                double light = Math.sin(Math.PI * f) * (0.63 + 0.37 * Math.sin(i + 6 * t));
                double size = (i % 5 == 0 ? 0.041 : 0.022) * light;
                RenderKingdomArc.star(m, 1 - along + r, along + r, -0.031 + 0.092 * Math.cos(angle),
                    size, i % 3 == 0 ? colors.glint : colors.spark, light);
            }
            m.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static final double[] FACES = { 0.002, -0.0645 };

    private static void stream(Tessellator m, int layer, double t, double u, int edge, double z, double charge) {
        double along = 0.21 + 0.79 * u;
        double taper = Math.sin(Math.PI * u);
        double offset = taper * (1 + charge * 0.48) * (edge * (layer == 0 ? 0.129 : 0.058)
            + Math.sin(u * 12 - t * 3 + layer * 2.8) * 0.024);
        double scroll = u + 0.085 * taper * Math.sin(u * 6 - 2.8 * t);
        m.addVertexWithUV(1 - along + offset, along + offset, z, scroll, 0.5 + edge * 0.5);
    }
}
