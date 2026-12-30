package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import org.lwjgl.opengl.GL11;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.component.ComponentShatteredBoneStaff;
import com.greyhat.dark_grey.component.ComponentBeyondStar;
import com.greyhat.dark_grey.component.ComponentBoneMeteorStar;

public final class ShatteredBoneCircleRenderer {
    private static final ResourceLocation SIGIL=new ResourceLocation("dark_grey","textures/particles/shattered_bone_circle.png");
    public static final ShatteredBoneCircleRenderer INSTANCE=new ShatteredBoneCircleRenderer();
    private final Map<Integer,CastData> activeCasts=new ConcurrentHashMap<>();
    private final StarChannel channel=new StarChannel();
    private World scene;

    private ShatteredBoneCircleRenderer() {}

    private static final class CastData {
        final double x,y,z,radius;
        final long start,end;
        final int period;
        CastData(double x,double y,double z,float radius,long start,long end,int period) {
            this.x=x; this.y=y; this.z=z; this.radius=radius;
            this.start=start; this.end=end; this.period=period;
        }
    }

    private static IRPGComponent visual(ItemStack stack) {
        if(stack==null || !(stack.getItem() instanceof IRPGItemContainer)) return null;
        java.util.List<IRPGComponent> list=((IRPGItemContainer)stack.getItem()).getAllComponents();
        for(int i=0;i<list.size();i++) {
            IRPGComponent c=list.get(i);
            if(c instanceof ComponentShatteredBoneStaff || c instanceof ComponentBeyondStar
                || c instanceof ComponentBoneMeteorStar) return c;
        }
        return null;
    }

    public void addCast(int id,double x,double y,double z,float radius,long start,long end) {
        World w=Minecraft.getMinecraft().theWorld;
        if(w==null || !(radius>0) || !Float.isFinite(radius)) return;
        if(scene!=w) reset(w);
        Entity e=w.getEntityByID(id);
        IRPGComponent c=e instanceof EntityPlayer?visual(((EntityPlayer)e).getHeldItem()):null;
        int period=c instanceof ComponentShatteredBoneStaff?((ComponentShatteredBoneStaff)c).visualPulseTicks():10;
        activeCasts.put(id,new CastData(x,y,z,radius,start,end,period));
    }

    public void removeCast(int id) { activeCasts.remove(id); }
    public boolean hasActiveCast(int id) { return activeCasts.containsKey(id); }
    private void reset(World w) { activeCasts.clear(); channel.clear(); scene=w; }

    @SubscribeEvent public void onWorldUnload(WorldEvent.Unload e) { if(e.world==scene) reset(null); }
    @SubscribeEvent public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if(e.player.worldObj!=null && e.player.worldObj.isRemote) reset(null);
    }
    @SubscribeEvent public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
        if(e.player.worldObj!=null && e.player.worldObj.isRemote) reset(null);
    }

    @SubscribeEvent public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        if(scene!=mc.theWorld) reset(mc.theWorld);
        EntityPlayer p=mc.thePlayer;
        if(scene==null || p==null) return;
        float pt=event.partialTicks;
        double cx=RenderManager.renderPosX,cy=RenderManager.renderPosY,cz=RenderManager.renderPosZ;
        double time=scene.getTotalWorldTime()+(double)pt;
        if(!activeCasts.isEmpty()) for(Iterator<CastData> it=activeCasts.values().iterator();it.hasNext();) {
            CastData cast=it.next();
            if(time>=cast.end) { it.remove(); continue; }
            double x=cast.x-cx,y=cast.y-cy+.065,z=cast.z-cz;
            if(x*x+y*y+z*z>80*80) continue;
            double t=Math.max(0,time-cast.start);
            circle(x,y,z,cast.radius,t,t%cast.period/cast.period,ease((cast.end-time)/6),true);
        }
        ItemStack stack=p.getItemInUse();
        IRPGComponent c=visual(stack);
        if(!(c instanceof ComponentBeyondStar)) channel.clear();
        if(c==null) return;
        double t=Math.max(0,stack.getMaxItemUseDuration()-p.getItemInUseCount()+pt);
        double x=p.lastTickPosX+(p.posX-p.lastTickPosX)*pt-cx;
        double y=p.boundingBox.minY+(p.lastTickPosY-p.posY)*(1-pt)+.065-cy;
        double z=p.lastTickPosZ+(p.posZ-p.lastTickPosZ)*pt-cz;
        if(c instanceof ComponentShatteredBoneStaff && !hasActiveCast(p.getEntityId())) {
            ComponentShatteredBoneStaff staff=(ComponentShatteredBoneStaff)c;
            double v=ease(t/staff.visualChargeTicks());
            circle(x,y,z,staff.visualRadius()*(.12+.88*v),t,0,ease(t/6)*(.38+.38*v),false);
        } else if(c instanceof ComponentBeyondStar) {
            channel.draw(p,(ComponentBeyondStar)c,x,y,z,72000-p.getItemInUseCount()+pt,pt);
        } else if(c instanceof ComponentBoneMeteorStar) {
            circle(x,y,z,1.54,t,0,ease(t/5)*.74,false);
        }
    }

    // Local XY is the floor, positive Z is altitude. One decal and one geometry batch per cast.
    private static void circle(double x,double y,double z,double r,double t,double phase,double alpha,boolean active) {
        if(!(r>0) || alpha<=0) return;
        pushSmooth(x,y,z);
        try {
            GL11.glRotatef(-90,1,0,0);
            GL11.glRotatef((float)(t*.54),0,0,1);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Minecraft.getMinecraft().getTextureManager().bindTexture(SIGIL);
            begin();
            color(0xb3daff,alpha*(active?.59:.35));
            T.addVertexWithUV(-r,-r,0,0,0); T.addVertexWithUV(r,-r,0,1,0);
            T.addVertexWithUV(r,r,0,1,1); T.addVertexWithUV(-r,r,0,0,1);
            T.draw();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            begin();
            int n=r<3?12:24;
            double pulse=active?(1-phase)*(1-phase):0;
            ring(0,0,.01,.84*r,r,64,RelicFx.ICE,0,(.28+.4*pulse)*alpha);
            ring(0,0,.02,.991*r,r,64,RelicFx.PEARL,.86*alpha,.32*alpha);
            if(active) {
                double lead=r*(1-pulse);
                ring(0,0,.035,.70*lead,lead,56,RelicFx.ICE,0,.55*(1-phase)*alpha);
                ring(0,0,.038,.98*lead,lead,56,0xf0fbff,.7*(1-phase)*alpha,0);
            }
            for(int i=0;i<n;i++) {
                double a=i*TAU/n-t*.019,c=Math.cos(a),s=Math.sin(a);
                double f=(t*.027+i*.618)%1;
                double u=r*(.81+.145*f),h=active?.23+.53*(i%3==0?1:.4)+pulse:.23;
                kite(.936*r*c,.936*r*s,.023,a,.058*r,.015*r,RelicFx.PEARL,.94*alpha);
                RelicFx.shard(u*c,u*s,h*f+.12,a+t*.08,active?.086:.047,active?.27:.15,
                    RelicFx.ICE,Math.sin(f*Math.PI)*alpha);
                if(active) RelicFx.shard(.982*r*c,.982*r*s,.06,a,.12,h,RelicFx.ICE,alpha*(.48+.48*pulse));
            }
            T.draw();
        } finally { pop(); }
    }
}
