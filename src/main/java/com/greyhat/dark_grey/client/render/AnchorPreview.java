package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.entity.EntityCastAnchor;
import com.greyhat.dark_grey.item.ItemDepthRelic;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

/** Player-local cast preview. Only one target query per game tick while charging. */
public final class AnchorPreview {
    private Vec3 point;
    private int holder;
    static boolean hooked;

    public static void install() {
        AnchorPreview fx=new AnchorPreview();
        FMLCommonHandler.instance().bus().register(fx);
        MinecraftForge.EVENT_BUS.register(fx);
    }

    private static boolean aiming(EntityPlayer p) {
        return p!=null && p.isEntityAlive() && p.isUsingItem()
            && RelicCombat.ANCHOR.equals(RelicCombat.id(p.getItemInUse()));
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getMinecraft();
        EntityPlayer p=mc.thePlayer;
        if(!aiming(p)){point=null;hooked=false;return;}
        if(mc.isGamePaused())return;
        holder=p.getEntityId();
        EntityCastAnchor.Aim aim=EntityCastAnchor.preview(p,p.getItemInUseDuration());
        point=aim.point;hooked=aim.hooked;
    }
    @SubscribeEvent public void swing(TickEvent.PlayerTickEvent event) {
        EntityPlayer p=event.player;
        if(event.phase!=TickEvent.Phase.END || !p.worldObj.isRemote)return;
        NBTTagCompound state=p.getEntityData();
        String key=ItemDepthRelic.ANCHOR_SWING;
        if(!state.hasKey(key))return;
        int age=p.ticksExisted-state.getInteger(key),length=ItemDepthRelic.ANCHOR_TICKS;
        if(age<0 || age>=length || p.isUsingItem() || !RelicCombat.ANCHOR.equals(RelicCombat.id(p.getHeldItem()))){
            state.removeTag(key);
            if(age>=length || p.isUsingItem())p.swingProgress=0;
            return;
        }
        p.prevSwingProgress=Math.max(0,age-1)/(float)length;
        p.swingProgress=age/(float)length;
    }

    @SubscribeEvent public void draw(RenderWorldLastEvent e) {
        Minecraft mc=Minecraft.getMinecraft();
        EntityPlayer p=mc.thePlayer;
        if(point==null || !aiming(p) || p.getEntityId()!=holder || mc.gameSettings.hideGUI)return;
        double dx=point.xCoord-RenderManager.renderPosX,dy=point.yCoord-RenderManager.renderPosY;
        double dz=point.zCoord-RenderManager.renderPosZ;
        double time=p.ticksExisted+e.partialTicks;
        double q=ease((p.getItemInUseDuration()+e.partialTicks)/160.);
        int tint=!hooked?0x8191a2:q>=.999?0xffda85:0x56e3ff;
        pushSmooth(dx,dy+.026,dz);
        try {
            GL11.glPushMatrix();
            GL11.glRotated(90,1,0,0);
            begin();
            ring(0,0,0,3.48,4,64,tint,0,.23);
            ring(0,0,0,3.92,4,64,tint,.92,.72);
            ring(0,0,0,.32,.40,24,tint,.77,.32);
            for(int i=0;i<16;i++) {
                double a=TAU*i/16;
                kite(Math.cos(a)*3.75,Math.sin(a)*3.75,0,a,i%4==0?.25:.12,.055,tint,.85);
            }
            T.draw();
            GL11.glPopMatrix();
            // Face the player at the contact point so even a wall or airborne hit is legible.
            RelicFx.faceCamera();
            double size=.16+.04*Math.sin(time*.25);
            begin();
            ring(0,0,.052,size,size+.045,16,tint,.98,.48);
            star(0,0,.06,.15,0,0xeaffff,.91);
            for(int i=0;i<4;i++){
                double a=TAU*i*.25;
                kite(.35*Math.cos(a),.35*Math.sin(a),.06,a,.09,.042,tint,.95);
            }
            T.draw();
        } finally {pop();}
    }
}
