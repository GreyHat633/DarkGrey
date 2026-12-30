package com.greyhat.dark_grey.client.render;

import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

/** The origin is in the wrapped grip. Inventory continues to use the original sprite. */
public final class BoneHammerRenderer implements IItemRenderer {
    private final FacetMesh mesh = new FacetMesh();
    private static final int IRON=0x403b52, EDGE=0x78778d, DARK=0x221c31, SLATE=0x55526a;
    private static final int IVORY=0xf5da9e, BONE=0xbb885c, BRASS=0x95603b, GOLD=0xf0ad5e;
    private static final int LIGHT=0xfff0c5, FIRE=0xff671f, COAL=0x451c2a;

    public BoneHammerRenderer() {
        VoxelGrid g=new VoxelGrid(.30,-20,20,-17,48,-11,11);
        g.box(DARK,-2,-16,-1,2,29,1);
        g.box(IRON,-1,-16,-2,1,29,2);
        for(int i=-12;i<17;i++) for(int x=-2;x<=2;x++) {
            int phase=(i+16-(x+2)/2)%4;
            int c=phase==0?0x937366:phase==1?0x59414a:phase==2?0x372a3e:DARK;
            for(int s=-1;s<=1;s+=2) {
                g.pixel(c,x,i,2*s);
                g.pixel(FacetMesh.shade(c,.78),2*s,i,x);
            }
        }
        g.box(IRON,-3,-16,-2,3,-14,2);
        g.box(BONE,-2,-17,-2,2,-16,2);
        for(int y:new int[]{-14,16,23}) {
            g.box(BRASS,-3,y,-2,3,y+1,2);
            g.box(GOLD,-2,y+1,-3,2,y+1,3);
            g.box(IVORY,-2,y+2,-2,2,y+2,2);
        }
        g.box(SLATE,-3,25,-3,3,28,3);
        g.box(DARK,-5,26,-4,5,28,4);
        for(int s=-1;s<=1;s+=2) {
            g.box(COAL,-1,19,2*s,1,22,2*s);
            g.box(FIRE,0,19,3*s,0,22,3*s);
            g.box(LIGHT,0,20,3*s,0,21,3*s);
            head(g,s);
        }
        g.box(BONE,-4,44,-3,4,46,3);
        g.box(IVORY,-3,46,-2,3,47,2);
        for(int s=-1;s<=1;s+=2) skull(g,s);
        g.bake(mesh);
    }

    // Chamfered steel head with stepped rims and recessed striking plates.
    private static void head(VoxelGrid g,int s) {
        for(int i=0;i<=20;i++) {
            int h=i==20?5:i==19?7:i<10?8:9;
            int d=h-1;
            int c=i<9?IRON:i==9 || i==14?BRASS:i==10 || i==13?BONE:
                i==11 || i==12?IVORY:i<=16?DARK:i==17?EDGE:i==19?DARK:SLATE;
            for(int j=-h;j<=h;j++) {
                int w=d-Math.max(0,Math.abs(j)-h+3);
                int col=j==h?FacetMesh.shade(c,1.13):j<=-h+1?FacetMesh.shade(c,.65):c;
                g.box(col,s*i,36+j,-w,s*i,36+j,w);
            }
        }
        for(int k=-1;k<=1;k++) {
            g.box(k==0?BRASS:IRON,20*s,36+k*3,-3,20*s,36+k*3,3);
            g.pixel(k==0?GOLD:EDGE,20*s,36+k*3,0);
        }
        g.box(BONE,10*s,45,-2,13*s,46,2);
        g.box(LIGHT,11*s,47,-1,12*s,47,1);
        for(int side=-1;side<=1;side+=2) {
            g.box(BRASS,10*s,35,8*side,13*s,37,8*side);
            g.box(GOLD,11*s,36,9*side,12*s,37,9*side);
            g.pixel(LIGHT,11*s,37,9*side);
            for(int j:new int[]{31,40}) {
                g.box(SLATE,15*s,j,7*side,16*s,j+1,8*side);
                g.pixel(GOLD,16*s,j+1,8*side);
            }
            g.box(LIGHT,11*s,39,8*side,11*s,42,8*side);
        }
    }

    // Both broad faces have a carved relief, with the eyes below the brow.
    private static final String[] RELIEF={
        ".....lllll.....",
        "...liiilibii...",
        "..liiiibiiiib..",
        ".liiiiiiibiiib.",
        ".iiiliiiiiiiib.",
        "bbiilliiilliibb",
        "biibbbiiibbbiib",
        "bi...bbibb...ib",
        "bioffo.i.offoib",
        "bi..oo.i.oo..ib",
        ".bibbbiiiibibb.",
        "..biii...iiib..",
        "...biib.biib...",
        "...ibiiiiiib...",
        "...i.i.i.i.i...",
        ".....b.b.b....."
    };

    private static void skull(VoxelGrid g,int s) {
        for(int y=0;y<RELIEF.length;y++) {
            String row=RELIEF[y];
            for(int i=0;i<row.length();i++) {
                char p=row.charAt(i);
                int x=i-7;
                if(p=='.') {
                    if(y>6 && y<13 && Math.abs(x)<6)
                        g.box(DARK,x,45-y,7*s,x,45-y,8*s);
                    continue;
                }
                int c=p=='l'?LIGHT:p=='i'?IVORY:p=='b'?BONE:p=='o'?FIRE:0xffe685;
                int z=p=='b'?9:p=='o' || p=='f'?10:p=='l'?11:10;
                g.box(c,x,45-y,5*s,x,45-y,z*s);
            }
        }
    }

    @Override public boolean handleRenderType(ItemStack stack,ItemRenderType type) {
        return type==ItemRenderType.EQUIPPED || type==ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override public boolean shouldUseRenderHelper(ItemRenderType type,ItemStack item,ItemRendererHelper helper) {
        return false;
    }

    @Override public void renderItem(ItemRenderType type,ItemStack stack,Object... data) {
        if(!handleRenderType(stack,type)) return;
        boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            net.minecraft.entity.player.EntityPlayer player=HandSpace.player(data,first);
            double[] pose=WeaponMotion.pose(player);
            if(first) HandSpace.first(player,stack,pose,.094,5,87);
            else HandSpace.hammerThird(stack,player,pose,.079);
            mesh.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
