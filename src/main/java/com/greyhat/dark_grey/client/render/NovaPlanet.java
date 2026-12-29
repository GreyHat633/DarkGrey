package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import net.minecraft.client.renderer.entity.RenderManager;
import org.lwjgl.opengl.GL11;

/** Faceted gas giants. Shared meshes avoid repeated sphere construction and transparent ring overdraw. */
final class NovaPlanet {
    private static final int[][] CLOUDS = {
        {0x243978,0x3666b4,0x3499cf,0x57d9f0,0xc7f9ff},
        {0x402560,0x663992,0x985bca,0xd18eea,0xffd5ec},
        {0x822123,0xc43525,0xf77128,0xffbc44,0xfff1bb}
    };
    private static final FacetMesh[][] WORLDS = new FacetMesh[3][2];

    private NovaPlanet() {}

    private static FacetMesh globe(int palette,boolean near) {
        int index=near?1:0;
        FacetMesh m=WORLDS[palette][index];
        if(m!=null) return m;
        m=new FacetMesh();
        int lat=near?14:7,lon=near?24:12;
        for(int i=0;i<lat;i++) {
            double a=(i/(double)lat-.5)*Math.PI, b=a+Math.PI/lat;
            double r=Math.cos(a),s=Math.cos(b),y=Math.sin(a),z=Math.sin(b);
            for(int k=0;k<lon;k++) {
                double p=k*TAU/lon,q=p+TAU/lon;
                double c=Math.cos(p),d=Math.sin(p),u=Math.cos(q),v=Math.sin(q);
                double bands=Math.sin(12*a+.55*Math.sin(3*p+4*a))+.38*Math.sin(6*p-10*a);
                int color=CLOUDS[palette][(int)Math.max(0,Math.min(4,2.23+bands*1.62))];
                int rgb=FacetMesh.shade(color,.77+.32*y+.2*r*c-.12*r*d);
                m.face(rgb,r*c,y,r*d,r*u,y,r*v,s*u,z,s*v,s*c,z,s*d);
            }
        }
        WORLDS[palette][index]=m;
        return m;
    }

    static void draw(double x,double y,double z,double size,double time,int palette,boolean near) {
        if (size < .012) return;
        int rim=CLOUDS[palette][3];
        int edge=palette==1?0xffc278:palette==0?0x92ebff:0xff8250;
        push(x,y,z);
        try {
            GL11.glScaled(size,size,size);
            GL11.glPushMatrix();
            GL11.glRotatef(palette==1?-24:22,0,0,1);
            GL11.glRotatef(14,1,0,0);
            GL11.glPushMatrix();
            GL11.glRotated(time*(palette==1?-1.3:1.6),0,1,0);
            FacetMesh.push();
            try {
                globe(palette,near).draw();
            } finally {
                GL11.glPopAttrib();
                GL11.glPopMatrix();
            }
            GL11.glRotatef(90,1,0,0);
            begin();
            int n=near?48:20;
            ring(0,0,0,1.24,1.79,n,rim,.36,.04);
            ring(0,0,0,1.41,1.51,n,edge,.92,.56);
            ring(0,0,0,1.83,1.87,n,edge,.58,.46);
            if(near) {
                for(int i=0;i<9;i++) {
                    double p=i*2.4+time*(i%2==0?.037:.056),r=1.55+.41*Math.sin(i*4);
                    star(r*Math.cos(p),r*Math.sin(p),0,.08+.07*Math.sin(time*.12+i),p,0xfff4dc,.92);
                }
            }
            T.draw();
            GL11.glPopMatrix();
            // Facing the viewer, only the atmosphere and specular sparkle sit outside the solid surface.
            GL11.glRotatef(-RenderManager.instance.playerViewY,0,1,0);
            GL11.glRotatef(RenderManager.instance.playerViewX,1,0,0);
            begin();
            ring(0,0,.05,.91,1.43,n,rim,.47,0);
            ring(0,0,.1,.96,1.06,n,0xfff9eb,.62,0);
            star(-.67,.69,.45,.25+.12*Math.sin(time*.17),0,0xffffff,.92);
            T.draw();
        } finally {
            pop();
        }
    }
}
