package com.greyhat.dark_grey.client.render;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

/** The origin is the middle of the grip. All barrels point along -Z. */
public final class RenderRPGGun implements IItemRenderer {
    private final FacetMesh mesh = new FacetMesh();
    private static final int BLACK=0x191823, STEEL=0x485069, SILVER=0xaab9ca, IVORY=0xf1dbac,
        BONE=0xb9936e, BRASS=0xcb8639, GOLD=0xffc449, LAVA=0xff4815, ICE=0x72faff;

    public RenderRPGGun(String id) {
        switch (id) {
            case "bone_cannon": bone(true); break;
            case "bone_splasher": bone(false); break;
            case "wolfsbane_m271": wolfsbane(); break;
            case "slag_eruptor": slag(); break;
            case "helios_blast_gun": helios(); break;
            default: wolfsbane();
        }
    }

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        // Forge applies a pure half-block offset for this helper, independently of the vanilla hand pose.
        return helper == ItemRendererHelper.EQUIPPED_BLOCK;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        EntityPlayer player = data.length>1 && data[1] instanceof EntityPlayer ? (EntityPlayer)data[1] : null;
        boolean using = player != null && player.getItemInUse()!=null
            && player.getItemInUse().getItem()==stack.getItem();
        boolean blocking = using && stack.getItemUseAction()==EnumAction.block;
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            GL11.glTranslated(.5,.5,.5);
            if (type==ItemRenderType.EQUIPPED_FIRST_PERSON) {
                if (blocking) {
                    GL11.glRotatef(-60,0,1,0);
                    GL11.glRotatef(80,1,0,0);
                    GL11.glRotatef(-30,0,1,0);
                    GL11.glTranslated(.5,-.2,0);
                }
                GL11.glRotatef(-45,0,1,0);
                GL11.glTranslated(-.57,.31,-.54);
                GL11.glRotatef(13,0,1,0);
                GL11.glRotatef(7,1,0,0);
                if (using) {
                    GL11.glRotatef(-9,0,0,1);
                    GL11.glTranslated(0,.024*Math.sin(player.ticksExisted*.7),.09);
                }
                GL11.glScaled(.096,.096,.096);
            } else {
                // Undo ItemSword's full-3D transform while retaining the actual animated arm pose.
                GL11.glRotatef(-45,0,1,0);
                GL11.glRotatef(100,1,0,0);
                GL11.glScaled(1.6,-1.6,1.6);
                GL11.glTranslated(0,-.1875,0);
                if (blocking) {
                    GL11.glRotatef(60,0,0,1);
                    GL11.glRotatef(10,1,0,0);
                    GL11.glRotatef(50,0,1,0);
                    GL11.glTranslated(-.05,0,.1);
                }
                GL11.glScaled(.0625,-.0625,.0625);
                GL11.glRotatef(using ? 1 : -10,1,0,0);
            }
            mesh.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private void grip(int inset,int trim) {
        mesh.box(BLACK,-1,-3.6,-1.35,2,6.7,2.85);
        mesh.box(BLACK,-1,-4.3,-.6,2,1.8,2.7);
        for(int k=0;k<4;k++) mesh.box(inset,-1.09,-3.42+k*1.2,-1+k*(-.10),2.18,.86,2.77);
        mesh.box(trim,-1.19,-4.4,-.74,2.38,.56,2.99);
        mesh.box(STEEL,-.5,-.8,-4.8,1,.5,3.75);
        mesh.box(STEEL,-.5,-.6,-4.8,1,2.4,.56);
        mesh.box(trim,-.34,.1,-2.76,.68,1.9,.54);
    }

