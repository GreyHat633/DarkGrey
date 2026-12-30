package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;

import java.util.Arrays;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import com.greyhat.dark_grey.component.ComponentBeyondStar;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.type.ScorchMarkType;
import org.lwjgl.opengl.GL11;

/** Beyond Star: bounded visual links only. The server still resolves every target at detonation. */
final class StarChannel {
    private final EntityLivingBase[] links=new EntityLivingBase[12];
    private int count;
    private long next;

    void clear() {
        if(count>0) Arrays.fill(links,0,count,null);
        count=0;
        next=0;
    }

    void draw(EntityPlayer p,ComponentBeyondStar c,double x,double y,double z,double t,float pt) {
        long now=p.worldObj.getTotalWorldTime();
        double radius=c.visualRadius();
        if(now>=next || now+5<next) {
            clear();
            next=now+5;
            for(Object obj:p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
                p.boundingBox.expand(radius,c.visualHalfHeight(),radius))) {
                EntityLivingBase target=(EntityLivingBase)obj;
                if(target!=p && MarkManager.has(target,ScorchMarkType.ID)) links[count++]=target;
                if(count==links.length) break;
            }
        }
        double f=ease(t/c.visualChargeTicks()), show=ease(t/6);
        pushSmooth(x,y,z);
        try {
            GL11.glRotatef(-90,1,0,0);
            begin();
            double r=1.18+.38*f;
            ring(0,0,.01,.64*r,r,48,RelicFx.FIRE,0,show*(.38+.23*f));
            ring(0,0,.02,.974*r,r,48,RelicFx.GOLD,.76*show,0);
            for(int i=0;i<18;i++) {
                double a=TAU*i/18+t*.055;
                kite(r*Math.cos(a),r*Math.sin(a),.03,a,.18,.039,RelicFx.GOLD,.87*show);
            }
            for(int i=0;i<7;i++) {
                double a=i*TAU/7-t*.056;
                double u=Math.cos(a)*r,v=Math.sin(a)*r;
                for(int j=1;j<=12;j++) {
                    double q=j/12.,b=a+q*(1.82+1.30*f),d=r+q*q*(1.67+f*2);
                    double w=Math.cos(b)*d,k=Math.sin(b)*d;
                    RelicFx.line(u,v,.12+(q-1./12)*.66,w,k,.12+q*.66,.048,
                        j%3==0?RelicFx.GOLD:RelicFx.FIRE,show*(1.04-q)*.74,show*(1-q)*.74);
                    u=w; v=k;
                }
            }
            for(int i=0;i<count;i++) {
                EntityLivingBase e=links[i];
                if(e.isDead) continue;
                double dx=e.posX-p.posX+(e.lastTickPosX-e.posX-p.lastTickPosX+p.posX)*(1-pt);
                double dy=p.posZ-e.posZ+(p.lastTickPosZ-p.posZ-e.lastTickPosZ+e.posZ)*(1-pt);
                double h=e.boundingBox.minY-p.boundingBox.minY+e.height*.56;
                double dist=Math.sqrt(dx*dx+dy*dy);
                if(dist<.1 || dist>radius*1.55) continue;
                double u=dx,v=dy,w=h;
                for(int j=1;j<=14;j++) {
                    double q=j/14.,m=Math.sin(q*Math.PI);
                    double b=dx*(1-q)-dy*m*.22,k=dy*(1-q)+dx*m*.22,l=h*(1-q)+.46*q+m*.41;
                    double light=.5+.5*Math.cos(q*11-t*.52);
                    RelicFx.line(u,v,w,b,k,l,.018+.028*light,RelicFx.GOLD,show*(.22+.6*light),show*(.19+.54*light));
                    u=b; v=k; w=l;
                }
            }
            T.draw();
        } finally { pop(); }
    }
}
