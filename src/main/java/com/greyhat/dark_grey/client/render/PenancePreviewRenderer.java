package com.greyhat.dark_grey.client.render;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import com.greyhat.dark_grey.combat.PenanceCast;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.network.PenancePreviewMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 只显示自己的蓄力指示。地形采样在落点更新时进行，绘制时不再追踪射线。 */
@SideOnly(Side.CLIENT)
public final class PenancePreviewRenderer {

    private static final int STEPS = 96;
    public static final PenancePreviewRenderer INSTANCE = new PenancePreviewRenderer();
    private final double[] cos = new double[STEPS + 1], sin = new double[STEPS + 1];
    private final double[] heights = new double[STEPS];
    private PenancePreviewMessage target;
    private int lastTick;
    private int hoverEnd;
    private EntityPlayer caster;

    private PenancePreviewRenderer() {
        for (int i = 0; i <= STEPS; ++i) {
            double a = 2 * Math.PI * i / STEPS;
            cos[i] = Math.cos(a);
            sin[i] = Math.sin(a);
        }
    }

    public void update(PenancePreviewMessage next) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null || mc.theWorld == null || next.playerId != player.getEntityId()
            || next.dimension != player.dimension) return;
        lastTick = player.ticksExisted;
        if (next.hoverTicks > 0 && next.hoverTicks <= PenanceCast.HOVER_TICKS) {
            if (caster != player) target = null;
            caster = player;
            hoverEnd = lastTick + next.hoverTicks;
        } else {
            caster = null;
        }
        if (!(next.radius > 0 && next.radius <= 10) || !Double.isFinite(next.x) || !Double.isFinite(next.y)
            || !Double.isFinite(next.z) || player.getDistanceSq(next.x, next.y, next.z) > 40 * 40) {
            target = null;
            return;
        }
        if (target != null && target.x == next.x && target.y == next.y && target.z == next.z
            && target.radius == next.radius && lastTick % 4 != 0) return;
        double now = player.ticksExisted;
        double q = blend(now);
        double ox = target == null ? next.x : fromX+(target.x-fromX)*q;
        double oy = target == null ? next.y : fromY+(target.y-fromY)*q;
        double oz = target == null ? next.z : fromZ+(target.z-fromZ)*q;
        boolean snap = target == null || Math.abs(next.y-oy)>.8 ||
            (next.x-ox)*(next.x-ox)+(next.z-oz)*(next.z-oz)>16;
        fromX = snap ? next.x : ox;
        fromY = snap ? next.y : oy;
        fromZ = snap ? next.z : oz;
        lastMove = now;
        target = next;
        sampleGround(mc.theWorld, next);
    }

    private double fromX, fromY, fromZ, lastMove;
    private double blend(double now) { return Math.min(1,Math.max(0,(now-lastMove)/1.0)); }
    private void sampleGround(World world, PenancePreviewMessage p) {
        double r = p.radius;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(p.x - r, p.y - 0.55, p.z - r,
            p.x + r, p.y + 1.5, p.z + r);
        java.util.Arrays.fill(heights, 0);
        if (!world.checkChunksExist((int) Math.floor(area.minX), 0, (int) Math.floor(area.minZ),
            (int) Math.floor(area.maxX), 255, (int) Math.floor(area.maxZ))) return;
        List<?> blocks = world.func_147461_a(area);
        for (int i = 0; i < STEPS; ++i) {
            double x = p.x + (cos[i] + cos[i + 1]) * r * 0.5;
            double z = p.z + (sin[i] + sin[i + 1]) * r * 0.5;
            double top = Double.NEGATIVE_INFINITY;
            for (Object entry : blocks) {
                AxisAlignedBB b = (AxisAlignedBB) entry;
                if (x >= b.minX && x <= b.maxX && z >= b.minZ && z <= b.maxZ
                    && b.maxY <= area.maxY && b.maxY > top) top = b.maxY;
            }
            if (top >= p.y - 0.5) heights[i] = top - p.y;
        }
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) { target = null; caster = null; }
    }

    @SubscribeEvent
    public void countdown(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || caster == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = caster;
        if (mc.thePlayer != p || !p.isEntityAlive() || !p.isUsingItem() || p.getItemInUse() != p.getCurrentEquippedItem()
            || p.ticksExisted < lastTick || p.ticksExisted - lastTick > 5 || p.ticksExisted >= hoverEnd
            || p.getItemInUse() == null || !(p.getItemInUse().getItem() instanceof IRPGItemContainer)
            || !"eternal_punishment".equals(((IRPGItemContainer)p.getItemInUse().getItem()).getRpgItemId())) {
            caster = null;
            return;
        }
        if (mc.gameSettings.hideGUI) return;
        int remaining = hoverEnd - p.ticksExisted;
        int tenths = (remaining + 1) / 2;
        String label = "裁决之坠  " + tenths / 10 + "." + tenths % 10 + " 秒  §7松开下砸";
        int x = event.resolution.getScaledWidth()/2, y = event.resolution.getScaledHeight()-70;
        int half = mc.fontRenderer.getStringWidth(label)/2;
        int color = remaining <= 20 ? 0xffffa445 : 0xffffdf91;
        Gui.drawRect(x-half-5,y-4,x+half+5,y+15,0x99271911);
        Gui.drawRect(x-half,y+10,x+half,y+12,0x9959321e);
        Gui.drawRect(x-half,y+10,x-half+2*half*remaining/PenanceCast.HOVER_TICKS,y+12,color);
        mc.fontRenderer.drawStringWithShadow(label,x-half,y,color);
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        PenancePreviewMessage p = target;
        if (p == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        EntityLivingBase camera = mc.renderViewEntity;
        if (player == null || camera == null || player.getEntityId() != p.playerId || player.dimension != p.dimension
            || !player.isEntityAlive() || !player.isUsingItem() || player.getItemInUse() != player.getCurrentEquippedItem()
            || player.ticksExisted - lastTick > 4 || player.ticksExisted < lastTick) {
            target = null;
            return;
        }
        if (mc.gameSettings.hideGUI) return;
        float t = event.partialTicks;
        double x = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * t;
        double y = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * t;
        double z = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * t;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
            | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            double q=blend(player.ticksExisted+t);
            GL11.glTranslated(fromX+(p.x-fromX)*q-x,fromY+(p.y-fromY)*q+.034-y,fromZ+(p.z-fromZ)*q-z);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            draw(Tessellator.instance, p.radius, player.ticksExisted + t);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    /** 亮边外沿就是实际尖刺半径，内侧渐隐，中心留空，仅用小圆标出落点。 */
    private void draw(Tessellator mesh, float r, float time) {
        float pulse = (float) (0.73 + 0.09 * Math.sin(time * 0.32));
        double unit = Math.min(1, r / 1.5);
        mesh.startDrawingQuads();
        for (int i = 0; i < STEPS; ++i) {
            double h = heights[i];
            band(mesh, i, h, r, r - 0.066 * unit, pulse, pulse);
            band(mesh, i, h, r - 0.066 * unit, r - 0.27 * unit, 0.29F, 0);
            if (i % 24 == 0 || i % 24 == 23) {
                band(mesh, i, h, r - 0.10 * unit, r - 0.34 * unit, 0.83F, 0.20F);
            }
            band(mesh, i, 0, 0.23 * unit, 0.18 * unit, pulse, pulse);
        }
        mesh.draw();
    }

    private void band(Tessellator mesh, int i, double y, double outer, double inner, float a, float b) {
        mesh.setColorRGBA_F(1.0F, 0.875F, 0.53F, a);
        mesh.addVertex(cos[i] * outer, y, sin[i] * outer);
        mesh.addVertex(cos[i + 1] * outer, y, sin[i + 1] * outer);
        mesh.setColorRGBA_F(1.0F, 0.80F, 0.38F, b);
        mesh.addVertex(cos[i + 1] * inner, y, sin[i + 1] * inner);
        mesh.addVertex(cos[i] * inner, y, sin[i] * inner);
    }
}
