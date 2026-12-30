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
        BONE=0xb9936e, BRASS=0xcb8639, GOLD=0xffc449, LAVA=0xff4815, ICE=0x72faff,
        BROWN=0x633b2a, WOOD=0x875236, LIGHT=0xffefc4, RIM=0x737a97, SOOT=0x2e283c;
    private final boolean cannon,thermal;
    private final FacetMesh[] scopes=new FacetMesh[4];

    public RenderRPGGun(String id) {
        cannon = id.endsWith("_cannon");
        thermal = id.equals("heat_death_cannon");
        VoxelGrid g=id.equals("afterglow")?new VoxelGrid(.32,-10,10,-15,23,-79,26)
            :new VoxelGrid(.32,-14,14,-15,28,-61,24);
        switch (id) {
            case "bone_cannon": bone(g,true); break;
            case "bone_splasher": bone(g,false); break;
            case "slag_eruptor": slag(g); break;
            case "helios_blast_gun": helios(g); break;
            case "afterglow": afterglow(g);break;
            case "dissociation": case "dusk_rifle": case "heat_death_cannon":
            case "swamp_blaster": case "corrosive_rain": deep(g,id);break;
            default: wolfsbane(g);
        }
        g.bake(mesh);
        for(int i=0;i<4;i++){
            FacetMesh f=scopes[i]=new FacetMesh();
            int lens=new int[]{0xff3030,0xffc828,0x4ceaff,0xae4af4}[i];
            double high=id.equals("bone_splasher")?5.6:4.8;
            f.box(BLACK,-.69,high-1,-4.6,1.38,1.54,3);
            f.box(i==1?BRASS:STEEL,-.88,high,-4.9,1.76,.56,3.6);
            if(i==0){
                f.box(SOOT,-1.1,high+.4,-3.48,2.2,1.89,.65);
                f.box(lens,-.76,high+.6,-3.5,1.52,1.4,.72);
            }else{
                int c=i==1?BRASS:i==2?SILVER:0x7544a0;
                double end=-4.39-i*.82;
                f.box(SOOT,-.72,high+.54,end,1.44,1.44,-end-.62);
                f.box(c,-.95,high+.33,end-.29,1.9,1.86,1.1);
                f.box(c,-.88,high+.39,-1.65,1.76,1.76,1.18);
                f.box(lens,-.61,high+.65,end-.32,1.22,1.22,-end-.1);
                f.box(c,-.43,high+1.98,-3.6,.86,.51,.86);
            }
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
                float aim=DepthHud.sight();
                if(aim>0){
                    GL11.glTranslated(-.14*aim,-.37*aim,-.28*aim);
                    if(aim>.98)return;
                }
                if (blocking) {
                    GL11.glRotatef(-60,0,1,0);
                    GL11.glRotatef(80,1,0,0);
                    GL11.glRotatef(-30,0,1,0);
                    GL11.glTranslated(.5,-.2,0);
                }
                GL11.glRotatef(-45,0,1,0);
                GL11.glTranslated((cannon?-.52:-.54)+HandSpace.rightOffset()*.89,cannon?.175:.24,cannon?-.385:-.445);
                GL11.glRotatef(cannon?6.5f:10.5f,0,1,0);
                GL11.glRotatef(cannon?4:5,1,0,0);
                if (using) {
                    GL11.glRotatef(-9,0,0,1);
                    GL11.glTranslated(0,.024*Math.sin(player.ticksExisted*.7),.09);
                }
                double[] pose=WeaponMotion.pose(player);
                if(pose!=null && !using && player.isSprinting()) {
                    GL11.glTranslated(-.04*pose[0],pose[11]*.4,0);
                    GL11.glRotated(4*pose[0],0,1,0);
                    GL11.glRotated(-11*pose[0],0,0,1);
                }
                double scale = cannon ? .114 : .096;
                GL11.glScaled(scale,scale,scale);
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
                // RenderPlayer anchors vanilla tools one pixel behind the wrist. Move into the
                // palm before cancelling arm roll, so sprinting and blocking cannot detach the grip.
                GL11.glTranslated(0,1.05/16.0,-1.72/16.0);
                net.minecraft.client.renderer.entity.Render renderer = player == null ? null :
                    net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(player);
                if (renderer instanceof net.minecraft.client.renderer.entity.RenderPlayer) {
                    net.minecraft.client.model.ModelBiped model =
                        ((net.minecraft.client.renderer.entity.RenderPlayer)renderer).modelBipedMain;
                    net.minecraft.client.model.ModelRenderer arm = model.bipedRightArm;
                    GL11.glRotated(-Math.toDegrees(arm.rotateAngleX),1,0,0);
                    GL11.glRotated(-Math.toDegrees(arm.rotateAngleY),0,1,0);
                    GL11.glRotated(-Math.toDegrees(arm.rotateAngleZ),0,0,1);
                    double yaw = Math.toDegrees(model.bipedHead.rotateAngleY);
                    double pitch = Math.toDegrees(model.bipedHead.rotateAngleX);
                    GL11.glRotated(using ? yaw : Math.max(-18,Math.min(18,yaw*.45))-5,0,1,0);
                    GL11.glRotated(using ? pitch : pitch*.38+12,1,0,0);
                }
                double size = cannon ? .055 : .058;
                GL11.glScaled(size,-size,size);
                GL11.glTranslated(0,.88,0);
            }
            mesh.draw();
            if(thermal)HeatCannonFx.barrel(stack,player==null?0:player.ticksExisted);
            int zoom=com.greyhat.dark_grey.item.SightSlot.zoom(stack);
            if(zoom>0)scopes[Integer.numberOfTrailingZeros(zoom)].draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
    // Keep the grip at the original palm pivot. Sights are drawn by the removable accessory mesh.
    private static void afterglow(VoxelGrid g){
        final int copper=0xb85428, sunset=0xff9838, ember=0xffda63, iron=0x30283e, leather=0x623235;
        grip(g,leather,BRASS,ember);
        // Thumbhole stock with cheek rest and a stepped rubber butt pad.
        g.box(iron,-3,7,3,3,13,23);
        g.box(leather,-3,10,8,3,14,21);
        g.box(copper,-3,14,10,3,14,20);
        for(int i=0;i<12;i++){
            int y=1-i/3;
            g.box(iron,-2,y,i+4,2,y+2,i+4);
            g.box(copper,-3,y+1,i+4,3,y+1,i+4);
        }
        g.box(BLACK,-4,-4,19,4,13,24);
        g.box(leather,-3,-3,15,3,9,20);
        g.box(BRASS,-3,-3,21,3,13,21);
        for(int y=-3;y<14;y+=3)g.box(SOOT,-4,y,24,4,y+1,25);
        // Receiver, four luminous round windows, trigger guard and magazine.
        g.box(iron,-4,4,-32,4,12,5);
        g.box(STEEL,-3,12,-33,3,13,4);
        g.box(BLACK,-2,14,-25,2,14,3);
        for(int z=-25;z<=3;z+=3)g.box(RIM,-3,15,z,3,15,z+1);
        g.box(BLACK,-1,-3,-12,1,-2,-3);
        g.box(BLACK,-1,-2,-12,1,5,-11);
        g.box(BRASS,-1,0,-7,1,4,-7);
        g.box(BLACK,-3,-7,-22,3,5,-13);
        g.box(copper,-3,-7,-22,3,-6,-13);
        g.box(STEEL,4,10,-6,8,11,-5);
        g.box(BRASS,7,9,-5,9,12,-3);
        for(int s:new int[]{-1,1}){
            g.box(copper,4*s,7,-32,4*s,11,4);
            g.box(ember,4*s,11,-29,4*s,11,2);
            g.box(BLACK,4*s,7,-22,4*s,9,-10);
            for(int z=-21;z<=-12;z+=3)g.box(sunset,4*s,8,z,4*s,8,z+1);
            for(int i=0;i<4;i++)g.box(BRASS,3*s,-4,-21+2*i,3*s,2,-21+2*i);
            g.box(GOLD,4*s,7,-5,4*s,9,-3);
            g.pixel(LIGHT,4*s,8,-4);
        }
        // Free-floating barrel, ribbed shroud, heat sinks and a ported muzzle brake.
        barrel(g,10,-77,-29,2,0,STEEL);
        barrel(g,10,-48,-29,4,0,iron);
        for(int z=-47;z<=-31;z+=4)barrel(g,10,z,z+1,4,0,copper);
        for(int s:new int[]{-1,1}){
            g.box(ember,s*4,10,-48,s*4,10,-29);
            g.box(BLACK,s*3,4,-49,s*3,6,-28);
            g.box(RIM,s*3,5,-51,s*3,5,-33);
        }
        barrel(g,10,-52,-49,3,0,BRASS);
        barrel(g,10,-66,-65,3,0,BLACK);
        barrel(g,10,-69,-67,3,0,sunset);
        barrel(g,10,-78,-69,4,2,iron);
        barrel(g,10,-78,-77,4,2,BRASS);
        for(int z=-75;z<=-71;z+=2){
            g.box(0,-4,9,z,4,11,z);
            g.box(ember,-1,9,z,1,11,z);
        }
        g.box(BLACK,-1,12,-66,1,15,-65);g.pixel(ember,0,16,-65);
    }

    private static void deep(VoxelGrid g,String id){
        boolean heat=id.equals("heat_death_cannon"),shortGun=id.equals("corrosive_rain");
        boolean mire=id.equals("swamp_blaster"),rifle=id.equals("dusk_rifle"),rain=id.equals("corrosive_rain");
        int metal=heat?0x76352a:rain?0x3c3257:mire?0x435222:rifle?0x533426:shortGun?0xa85116:0x452578;
        int trim=rain?SILVER:rifle?BRASS:mire?0xada532:heat?0xe75128:GOLD;
        int glow=rain?0x60ffae:mire?0xaff035:heat?0xffb629:rifle?0xff6d31:shortGun?0xfff689:0xc4ff4f;
        int end=heat?-59:rifle?-58:mire?-45:shortGun?-26:-40;
        grip(g,metal,trim,glow);
        g.box(BLACK,-4,4,shortGun?-17:-26,4,13,5);
        g.box(metal,-4,6,shortGun?-14:-23,4,14,4);
        barrel(g,10,end,-10,heat?8:mire?5:rifle?2:4,0,metal);
        barrel(g,10,end-1,end+3,heat?9:mire?6:rifle?3:5,heat?6:rifle?1:3,trim);
        barrel(g,10,end+4,end+4,heat?6:rifle?1:3,0,glow);
        if(!shortGun){
            g.box(metal,-3,5,4,3,12,17);g.box(BLACK,-4,1,17,4,13,20);
            g.box(trim,-4,3,15,4,12,16);
            g.box(BLACK,-3,-6,-24,3,5,-17);g.box(metal,-3,-4,-24,3,2,-17);
        }
        for(int s:new int[]{-1,1}){
            g.box(trim,s*4,12,shortGun?-13:-22,s*4,13,3);
            g.box(glow,s*4,8,-9,s*4,9,1);
            int n=heat?8:shortGun?3:5;
            for(int j=0;j<n;j++){
                int z=shortGun?-13-j*3:-16-4*j,r=heat?9:mire?6:5;
                g.box(j%2==0?trim:STEEL,r*s,6,z,r*s,13,z+1);
                g.box(glow,r*s,9,z,r*s,11,z+1);
            }
        }
        if(mire || heat)barrel(g,1,end+3,-19,heat?5:4,2,STEEL);
        if(rain || mire || id.equals("dissociation"))for(int j=0;j<3;j++){
            g.box(BLACK,-2,14,-19+4*j,2,16,-17+4*j);
            g.box(glow,-1,16,-19+4*j,1,17+j%2,-17+4*j);
        }
    }
    private static void grip(VoxelGrid g,int inset,int trim,int glow) {
        for(int y=-13;y<=7;y++) {
            int z=y<-9?2:y<-4?1:0;
            g.box(BLACK,-3,y,z-4,3,y,z+4);
            for(int s=-1;s<=1;s+=2) {
                g.box(y%3==0?FacetMesh.shade(inset,.64):inset,s*3,y,z-3,s*3,y,z+3);
                if(y>=-10 && y<=0) {
                    g.pixel(BLACK,s*3,y,z-2);
                    g.pixel(y==-10 || y==0?trim:glow,s*3,y,z-1);
                }
            }
        }
        g.box(trim,-3,-13,-2,3,-12,7);
        g.box(BLACK,-2,-14,-1,2,-14,6);
        g.box(STEEL,-1,-3,-13,1,-3,-4);
        g.box(STEEL,-1,-2,-15,1,5,-14);
        g.box(SILVER,-1,-2,-14,1,-2,-13);
        g.box(trim,0,0,-9,0,4,-8);
        g.pixel(trim,0,-1,-10);
    }

    // Pixel octagons, ordered from the rear towards the muzzle. Carving the
    // centre out of each successive layer keeps the opening recessed.
    private static void barrel(VoxelGrid g,int y,int a,int b,int r,int bore,int color) {
        for(int j=-r;j<=r;j++) {
            int w=Math.min(r,r+(r*2/5)-Math.abs(j));
            int c=j>=r-1?FacetMesh.shade(color,1.14):j<-r/2?FacetMesh.shade(color,.69):color;
            g.box(c,-w,y+j,a,w,y+j,b);
            if(bore>0 && Math.abs(j)<=bore) {
                int hole=Math.min(bore,bore+bore*2/5-Math.abs(j));
                g.box(0,-hole,y+j,a,hole,y+j,b);
            }
        }
    }

    private static void bone(VoxelGrid g,boolean heavy) {
        grip(g,WOOD,BRASS,IVORY);
        int end=heavy?17:23;
        g.box(BROWN,-6,3,-24,6,15,11);
        g.box(BONE,-5,5,11,5,14,end-4);
        g.box(WOOD,-4,7,11,4,12,end-5);
        g.box(BRASS,-6,4,end-6,6,15,end-5);
        g.box(IVORY,-6,3,end-4,6,16,end-2);
        g.box(BONE,-5,4,end-1,5,15,end-1);
        if(heavy) {
            g.box(SOOT,-4,5,end-1,4,14,end-1);
            g.box(IVORY,-3,9,end,3,13,end);
            g.box(IVORY,-2,7,end,2,9,end);
            for(int s=-1;s<=1;s+=2) {
                g.box(0x541d23,s,10,end,2*s,11,end);
                g.pixel(LAVA,s,10,end);
                g.pixel(LIGHT,2*s,11,end);
                g.pixel(BROWN,s,7,end);
            }
            g.pixel(SOOT,0,9,end);
        } else {
            g.box(LIGHT,-4,6,end,4,14,end);
            for(int i=0;i<3;i++) g.box(BONE,-3,7+i*3,end,3,7+i*3,end);
            g.box(BONE,-1,18,-27,1,18,1);
            for(int i=-26;i<=-3;i+=6) {
                g.box(IVORY,-2,18,i,2,19,i+2);
                g.box(LIGHT,-1,19,i,1,19,i+1);
            }
        }
        if(heavy) {
            barrel(g,12,-53,5,10,0,BROWN);
            barrel(g,12,-39,-5,11,0,WOOD);
            barrel(g,12,-50,-12,9,0,BLACK);
            barrel(g,12,-52,-26,10,7,0x533333);
            barrel(g,12,-55,-51,11,7,BONE);
            barrel(g,12,-56,-53,12,7,IVORY);
            barrel(g,12,-57,-57,11,8,LIGHT);
            barrel(g,12,-57,-50,8,7,SOOT);
            barrel(g,12,-49,-48,11,7,BLACK);
            barrel(g,12,-41,-38,12,7,BRASS);
            barrel(g,12,-40,-40,12,7,GOLD);
            barrel(g,12,-14,-10,12,0,IVORY);
            barrel(g,12,-9,-8,11,0,BONE);
            barrel(g,12,-25,-25,7,0,0x311c26);
            barrel(g,12,-26,-26,4,0,0xb52b1d);
            barrel(g,12,-27,-27,2,0,0xff9941);
            for(int z=-36;z<=-22;z+=5) {
                g.box(BONE,-2,21,z,2,23,z+2);
                g.box(IVORY,-1,23,z,1,24,z+1);
            }
            for(int s=-1;s<=1;s+=2) {
                g.box(BROWN,10*s,17,-36,10*s,18,-16);
                g.box(GOLD,10*s,17,-34,10*s,17,-17);
                for(int z=-32;z<=-22;z+=5) g.pixel(LIGHT,10*s,18,z);
            }
            g.box(BLACK,-2,23,-18,2,25,-14);
            g.box(0xff5241,-1,24,-14,1,25,-14);
            for(int s=-1;s<=1;s+=2) {
                g.box(IVORY,10*s,10,-52,11*s,14,-42);
                g.box(BRASS,12*s,11,-47,12*s,13,-45);
                g.pixel(LIGHT,12*s,12,-46);
            }
        } else {
            barrel(g,10,-29,4,8,0,WOOD);
            for(int y=4;y<=16;y+=6) {
                barrel(g,y,-45,-29,3,0,BLACK);
                barrel(g,y,-49,-34,3,1,BONE);
                barrel(g,y,-52,-49,3,1,IVORY);
                barrel(g,y,-53,-53,3,2,LIGHT);
                barrel(g,y,-53,-49,2,1,SOOT);
            }
            for(int z:new int[]{-42,-32}) {
                g.box(z==-42?IVORY:BRASS,-5,2,z,5,18,z+2);
                g.box(z==-42?BONE:GOLD,-4,1,z+1,4,19,z+1);
                for(int s=-1;s<=1;s+=2) for(int y=4;y<=16;y+=6)
                    g.pixel(BROWN,5*s,y,z+1);
            }
        }
        // Paired ivory ribs, graduated fangs, and an inset eye above the hand.
        for(int s=-1;s<=1;s+=2) {
            int x=heavy?11:8;
            for(int i=0;i<4;i++) {
                int z=(heavy?-36:-28)+i*(heavy?8:7);
                g.box(BONE,(x-2)*s,6,z,x*s,16,z+3);
                g.box(IVORY,x*s,7,z,(x+1)*s,15,z+2);
                g.box(LIGHT,x*s,13,z+1,(x+1)*s,16,z+1);
                g.box(IVORY,(x-2)*s,4,z+1,x*s,6,z+3);
                g.box(LIGHT,(x-2)*s,1+i%2,z+2,(x-1)*s,4,z+3);
            }
            g.box(BROWN,5*s,5,1,7*s,14,10);
            g.box(IVORY,7*s,7,2,8*s,13,8);
            g.box(BLACK,8*s,9,3,8*s,11,6);
            g.box(heavy?LAVA:GOLD,8*s,10,4,8*s,10,5);
            g.pixel(LIGHT,8*s,11,4);
            g.box(BONE,7*s,6,4,7*s,6,7);
            g.box(IVORY,7*s,4,5,7*s,5,5);
        }
    }

    private static void wolfsbane(VoxelGrid g) {
        grip(g,0x614137,BRASS,ICE);
        g.box(SOOT,-4,3,-28,4,14,6);
        barrel(g,9,-58,-23,3,0,STEEL);
        barrel(g,9,-60,-56,4,2,SILVER);
        barrel(g,9,-57,-57,4,2,BLACK);
        barrel(g,9,-60,-56,3,2,BLACK);
        barrel(g,9,-54,-53,4,0,SOOT);
        barrel(g,9,-31,-28,5,0,BRASS);
        barrel(g,9,-21,-6,6,0,0x464360);
        g.box(BLACK,-2,13,-43,2,15,3);
        g.box(STEEL,-2,12,-53,2,15,-50);
        g.box(SILVER,-1,15,-52,1,17,-51);
        g.pixel(ICE,0,17,-50);
        for(int z=-42;z<=-24;z+=4) g.box(RIM,-2,15,z,2,15,z+1);
        for(int s=-1;s<=1;s+=2) {
            g.box(SILVER,3*s,10,-52,3*s,10,-32);
            g.box(0x2793ae,3*s,9,-42,3*s,9,-32);
            g.box(BLACK,6*s,7,-20,6*s,11,-7);
            for(int z=-19;z<=-9;z+=5) {
                g.box(RIM,6*s,7,z,7*s,11,z+1);
                g.box(ICE,7*s,8,z,7*s,10,z);
            }
            for(int k=0;k<4;k++) {
                g.box(SILVER,4*s,10-k,-4+k,4*s,11-k,-3+k);
                g.pixel(ICE,4*s,8+k,k+1);
            }
        }
        g.box(STEEL,-4,4,6,4,13,7);
        g.box(BLACK,-3,5,8,3,12,8);
        g.box(0x40baca,-2,9,8,2,9,8);
        g.box(BRASS,-2,15,-12,2,17,2);
        barrel(g,20,-16,5,3,0,SOOT);
        barrel(g,20,-17,-15,4,2,BRASS);
        barrel(g,20,-17,-15,2,0,0x1e7796);
        g.box(ICE,-1,21,-17,1,21,-17);
        barrel(g,20,-4,-3,3,0,SILVER);
        barrel(g,20,4,6,4,0,STEEL);
        barrel(g,20,6,6,3,0,BLACK);
        barrel(g,20,6,6,2,0,0x1e7796);
        g.box(ICE,-1,21,6,1,21,6);
        g.pixel(0xffffff,-1,20,6);
    }

    private static void slag(VoxelGrid g) {
        grip(g,STEEL,0xe23c17,0xffaf29);
        g.box(BLACK,-7,2,-42,7,18,8);
        g.box(0x743321,-5,4,8,5,15,18);
        g.box(STEEL,-6,2,16,6,17,20);
        g.box(BLACK,-5,4,20,5,15,20);
        for(int y=5;y<=14;y+=4) {
            g.box(0xb22e16,-4,y,20,4,y+1,20);
            g.box(LAVA,-3,y+1,20,3,y+1,20);
            g.pixel(GOLD,-1,y+1,20);
        }
        barrel(g,10,-58,-40,8,5,SOOT);
        barrel(g,10,-59,-56,9,5,STEEL);
        barrel(g,10,-59,-59,8,6,RIM);
        barrel(g,10,-53,-52,8,5,LAVA);
        barrel(g,10,-46,-44,8,5,STEEL);
        barrel(g,10,-43,-43,6,0,LAVA);
        barrel(g,10,-44,-44,3,0,GOLD);
        barrel(g,10,-45,-45,1,0,LIGHT);
        for(int s=-1;s<=1;s+=2) {
            g.box(0x782420,7*s,4,-41,7*s,16,1);
            g.box(RIM,7*s,17,-41,7*s,18,5);
            g.box(0x9c381d,5*s,5,9,6*s,14,15);
            g.box(LAVA,6*s,8,10,6*s,10,14);
            for(int i=0;i<5;i++) {
                int z=-40+8*i;
                for(int j=0;j<11;j++) {
                    int p=z+j/4;
                    g.box(j<2 || j>8?0xbd3417:LAVA,8*s,5+j,p,8*s,5+j,p+3);
                    if(j>=3 && j<=7) g.box(j==5?LIGHT:GOLD,8*s,5+j,p+1,8*s,5+j,p+2);
                    g.box(STEEL,8*s,5+j,p+4,9*s,5+j,p+5);
                }
                g.box(RIM,7*s,16,z+5,8*s,17,z+7);
                g.box(SOOT,7*s,3,z+4,8*s,4,z+5);
                g.pixel(SILVER,8*s,16,z+6);
            }
        }
        g.box(STEEL,-5,18,-42,5,19,7);
        for(int z=-37;z<=-5;z+=8) {
            g.box(BLACK,-4,20,z,4,21,z+2);
            g.box(LAVA,-3,19,z+3,3,19,z+4);
            g.box(GOLD,-2,19,z+3,2,19,z+3);
        }
    }

    private static void helios(VoxelGrid g) {
        grip(g,BROWN,GOLD,LIGHT);
        barrel(g,11,-56,6,9,0,BRASS);
        barrel(g,11,-58,-53,11,6,GOLD);
        barrel(g,11,-58,-58,10,7,LIGHT);
        barrel(g,11,-52,-48,10,6,0xde5b20);
        barrel(g,11,-56,-46,6,0,BROWN);
        barrel(g,11,-57,-49,5,0,0);
        barrel(g,11,-48,-48,5,0,GOLD);
        barrel(g,11,-49,-49,3,0,0xfff9cd);
        barrel(g,11,-24,-12,11,0,BROWN);
        barrel(g,11,-21,-19,12,0,LIGHT);
        barrel(g,11,-18,-16,12,0,GOLD);
        barrel(g,11,-4,6,10,0,GOLD);
        barrel(g,11,7,10,8,0,BROWN);
        barrel(g,11,10,11,7,0,BRASS);
        barrel(g,11,11,12,6,0,0x813524);
        for(int s=-1;s<=1;s+=2) {
            g.box(GOLD,9*s,10,-47,10*s,12,-25);
            g.box(LIGHT,10*s,11,-45,10*s,11,-28);
            g.box(GOLD,-1,11+9*s,-47,1,11+10*s,-25);
            for(int t=-1;t<=1;t+=2) {
                g.box(GOLD,6*s,11+6*t,-47,7*s,11+7*t,-25);
                g.box(LIGHT,6*s,11+6*t,-35,8*s,11+8*t,-33);
            }
        }
        // Small suns on the side panels and a larger eight-ray seal at the rear.
        for(int i=-6;i<=6;i++) for(int j=-6;j<=6;j++) {
            int d=Math.abs(i)+Math.abs(j);
            boolean ray=i==0 || j==0 || Math.abs(i)==Math.abs(j) && d<=8;
            if(!ray && d>5) continue;
            int c=d<=1?0xfffbe3:d<=2?LIGHT:d<=3?GOLD:ray?0xffd56f:0xb44920;
            g.pixel(c,i,11+j,12);
            for(int s=-1;s<=1;s+=2) {
                g.pixel(d<=4?BROWN:BRASS,10*s,11+j,i+1);
                g.pixel(c,11*s,11+j,i+1);
            }
        }
    }
}
