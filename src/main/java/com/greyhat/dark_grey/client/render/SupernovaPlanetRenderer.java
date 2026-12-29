package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import com.greyhat.dark_grey.api.SetBonusManager;
import com.greyhat.dark_grey.combat.SupernovaOrbit;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class SupernovaPlanetRenderer {
    private static final class Fade {
        int prev, ticks;
    }

    private final Map<EntityPlayer,Fade> states = new WeakHashMap<>();
    private final Frustrum frustum = new Frustrum();
    private World lastWorld;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getMinecraft();
        if(lastWorld!=mc.theWorld) {
            states.clear();
            lastWorld=mc.theWorld;
        }
        if(lastWorld==null || mc.thePlayer==null || mc.isGamePaused()) return;
        for(Object obj : lastWorld.playerEntities) {
            EntityPlayer p=(EntityPlayer)obj;
            if(p.isDead || p.isInvisible() || p.getDistanceSqToEntity(mc.thePlayer)>64*64) {
                states.remove(p);
                continue;
            }
            boolean active=SetBonusManager.getActiveSetCount(p,"supernova_set")>=4;
            Fade f=states.get(p);
            if(f==null) {
                if(!active) continue;
                states.put(p,f=new Fade());
            }
            f.prev=f.ticks;
            f.ticks=Math.min(16,f.ticks+(active?1:-1));
            if(f.ticks<0) states.remove(p);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if(lastWorld==null || lastWorld!=mc.theWorld || states.isEmpty()) return;
        double pt=event.partialTicks;
        double cx=RenderManager.renderPosX,cy=RenderManager.renderPosY,cz=RenderManager.renderPosZ;
        frustum.setPosition(cx,cy,cz);
        for(Object obj:lastWorld.playerEntities) {
            EntityPlayer p=(EntityPlayer)obj;
            Fade f=states.get(p);
            if(f==null || p.isDead || p.isInvisible()) continue;
            double px=p.lastTickPosX+(p.posX-p.lastTickPosX)*pt;
            double py=p.boundingBox.minY+(p.lastTickPosY-p.posY)*(1-pt)+(p.isSneaking()?1.40:1.73);
            double pz=p.lastTickPosZ+(p.posZ-p.lastTickPosZ)*pt;
            if(!frustum.isBoundingBoxInFrustum(AxisAlignedBB.getBoundingBox(px-2,py-1,pz-2,px+2,py+1,pz+2))) continue;
            double reveal=ease((f.prev+(f.ticks-f.prev)*pt)/16.);
            double angle=SupernovaOrbit.angle(lastWorld.getTotalWorldTime(),p.getEntityId(),pt);
            boolean first=p==mc.renderViewEntity && mc.gameSettings.thirdPersonView==0;
            boolean near=(px-cx)*(px-cx)+(py-cy)*(py-cy)+(pz-cz)*(pz-cz)<24*24;
            for(int i=0;i<2;i++) {
                double a=angle+i*Math.PI,r=SupernovaOrbit.radius(a);
                double x=px-cx+r*Math.cos(a),z=pz-cz+r*Math.sin(a);
                double y=py-cy+SupernovaOrbit.lift(a);
                double visible=reveal;
                if(first) {
                    net.minecraft.util.Vec3 dir=p.getLook(event.partialTicks);
                    double forward=(dir.xCoord*x+dir.yCoord*y+dir.zCoord*z)/Math.max(.01,Math.sqrt(x*x+y*y+z*z));
                    visible*=1-ease((forward-.61)/.28);
                }
                if(visible<=.01) continue;
                if(near) {
                    push(px-cx,py-cy,pz-cz);
                    try {
                        begin();
                        for(int j=1;j<=13;j++) {
                            double b=a-.034*j,d=SupernovaOrbit.radius(b);
                            double k=1-j/14.;
                            star(Math.cos(b)*d,SupernovaOrbit.lift(b),Math.sin(b)*d,.04*k,b,
                                i==0?0x82e8ff:0xe095ff,k*visible*.8);
                        }
                        T.draw();
                    } finally {
                        pop();
                    }
                }
                NovaPlanet.draw(x,y,z,(first?.163:.223)*visible,p.ticksExisted+pt,i,near);
            }
        }
    }
}
