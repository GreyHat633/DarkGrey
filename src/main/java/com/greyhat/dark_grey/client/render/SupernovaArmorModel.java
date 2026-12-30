package com.greyhat.dark_grey.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import org.lwjgl.opengl.GL11;
import cpw.mods.fml.common.registry.GameRegistry;

/** Plate pieces share their meshes with the inventory. Each segment follows one biped joint. */
public final class SupernovaArmorModel extends ModelBiped implements IItemRenderer {
    private static final int ABYSS=0x101128, INK=0x202044, BLUE=0x38366b, EDGE=0x6662a6,
        IRIS=0x9866f5, GOLD=0xe6a756, LIGHT=0xffdf99, ICE=0x5ce6ff, STAR=0xe8fbff;
    private static final String[] NAMES = {"helmet","chestplate","leggings","boots"};
    private static final SupernovaArmorModel[] PIECES = new SupernovaArmorModel[4];
    private static final SupernovaArmorModel[] BONES = new SupernovaArmorModel[4];

    public static SupernovaArmorModel boneSlot(int slot) {
        if (BONES[slot] == null) BONES[slot] = new SupernovaArmorModel(slot, true);
        return BONES[slot];
    }

    public static SupernovaArmorModel forSlot(int slot) {
        if (PIECES[slot] == null) PIECES[slot]=new SupernovaArmorModel(slot, false);
        return PIECES[slot];
    }

    private static final SupernovaArmorModel[][] GUNS=new SupernovaArmorModel[5][4];
    public static SupernovaArmorModel gunner(int slot,int suit){
        if(GUNS[suit-1][slot]==null)GUNS[suit-1][slot]=new SupernovaArmorModel(slot,suit);
        return GUNS[suit-1][slot];
    }
    private SupernovaArmorModel(int slot,int suit){
        super(0);this.slot=slot;
        TacticalArmor.build(slot,suit,center,left,right);
    }
    private static EntityPlayer tracked;
    private static int rendered;
    // 一些玩家渲染替换会略过 Forge 的自定义盔甲通道，只补画本帧缺少的部件。
    public static final class ArmorPass {
        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void before(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
            tracked=event.entityPlayer;
            rendered=0;
        }

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void parts(net.minecraftforge.client.event.RenderPlayerEvent.Specials.Pre event) {
            EntityPlayer p=event.entityPlayer;
            if (p!=tracked || p.isInvisible()) return;
            ModelBiped pose=event.renderer.modelBipedMain;
            if (pose==null) return;
            for(int i=0;i<4;i++) {
                if((rendered & (1<<i))!=0) continue;
                ItemStack item=p.inventory.armorInventory[3-i];
                if(item==null || !(item.getItem() instanceof com.greyhat.dark_grey.api.IRPGItemContainer)) continue;
                String id=((com.greyhat.dark_grey.api.IRPGItemContainer)item.getItem()).getRpgItemId();
                boolean bone = ("shattered_skeleton_"+NAMES[i]).equals(id);
                int suit=com.greyhat.dark_grey.combat.GunGear.type(id);
                if (suit==0 && !bone && !("supernova_"+NAMES[i]).equals(id)) continue;
                SupernovaArmorModel piece=suit>0?gunner(i,suit):bone ? boneSlot(i) : forSlot(i);
                FacetMesh.push();
                try {
                    if(i<3) part(i==0?pose.bipedHead:pose.bipedBody,piece.center,.0625f);
                    if(i>0) {
                        part(i==1?pose.bipedLeftArm:pose.bipedLeftLeg,piece.left,.0625f);
                        part(i==1?pose.bipedRightArm:pose.bipedRightLeg,piece.right,.0625f);
                    }
                    rendered|=1<<i;
                } finally { GL11.glPopAttrib(); }
            }
        }

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void end(net.minecraftforge.client.event.RenderPlayerEvent.Post event) {
            tracked=null;
        }
    }

