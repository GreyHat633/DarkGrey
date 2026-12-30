package com.greyhat.dark_grey.client.render;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import org.lwjgl.opengl.GL11;
import cpw.mods.fml.common.registry.GameRegistry;
import static com.greyhat.dark_grey.client.render.AstralFx.*;

/** Held models only. Inventory, dropped items, ammunition and throwables keep their vanilla paths. */
public final class ArsenalRenderer implements IItemRenderer {
    static final String[] MODELS={
        "rainbow_bow","law_of_cycles","itanis","calamity_scythe","helium_flash",
        "charred_fire_staff","erebus","shattered_bone_staff","bone_meteor_star","nuclear_martyr","solar_ray",
        "solar_flare_lance","suspended_clockhand","red_sun","beyond_star","polarity","eternal_punishment",
        "mantle_collapse","meteor"
    };
    private final ArsenalModels model;

    public static void register() {
        for(String id:MODELS) {
            if(!WeaponMotion.customHeld(id))continue;
            Item item=GameRegistry.findItem("dark_grey",id);
            if(item!=null) MinecraftForgeClient.registerItemRenderer(item,new ArsenalRenderer(id));
        }
    }

    ArsenalRenderer(String id) { model=new ArsenalModels(id); }
    @Override public boolean handleRenderType(ItemStack item,ItemRenderType type) {
        return type==ItemRenderType.EQUIPPED || type==ItemRenderType.EQUIPPED_FIRST_PERSON;
    }
    @Override public boolean shouldUseRenderHelper(ItemRenderType t,ItemStack item,ItemRendererHelper h) { return false; }

    @Override public void renderItem(ItemRenderType type,ItemStack stack,Object... data) {
        if(!handleRenderType(stack,type))return;
        boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
        EntityPlayer p=HandSpace.player(data,first);
        double[] pose=WeaponMotion.pose(p);
        double time=(p==null?0:p.ticksExisted)+FrostEffects.partial;
        boolean bow=model.kind==WeaponMotion.Kind.BOW;
        double pull=bow?WeaponMotion.pull(p):0;
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            if(first) {
                HandSpace.first(p,stack,pose,model.size,model.roll,bow?-50-14*pull:model.yaw);
                if(bow)GL11.glTranslated(0,6-3.1*pull,0);
                if(model.kind==WeaponMotion.Kind.LANCE && p!=null && p.isUsingItem()) GL11.glRotated(-37,1,0,0);
            } else {
                HandSpace.toolBasis(stack,p);
                HandSpace.third(pose,model.third,bow?23:62,bow?-39:-14);
            }
            parts(time,pull,p!=null && p.isUsingItem());
        } finally {GL11.glPopAttrib();GL11.glPopMatrix();}
    }
    void parts(double t,double pull,boolean using) {
        model.body.draw();
        if(model.kind==WeaponMotion.Kind.BOW) strings(pull,using);
        if(model.glowR<=0)return;
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
        GL11.glDepthMask(false);
        double a=(.51+.17*Math.sin(t*.14))*(using?1.42:1);
        begin();
        for(int s=-1;s<=1;s+=2) {
            double z=s*model.glowZ, y=model.glowY, r=model.glowR;
            star(0,y,z,r*(.83+.19*Math.sin(t*.15)),t*.018,model.accent,a);
            if("charred_fire_staff".equals(model.id)) {
                for(int i=0;i<7;i++) {
                    double u=(i*.417+t*.032)%1;
                    kite(Math.sin(i*3+t*.11+u)*1.37,y+u*3.1,z,TAU/4,.75*(1-u),.14,
                        model.accent,.85*Math.sin(u*Math.PI));
                }
            }
        }
        T.draw();
    }

    // The two string segments and nock meet at exactly the same point throughout the draw.
    private void strings(double pull,boolean using) {
        double nock=model.stringX+7.1*pull;
        begin();
        for(int s=-1;s<=1;s+=2) {
            double y=model.stringY*s,x=model.stringX;
            color(model.accent,.99);
            v(nock-.078,0,0);v(x-.078,y,0);v(x+.078,y,0);v(nock+.078,0,0);
            v(nock,0,-.071);v(x,y,-.071);v(x,y,.071);v(nock,0,.071);
        }
        if(using) {
            double tip=nock-18.3;
            color(0xffe6b2,1);
            v(nock,.14,.13);v(tip,.14,.13);v(tip,-.14,.13);v(nock,-.14,.13);
            color(0xba8152,1);
            v(nock,0,.21);v(tip,0,.21);v(tip,0,-.21);v(nock,0,-.21);
            kite(tip,0,0,0,1.87,.68,model.accent,1);
            kite(nock-1.4,0,.2,0,1.4,.54,model.accent,1);
            star(tip,0,.15,.33+.65*pull,0,0xfff9ea,.85);
        }
        T.draw();
    }
}
