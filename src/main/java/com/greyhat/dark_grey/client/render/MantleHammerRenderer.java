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
    private final ResourceLocation texture;
    private final boolean meteor;

    public MantleHammerRenderer() {
        this("mantle_collapse_equipped");
    }

    public MantleHammerRenderer(String name) {
        meteor = "meteor".equals(name) || "meteor_equipped".equals(name);
        texture = new ResourceLocation("dark_grey", "textures/items/" + name + ".png");
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return false;
    }

    void positionHammer(boolean first, ItemStack stack, net.minecraft.entity.player.EntityPlayer player) {
        if (first) HandSpace.hammerSpriteFirst(meteor ? 1.50 : 1.72);
        else HandSpace.hammerThird(stack, player, null, meteor ? 1.50 : 1.68);

        // renderItemIn2D 的 U、V 方向与原图相反。先把斜柄转为局部 +Y，再把锤头转到纵向。
        GL11.glRotated(-45, 0, 0, 1);
        double gripX = meteor ? 8.5 / 32 : 18.0 / 64;
        double gripY = meteor ? 23.5 / 32 : 45.5 / 64;
        GL11.glTranslated(gripX - 1, gripY - 1, 1.0 / 32);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        if (!handleRenderType(stack, type)) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            boolean first = type == ItemRenderType.EQUIPPED_FIRST_PERSON;
            positionHammer(first, stack, HandSpace.player(data, first));
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            int pixels = meteor ? 32 : 64;
            ItemRenderer.renderItemIn2D(Tessellator.instance, 1F, 0F, 0F, 1F, pixels, pixels, 0.0625F);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
