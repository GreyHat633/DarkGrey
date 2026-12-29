package com.greyhat.dark_grey.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public class RPGItemRenderer implements IItemRenderer {

    private final String equippedTextureName;
    private final ResourceLocation equippedTex;
    private final float scale;

    public RPGItemRenderer(String equippedTextureName) {
        this(equippedTextureName, 1.0f);
    }

    public RPGItemRenderer(String equippedTextureName, float scale) {
        this.equippedTextureName = equippedTextureName;
        this.equippedTex = new ResourceLocation("dark_grey", "textures/items/" + this.equippedTextureName + ".png");
        this.scale = scale;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        // Handle third-person and first-person equipped rendering
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(this.equippedTex);

        Tessellator tessellator = Tessellator.instance;

        // Setup state for ItemRenderer.renderItemIn2D
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);

        if (this.scale != 1.0f) {
            if (type == ItemRenderType.EQUIPPED) {
                // Third-person: Translate pivot towards hand grip to fix handle floating when scaled
                float offset = (this.scale - 1.0F) * 0.28F;
                GL11.glTranslatef(-offset, -offset * 1.15F, 0.0F);
                GL11.glScalef(this.scale, this.scale, this.scale);
            } else if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                // First-person: Translate to keep the handle in natural hand position
                float offset = (this.scale - 1.0F) * 0.20F;
                GL11.glTranslatef(-offset, -offset, 0.0F);
                GL11.glScalef(this.scale, this.scale, this.scale);
            } else {
                GL11.glScalef(this.scale, this.scale, this.scale);
            }
        }

        // UV coordinates for a full, non-atlased texture
        float maxU = 1.0F;
        float minU = 0.0F;
        float maxV = 1.0F;
        float minV = 0.0F;

        // The texture width/height (assuming 256x256 for the high-res equipped textures)
        int texW = 256;
        int texH = 256;

        // Thickness of the item
        float thickness = 0.0625F;

        ItemRenderer.renderItemIn2D(tessellator, maxU, minV, minU, maxV, texW, texH, thickness);

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }
}
