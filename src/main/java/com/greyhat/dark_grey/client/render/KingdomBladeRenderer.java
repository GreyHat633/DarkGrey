package com.greyhat.dark_grey.client.render;

import java.nio.FloatBuffer;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.common.Config;
import com.greyhat.dark_grey.component.ComponentAshKingdom;

/** 只渲染手持模型。星云光带沿实体剑脊流动，背包图标沿用原贴图。 */
public final class KingdomBladeRenderer extends RPGItemRenderer {
    private static final ResourceLocation MIST = new ResourceLocation("dark_grey", "textures/effects/kingdom_nebula.png");
    private static int wielder, nextClick;
    private static int side;
    private final FacetMesh forged=forge();

    public KingdomBladeRenderer(String texture) { super(texture); }

    public static boolean press(EntityPlayer p, IRPGItemContainer item, boolean charged) {
        if (KingdomHud.INSTANCE.locked(p)) return false;
        if (wielder == p.getEntityId() && p.ticksExisted < nextClick && nextClick - p.ticksExisted <= 40) return false;
        for (Object part : item.getAllComponents()) {
            if (!(part instanceof ComponentAshKingdom)) continue;
            wielder = p.getEntityId();
            nextClick = p.ticksExisted + ((ComponentAshKingdom) part).swingTicks;

            side = side == 1 ? -1 : 1;
            WeaponMotion.attack(p,charged ? com.greyhat.dark_grey.network.WeaponBurstMessage.COLLAPSE :
                side==1 ? com.greyhat.dark_grey.network.WeaponBurstMessage.LEFT :
                    com.greyhat.dark_grey.network.WeaponBurstMessage.RIGHT,charged?10:((ComponentAshKingdom)part).swingTicks);
            break;
        }
        return true;
    }


    // Grid in model units. Thin silver edge, raised spine and deep crystal settings.
    private static final class Steel {
        static final double P=.32;
        static final int W=39,H=98,MID=19,BASE=20;
        final int[][] tint=new int[W][H], height=new int[W][H];

        void cell(int x,int y,int color,int h) {
            tint[MID+x][BASE+y]=color;
            height[MID+x][BASE+y]=h;
        }

        // Mirror the inlay around the blade. Dots leave the previous layer exposed.
        void band(int y,String strip) {
            for(int a=0;a<strip.length();a++) {
                int c,d;
                switch(strip.charAt(a)) {
                    case '#':c=0x161329;d=5;break;
                    case 'b':c=0x302744;d=6;break;
                    case 'm':c=0x555175;d=6;break;
                    case 's':c=0xb5c3eb;d=5;break;
                    case 'w':c=0xf2f7ff;d=4;break;
                    case 'a':c=0x815135;d=7;break;
                    case 'g':c=0xd09354;d=8;break;
                    case 'G':c=0xffde94;d=8;break;
                    case 'v':c=0x5939a0;d=8;break;
                    case 'p':c=0xae72fb;d=9;break;
                    case 'B':c=0x405bd9;d=10;break;
                    case 'c':c=0x6adfff;d=11;break;
                    case '*':c=0xf3fcff;d=12;break;
                    default:continue;
                }
                cell(-a,y,c,d);
                if(a>0)cell(a,y,FacetMesh.shade(c,.81),d);
            }
        }

        void blade() {
            for(int y=12;y<=76;y++) {
                int w=y>=75?0:y>=72?1:y>=68?2:y>=63?3:y>=22?4:5;
                for(int x=-w;x<=w;x++) {
                    int a=Math.abs(x),e=w-a;
                    boolean flash=y==67 || y>=53&&y<=55 || y==36 || y==35 || y==23;
                    int c,h;
                    if(e==0) { c=flash?0xffffff:0xcddcfb;h=1; }
                    else if(e==1) { c=flash?0x99b5f5:0x7584b6;h=3; }
                    else if(a>=2) { c=(y+a)%11<3?0x47407d:0x302c56;h=5; }
                    else if(a==1) { c=0x13122e;h=6; }
                    else { c=y%9<3?0xab70ff:0x6941be;h=5; }
                    cell(x,y,x>0?FacetMesh.shade(c,.71):c,h);
                }
            }
            for(int y:new int[]{24,32,49,58}) {
                band(y-1,"v");band(y,"ps");band(y+1,"B");
            }
            // Four-point star in a stepped setting.
            band(35,"s");band(36,"mg");band(37,"vb");band(38,"Bp#");
            band(39,"cBvm");band(40,"*ccsw");band(41,"cBvm");
            band(42,"Bp#");band(43,"vb");band(44,"mg");band(45,"s");
            for(int y:new int[]{28,53,62}) {
                for(int s=-1;s<=1;s+=2) {
                    cell(3*s,y-1,0xa2afeb,3);
                    cell(2*s,y,0x7071c0,5);
                    cell(s,y+1,0x6855a4,6);
                }
            }
        }

