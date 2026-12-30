package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** 超新星的卫星和追踪弹共用。云层随经度缓慢移动，明暗交界线不跟着转。 */
final class NovaPlanet {
    private static final int[][] CLOUDS = {
        {0x102454, 0x174e98, 0x279cd6, 0x70e0ee, 0xe3ffff},
        {0x291346, 0x57358d, 0x9663c9, 0xe39ed7, 0xffebd2},
        {0x651223, 0xb92621, 0xf7661c, 0xffb23a, 0xfff0af}
    };
    private static final int[] ICE = {0xabf5ff, 0xffddac, 0xffcc76};
    private static final int W = 256, H = 128;
    private static final ResourceLocation[] MAPS = new ResourceLocation[CLOUDS.length];
    private static final Globe[][] GLOBES = new Globe[CLOUDS.length][2];

    private NovaPlanet() {}

    private static int mix(int a, int b, double t) {
        int rgb = 0;
        for (int shift=0; shift<=16; shift+=8) {
            int x = (a >> shift) & 255, y = (b >> shift) & 255;
            rgb |= (int)(x + (y-x)*t + .5) << shift;
        }
        return rgb;
    }

    // 旋涡用经度的最短环向距离，接缝及极点保持连续。
    static int cloud(int palette, double u, double v) {
        int[] ramp = CLOUDS[palette];
        double a = TAU*u, phase = palette*2.37;
        double dx = u - .47 + palette*.21;
        dx = (dx - Math.floor(dx + .5)) * 2;
        double dy = v - (palette == 1 ? .61 : .40);
        double d = dx*dx*46 + dy*dy*155;
        double storm = Math.exp(-d), swirl = 3.7*storm;
        double poles = Math.sin(v * Math.PI);
        double latitude = v + poles * (.018*Math.sin(3*a + 14*v + phase)
            + .009*Math.sin(7*a - 33*v) + .004*Math.sin(16*a + 72*v + phase)
            + .075*storm*Math.sin(10*dx + 13*dy + swirl));
        double w = latitude*TAU;
        double wave = .49 + .195*Math.sin(w*4 + phase + 1.2*Math.sin(w*2))
            + .15*Math.sin(w*9.5 + 1.5*Math.cos(w*4 + phase))
            + .075*Math.sin(w*22 + phase + poles*Math.sin(5*a))
            + .037*Math.sin(w*43 + poles*Math.sin(11*a + w*7));
        wave += storm * (.12 + .36*Math.cos(9*Math.sqrt(d))) - .16*Math.exp(-d*40);
        double s = Math.min(3.9999, Math.max(0, 4*wave));
        return mix(ramp[(int)s], ramp[(int)s+1], s-(int)s);
    }

    private static void bind(int palette) {
        TextureManager textures = Minecraft.getMinecraft().getTextureManager();
        if (MAPS[palette] == null) {
            DynamicTexture texture = new DynamicTexture(W,H);
            int[] data = texture.getTextureData();
            for (int y=0; y<H; y++) {
                for (int x=0; x<W; x++) {
                    data[y*W+x] = 0xff000000 | cloud(palette, (x+.5)/W, y/(H-1.));
                }
            }
            texture.updateDynamicTexture();
            MAPS[palette] = textures.getDynamicTextureLocation("dark_grey_planet_"+palette, texture);
            textures.bindTexture(MAPS[palette]);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        } else {
            textures.bindTexture(MAPS[palette]);
        }
    }

    private static final class Point {
        final double x,y,z,u,v;
        final int light;

        Point(double longitude, double latitude, double pitch, double roll) {
            double a = TAU * (longitude - .5), b = Math.PI * (latitude - .5);
            x = Math.sin(a) * Math.cos(b);
            y = Math.sin(b);
            z = Math.cos(a) * Math.cos(b);
            u = longitude;
            v = (.5 + latitude*(H-1)) / H;
            double up = y*Math.cos(pitch) - z*Math.sin(pitch);
            double front = y*Math.sin(pitch) + z*Math.cos(pitch);
            double sx = x*Math.cos(roll) - up*Math.sin(roll);
            double sy = x*Math.sin(roll) + up*Math.cos(roll);
            double sun = -.54*sx + .71*sy + .45*front;
            double diffuse = .08 + .66*ease((sun+.38)/1.06) + .26*Math.max(0, sun);
            double air = Math.pow(1 - Math.min(1, Math.abs(front)), 3);
            light = mix(mix(0x1c2446, 0xffffff, diffuse), 0x9eeaff, .55*air);
        }

