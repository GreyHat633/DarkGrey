package com.greyhat.dark_grey.client.render;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import com.greyhat.dark_grey.combat.*;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

public final class TacticalArmor {
    private static final int[] BASE={0,0x333c51,0x25212b,0x30164c,0x3f3e40,0x18342a};
    private static final int[] EDGE={0,0x62779b,0xc88134,0x73489c,0x76746d,0xaa8044};
    private static final int[] GLASS={0,0x1e9cff,0xffbc38,0x24f4eb,0x99b574,0x59cc66};
    private static final int BLACK=0x110f1b;
    static void build(int slot,int t,FacetMesh m,FacetMesh left,FacetMesh right){
        boolean doc=t==5;int a=BASE[t],b=EDGE[t],g=GLASS[t];
        if(slot==0){
            m.box(BLACK,-4.43,-8.6,-4.45,8.86,8.9,8.9);
            if(doc){
                m.box(0x211b20,-4.67,-11,-4.67,9.34,5,9.34);
                m.box(0x483332,-4.8,-8,-4.8,9.6,1.2,9.6);
                m.box(0x17121c,-6.8,-6.85,-6.8,13.6,.75,13.6);
                m.box(b,-.84,-8.32,-4.95,1.68,1.48,.35);
                m.box(0xc4ab83,-3.72,-5.8,-4.76,7.44,4.8,.57);
                for(int s:new int[]{-1,1}){
                    m.box(b,s*2.05-1.44,-5.78,-5.22,2.88,2.77,.67);
                    m.box(0x124231,s*2.05-1,-5.42,-5.47,2.05,2.04,.42);
                    m.box(g,s*2.05-.7,-5.22,-5.53,.74,.7,.14);
                }
                for(int i=0;i<6;i++){
                    double w=1.55-i*.2;
                    m.box(i<3?0xffeac7:0xdabe8f,-w,-3.7+i*.47,-5.8-i*.84,2*w,2.8-i*.27,1.3);
                }
                return;
            }
            m.box(a,-4.76,-8.83,-4.72,9.52,3.48,9.44);
            m.box(b,-1.46,-9,-4.97,2.92,3.46,9.94);
            m.box(g,-3.82,-5.12,-4.74,7.64,2.54,.53);
            m.box(FacetMesh.shade(g,1.6),-3.53,-5,-4.81,4.41,.5,.2);
            m.box(a,-2.24,-2.71,-5,4.48,3,.76);
            for(int i=-1;i<=1;i++)m.box(BLACK,i*.99-.25,-2,-5.1,.5,1.85,.35);
            for(int s:new int[]{-1,1}){
                m.box(a,s*4.55-.75,-5.7,-2.5,1.5,4.5,4.7);
                m.box(g,s*4.23-.45,-2.75,-4.64,.9,1.93,.55);
                if(t==3)m.box(b,s*4.56-.42,-10,-1.25,.84,3.8,1.72);
            }
        }else if(slot==1){
            m.box(a,-4.45,-.58,-2.6,8.9,12.1,5.2);
            m.box(BLACK,-4.6,9.12,-2.83,9.2,1.66,5.66);
            if(doc){
                m.box(0x294735,-4.8,-.85,-3.12,9.6,4.36,6.24);
                m.box(b,-4.82,3.4,-3.15,9.64,.45,6.3);
                for(int i=0;i<4;i++)m.box(0xf3c877,-.4,1+i*2.8,-3.28,.8,.85,.72);
                m.box(0x162b25,-4.73,3.5,2.57,9.46,12,.86);
            }else{
                for(int i=0;i<4;i++)m.box(i==0?b:0x252432,-4,1+i*2,-2.97,8,1.6,.6);
                for(int i=0;i<7;i++){
                    m.box(0x443024,2.78-i*1.18,.36+i*1.16,-3.39,1.85,2.47,.7);
                    m.box(i<2?g:0xd1a45a,2.95-i*1.18,.35+i*1.16,-3.67,.8,1.34,.46);
                }
                m.box(BLACK,-3.5,1,2.35,7,7,2.3);
                m.box(g,-1.44,3.67,4.56,2.88,.82,.22);
            }
        }else if(slot==2)m.box(BLACK,-4.41,10.7,-2.55,8.82,2.35,5.1);
        if(slot==0)return;
        for(int s:new int[]{-1,1}){
            FacetMesh f=s==1?left:right;
            if(slot==1){
                f.box(a,-2.32,-2.42,-2.4,4.64,11.95,4.8);
                f.box(a,-2.71+s*.45,-2.95,-2.75,5.42,3.88,5.5);
                f.box(doc?b:g,-2.74+s*.45,.88,-2.79,5.48,.51,5.58);
                f.box(b,-2.38,7.13,-2.47,4.76,.64,4.94);
            }else if(slot==2){
                f.box(a,-2.24,-.3,-2.35,4.48,8.35,4.7);
                f.box(doc?a:b,-1.61,4.18,-2.74,3.22,2.96,.68);
                if(doc){f.box(0x284732,-2.32,-.1,-2.7,4.64,7.78,5.4);f.box(b,-s*1.77-.22,.18,-2.78,.44,7.56,.25);}
                else f.box(BLACK,s*2.16-.61,1,-1.47,1.22,2.68,2.94);
            }else{
                f.box(BLACK,-2.4,7,-2.49,4.8,5.3,4.98);
                f.box(a,-2.44,9.7,-3.16,4.88,2.32,5.75);
                f.box(doc?b:g,-2.42,7.36,-2.58,4.84,.57,5.16);
                f.box(b,-1.72,10.5,-3.22,3.44,.48,.32);
            }
        }
    }
    @SubscribeEvent public void worn(RenderWorldLastEvent e){
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.theWorld==null || mc.thePlayer==null)return;
        for(Object o:mc.theWorld.playerEntities){
            EntityPlayer p=(EntityPlayer)o;
            if(p==mc.thePlayer && mc.gameSettings.thirdPersonView==0)continue;
            if(!p.isInvisible() && !p.isDead && mc.thePlayer.getDistanceSqToEntity(p)<=48*48)draw(p,e.partialTicks);
        }
    }
    private static void draw(EntityPlayer p,float pt){
        String k=RelicCombat.id(p.inventory.armorInventory[3]);
        int t=k.equals("supernova_helmet")?7:k.equals("shattered_skeleton_helmet")?6:GunGear.type(k);
        if(t!=2 && t!=3 && t!=5 && t!=6 && t!=7)return;
        String prefix=t==6?"shattered_skeleton_":t==7?"supernova_":GunGear.SETS[t-1];
        for(int i=0;i<3;i++)if(!RelicCombat.id(p.inventory.armorInventory[i]).startsWith(prefix))return;
        double time=p.ticksExisted+pt;
        pushSmooth(p.lastTickPosX+(p.posX-p.lastTickPosX)*pt-RenderManager.renderPosX,
            p.lastTickPosY+(p.posY-p.lastTickPosY)*pt-p.yOffset-RenderManager.renderPosY,
            p.lastTickPosZ+(p.posZ-p.lastTickPosZ)*pt-RenderManager.renderPosZ);
        try{
            begin();
            int col=t==6?0xffdfa0:t==7?0x857cff:GLASS[t];
            for(int i=0;i<24;i++){
                double a=i*2.39996+time*(t==2?.021:.035);
                double phase=(time*.021+i*.38197)%1;
                double d=.69+.19*Math.cos(i*2.3),y=.16+phase*1.74;
                double alpha=Math.sin(phase*Math.PI)*.73;
                if(t==2){a=TAU*i/24+time*.019;y=1.04+.27*Math.sin(a);d=.85;alpha=i%6==0?.91:.4;}
                if(t==3){d=.81;y=.88+Math.sin(3*a)*.57;}
                if(t==7){y=.96+Math.sin(a+i%2*Math.PI)*.7;d=.85;}
                double x=Math.cos(a)*d,z=Math.sin(a)*d;
                double size=t==5?.04+.095*phase:t==6?.033:t==3?.047:.019;
                BlockFx.column(T,x,y,z,size,size,y+size*(t==6?4:t==2 && i%6==0?6:1.65),
                    i%4==0 && t==7?0xffb5e7:col,t==5?alpha*.28:alpha,true);
                if(t==6 || t==7 || t==3){
                    double side=t==6?.065:.018;
                    BlockFx.column(T,x,y+.02,z,side,side,y+.052,t==6?0xc0eaff:0xffffff,alpha,true);
                }
            }
            T.draw();
        }finally{pop();}
    }
}