        void fittings() {
            for(int y=-12;y<=5;y++) for(int x=-1;x<=1;x++) {
                int f=(y+14+Math.abs(x))%4;
                cell(x,y,f==0?0x786899:f==1?0x453368:f==2?0x302559:0x1a172f,f==0?6:5);
            }
            band(-19,"G");band(-18,"pg");band(-17,"cva");band(-16,"*pGg");
            band(-15,"cva");band(-14,"gG");band(-13,"bb#");band(-12,"GGa");
            band(-11,"aa");band(3,"gg");band(4,"GGa");
            // Twin swept wings, with gaps between the spurs.
            band(22,".....w");
            band(21,"....sm..........w");
            band(20,"....sb.........sm");
            band(19,"...sm#........sm#");
            band(18,"..#gb#....G..sm#");
            band(17,"..ag#....ga.sm##");
            band(16,".aGb....gamsmb#..G");
            band(15,"gGb....Gammbb#..Ga");
            band(14,"Gg#..#gGbb###..ga#");
            band(13,"BgGbmgab#bbs##ga#");
            band(12,"cBgaGgbb#mpvmga#");
            band(11,"*cBggbmvvp*pvg#");
            band(10,"cBgabvmmbmpvma#");
            band(9,"Bga#bb##mbbs###");
            band(8,"vg#mb#..#mbb#aagG");
            band(7,"Gamm#....#mmbbb##");
            band(6,"gbb#......##msmsw");
            band(5,"bga.........###");
        }

        FacetMesh bake() {
            FacetMesh out=new FacetMesh();
            for(int i=1;i<W-1;i++) for(int j=1;j<H-1;j++) {
                int d=height[i][j],c=tint[i][j];
                if(d==0)continue;
                double x=(i-MID-.5)*P,y=(j-BASE-.5)*P,z=d*.10;
                // Combine vertical runs. Draw only the exposed portion of each ledge.
                if(d!=height[i][j-1] || c!=tint[i][j-1]) {
                    int end=j+1;
                    while(height[i][end]==d && tint[i][end]==c)end++;
                    double top=y+(end-j)*P;
                    for(int s=-1;s<=1;s+=2)
                        out.face(c,x,y,s*z,x+P,y,s*z,x+P,top,s*z,x,top,s*z);
                }
                for(int side=-1;side<=1;side+=2) {
                    int across=height[i+side][j],above=height[i][j+side];
                    for(int s=-1;s<=1;s+=2) {
                        if(across<d && (across>0 || s>0) && (height[i][j-1]!=d || tint[i][j-1]!=c ||
                            height[i+side][j-1]!=across)) {
                            int end=j+1;
                            while(height[i][end]==d && tint[i][end]==c && height[i+side][end]==across)end++;
                            double X=side>0?x+P:x,Z=across==0?-z:s*across*.10,top=y+(end-j)*P;
                            out.face(FacetMesh.shade(c,side>0?.62:.8),X,y,Z,X,y,s*z,X,top,s*z,X,top,Z);
                        }
                        if(above<d && (above>0 || s>0)) {
                            double Y=side>0?y+P:y,Z=above==0?-z:s*above*.10;
                            out.face(FacetMesh.shade(c,side>0?1.16:.52),x,Y,Z,x+P,Y,Z,x+P,Y,s*z,x,Y,s*z);
                        }
                    }
                }
            }
            return out;
        }
    }

    static FacetMesh forge() {
        Steel steel=new Steel();
        steel.blade();
        steel.fittings();
        return steel.bake();
    }