    // Hollow octagonal section with a recessed bore, end rings and independent facet lighting.
    private void sleeve(double cy,double z,double depth,double r,double bore,int metal) {
        for(int k=0;k<8;k++) {
            double a=(k+.5)*Math.PI/4,b=a+Math.PI/4;
            double c=Math.cos(a),s=Math.sin(a),u=Math.cos(b),v=Math.sin(b);
            double x=r*c,y=cy+r*s,p=r*u,q=cy+r*v,back=z+depth;
            double i=bore*c,j=cy+bore*s,m=bore*u,n=cy+bore*v;
            mesh.face(FacetMesh.shade(metal,.85+.29*Math.sin(a+.39)),x,y,z,p,q,z,p,q,back,x,y,back);
            mesh.face(FacetMesh.shade(metal,1.13),x,y,z,i,j,z,m,n,z,p,q,z);
            mesh.face(FacetMesh.shade(metal,.74),x,y,back,p,q,back,m,n,back,i,j,back);
            if (bore>0) mesh.face(0x272434,i,j,z,i,j,back,m,n,back,m,n,z);
        }
    }

    private void bone(boolean cannon) {
        grip(0x74462e,BRASS);
        mesh.box(0x4b3936,-2,1,-8,4,4,11);
        mesh.box(BONE,-1.7,1.5,2.8,3.4,3.2,3.7);
        mesh.box(IVORY,-2,1,5.6,4,4.2,1.7);
        if (cannon) {
            sleeve(3.7,-17,16,3.54,2.26,0x886248);
            sleeve(3.7,-18.2,2.1,3.96,2.4,IVORY);
            sleeve(3.7,-15.5,.65,3.73,2.31,0x513835);
            for(int side=-1;side<=1;side+=2) {
                mesh.box(IVORY,side*3.36-.43,3.03,-15.9,.86,1.47,3.55);
                mesh.box(BRASS,side*3.7-.31,3.32,-14.6,.62,.91,1.25);
            }
            sleeve(3.7,-12.5,1.35,3.91,2.32,BRASS);
            sleeve(3.7,-5.1,2,4.06,2.32,IVORY);
            sleeve(3.7,-8,.6,2.24,0,0x34212b);
            sleeve(3.7,-2,4,3.35,0,BONE);
            mesh.box(BLACK,-.62,7,-6,1.24,1.2,1.65);
            mesh.box(0xff6761,-.39,7.3,-4.34,.78,.6,.09);
        } else {
            sleeve(3.2,-9.1,10.5,2.72,0,0x66483b);
            for(int k=-1;k<=1;k++) {
                double y=3.2+1.86*k;
                sleeve(y,-16.4,8.3,1.1,.67,BONE);
                sleeve(y,-16.8,1.35,1.18,.67,IVORY);
            }
            mesh.box(IVORY,-1.65,.45,-13,3.3,5.5,1);
            mesh.box(BRASS,-1.75,.47,-10,3.5,5.4,.72);
        }
        for (int side=-1;side<=1;side+=2) {
            mesh.box(0x432a30,side*2.02-.29,1.66,-1.41,.58,2.66,3.41);
            mesh.box(IVORY,side*2.31-.26,2.03,-1.26,.52,1.77,1.96);
            mesh.box(0x402238,side*2.57-.22,2.62,-1.19,.44,.79,.72);
            for(int i=0;i<4;i++) {
                double x=(cannon?3.08:2.13)*side;
                double z=-10.6+i*2.65;
                mesh.box(IVORY,x-.63,2.67,z,1.26,2.9,1.2);
                mesh.box(BONE,x-.48,1.68,z+.3,.96,1.2,1.02);
                mesh.box(0xffedd0,x-.34,1.05,z+.66,.68,.74,.63);
            }
        }
    }

