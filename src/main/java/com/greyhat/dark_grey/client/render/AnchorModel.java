package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.entity.EntityCastAnchor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

/** One baked voxel mesh for grip, hook, and alternating translucent sweeps. Y points toward the crown. */
public final class AnchorModel implements IItemRenderer {
    private static final int BLACK=0x0a1024,IRON=0x172641,BLUE=0x214577,EDGE=0x41729a,
        LIGHT=0x87b9ce,TEAL=0x0cbcd6,ICE=0x97fff1,BRASS=0xc09850,BRONZE=0x765035;
    public static final AnchorModel INSTANCE=new AnchorModel();
    private final FacetMesh mesh=new FacetMesh();
    private AnchorModel(){
        VoxelGrid g=new VoxelGrid(1,-23,23,-18,39,-7,7);
        // Forged chain eye, cross-wrapped grip and pinned stock.
        for(int x=-5;x<=5;x++)for(int y=-5;y<=5;y++){
            int d=x*x+y*y;
            if(d>=9 && d<31)g.box(d>22?EDGE:IRON,x,y-11,-1,x,y-11,1);
        }
        g.box(BLACK,-2,-7,-2,2,30,2);
        for(int y=-5;y<=7;y++)for(int side=-1;side<=1;side+=2)
            for(int x=-2;x<=2;x++)g.pixel((y+side*x+12)%4==0?EDGE:IRON,x,y,2*side);
        for(int y:new int[]{-7,7,12,24}){
            g.box(BRONZE,-3,y,-3,3,y+1,3);
            g.box(BRASS,-3,y+1,-3,3,y+1,3);
        }
        g.box(IRON,-11,9,-2,11,11,2);
        g.box(BLUE,-3,14,-3,3,28,3);
        for(int side=-1;side<=1;side+=2){
            g.box(BLACK,side*10,8,-3,side*12,12,3);
            g.box(EDGE,side*11,9,-3,side*12,11,3);
            g.box(BRASS,side*9,8,-3,side*9,12,3);
            g.box(EDGE,side*2,14,-3,side*2,23,3);
            g.box(IRON,-1,14,side*3,1,23,side*3);
            g.box(TEAL,0,16,side*3,0,21,side*3);
            g.pixel(ICE,0,18,side*3);
            // Stepped heavy flukes with brighter outward-facing bevels.
            for(int i=0;i<=18;i++){
                int x=i*side,y=30-(i*i+10)/30;
                int d=i<13?3:2;
                g.box(BLACK,x,y-3,-d,x,y+3,d);
                g.box(IRON,x,y-2,-d,x,y+2,d);
                g.box(BLUE,x,y,-d,x,y+2,d);
                g.box(EDGE,x,y+3,-d+1,x,y+3,d-1);
                g.box(LIGHT,x,y+4,-1,x,y+4,1);
                for(int k=-1;k<=1;k+=2)g.pixel(i%5==0?ICE:TEAL,x,y+1,d*k);
            }
            for(int j=0;j<11;j++){
                int x=(20-j/4)*side,y=10+j,w=Math.min(5,(j+1)/2),d=Math.min(3,1+j/4);
                g.box(IRON,x-side*w,y,-d,x+side,y,d);
                g.box(EDGE,x,y,-d,x+side,y,d);
                g.box(LIGHT,x+side,y,-1,x+side,y,1);
                if(j>=3)g.box(j%4==0?ICE:TEAL,x-side*w,y,-d,x-side*w,y,d);
            }
        }
        for(int i=-7;i<=7;i++){
            int w=6-Math.abs(i)*6/7,y=29+i;
            g.box(BLACK,-w,y,-4,w,y,4);
            if(w>0)g.box(w<2?BRASS:EDGE,1-w,y,-4,w-1,y,4);
            if(w>1)g.box(IRON,2-w,y,-5,w-2,y,5);
            if(w>2)g.box(TEAL,3-w,y,-5,w-3,y,5);
            if(w>4)g.box(ICE,5-w,y,-6,w-5,y,6);
        }
        g.bake(mesh);
    }
    public boolean handleRenderType(ItemStack item,ItemRenderType type){
        return type==ItemRenderType.EQUIPPED || type==ItemRenderType.EQUIPPED_FIRST_PERSON;
    }
    public boolean shouldUseRenderHelper(ItemRenderType t,ItemStack item,ItemRendererHelper h){return false;}
    public void renderItem(ItemRenderType type,ItemStack s,Object... data){
        boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
        EntityPlayer p=HandSpace.player(data,first);
        double charge=p!=null && p.getItemInUse()==s?AstralFx.ease((p.getItemInUseDuration()+FrostEffects.partial)/160.):0;
        double swing=p==null?0:p.getSwingProgress(FrostEffects.partial);
        double back=Math.sin(Math.PI*Math.min(1,swing/.48)),strike=Math.sin(Math.PI*AstralFx.ease((swing-.38)/.62));
        GL11.glPushMatrix();FacetMesh.push();
        try{
            if(first){
                HandSpace.firstBasis(p,s);
                GL11.glTranslated(HandSpace.rightOffset()-.34-.52*strike,.16+.19*back+.18*charge,-.57-.34*strike);
                GL11.glRotated(-4-11*back+69*strike-9*charge,0,0,1);
                GL11.glRotated(-24+14*back-42*strike-16*charge,1,0,0);
                GL11.glRotated(49+17*charge,0,1,0);
                GL11.glScaled(.054,.054,.054);
            }else{
                HandSpace.palm(s,p);
                GL11.glRotated(-135-16*charge,1,0,0);
                GL11.glRotated(14,0,0,1);
                GL11.glRotated(55,0,1,0);
                GL11.glScaled(.039,.039,.039);
            }
            mesh.draw();
        }finally{GL11.glPopAttrib();GL11.glPopMatrix();}
    }
    void cast(EntityCastAnchor e,Entity owner,double t){
        boolean hit=e.hooked();
        double dx=e.motionX,dy=e.motionY,dz=e.motionZ;
        if(hit && owner!=null){
            dx=e.posX-owner.posX;dy=e.posY-owner.boundingBox.minY-1;dz=e.posZ-owner.posZ;
        }
        GL11.glPushMatrix();FacetMesh.push();
        try{
            GL11.glRotated(Math.toDegrees(Math.atan2(dx,dz)),0,1,0);
            GL11.glRotated(-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))),1,0,0);
            GL11.glRotated(hit?12:12+t*6,0,0,1);
            GL11.glRotated(hit?63:69,1,0,0);
            double scale=.054;
            GL11.glScaled(scale,scale,scale);
            GL11.glTranslated(0,hit?-30:-15,0);
            mesh.draw();
        }finally{GL11.glPopAttrib();GL11.glPopMatrix();}
    }
    void echo(double angle,double alpha){
        GL11.glRotated(-Math.toDegrees(angle),0,1,0);GL11.glRotated(72,1,0,0);
        GL11.glScaled(.043,.043,.043);GL11.glTranslated(0,-11,0);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);mesh.draw(.26*alpha);
    }
}
