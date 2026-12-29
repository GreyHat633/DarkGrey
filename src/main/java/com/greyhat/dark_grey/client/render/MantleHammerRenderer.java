package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** 以皮革握柄中点为锚，背包使用原始图标。 */
public final class MantleHammerRenderer implements IItemRenderer {
    private static final ResourceLocation TEXTURE =
        new ResourceLocation("dark_grey", "textures/items/mantle_collapse_equipped.png");

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return false;
    }

    private static void positionHammer(boolean firstPerson) {
        if (firstPerson) {
            GL11.glTranslatef(1.015F, 0.292F, -0.149F);
            GL11.glRotatef(25F, 0F, 0F, 1F);
            GL11.glRotatef(12F, 0F, 1F, 0F);
            GL11.glRotatef(-45F, 0F, 0F, 1F);
            GL11.glScalef(1.49F, 1.49F, 1.49F);
        } else {
            GL11.glTranslatef(0.70601F, 0.222125F, -0.012453F);
            GL11.glRotatef(17F, 0F, 0F, 1F);
            GL11.glScalef(1.82F, 1.82F, 1.82F);
        }
        // 贴图中的握点 (18, 45.5)，模型厚度沿负 Z 轴展开。
        GL11.glTranslatef(-46F / 64F, -18.5F / 64F, 1F / 32F);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        if (!handleRenderType(stack, type)) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            positionHammer(type == ItemRenderType.EQUIPPED_FIRST_PERSON);
            Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            ItemRenderer.renderItemIn2D(Tessellator.instance, 1F, 0F, 0F, 1F, 64, 64, 0.0625F);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}