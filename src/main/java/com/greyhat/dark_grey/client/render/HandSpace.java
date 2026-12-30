package com.greyhat.dark_grey.client.render;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

/** A grip-space transform. All changes are inside the item renderer's own matrix. */
final class HandSpace {
    private HandSpace() {}
    static EntityPlayer player(Object[] data,boolean first) {
        for(Object o:data) if(o instanceof EntityPlayer)return (EntityPlayer)o;
        return first?net.minecraft.client.Minecraft.getMinecraft().thePlayer:null;
    }

    // These offsets are in vanilla first-person hand space, before scaling the mesh.
    // Limit the shift in narrow windows so the hilt stays visible.
    static double rightOffset() {
        net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getMinecraft();
        double aspect=mc==null || mc.displayHeight<=0 ? 16./9 : mc.displayWidth/(double)mc.displayHeight;
        return Math.min(.64,Math.max(.10,.38+.48*(aspect-16./9)));
    }

    private static void undoEquipped() {
        GL11.glTranslated(.9375,.0625,0);
        GL11.glRotated(25,0,0,1);
        GL11.glRotated(-50,0,1,0);
        GL11.glScaled(2./3,2./3,2./3);
        GL11.glTranslated(0,.30,0);
    }

    // Move from the vanilla tool basis into the palm, before rotating the hammer.
    static void hammerThird(ItemStack stack,EntityPlayer p,double[] pose,double scale) {
        palm(stack,p);
        // 手臂在持锤时已旋转。让锤柄向上略向前倾，打击面沿前后方向落下。
        double wrist=0;
        if(pose!=null) wrist=pose[13]-pose[0]*(18+pose[2]);
        GL11.glRotated(-132+wrist,1,0,0);
        GL11.glRotated(13,0,0,1);
        GL11.glRotated(86,0,1,0);
        GL11.glScaled(scale,scale,scale);
    }
    static void palm(ItemStack stack,EntityPlayer p){
        toolBasis(stack,p);
        undoEquipped();
        GL11.glRotated(-45,0,1,0);
        GL11.glRotated(100,1,0,0);
        GL11.glScaled(1.6,-1.6,1.6);
        GL11.glTranslated(0,-.1875,0);
        GL11.glTranslated(0,1./16,-1./16);
    }

    // 原版贴图锤沿用游戏的挥动，只在当前握点调整朝向。
    static void hammerSpriteFirst(double scale) {
        undoEquipped();
        GL11.glRotated(-45,0,1,0);
        GL11.glTranslated(-.32+rightOffset(),.065,-.22);
        GL11.glRotated(5,0,0,1);
        GL11.glRotated(-17,1,0,0);
        GL11.glRotated(86,0,1,0);
        GL11.glScaled(scale,scale,scale);
    }

    static void first(EntityPlayer p,ItemStack item,double[] pose,double scale,double tilt,double facing) {
        first(p,item,pose,scale,tilt,facing,0);
    }

