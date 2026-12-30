package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.combat.RelicCombat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

/** Shared katana geometry. Both Tide forms and Frost use the same grip and swing pivot. */
public final class FrostBladeRenderer implements IItemRenderer {
    private final int PEARL,WHITE,STEEL,INK,ICE,BLUE,SKY,SILVER,NIGHT;
    private final boolean tide,awakened;
    private final FrostBladeRenderer otherForm;
    private final FacetMesh blade=new FacetMesh(),hilt=new FacetMesh(),saya=new FacetMesh(),chain=new FacetMesh();
    public FrostBladeRenderer() { this(false,false); }
    public static FrostBladeRenderer tide() { return new FrostBladeRenderer(true,false); }

    private FrostBladeRenderer(boolean tide,boolean awakened) {
        this.tide=tide;
        this.awakened=awakened;
        otherForm=tide && !awakened?new FrostBladeRenderer(true,true):null;
        if(tide){
            PEARL=awakened?0x335a99:0x203964;
            WHITE=awakened?0xc9fcff:0x86cafa;
            STEEL=awakened?0xb471b0:0xc59855;
            INK=0x0d122f;
            ICE=awakened?0x38ffff:0x4899ff;
            BLUE=awakened?0x543ab4:0x142665;
            SKY=awakened?0x23c5f1:0x3264b3;
            SILVER=awakened?0x1c2860:0x131e43;
            NIGHT=0x090f26;
        }else{
            PEARL=0xeffaff; WHITE=0xffffff; STEEL=0x90aaca; INK=0x374a70; ICE=0x65dfff;
            BLUE=0x356bd0; SKY=0x70bbff; SILVER=0xc0d6ef; NIGHT=0x1d3157;
        }
        forgeBlade();
        makeHilt();
        pendant();
    }

    private static double bend(double t) {return -1.08*t*t-.29*t*t*t*t;}

    // Use the same centre line as the travelling ice glint. Thin the back
    // first so the cutting edge runs continuously into the point.
    private void forgeBlade() {
        VoxelGrid edge=new VoxelGrid(.16,-16,6,28,150,-1,1);
        VoxelGrid cover=new VoxelGrid(.16,-16,6,28,150,-3,3);
        for(int y=28;y<=150;y++) {
            int tip=150-y, x=(int)Math.round(bend((y-28)/122.)/.16);
            int back=Math.min(y<92?3:2,tip/4), front=Math.min(3,(tip+1)/3);
            edge.box(PEARL,x-back,y,0,x+front,y,0);
            if(tip>1) edge.pixel(tip<10?WHITE:STEEL,x-back,y,0);
            if(tip>3) {
                edge.box(SILVER,x-back+1,y,-1,x+front-1,y,1);
                edge.box(y%29<5?ICE:BLUE,x,y,-1,x,y,1);
                if(back>1) edge.box(y%29<6?WHITE:SKY,x-1,y,-1,x-1,y,1);
                if(front>1) edge.box(y%29<4?SILVER:WHITE,x+1,y,-1,x+front-1,y,1);
                if(y%29==3) edge.box(WHITE,x,y,-1,x,y,1);
            }

            if(tide) {
                // A stepped wave temper line on both bevels, with an unbroken cutting edge.
                edge.pixel(INK,x-back,y,0);
                edge.pixel(tip<6?WHITE:SKY,x+front,y,0);
                if(tip>4){
                    int wave=(int)Math.round(Math.sin((y-28)*.25)*.85);
                    for(int s=-1;s<=1;s+=2) {
                        edge.box(SILVER,x-back+1,y,s,x+front-1,y,s);
                        edge.pixel(BLUE,x-1,y,s);
                        edge.pixel(SKY,x+wave,y,s);
                        edge.pixel(WHITE,x+front-1,y,s);
                        if(awakened && wave<=0)edge.pixel(ICE,x+wave+1,y,s);
                        if(y%21<3)edge.pixel(awakened?0xfa74ce:ICE,x-1,y,s);
                    }
                }
                continue;
            }
            int r=tip<2?2:tip<8?3:4;
            int trim=y<32 || tip<5 ? SILVER : y==33 || tip==6 ? STEEL : NIGHT;
            cover.box(trim,x-r,y,-1,x+r,y,1);
            cover.box(trim,x-r+1,y,-2,x+r-1,y,2);
            if(trim==NIGHT) {
                cover.box(INK,x-r+1,y,-2,x-r+1,y,2);
                cover.box(STEEL,x+r,y,-1,x+r,y,1);
                cover.box(0x355187,x,y,-2,x,y,2);
                int d=Math.abs((y-34)%32-9);
                if(d<=5) for(int s=-1;s<=1;s+=2) {
                    int w=(5-d)/2;
                    cover.box(SILVER,x-w,y,2*s,x+w,y,2*s);
                    if(d<=3) cover.pixel(d==0?ICE:BLUE,x,y,3*s);
                }
            }
        }
        edge.bake(blade);
        if(!tide)cover.bake(saya);
    }