    public static void registerIcons() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ArmorPass());
        for (int i=0;i<NAMES.length;i++) {
            Item item = GameRegistry.findItem("dark_grey","supernova_"+NAMES[i]);
            if (item!=null) MinecraftForgeClient.registerItemRenderer(item,forSlot(i));
            for(int t=1;t<=5;t++){
                Item a=GameRegistry.findItem("dark_grey",com.greyhat.dark_grey.combat.GunGear.SETS[t-1]+NAMES[i]);
                if(a!=null)MinecraftForgeClient.registerItemRenderer(a,gunner(i,t));
            }
            Item bone = GameRegistry.findItem("dark_grey","shattered_skeleton_"+NAMES[i]);
            if (bone != null) MinecraftForgeClient.registerItemRenderer(bone,boneSlot(i));
        }
    }

    private final int slot;
    private final FacetMesh center = new FacetMesh(), left = new FacetMesh(), right = new FacetMesh();

    private SupernovaArmorModel(int slot, boolean bone) {
        super(0);
        this.slot=slot;
        if (bone) {
            ShatteredPlates.build(slot, center, left, right);
            return;
        }
        if (slot == 0) helm();
        if (slot == 1) breastplate();
        for(int sign : new int[]{-1,1}) {
            FacetMesh piece = sign>0 ? left : right;
            if(slot==1) arm(piece,sign);
            if(slot==2) thigh(piece,sign);
            if(slot==3) boots(piece,sign);
        }
        if (slot==2) {
            center.box(ABYSS,-4.38,9.48,-2.46,8.76,3.0,4.92);
            center.box(GOLD,-4.53,10.47,-2.58,9.06,.42,5.16);
            center.box(BLUE,-1.45,10.09,-2.84,2.9,1.68,5.68);
            center.box(ICE,-.47,10.32,-3,.94,1.16,.28);
        }
    }

    private void helm() {
        center.box(INK,-4.57,-8.74,-4.57,9.14,8.94,9.14);
        center.box(BLUE,-4.72,-8.31,-4.68,9.44,2.57,9.36);
        center.box(GOLD,-4.76,-6.02,-4.78,9.52,.46,9.56);
        center.box(ABYSS,-4.32,-5.52,-4.81,8.64,3.09,.55);
        center.box(EDGE,-2.05,-8.61,-4.86,4.1,.66,9.72);
        center.box(BLUE,-1.25,-8.9,-4.92,2.5,1.17,9.84);
        center.box(GOLD,-.51,-8.97,-5.04,1.02,2.8,.6);
        center.box(ICE,-.22,-8.57,-5.13,.44,1.26,.56);
        center.box(EDGE,-2.46,-1.45,-4.8,4.92,.72,.63);
        center.box(IRIS,-.66,-6.66,-5.08,1.32,3.68,.32);
        center.box(STAR,-.31,-6.06,-5.18,.62,2.08,.41);
        center.box(LIGHT,-1.45,-5.72,-5.19,2.9,.48,.26);
        for(int s:new int[]{-1,1}) {
            center.box(ICE,s*2.46-1.31,-4.46,-4.99,2.62,.55,.21);
            center.box(STAR,s*1.72-.44,-4.43,-5.03,.88,.38,.08);
            center.box(BLUE,s*3.54-1.02,-3.08,-4.92,2.04,3.43,1.17);
            center.box(GOLD,s*3.65-.24,-3.28,-5.02,.48,2.19,.47);
            center.box(GOLD,s*2.44-.42,-2.79,-4.99,.84,.46,.3);
            center.box(EDGE,s*4.69-.64,-5.42,-2.35,1.28,4.12,4.6);
            center.box(IRIS,s*5.21-.31,-4.42,-1.34,.62,2.17,2.59);
            for(int k=0;k<3;k++) {
                double x=s*(4.45+k*.64);
                center.box(k==2?LIGHT:GOLD,x-.49,-6.8-1.16*k,-2.8+.71*k,.98,2.31,1.74);
                center.box(k==2?ICE:BLUE,x-.52,-7.72-1.16*k,-2.5+.71*k,1.04,1.12,1.19);
            }
        }
    }

    private void breastplate() {
        center.box(INK,-4.48,-.3,-2.48,8.96,10.53,4.96);
        center.box(ABYSS,-4.64,-.47,-2.65,9.28,1.1,5.3);
        center.box(GOLD,-3.45,.02,-2.74,6.9,.42,5.48);
        for(int k=0;k<3;k++) {
            double w=4.52-.12*k;
            center.box(k==2?BLUE:INK,-w,5.04+1.62*k,-2.86,w*2,1.58,5.72);
            center.box(k==2?GOLD:EDGE,-w,6.26+1.62*k,-2.92,w*2,.36,5.84);
        }
        for(int s:new int[]{-1,1}) {
            for(int k=0;k<3;k++) {
                double x=s*(3.9-1.18*k)-.81;
                center.box(BLUE,x,.64+.68*k,-3.04,1.62,3.36,6.08);
                center.box(k==0?LIGHT:GOLD,x,3.48+.68*k,-3.20,1.62,.52,6.4);
                center.box(EDGE,x,1.12+.68*k,-3.14,1.62,.46,.27);
            }
            center.box(GOLD,s*1.08-.3,5.41,-3.27,.6,1.17,.44);
            center.box(LIGHT,s*1.77-.31,2.33,-3.22,.62,.62,.52);
            center.box(IRIS,s*3.32-.46,6.86,-2.99,.92,.53,.28);
        }
        for (int s:new int[]{-1,1}) {
            double z=s*3.29;
            center.box(ABYSS,-1.46,2.17,z-.26,2.92,4.17,.52);
            center.box(IRIS,-2.16,3.48,z-.35,4.32,1.32,.7);
            center.box(ICE,-.5,1.31,z-.41,1,5.93,.82);
            center.box(ICE,-1.56,3.72,z-.43,3.12,.79,.86);
            center.box(STAR,-.65,3.38,z-.5,1.3,1.46,1);
        }
    }

    private static void arm(FacetMesh m,int s) {
        double x=s;
        m.box(INK,x-2.4,-2.24,-2.44,4.8,9.72,4.88);
        m.box(BLUE,x-2.84,-2.87,-3.02,5.68,3.68,6.04);
        m.box(EDGE,x-2.59,-3.28,-2.66,5.18,.61,5.32);
        m.box(GOLD,x-2.96,.65,-3.08,5.92,.5,6.16);
        m.box(INK,x-2.66,1.16,-2.79,5.32,1.36,5.58);
        m.box(IRIS,x-2.75,1.48,-2.84,5.5,.52,5.68);
        m.box(INK,x+s*.93-1.56,-2.44,-3.16,3.12,2.79,.41);
        m.box(GOLD,x+s*.93-1.23,-1.38,-3.24,2.46,.53,.52);
        m.box(LIGHT,x+s*.93-.31,-2.23,-3.29,.62,2.27,.49);
        m.box(STAR,x+s*.93-.36,-1.51,-3.37,.72,.75,.52);
        m.box(EDGE,x+s*1.46-.38,5.11,-2.64,.76,2.61,.47);
        m.box(GOLD,s*3.86-.28,-2.32,-1.12,.56,2.76,2.24);
        m.box(ICE,s*4.08-.28,-1.64,-.64,.56,1.4,1.28);
        m.box(BLUE,x-2.55,4.83,-2.55,5.1,3.74,5.1);
        m.box(GOLD,x-2.62,7.76,-2.62,5.24,.54,5.24);
        m.box(ICE,x-.42,5.46,-2.65,.84,1.64,.23);
    }

    private static void thigh(FacetMesh m,int s) {
        m.box(INK,-2.22,-.1,-2.25,4.44,11.7,4.5);
        m.box(BLUE,-2.3,.19,-2.37,4.6,3.72,4.74);
        m.box(EDGE,-2.32,3.57,-2.43,4.64,.52,4.86);
        m.box(GOLD,s*2.18-.31,.16,-1.28,.62,4.5,2.56);
        m.box(IRIS,s*2.4-.23,1.21,-.62,.46,2.66,1.24);
        m.box(BLUE,-1.95,4.21,-2.75,3.9,2.31,1.18);
        m.box(ABYSS,-s*1.71-.27,.18,-2.81,.54,6.42,.65);
        m.box(INK,s*.22-1.28,.33,-2.47,2.56,2.91,.74);
        m.box(EDGE,s*.25-.96,2.67,-2.59,1.92,.46,.31);
        m.box(GOLD,s*1.39-.21,3.67,-2.74,.42,1.31,.56);
        m.box(ICE,-.37,4.6,-2.89,.74,1.35,.47);
    }

    private static void boots(FacetMesh m,int s) {
        m.box(INK,-2.39,6.59,-2.48,4.78,5.43,4.96);
        m.box(GOLD,-2.49,6.62,-2.55,4.98,.54,5.10);
        m.box(BLUE,-2.42,9.49,-3.33,4.84,2.29,5.92);
        m.box(ABYSS,-2.46,11.45,-3.39,4.92,1.02,6.1);
        m.box(EDGE,-2.39,10.8,-3.42,4.78,.49,.48);
        m.box(IRIS,s*2.4-.31,7.63,-1.08,.62,3.5,2.16);
        m.box(ABYSS,-s*1.71-.31,6.57,-2.77,.62,3.1,.5);
        m.box(ABYSS,-s*1.71-.31,9.48,-3.45,.62,2.4,.62);
        m.box(GOLD,s*1.48-.25,9.68,-3.51,.5,1.07,.56);
        m.box(ICE,-.44,7.47,-2.64,.88,1.94,.31);
    }

    private static void part(ModelRenderer joint, FacetMesh mesh,float scale) {
        GL11.glPushMatrix();
        try {
            joint.postRender(scale);
            GL11.glScalef(scale,scale,scale);
            mesh.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    public void render(Entity e,float stride,float amount,float age,float yaw,float pitch,float scale) {
        if (e==tracked) rendered |= 1<<slot;
        isSneak=e.isSneaking();
        heldItemLeft=0;
        heldItemRight=e instanceof EntityLivingBase && ((EntityLivingBase)e).getHeldItem()!=null ? 1 : 0;
        aimedBow=false;
        if (e instanceof EntityPlayer) {
            ItemStack use=((EntityPlayer)e).getItemInUse();
            if (use!=null) {
                aimedBow=use.getItemUseAction()==EnumAction.bow;
                if (use.getItemUseAction()==EnumAction.block) heldItemRight=3;
            }
        }
        setRotationAngles(stride,amount,age,yaw,pitch,scale,e);
        FrostPose.apply(this,e);
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            if (isChild) {
                float size=slot==0?.75F:.5F;
                GL11.glScalef(size,size,size);
                GL11.glTranslatef(0,(slot==0?16:24)*scale,0);
            }
            if(slot<3) part(slot==0?bipedHead:bipedBody,center,scale);
            if(slot>0) {
                part(slot==1?bipedLeftArm:bipedLeftLeg,left,scale);
                part(slot==1?bipedRightArm:bipedRightLeg,right,scale);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) { return type==ItemRenderType.INVENTORY || type==ItemRenderType.ENTITY
            || type==ItemRenderType.EQUIPPED || type==ItemRenderType.EQUIPPED_FIRST_PERSON; }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type,ItemStack stack,ItemRendererHelper helper) {
        return type==ItemRenderType.ENTITY && (helper==ItemRendererHelper.ENTITY_BOBBING || helper==ItemRendererHelper.ENTITY_ROTATION);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        GL11.glPushMatrix();
        FacetMesh.push();
        try {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            if (type==ItemRenderType.ENTITY) {
                GL11.glTranslated(0,.28,0);
                GL11.glScaled(.034,-.034,-.034);
            } else if (type!=ItemRenderType.INVENTORY) {
                GL11.glTranslatef(.47f,.50f,0);
                GL11.glScaled(.053,-.053,-.053);
            } else GL11.glTranslatef(8,8,0);
            double k = slot==0?.94:slot==1?.75:slot==2?.95:1.22;
            GL11.glScaled(k,k,-k);
            GL11.glRotatef(-11,1,0,0);
            GL11.glRotatef(-22,0,1,0);
            GL11.glTranslated(0,slot==0?4.6:slot==1?-4.8:slot==2?-5:-9.48,0);
            if(slot==2) GL11.glTranslated(0,-12,0);
            if(slot<3) center.draw();
            if(slot>0) {
                if(slot==2) GL11.glTranslated(0,12,0);
                double offset=slot==1?4.88:2.6;
                GL11.glTranslated(offset,slot==1?2:0,0);
                left.draw();
                GL11.glTranslated(-2*offset,0,0);
                right.draw();
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
