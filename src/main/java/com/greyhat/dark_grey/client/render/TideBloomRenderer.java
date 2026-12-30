package com.greyhat.dark_grey.client.render;

import java.util.ArrayList;
import com.greyhat.dark_grey.block.BlockTideBloom;
import com.greyhat.dark_grey.block.BlockReefPlant;
import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;

/** All nine plants share the chunk renderer. Build once and submit only exterior faces. */
public final class TideBloomRenderer implements ISimpleBlockRenderingHandler {
    private static final int[][] NORMAL = {{-1,0,0},{1,0,0},{0,-1,0},{0,1,0},{0,0,-1},{0,0,1}};
    private static final int[][] CORNERS = {{0,4,6,2},{1,3,7,5},{0,1,5,4},{2,6,7,3},{0,2,3,1},{4,5,7,6}};
    private static final float[] SHADING = {.78F,.82F,.58F,1F,.88F,.90F};
    private static final int[] STEM = {0x0e3247,0x115568,0x148585,0x3bcab2,0x96fae7};
    private static final int[] OUTER = {0x281951,0x41368c,0x4b61bc,0x258fc7,0x35d6e4,0x98fffc};
    private static final int[] INNER = {0x552879,0x8b47be,0xbe61de,0xfda0e7,0xffd5ec};
    private static final class Face {
        final int x,y,z,side,rgb,sx,sy,sz;
        Face(int[] p,int[] size,int side,int rgb) {
            x=p[0]; y=p[1]; z=p[2]; this.side=side; this.rgb=rgb;
            sx=size[0];sy=size[1];sz=size[2];
        }
    }
    private final Face[] bud=build(false,false), bloom=build(true,false), fruitBud=build(false,true), fruitBloom=build(true,true);

    private final Face[][] reef=buildReef();
    private final Face[][] wild=new Face[com.greyhat.dark_grey.block.BlockWildBloom.COUNT*6][];
    private Face[] slice(com.greyhat.dark_grey.block.BlockWildBloom b,int i,boolean ripe){
        int k=b.kind*6+i*2+(ripe?1:0);
        if(wild[k]==null)wild[k]=mesh(ReefPlantShapes.wild(b.kind,i,b.height,b.color,b.tip,ripe));
        return wild[k];
    }

    private static Face[][] buildReef(){
        // Two harvest states per species, plus the two inward-folding lotus states.
        Face[][] meshes=new Face[18][];
        for(int i=0;i<meshes.length;i++){
            int kind=i<16?i/2:BlockReefPlant.LOTUS;
            meshes[i]=mesh(ReefPlantShapes.cells(kind,(i&1)!=0,i>=16));
        }
        return meshes;
    }
    private Face[] select(Block b,int meta,boolean inventory){
        if(b instanceof com.greyhat.dark_grey.block.BlockWildBloom){
            com.greyhat.dark_grey.block.BlockWildBloom plant=(com.greyhat.dark_grey.block.BlockWildBloom)b;
            return slice(plant,plant.level(meta),plant.ripe(meta));
        }
        boolean ripe=inventory||BlockTideBloom.hasFruit(meta);
        boolean open=BlockTideBloom.open(meta);
        if(b instanceof BlockReefPlant){
            int kind=((BlockReefPlant)b).plantKind();
            int base=kind==BlockReefPlant.LOTUS && open && !inventory?16:kind*2;
            return reef[base+(ripe?1:0)];
        }
        return inventory?fruitBloom:ripe?(open?fruitBloom:fruitBud):(open?bloom:bud);
    }