    private void makeHilt() {
        VoxelGrid g=new VoxelGrid(.16,-20,20,-29,34,-16,16);
        g.box(INK,-2,-21,-2,2,21,2);
        for(int y=-19;y<18;y++) {
            int dy=Math.abs((y+19)%6-3);
            for(int x=-2;x<=2;x++) {
                int d=Math.abs(x)+dy;
                int c=d==0?ICE:d==1?BLUE:d==2?STEEL:(x<0)==((y+19)%6<3)?WHITE:PEARL;
                if(tide && d>=2)c=d==2?PEARL:INK;
                g.pixel(c,x,y,-2);
                g.pixel(c,x,y,2);
            }
            for(int s=-1;s<=1;s+=2)
                g.box(dy==0?STEEL:SILVER,3*s,y,-1,3*s,y,1);
        }
        for(int y:new int[]{-22,17,28}) {
            g.box(INK,-4,y,-2,4,y+2,2);
            g.box(PEARL,-4,y+1,-3,4,y+1,3);
            g.box(STEEL,-3,y,-3,3,y,3);
        }
        jewel(g,-23,4,2);
        g.box(SILVER,-3,20,-3,3,28,3);
        // Tilted silver bands sit at different heights at each crossing.
        ring(g,17,10,22,6,3,0);
        ring(g,16,10,23,-6,-4,.36);
        ring(g,11,8,24,2,-4,-.51);
        g.box(STEEL,-16,20,0,-14,23,2);
        g.box(PEARL,-15,21,1,15,22,1);
        g.box(INK,-6,22,-3,6,24,3);
        for(int s=-1;s<=1;s+=2) {
            g.box(SILVER,-5,23,4*s,5,23,4*s);
            g.box(WHITE,0,18,4*s,0,29,4*s);
        }
        jewel(g,23,6,4);
        g.bake(hilt);
    }

    private void ring(VoxelGrid g,int rx,int rz,int y,int tilt,int skew,double turn) {
        for(int i=0;i<160;i++) {
            double a=i*TAU/160, c=Math.cos(a), s=Math.sin(a);
            int x=(int)Math.round(rx*c*Math.cos(turn)-rz*s*Math.sin(turn));
            int z=(int)Math.round(rx*c*Math.sin(turn)+rz*s*Math.cos(turn));
            int h=y+(int)Math.round(tilt*c+skew*s);
            g.pixel(i%40<6?PEARL:STEEL,x,h-1,z);
            g.pixel(i%40<9?WHITE:PEARL,x,h,z);
        }
    }

    private void jewel(VoxelGrid g,int y,int r,int depth) {
        for(int s=-1;s<=1;s+=2) for(int i=-r;i<=r;i++) {
            int w=(r-Math.abs(i))*2/3;
            g.box(i>0?PEARL:STEEL,-w,y+i,0,w,y+i,depth*s);
            if(w>0) g.box(i>0?SKY:BLUE,1-w,y+i,depth*s,w-1,y+i,(depth+1)*s);
            if(w>=2) g.pixel(i==1?WHITE:ICE,0,y+i,(depth+2)*s);
        }
    }

    private void pendant() {
        VoxelGrid g=new VoxelGrid(.10,-5,5,-43,0,-4,4);
        for(int i=0;i<6;i++) {
            int y=-5*i;
            if(i%2==0) {
                g.box(STEEL,-1,y,0,-1,y-4,0);
                g.box(PEARL,1,y,0,1,y-4,0);
            } else g.box(SILVER,0,y,0,0,y-4,0);
            g.pixel(WHITE,0,y,0);
            g.pixel(INK,0,y-4,0);
        }
        jewel(g,-35,7,1);
        g.bake(chain);
    }