        void emit(double spin, double opacity) {
            color(light,opacity);
            T.addVertexWithUV(x,y,z,u+spin,v);
        }
    }

    private static final class Globe {
        final double pitch, roll;
        final Point[][] grid;

        Globe(int palette, boolean near) {
            pitch = Math.toRadians(palette == 1 ? 24 : 18);
            roll = Math.toRadians(palette == 1 ? -29 : palette == 0 ? 22 : 11);
            int lon = near ? 32 : 16, lat = near ? 20 : 10;
            grid = new Point[lat+1][lon+1];
            for (int i=0; i<=lat; i++) {
                for (int j=0; j<=lon; j++) grid[i][j] = new Point(j/(double)lon,i/(double)lat,pitch,roll);
            }
        }

        void draw(double spin, double opacity) {
            begin();
            for (int i=1; i<grid.length; i++) {
                Point[] lo=grid[i-1], hi=grid[i];
                for (int j=1; j<lo.length; j++) {
                    lo[j-1].emit(spin,opacity);
                    lo[j].emit(spin,opacity);
                    hi[j].emit(spin,opacity);
                    hi[j-1].emit(spin,opacity);
                }
            }
            T.draw();
        }
    }

    // 星环分前后两半，淡入时也保持球体遮挡。细亮内缘、宽尘带和一道独立的外环。
    private static void rings(int palette, boolean near, boolean front, double opacity) {
        int n=near ? 32 : 14;
        int ice=ICE[palette], dust=CLOUDS[palette][3];
        begin();
        double x=1, z=0;
        for (int i=1; i<=n; i++) {
            double a=Math.PI*i/n, bx=Math.cos(a), bz=(front ? 1 : -1)*Math.sin(a);
            double light=opacity*(.64+.36*ease(.55-.8*bx));
            band(x,z,bx,bz,1.15,1.36,dust,0,.37*light);
            band(x,z,bx,bz,1.36,1.44,ice,.85*light,.60*light);
            band(x,z,bx,bz,1.44,1.59,dust,.45*light,.12*light);
            if (near) {
                band(x,z,bx,bz,1.65,1.69,ice,.56*light,.31*light);
                band(x,z,bx,bz,1.69,1.86,dust,.19*light,0);
            }
            x=bx;
            z=bz;
        }
        T.draw();
    }

    private static void band(double x,double z,double bx,double bz,double r,double s,int rgb,double a,double b) {
        color(rgb,a);
        v(r*x,0,r*z); v(r*bx,0,r*bz);
        color(rgb,b);
        v(s*bx,0,s*bz); v(s*x,0,s*z);
    }

    static void draw(double x,double y,double z,double size,double time,int palette,boolean near,double opacity) {
        if (size < .012 || opacity < .01) return;
        int lod=near ? 1 : 0;
        Globe globe=GLOBES[palette][lod];
        if (globe==null) GLOBES[palette][lod]=globe=new Globe(palette,near);
        push(x,y,z);
        GL11.glPushAttrib(GL11.GL_LIGHTING_BIT | GL11.GL_POLYGON_BIT);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            double dx=x-ActiveRenderInfo.objectX, dy=y-ActiveRenderInfo.objectY, dz=z-ActiveRenderInfo.objectZ;
            GL11.glRotated(Math.toDegrees(Math.atan2(-dx,-dz)),0,1,0);
            GL11.glRotated(Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))),1,0,0);
            GL11.glScaled(size,size,size);
            int n=near ? 64 : 28;
            begin();
            ring(0,0,0,.93,1.32,n,CLOUDS[palette][3],.34*opacity,0);
            ring(0,0,0,.98,1.065,n,ICE[palette],.46*opacity,0);
            T.draw();
            GL11.glRotated(Math.toDegrees(globe.roll),0,0,1);
            GL11.glRotated(Math.toDegrees(globe.pitch),1,0,0);
            rings(palette,near,false,opacity);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            bind(palette);
            GL11.glDepthMask(opacity >= .999);
            globe.draw((time*(palette==1 ? -.0011 : .0014)) % 1,opacity);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE);
            rings(palette,near,true,opacity);
        } finally {
            GL11.glPopAttrib();
            pop();
        }
    }
}