    @Override public void renderItem(ItemRenderType type,ItemStack item,Object... data) {
        if(!handleRenderType(item,type)) return;
        Minecraft mc=Minecraft.getMinecraft();
        boolean first=type==ItemRenderType.EQUIPPED_FIRST_PERSON;
        EntityPlayer holder=HandSpace.player(data,first);
        long now=Minecraft.getSystemTime();
        double t=now%60000L*.001;
        double cut=WeaponMotion.swing(holder),q=WeaponMotion.charge(holder);
        CollapsePalette colors=CollapsePalette.at(q);
        double[] pose=WeaponMotion.pose(holder);
        int setting=mc.gameSettings.particleSetting;
        double density=Math.min(1,Config.particleDensity)*(setting>=2?0:setting==1?.5:1);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            if(first) HandSpace.first(holder,item,pose,.092,9,27,pose==null?0:pose[12]);
            else HandSpace.third(pose,.078,62,-13);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            forged.draw();
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.getTextureManager().bindTexture(MIST);
            Tessellator m=Tessellator.instance;
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            for(int s=-1;s<=1;s+=2) for(int layer=0;layer<2;layer++) {
                m.setColorRGBA_I(layer==0?colors.veil:colors.stream,(int)((layer==0?119:169)+23*q+39*cut));
                for(int i=0;i<24;i++) {
                    double u=i/24.,v=(i+1)/24.;
                    stream(m,layer,t,u,-1,s,q); stream(m,layer,t,u,1,s,q);
                    stream(m,layer,t,v,1,s,q); stream(m,layer,t,v,-1,s,q);
                }
            }
            m.draw();
            if(holder!=null && mc.thePlayer!=null && mc.currentScreen==null &&
                holder.getDistanceSqToEntity(mc.thePlayer)<32*32) mistTrail(m,holder,colors,now,t,cut,first);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            m.startDrawingQuads();m.setBrightness(0xf000f0);
            for(int s=-1;s<=1;s+=2) {
                AstralFx.star(0,12.9,s*1.29,.47+.26*q+.18*Math.sin(t*2.2),.12,colors.spark,.92);
                AstralFx.star(0,3.7,s*1.28,.62+.16*Math.sin(t*2.8)+.29*cut,.25,colors.glint,.86);
                for(int i=0;i<6;i++) {
                    double f=(i+t*.79)%6;
                    double y=6.08+f*2.73;
                    double a=.59*Math.sin(Math.PI*f/6);
                    AstralFx.star(.23*Math.sin(i*4+t),y,s*(.935-f*.058),.135+.11*q+i%2*.07,.2*t+i,colors.spark,a);
                }
            }
            double ready=WeaponMotion.riftLight(holder);
            if(ready>.001) {
                for(int i=0;i<59;i++) {
                    double u=i/58., power=AstralFx.ease(ready*2-u)*(.72+.23*Math.sin(5.4*t-u*12));
                    if(power<.001) continue;
                    double h=(15+i)*.32;
                    double w=(i%9==0?.32:.154)*(1-.32*u);
                    for(int s=-1;s<=1;s+=2) {
                        double depth=s*(i%9==0?1.04:.97);
                        BlockFx.column(m,0,h-.149,depth,w,.016,h+.149,
                            i%9==0?0xfffaff:i%3==0?0xb86bff:0x6091ff,power,true);
                    }
                }
            }
            for(int i=0;i<(int)(12*density);i++) {
                double f=(t*(.19+.03*(i%4))+.61803*i)%1,angle=i*2.4+t*2.5;
                double r=(.85+.66*(i%3))*(1+.41*q)*Math.sin(angle);
                double light=Math.sin(Math.PI*f)*(.63+.37*Math.sin(i+6*t));
                AstralFx.star(r,4.03+f*19,1.1*Math.cos(angle),(.25+(i%5==0?.35:0))*light,
                    i+t,i%3==0?colors.glint:colors.spark,light);
            }
            m.draw();
        } finally { GL11.glPopMatrix();GL11.glPopAttrib(); }
    }

    private static void stream(Tessellator m,int layer,double t,double u,int edge,int face,double charge) {
        double taper=Math.min(1,(1-u)*5)*Math.min(1,u*12);
        double offset=taper*((1+charge*.33)*edge*(layer==0?1.08:.49)+Math.sin(u*12-t*3+layer*2.8)*.18);
        double scroll=u+.085*Math.sin(Math.PI*u)*Math.sin(u*6-2.8*t);
        m.addVertexWithUV(offset,4.91+u*18.65,face*(.91-.22*u)+face*.16*Math.exp(-Math.pow((u-.43)*18,2)),scroll,.5+edge*.5);
    }

    // 用已经包含持握、走路和挥砍动画的模型矩阵采样剑脊。仅存相机空间坐标，无玩家强引用。
    private static final Map<EntityPlayer, Wake> WAKES = new WeakHashMap<>();
    private static final FloatBuffer MODEL = BufferUtils.createFloatBuffer(16);
    private static final int SAMPLES = 14;
    private static final int STEP_MS = 14;

    private static final class Pose {
        double x, y, z, dx, dy, dz;

        void read(FloatBuffer m) {
            // The new blade points up local Y. Record its physical spine, not the former sprite diagonal.
            dx=20*m.get(4); dy=20*m.get(5); dz=20*m.get(6);
            x=m.get(12)+17.8*m.get(4);
            y=m.get(13)+17.8*m.get(5);
            z=m.get(14)+17.8*m.get(6);
        }
    }

    private static final class Wake {
        final Pose[] poses = new Pose[SAMPLES];
        final Pose current = new Pose();
        long last;
        int slot, head, count;
        boolean first;
        double motion;

        Wake() {
            for (int i = 0; i < poses.length; i++) poses[i] = new Pose();
        }

        Pose at(int back) {
            return poses[(head + SAMPLES - Math.min(back, count - 1)) % SAMPLES];
        }

        void sample(EntityPlayer p, boolean view, long now, double cut) {
            MODEL.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODEL);
            current.read(MODEL);
            long dt = now - last;
            if (count == 0 || dt < 0 || dt > 220 || first != view || slot != p.inventory.currentItem) {
                first = view;
                slot = p.inventory.currentItem;
                count = 0;
                motion = 0;
            }
            if (count == 0 || dt >= STEP_MS) {
                double vx = p.posX - p.lastTickPosX, vz = p.posZ - p.lastTickPosZ;
                double turn = net.minecraft.util.MathHelper.wrapAngleTo180_float(p.rotationYaw - p.prevRotationYaw);
                double effort = Math.sqrt(vx*vx + vz*vz) * 2.6 + Math.abs(turn) * .026
                    + Math.max(cut, Math.sin(Math.PI * p.swingProgress));
                motion = Math.min(1, Math.max(effort, motion * Math.exp(-Math.max(dt, 0) / 115.)));
                head = (head + 1) % SAMPLES;
                poses[head].read(MODEL);
                count = Math.min(SAMPLES, count + 1);
                last = now;
            }
        }
    }

    private static void mistTrail(Tessellator m, EntityPlayer holder, CollapsePalette colors,
        long now, double time, double cut, boolean first) {
        Wake w = WAKES.get(holder);
        if (w == null) {
            w = new Wake();
            WAKES.put(holder, w);
        }
        w.sample(holder, first, now, cut);
        Pose h = w.current;
        double size = Math.sqrt(h.dx*h.dx + h.dy*h.dy + h.dz*h.dz);
        if (size < .001) return;
        // 取投影剑脊的外法线，让待机星雾从剑身边缘露出来，第一人称远离准星。
        double projected = Math.hypot(h.dx, h.dy);
        double nx = projected > .001 ? h.dy / projected : 1;
        double ny = projected > .001 ? -h.dx / projected : 0;
        if (first ? nx < 0 : ny < 0) { nx = -nx; ny = -ny; }
        double length = size * ((first ? .22 : .32) + .17 * w.motion);
        int steps = first ? 12 : 10;
        double ms = Math.min(175, 100 + w.motion * 75);
        GL11.glPushMatrix();
        try {
            // 采样已经在眼坐标中，保留游戏的投影和深度测试。
            GL11.glLoadIdentity();
            GL11.glShadeModel(GL11.GL_SMOOTH);
            m.startDrawingQuads();
            m.setBrightness(0xF000F0);
            for (int layer = 0; layer < 2; layer++) {
                for (int i = 0; i < steps; i++) {
                    for (int k = 0; k < 4; k++) {
                        double f = (i + (k >= 2 ? 1 : 0)) / (double) steps;
                        int edge = k == 1 || k == 2 ? 1 : -1;
                        double index = (f * ms - (now - w.last)) / STEP_MS;
                        int back = Math.max(0, (int) index);
                        Pose a = index < 0 ? h : w.at(back);
                        Pose b = index < 0 ? w.at(0) : w.at(back + 1);
                        double mix = index < 0 ? f * ms / Math.max(1, now - w.last) : index - back;
                        double wave = Math.sin(f * 6.4 - time * 3.3 + layer * 2.4);
                        double along = (layer == 0 ? -.035 : .095) + .11 * f + .04 * f * wave;
                        along += edge * (layer == 0 ? .218 : .074) * (1 - .76 * f);
                        double ox = a.x + (b.x - a.x) * mix - h.x;
                        double oy = a.y + (b.y - a.y) * mix - h.y;
                        double oz = a.z + (b.z - a.z) * mix - h.z;
                        // 快速转身、传送或低帧率时，限制上一帧残像的长度。
                        double lag = Math.min(.87, size * .56 / Math.max(.001, Math.sqrt(ox*ox + oy*oy + oz*oz)));
                        double drift = length * f * (.91 + .20 * wave + .10 * layer);
                        double x = h.x + lag*ox + along*(a.dx + (b.dx - a.dx)*mix) + nx*drift;
                        double y = h.y + lag*oy + along*(a.dy + (b.dy - a.dy)*mix) + ny*drift;
                        double z = h.z + lag*oz + along*(a.dz + (b.dz - a.dz)*mix);
                        double light = (1 - f*f) * (.76 + .24*w.motion);
                        m.setColorRGBA_I(layer == 0 ? colors.veil : colors.stream,
                            (int) ((layer == 0 ? 155 : 190) * light));
                        m.addVertexWithUV(x, y, z, .14 + .76*f + .07*wave, .5 + edge*.49);
                    }
                }
            }
            m.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

}