    private void wolfsbane() {
        grip(0x694437,BRASS);
        mesh.box(0x29273b,-1.42,1.1,-8.9,2.84,3.58,11);
        sleeve(2.9,-18.5,10.8,1.21,.61,STEEL);
        sleeve(2.9,-19.1,1.46,1.45,.68,SILVER);
        sleeve(2.9,-10,1,1.61,.58,BRASS);
        sleeve(2.85,-6.45,4.6,2.29,0,0x494763);
        for(int side=-1;side<=1;side+=2) {
            mesh.box(SILVER,side*1.22-.17,3.37,-16.5,.34,.52,8.35);
            for(int k=0;k<3;k++) mesh.box(k==1?ICE:STEEL,side*2.14-.22,2.27,-6.1+k*1.38,.44,1.22,.74);
        }
        mesh.box(0x1a1927,-.83,4.45,-13.7,1.66,.5,14.7);
        mesh.box(STEEL,-.78,3.84,-17.06,1.56,1.04,1.19);
        mesh.box(SILVER,-.56,4.81,-16.9,1.12,1.07,.85);
        mesh.box(ICE,-.31,5.18,-16.02,.62,.62,.1);
        mesh.box(BRASS,-.63,4.73,-4,1.26,.61,4.7);
        sleeve(6.23,-5.25,6.82,1.04,0,0x232840);
        sleeve(6.23,-5.5,.77,1.26,.71,BRASS);
        sleeve(6.23,-.72,.57,1.15,.73,SILVER);
        mesh.box(0x2c304a,-.4,4.07,-16.15,.8,.52,4.81);
        sleeve(6.23,1.3,.64,1.2,.76,STEEL);
        sleeve(6.23,1.57,.09,.76,0,0x56bea9);
    }

    private void slag() {
        grip(STEEL,LAVA);
        mesh.box(BLACK,-2.27,.76,-13.4,4.54,5,16);
        mesh.box(0x743321,-1.65,1.13,2,3.3,4,4.2);
        mesh.box(STEEL,-2,.6,5,4,5,1.5);
        sleeve(3.24,-18.5,5.7,2.57,1.8,0x302c3e);
        sleeve(3.24,-18.9,1.33,2.83,1.83,STEEL);
        sleeve(3.24,-16.65,.56,2.77,1.8,LAVA);
        sleeve(3.24,-14,.62,1.84,0,0xffad32);
        for (int s=-1;s<=1;s+=2) {
            mesh.box(0xa12f1b,s*2.32-.21,1.46,-12.77,.42,3.5,12.27);
            for(int i=0;i<5;i++) {
                double z=-12+i*2.26;
                mesh.box(LAVA,s*2.55-.12,2,z,.24,2.3,1.25);
                mesh.box(0xffb338,s*2.67-.1,2.58,z,.2,1.1,.81);
                mesh.box(STEEL,s*2.54-.41,.76,z+1.29,.82,5.2,.63);
            }
        }
        mesh.box(0x72687a,-1.77,5.72,-13.5,3.54,.56,15.5);
        for (int i=0;i<5;i++) mesh.box(i==4?LAVA:BLACK,-1.27,6.12,-11.6+2*i,2.54,.73,.92);
    }

    private void helios() {
        grip(0x744323,GOLD);
        sleeve(3.66,-17.65,19.9,3.14,1.88,BRASS);
        sleeve(3.66,-18.65,2.2,3.56,2.04,GOLD);
        sleeve(3.66,-16.45,.81,3.29,2.02,0xff7621);
        sleeve(3.66,-15,.53,1.9,0,0xffef9b);
        sleeve(3.66,-7.3,3.5,3.73,1.86,0x754525);
        sleeve(3.66,-5.9,.74,3.96,1.85,0xffef9b);
        sleeve(3.66,-1,3.2,3.45,0,GOLD);
        sleeve(3.66,2,1.72,2.83,0,0x814429);
        sleeve(3.66,3.6,.34,1.74,0,GOLD);
        sleeve(3.66,3.9,.18,.92,0,0xfff3a8);
        for (int k=0;k<8;k++) {
            double a=k*Math.PI/4, x=3.2*Math.cos(a), y=3.66+3.2*Math.sin(a);
            mesh.box(GOLD,x-.39,y-.39,-15.5,.78,.78,8.4);
            mesh.box(0xffeba4,x-.51,y-.51,-10.5,1.02,1.02,1.17);
        }
    }
}