    public static void install() {
        BlockTideBloom.renderId=RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new TideBloomRenderer());
    }
    @Override public int getRenderId(){return BlockTideBloom.renderId;}
    @Override public boolean shouldRender3DInInventory(int id){return true;}

    private static int at(int[][][] cells,int x,int y,int z){
        return x<0 || x>15 || y<0 || y>15 || z<0 || z>15?0:cells[x][y][z];
    }
    private static void paint(int[][][] v,double angle,double radius,int y,int halfWidth,int rgb){
        double c=Math.cos(angle),s=Math.sin(angle);
        for(int i=-halfWidth;i<=halfWidth;i++){
            int x=(int)Math.round(7.5+radius*c-i*s),z=(int)Math.round(7.5+radius*s+i*c);
            v[x][y][z]=rgb;
        }
    }
    private static Face[] build(boolean open,boolean fruit) {
        int[][][] v=new int[16][16][16];
        for(int x=6;x<=9;x++)for(int z=6;z<=9;z++)for(int y=0;y<10;y++){
            boolean edge=x==6||x==9||z==6||z==9;
            if(!edge || y==0 || y==5 || y==6)v[x][y][z]=STEM[edge?1:2+(x==7?1:0)];
        }
        for(int k=0;k<8;k++){
            double a=Math.PI*k/4;
            for(int i=1;i<=6;i++){
                int y=i<=3?0:i-3;
                paint(v,a,i+.35,y,i>2&&i<6?1:0,STEM[Math.min(4,i/2)]);
                if(i>=4)paint(v,a,i+.35,y-1,0,STEM[1]);
            }
            // Overlapping stair-stepped petals with distinct cyan rims.
            for(int i=0;i<6;i++){
                int y=5+i;
                double r=open?1.75+i:1.65+Math.min(i,2)-Math.max(0,i-3)*.5;
                int h=i==5?0:1;
                paint(v,a,r,y-1,h,OUTER[Math.max(0,i-2)]);
                paint(v,a,r,y,h,OUTER[i]);
                if(i==5)paint(v,a,r,y+1,0,OUTER[5]);
            }
        }
        for(int k=0;k<5;k++){
            double a=2*Math.PI*k/5+.35;
            for(int i=0;i<5;i++){
                double r=open?1.25+i*.74:1.6-.19*i;
                int h=i==4?0:1;
                paint(v,a,r,7+i,h,INNER[Math.max(0,i-1)]);
                paint(v,a,r,8+i,h,INNER[i]);
            }
        }
        if(open)for(int k=0;k<4;k++){
            double a=k*Math.PI/2+.4;
            paint(v,a,1.5,10,0,0xff9c67);
            paint(v,a,1.5,11,0,0xffce68);
            paint(v,a,1.5,12,0,0xfff6b4);
        }
        for(int x=7;x<=8;x++)for(int z=7;z<=8;z++)for(int y=9;y<=13;y++){
            v[x][y][z]=y==13?0xe5fffc:y>10?0x60fcf2:0x22b8dc;
        }
        if(fruit){
            // Single sea berry on the blossom's heart with a turquoise star calyx.
            for(int x=6;x<=9;x++)for(int z=6;z<=9;z++)for(int y=11;y<=14;y++){
                boolean corner=(x==6||x==9)&&(z==6||z==9);
                if(corner && (y==11||y==14))continue;
                v[x][y][z]=y==11?0x34ccff:y==12?0x6e20b9:y==13?0x992ae6:0xda72ff;
            }
            v[6][13][7]=v[7][13][6]=0xffddff;
            for(int i=0;i<4;i++)paint(v,i*Math.PI*.5,1.5,15,0,0x00cbcb);
            v[7][15][7]=v[8][15][8]=0x8fffea;
        }
        return mesh(v);
    }
    private static Face[] mesh(int[][][] v) {
        ArrayList<Face> out=new ArrayList<Face>();
        // Merge adjacent coplanar pixels of the same colour before the chunk renderer sees them.
        int[][] mask=new int[16][16];
        int[] p=new int[3],size=new int[3];
        int exposed=0,covered=0;
        for(int f=0;f<6;f++){
            int axis=f/2,u=(axis+1)%3,d=(axis+2)%3;
            int[] n=NORMAL[f];
            for(int layer=0;layer<16;layer++){
                p[axis]=layer;
                for(int j=0;j<16;j++)for(int i=0;i<16;i++){
                    p[u]=i; p[d]=j;
                    int x=p[0],y=p[1],z=p[2];
                    int neighbor=at(v,x+n[0],y+n[1],z+n[2]);
                    int cell=v[x][y][z];
                    // A swaying tip can disappear on some frames. Keep the surface behind it.
                    boolean moving=(neighbor>>>24)>=9 && (neighbor>>>24)!=(cell>>>24);
                    mask[j][i]=neighbor==0||moving?cell:0;
                    if(mask[j][i]!=0)exposed++;
                }
                for(int j=0;j<16;j++)for(int i=0;i<16;i++){
                    int rgb=mask[j][i];
                    if(rgb==0)continue;
                    int w=1,h=1;
                    while(i+w<16 && mask[j][i+w]==rgb)w++;
                    rows: while(j+h<16){
                        for(int k=0;k<w;k++)if(mask[j+h][i+k]!=rgb)break rows;
                        h++;
                    }
                    for(int dy=0;dy<h;dy++)java.util.Arrays.fill(mask[j+dy],i,i+w,0);
                    p[u]=i;p[d]=j;size[axis]=1;size[u]=w;size[d]=h;
                    out.add(new Face(p,size,f,rgb));
                    covered+=w*h;
                }
            }
        }
        assert exposed==covered;
        return out.toArray(new Face[out.size()]);
    }
    static int faces(boolean open,boolean ripe){return build(open,ripe).length;}
    private void draw(Block b,Face[] faces,double x,double y,double z,int light,boolean inv){
        Tessellator t=Tessellator.instance;
        IIcon wool=Blocks.wool.getIcon(1,0);
        IIcon glints=b instanceof com.greyhat.dark_grey.block.BlockWildBloom?((com.greyhat.dark_grey.block.BlockWildBloom)b).glints():b instanceof BlockReefPlant?((BlockReefPlant)b).glints():null;
        for(Face f:faces){
            int d=f.side,slot=f.rgb>>>24;
            boolean animated=slot>0 && glints!=null;
            IIcon icon=animated?glints:wool;
            if(inv)t.setNormal(NORMAL[d][0],NORMAL[d][1],NORMAL[d][2]);
            else {
                // Luminous tips keep their original hue. Lift only bright veins in the shade.
                int peak=Math.max((f.rgb>>16)&255,Math.max((f.rgb>>8)&255,f.rgb&255));
                boolean tip=f.y>=8 && peak>220;
                int value=animated || tip?0xf000f0:peak>166 && f.y>3?
                    (light&0xffff0000)|Math.max(light&65535,144):light;
                t.setBrightness(value);
            }
            float l=SHADING[d]/255F;
            t.setColorOpaque_F(((f.rgb>>16)&255)*l,((f.rgb>>8)&255)*l,(f.rgb&255)*l);
            int u=animated?1+4*((slot-1)%4):(f.x+f.z)&15;
            int v=animated?1+4*((slot-1)/4):15-f.y;
            for(int i=0;i<4;i++){
                int c=CORNERS[d][i];
                t.addVertexWithUV(x+(f.x+(c&1)*f.sx)/16D,y+(f.y+((c>>1)&1)*f.sy)/16D,z+(f.z+((c>>2)&1)*f.sz)/16D,
                    icon.getInterpolatedU(u+(i==1||i==2?.94:.06)),icon.getInterpolatedV(v+(i>=2?.94:.06)));
            }
        }
    }
    @Override public void renderInventoryBlock(Block b,int meta,int id,RenderBlocks renderer){
        GL11.glPushMatrix();
        try {
            GL11.glRotatef(22.5F,0,1,0);
            Tessellator.instance.startDrawingQuads();
            if(b instanceof com.greyhat.dark_grey.block.BlockWildBloom){
                com.greyhat.dark_grey.block.BlockWildBloom w=(com.greyhat.dark_grey.block.BlockWildBloom)b;
                double s=w.height==1?1:w.height==2?.65:.47;
                GL11.glScaled(s,s,s);
                for(int i=0;i<w.height;i++)draw(b,slice(w,i,true),-.5,i-w.height*.5,-.5,0,true);
            }else draw(b,select(b,meta,true),-.5,-.46,-.5,0,true);
            Tessellator.instance.draw();
        } finally {GL11.glPopMatrix();}
    }
    @Override public boolean renderWorldBlock(IBlockAccess w,int x,int y,int z,Block b,int id,RenderBlocks r){
        int m=w.getBlockMetadata(x,y,z);
        draw(b,select(b,m,false),x,y,z,b.getMixedBrightnessForBlock(w,x,y,z),false);
        return true;
    }
}