    static void first(EntityPlayer p,ItemStack item,double[] pose,double scale,double tilt,double facing,double sweep) {
        firstBasis(p,item);
        GL11.glTranslated(-.32+rightOffset()+(pose==null?0:pose[10]),.065+(pose==null?0:pose[11]),-.22);
        GL11.glRotated(tilt+(pose==null?0:pose[8]),0,0,1);
        if(sweep>0) GL11.glRotated(pose[9]*sweep,0,1,0);
        GL11.glRotated(-17-45*sweep,1,0,0);
        GL11.glRotated(facing+(pose==null?0:pose[9]*(1-sweep)),0,1,0);
        GL11.glScaled(scale,scale,scale);
    }
    static void firstBasis(EntityPlayer p,ItemStack item) {
        // Inverse of the 1.7.10 Forge equipped-item offset, then the item's own vanilla swing.
        // Keep view bob, FOV, hand equip interpolation and all camera matrices intact.
        undoEquipped();
        boolean using=p!=null && p.getItemInUseCount()>0;
        if(using && item!=null && item.getItemUseAction()==EnumAction.block) {
            GL11.glRotated(-60,0,1,0);
            GL11.glRotated(80,1,0,0);
            GL11.glRotated(-30,0,1,0);
            GL11.glTranslated(.5,-.2,0);
        }
        if(using && item!=null && item.getItemUseAction()==EnumAction.bow) {
            double elapsed=Math.max(0,p.getItemInUseDuration()+FrostEffects.partial-1);
            double u=elapsed/20,draw=Math.min(1,(u*u+2*u)/3);
            GL11.glRotated(25,0,0,1);GL11.glRotated(-50,0,1,0);
            GL11.glTranslated(0,.5,0);GL11.glScaled(1,1,1/(1+.2*draw));GL11.glTranslated(0,-.5,0);
            GL11.glRotated(50,0,1,0);GL11.glRotated(-25,0,0,1);
            GL11.glTranslated(.9,-.2,-.10*draw);
            GL11.glRotated(8,1,0,0);GL11.glRotated(12,0,1,0);GL11.glRotated(18,0,0,1);
        }
        double t=p==null?0:Math.max(0,Math.min(1,p.getSwingProgress(FrostEffects.partial)));
        double a=Math.PI*Math.sqrt(t),k=Math.sin(a);
        GL11.glRotated(80*k,1,0,0);
        GL11.glRotated(20*k,0,0,1);
        GL11.glRotated(20*Math.sin(t*t*Math.PI),0,1,0);
        GL11.glRotated(-45,0,1,0);
        if(!using) GL11.glTranslated(k,-.5*Math.sin(2*a),.5*Math.sin(Math.PI*t));

    }
    // Non-tool items (including custom bows) get a different, much smaller vanilla hand transform.
    static void toolBasis(ItemStack stack,EntityPlayer p) {
        if(stack==null || stack.getItem()==null)return;
        boolean tool=stack.getItem().isFull3D();
        boolean block=tool && p!=null && p.isUsingItem() && stack.getItemUseAction()==EnumAction.block;
        if(tool && !block)return;
        GL11.glTranslated(.9375,.0625,0);GL11.glRotated(25,0,0,1);GL11.glRotated(-50,0,1,0);
        GL11.glScaled(2./3,2./3,2./3);GL11.glTranslated(0,.3,0);
        if(block) {
            GL11.glRotated(-45,0,1,0);GL11.glRotated(100,1,0,0);
            GL11.glScaled(1.6,-1.6,1.6);GL11.glTranslated(0,-.1875,0);
            GL11.glRotated(60,0,0,1);GL11.glRotated(10,1,0,0);GL11.glRotated(50,0,1,0);
            GL11.glTranslated(-.05,0,.1);
        } else {
            GL11.glRotated(-20,0,0,1);GL11.glRotated(90,1,0,0);GL11.glRotated(-60,0,0,1);
            GL11.glScaled(8./3,8./3,8./3);GL11.glTranslated(-.25,-.1875,.1875);
        }
        GL11.glTranslated(0,.1875,0);GL11.glScaled(.625,-.625,.625);
        GL11.glRotated(-100,1,0,0);GL11.glRotated(45,0,1,0);
        GL11.glTranslated(0,-.3,0);GL11.glScaled(1.5,1.5,1.5);
        GL11.glRotated(50,0,1,0);GL11.glRotated(-25,0,0,1);GL11.glTranslated(-.9375,-.0625,0);
    }
    static void third(double[] pose,double scale,double roll,double yaw) {
        GL11.glTranslated(.70601,.222125,-.012453);
        GL11.glRotated(roll+(pose==null?0:pose[13]),0,0,1);
        GL11.glRotated(yaw+(pose==null?0:pose[9]*.45),0,1,0);
        GL11.glScaled(scale,scale,scale);
    }
}
