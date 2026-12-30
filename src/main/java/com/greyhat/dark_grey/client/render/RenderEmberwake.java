package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.component.ComponentEmberwake;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import org.lwjgl.opengl.GL11;

/** The string and the handle in this sprite are on opposite diagonals to the legacy bows. */
public final class RenderEmberwake extends RenderRPGBow {
    @Override public void renderItem(ItemRenderType type,ItemStack s,Object... data){
        if(data.length<2 || !(data[1] instanceof EntityLivingBase))return;
        EntityLivingBase entity=(EntityLivingBase)data[1];
        EntityPlayer p=entity instanceof EntityPlayer?(EntityPlayer)entity:null;
        IIcon icon=entity.getItemIcon(s,0);
        if(icon==null)return;
        boolean pulling=p!=null && p.getItemInUse()!=null && p.getItemInUse().getItem()==s.getItem();
        double draw=pulling?Math.min(1,(p.getItemInUseDuration()+FrostEffects.partial)/ComponentEmberwake.DRAW):0;
        Minecraft mc=Minecraft.getMinecraft();
        GL11.glPushMatrix();
        try {
            if(type==ItemRenderType.EQUIPPED_FIRST_PERSON) {
                HandSpace.firstBasis(p,s);
                double aspect=Math.min(1.9,Math.max(.75,mc.displayWidth/(double)Math.max(1,mc.displayHeight)));
                double narrow=Math.min(1,aspect/1.35);
                double raise=pulling?.65+.35*draw:0;
                double x=(.31-.106*raise)*aspect;
                GL11.glTranslated((x-.56)/.4,.86+.29*raise,-.78-.08*raise);
                GL11.glRotated(-11+8*raise,0,0,1);
                GL11.glRotated(-46-13*raise,0,1,0);
                double scale=1.52*(.74+.26*narrow);
                GL11.glScaled(scale,scale,scale);
            } else {
                HandSpace.palm(s,p);
                GL11.glRotated(pulling?90:24,1,0,0);
                GL11.glRotated(-90,0,1,0);
                GL11.glRotated(180,1,0,0);
                GL11.glScaled(1.29,1.29,1.29);
            }
            // ItemRenderer maps maxU to x=0. Rotate about the leather grip, (43,21) on all four frames.
            GL11.glRotated(45,0,0,1);
            GL11.glTranslated(-21./64,-43./64,.015625);
            mc.renderEngine.bindTexture(mc.renderEngine.getResourceLocation(s.getItemSpriteNumber()));
            ItemRenderer.renderItemIn2D(Tessellator.instance,icon.getMaxU(),icon.getMinV(),icon.getMinU(),
                icon.getMaxV(),icon.getIconWidth(),icon.getIconHeight(),.03125F);
        } finally { GL11.glPopMatrix(); }
    }
}
