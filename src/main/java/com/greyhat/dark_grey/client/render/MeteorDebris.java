package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;
import static com.greyhat.dark_grey.client.render.BlockFx.*;
import org.lwjgl.opengl.GL11;
import com.greyhat.dark_grey.entity.MantleSurface;
import net.minecraft.world.World;

/** 落地的一次性地表采样，碎石只有客户端顶点，没有掉落物或方块变化。 */
public final class MeteorDebris {
    private final double radius;
    private final double[] xs,zs,ground;
    private final int ring;
    public MeteorDebris(World world,double x,double y,double z,double range) {
        radius=Math.max(.5,Math.min(16,range));
        ring=Math.min(88,(int)(radius*11)+9);
        xs=new double[ring+84];
        zs=new double[xs.length];
        ground=new double[xs.length];
        MantleSurface terrain=new MantleSurface(world,x,y,z,(int)Math.ceil(radius));
        for(int i=0;i<xs.length;i++) {
            int step=(i-ring)%7;
            double a=i<ring?TAU*i/ring:TAU*((i-ring)/7)/12+.09*Math.sin(i*1.52);
            double r=i<ring?radius*.88:radius*(1+step)*.118;
            xs[i]=Math.rint(8*r*Math.cos(a))*.125;
            zs[i]=Math.rint(8*r*Math.sin(a))*.125;
            ground[i]=terrain.height(xs[i],zs[i])-y;
        }
    }

    public void draw(double x,double y,double z,double age) {
        if(age<0 || age>=26 || x*x+y*y+z*z>48*48) return;
        push(x,y,z);
        try {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            begin();
            debris(age,RenderRedSunFireball.density()*(x*x+y*y+z*z<28*28?1:.45));
            T.draw();
        } finally {pop();}
    }

    void debris(double t,double density) {
        double alpha=1-ease((t-15)/11.);
        // Keep a hot core and a broken ring of embers visible over gaps in the terrain.
        if(t<21) {
            int n=density<.5?20:40;
            double fade=1-ease((t-9)/12.);
            for(int i=0;i<n;i++) {
                double f=MartyrCloudMesh.random(i+3007),u=Math.min(1,t/(13+8*f));
                double a=TAU*(i+f*.35)/n;
                double dist=radius*(.15+(.36+.5*f)*ease(t/10.));
                double x=Math.cos(a)*dist,z=Math.sin(a)*dist;
                double h=.09+4*u*(1-u)*(.65+f*2.35);
                double w=(.055+.065*f)*(1-.5*u);
                column(T,x,h,z,w,w,h+w*(3-2*u),f>.4?0xff8123:0xffdf78,fade*(1-u*u),true);
                if(t<8) column(T,x,.04,z,.15,.15,.12+(1-t/8)*(.45+f),
                    i%3==0?0xffcf66:0xff471a,1-t/8,true);
            }
        }
        for(int i=0;i<xs.length;i++) {
            double x=xs[i],z=zs[i],y=ground[i];
            if(!Double.isFinite(y)) continue;
            double noise=MartyrCloudMesh.random(i+448);
            if(i>=ring) {
                double a=alpha*ease((t-(i-ring)%7*.57)/1.8);
                tile(T,x,y+.032,z,.23,.23,0x812420,a);
                tile(T,x,y+.043,z,.14,.14,noise>.6?0xffc453:0xfc5423,a);
                continue;
            }
            double lift=ease((t-2-noise*2)/4.3)*(1-ease((t-9-noise*3)/10));
            if(lift<=0) continue;
            double h=(.38+.79*noise)*lift,w=.16+.09*noise;
            column(T,x,y,z,w,w,y+h*.26,0xff621d,alpha,false);
            column(T,x,y+h*.26,z,w,w,y+h,noise>.49?0x48303d:0x625263,alpha,false);
            tile(T,x,y+h+.002,z,w*.7,w*.7,0x968184,alpha);
            if(noise>density*.74) continue;
            double u=(t-2*noise)/19;
            if(u<=0 || u>=1) continue;
            double d=.29+u*(.79+.41*noise);
            double high=y+.13+4*u*(1-u)*(1.2+1.7*noise),s=.055+.103*noise;
            column(T,x*d,high-s,z*d,s,s,high+s,i%4==0?0xffc044:0x564554,1-ease(u),true);
        }
    }
}