    @Override public boolean handleRenderType(ItemStack s,ItemRenderType t) {
        return t==ItemRenderType.EQUIPPED || t==ItemRenderType.EQUIPPED_FIRST_PERSON;
    }
    @Override public boolean shouldUseRenderHelper(ItemRenderType t,ItemStack s,ItemRendererHelper h) {return false;}
    @Override public void renderItem(ItemRenderType type,ItemStack item,Object... data) {
        boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
        EntityPlayer p=HandSpace.player(data,first);
        FrostBladeRenderer model=otherForm!=null && item!=null && item.hasTagCompound()
            && item.getTagCompound().hasKey(RelicCombat.FORM)?otherForm:this;
        double time=(p==null?0:p.ticksExisted)+FrostEffects.partial;
        double[] pose=FrostPose.actorPose(p);
        double swing=p==null?0:Math.sin(Math.PI*p.getSwingProgress(FrostEffects.partial));
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            if(first) HandSpace.first(p,item,pose,.082,8,28);
            else {
                if(tide)HandSpace.toolBasis(item,p);
                HandSpace.third(pose,.071,62,-10);
            }
            model.drawModel(time,tide || pose==null?0:pose[12],pose==null?swing:Math.abs(pose[8])*.011,first?1.28:1);
        } finally { GL11.glPopAttrib(); GL11.glPopMatrix(); }
    }
    void drawModel(double time,double sheath,double force) { drawModel(time,sheath,force,1); }

    // Only the blade and scabbard grow from the collar. The wrist, braid and charms never move.
    private static void steel(FacetMesh part,double alpha,double length) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(0,4.54,0);
            GL11.glScaled(1,length,1);
            GL11.glTranslated(0,-4.54,0);
            part.draw(alpha);
        } finally { GL11.glPopMatrix(); }
    }

    void drawModel(double time,double sheath,double force,double length) {
        hilt.draw();
        if(sheath<.995) steel(blade,1,length);
        GL11.glPushMatrix();
        GL11.glTranslated(.33,-3.51,0);
        GL11.glRotated(17+Math.sin(time*.15)*8+force*19,0,0,1);
        GL11.glRotated(11*Math.cos(time*.19),1,0,0);
        chain.draw();
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        if(sheath>.001) steel(saya,sheath,length);
        GL11.glDepthMask(false);
        begin();
        for(int j=0;j<2;j++) {
            double x0=-2.5,y0=3.4,z0=.23,w0=.15;
            for(int i=1;i<=18;i++) {
                double u=i/18.,a=time*.17-u*5+.95*j;
                double x=-2.5-u*(1.52+j*.94+force*1.55)+Math.sin(a)*u*.59;
                double y=3.4-u*(7.8-j*1.5)+Math.cos(a)*.32*u;
                double z=.23+u*Math.cos(a)*1.22;
                double w=(.26+j*.075)*Math.min(1,6*(1-u))*(.76+.24*Math.cos(a));
                color(tide?(awakened?0xfb639e:0x487ccc):0xd6faff,.94);v(x0-w0,y0,z0);v(x-w,y,z);
                color(tide?(awakened?0x78124a:0x132661):(j==0?0x5895ef:0x85beff),.71);v(x+w,y,z+.11);v(x0+w0,y0,z0+.11);
                x0=x;y0=y;z0=z;w0=w;
            }
        }
        T.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        begin();
        double u=time*.024%1;
        for(int s=-1;s<=1;s+=2) {
            star(-.085,3.78,1.06*s,.24+.058*Math.sin(time*.2),.33,tide?ICE:0xb5faff,.9);
            if(sheath<.98) {
                double a=(1-sheath)*Math.sin(u*Math.PI)*(tide&&!awakened?.55:1);
                if(awakened) {
                    double q=(u+.5)%1;
                    kite(bend(q),4.54+q*19.5*length,.26*s,TAU/4+q*.14,1.32,.16,0x55eaff,.82*Math.sin(q*Math.PI));
                }
                kite(bend(u),4.54+u*19.5*length,.256*s,TAU/4+u*.14,1.84,.116,ICE,a);
                star(bend(u),4.54+u*19.5*length,.26*s,.22,.11,WHITE,a);
            }
        }
        T.draw();
    }
}
