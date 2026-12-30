package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.component.ComponentPolarity;
import com.greyhat.dark_grey.mark.client.ClientEntityMarks;
import com.greyhat.dark_grey.mark.client.ClientMarkCache;
import com.greyhat.dark_grey.mark.client.ClientMarkInstance;
import com.greyhat.dark_grey.mark.type.NegativePolarityMarkType;
import com.greyhat.dark_grey.mark.type.PositivePolarityMarkType;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class PolarityUIRenderer {
    private static final int POS = ComponentPolarity.MODE_POSITIVE;
    private static final int NEG = ComponentPolarity.MODE_NEGATIVE;
    private static final int INK = 0x10111c;

    public static int markMode(String id) {
        if (PositivePolarityMarkType.ID.equals(id)) return POS;
        if (NegativePolarityMarkType.ID.equals(id)) return NEG;
        return 0;
    }

    private static int weaponMode(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof IRPGItemContainer)
            || !"polarity".equals(((IRPGItemContainer) stack.getItem()).getRpgItemId())) return 0;
        return stack.hasTagCompound() && stack.getTagCompound().getInteger("DarkGreyPolarityMode") == NEG ? NEG : POS;
    }

    static ClientMarkInstance activePole(ClientEntityMarks marks) {
        if (marks == null) return null;
        ClientMarkInstance pole = marks.getMark(PositivePolarityMarkType.ID);
        return pole != null ? pole : marks.getMark(NegativePolarityMarkType.ID);
    }

    private static int tint(int mode) {
        return mode == POS ? 0xff8176 : mode == NEG ? 0x73ceff : 0xb7bfce;
    }

    private static String label(int mode) {
        return mode == POS ? "正极" : mode == NEG ? "负极" : "无极性";
    }

    @SubscribeEvent
    public void onRenderGameOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.theWorld == null || mc.gameSettings.hideGUI || mc.currentScreen != null
            || !player.isEntityAlive() || player.isPlayerSleeping()) return;

        // The weapon's next application and the player's actual mark are independent.
        int weapon = weaponMode(player.getHeldItem());
        ClientMarkInstance pole = Config.enableSelfMarkHud ? activePole(ClientMarkCache.get(player.getEntityId())) : null;
        if (pole == null && weapon == 0) return;
        int self = pole == null ? 0 : markMode(pole.markId);
        String time = "";
        if (pole != null && pole.stableUntilWorldTime > 0) {
            long left = Math.max(0, pole.stableUntilWorldTime - mc.theWorld.getTotalWorldTime());
            time = " " + ((left + 19) / 20) + "s";
        }

        FontRenderer fr = mc.fontRenderer;
        String ownLabel = "自身 " + label(self);
        String modeLabel = "武器 " + label(weapon);
        int selfWidth = Config.enableSelfMarkHud ? 21 + fr.getStringWidth(ownLabel)
            + (time.isEmpty() ? 0 : Math.max(fr.getStringWidth(" 00s"), fr.getStringWidth(time))) : 0;
        int modeWidth = weapon == 0 ? 0 : 21 + fr.getStringWidth(modeLabel);
        int gap = selfWidth != 0 && modeWidth != 0 ? 3 : 0;
        int x = (event.resolution.getScaledWidth() - selfWidth - modeWidth - gap) / 2;
        // Leave the reticle and the existing target panel below it unobstructed.
        int y = event.resolution.getScaledHeight() / 2 - 32;
        push(x, y, 0);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            if (selfWidth > 0) badge(0, selfWidth, self);
            if (modeWidth > 0) badge(selfWidth + gap, modeWidth, weapon);
            T.draw();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1, 1, 1, 1);
            if (selfWidth > 0) {
                fr.drawStringWithShadow(ownLabel, 17, 4, tint(self));
                if (!time.isEmpty()) fr.drawStringWithShadow(time, selfWidth - 4 - fr.getStringWidth(time), 4, 0xf5f4e7);
            }
            if (modeWidth > 0) fr.drawStringWithShadow(modeLabel, selfWidth + gap + 17, 4, tint(weapon));
        } finally {
            pop();
        }
    }

    private static void rect(int x, int y, int right, int bottom, int rgb, double alpha) {
        color(rgb, alpha);
        v(x, y, 0); v(x, bottom, 0); v(right, bottom, 0); v(right, y, 0);
    }

    private static void badge(int x, int width, int mode) {
        rect(x+1, 0, x+width-1, 16, INK, .91);
        rect(x, 1, x+1, 15, INK, .91);
        rect(x+width-1, 1, x+width, 15, INK, .91);
        rect(x+2, 0, x+width-2, 1, tint(mode), .88);
        if (mode == 0) {
            rect(x+5, 5, x+11, 11, tint(0), 1);
            rect(x+6, 6, x+10, 10, INK, 1);
        } else {
            rect(x+2, 3, x+14, 14, mode == POS ? 0xab2532 : 0x1457ac, 1);
            rect(x+4, 7, x+12, 9, 0xffffff, 1);
            if (mode == POS) rect(x+7, 4, x+9, 12, 0xffffff, 1);
        }
    }

    // A single camera-facing pixel marker per rendered entity. The tip is anchored above its name/other marks.
    public static void drawPointer(RenderLivingEvent.Post event, int mode, double distanceSq, boolean otherMarks) {
        if (Minecraft.getMinecraft().gameSettings.hideGUI || !event.entity.isEntityAlive()) return;
        double scale = Math.max(.017, Math.min(.075, .0027 * Math.sqrt(distanceSq)));
        double clearance = otherMarks || event.entity instanceof EntityPlayer || event.entity.getAlwaysRenderNameTagForRender()
            ? .76 : .24;
        push(event.x, event.y + event.entity.height + clearance, event.z);
        try {
            if (Config.showMarksThroughWalls) GL11.glDisable(GL11.GL_DEPTH_TEST);
            else GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            RelicFx.faceCamera();
            GL11.glScaled(-scale, -scale, scale);
            pointer(mode);
        } finally {
            pop();
        }
    }

    static void pointer(int mode) {
        int main = mode == POS ? 0xd83239 : 0x1869cc;
        int light = mode == POS ? 0xff9990 : 0x88e2ff;
        int shade = mode == POS ? 0x801c32 : 0x153472;
        begin();
        // Square-cut outline and stepped tip stay legible against sky, terrain and spell particles.
        rect(-6,-20,6,-4,INK,1); rect(-8,-18,8,-6,INK,1);
        rect(-4,-5,4,-3,INK,1); rect(-3,-3,3,-2,INK,1);
        rect(-2,-2,2,-1,INK,1); rect(-1,-1,1,0,INK,1);
        rect(-5,-19,5,-5,shade,1); rect(-7,-17,7,-7,shade,1);
        rect(-5,-19,5,-18,light,1); rect(-6,-18,6,-7,main,1);
        rect(-7,-17,-6,-8,light,1); rect(-5,-7,5,-6,main,1);
        rect(-3,-5,3,-4,light,1); rect(-2,-4,2,-3,light,1); rect(-1,-3,1,-2,light,1);
        rect(-5,-13,5,-10,shade,1);
        if (mode == POS) rect(-1,-17,1,-6,shade,1);
        rect(-5,-14,5,-11,0xffffff,1);
        if (mode == POS) rect(-1,-17,1,-8,0xffffff,1);
        T.draw();
    }

    @SubscribeEvent
    public void renderHeld(net.minecraftforge.client.event.RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.theWorld==null || mc.thePlayer==null) return;
        double f=event.partialTicks;
        for(Object obj:mc.theWorld.playerEntities) {
            net.minecraft.entity.player.EntityPlayer p=(net.minecraft.entity.player.EntityPlayer)obj;
            int mode = weaponMode(p.getHeldItem());
            if(mode == 0
                || !p.isEntityAlive() || p.isInvisible() || p.isPlayerSleeping()
                || p.getDistanceSqToEntity(mc.thePlayer)>40*40) continue;
            boolean positive = mode == ComponentPolarity.MODE_POSITIVE;
            double x=p.lastTickPosX+(p.posX-p.lastTickPosX)*f-RenderManager.renderPosX;
            double y=p.boundingBox.minY+(p.lastTickPosY-p.posY)*(1-f)+1.08-RenderManager.renderPosY;
            double z=p.lastTickPosZ+(p.posZ-p.lastTickPosZ)*f-RenderManager.renderPosZ;
            boolean own=p==mc.renderViewEntity && mc.gameSettings.thirdPersonView==0;
            pushSmooth(x,y,z);
            try {
                double yaw=Math.toRadians(RenderManager.instance.playerViewY);
                double pitch=Math.toRadians(RenderManager.instance.playerViewX);
                double rx=Math.cos(yaw),rz=Math.sin(yaw),ux=-rz*Math.sin(pitch),uy=Math.cos(pitch),uz=rx*Math.sin(pitch);
                double t=p.ticksExisted+f;
                begin();
                for(int i=0;i<8;i++) {
                    boolean plus=(i&1)==0;
                    double a=i*TAU/8+t*.052;
                    double d=1.06+.10*Math.sin(t*.091+i),u=Math.cos(a)*d,v=Math.sin(a)*d;
                    double h=(plus?.24:-.24)+.34*Math.sin(2*a+(plus?0:Math.PI));
                    double k=plus==positive?1:.58;
                    if(own) k*=.77*ease((Math.abs(u*rx+v*rz)-.19)/.30);
                    if(k<.01) continue;
                    int rgb=plus?0xff3023:0x3289ff;
                    double size=.078+.043*k;
                    FlaskRenderer.puff(u,h,v,rx,rz,ux,uy,uz,size*2.28,rgb,.49*k);
                    bar(u,h,v,rx,0,rz,ux,uy,uz,size,rgb,k);
                    if(plus) bar(u,h,v,ux,uy,uz,rx,0,rz,size,rgb,k);
                    for(int j=1;j<=4;j++) {
                        double b=a-.057*j;
                        FlaskRenderer.puff(d*Math.cos(b),h,d*Math.sin(b),rx,rz,ux,uy,uz,
                            size*(.58-.08*j),rgb,(.7-.14*j)*k);
                    }
                }
                T.draw();
            } finally { pop(); }
        }
    }

    private static void bar(double x,double y,double z,double a,double b,double c,double u,double h,double w,
        double size,int rgb,double k) {
        for(int pass=0;pass<2;pass++) {
            double r=size*(pass==0?1:.89),d=size*(pass==0?.215:.072);
            color(pass==0?rgb:0xfff5ed,k*(pass==0?1:.67));
            v(x-a*r-u*d,y-b*r-h*d,z-c*r-w*d); v(x-a*r+u*d,y-b*r+h*d,z-c*r+w*d);
            v(x+a*r+u*d,y+b*r+h*d,z+c*r+w*d); v(x+a*r-u*d,y+b*r-h*d,z+c*r-w*d);
        }
    }

}
