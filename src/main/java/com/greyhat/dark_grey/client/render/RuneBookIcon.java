package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.AstralFx.*;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

/** A bound grimoire, projected directly into the creative tab's 16 by 16 slot. */
public final class RuneBookIcon implements IItemRenderer {
    private static final int INK=0x20162e, LEATHER=0x58274f, PLUM=0x883e69;
    private static final int GOLD=0xf4b34a, LIGHT=0xffe99b, PAPER=0xffedbe, GLINT=0xfff9df;
    private static final int[] RUNES={0x2bea,0x7557,0x5d2a,0x27d2,0x6b2d,0x57a2,0x2a97,0x4f54};

    @Override public boolean handleRenderType(ItemStack item,ItemRenderType type) {
        return type==ItemRenderType.INVENTORY;
    }
    @Override public boolean shouldUseRenderHelper(ItemRenderType type,ItemStack item,ItemRendererHelper helper) {
        return false;
    }
    @Override public void renderItem(ItemRenderType type,ItemStack item,Object... data) {
        if(type!=ItemRenderType.INVENTORY) return;
        push(0,0,0);
        try {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            begin();
            book(Math.floorMod(System.nanoTime(),6400000000L)/1e9);
            T.draw();
        } finally { pop(); }
    }

    private static void rect(double x,double y,double w,double h,int rgb,double a) {
        color(rgb,a);
        v(x,y,0);v(x+w,y,0);v(x+w,y+h,0);v(x,y+h,0);
    }

    // Rigid planar boards. The two coordinates along the binding project as a vertical edge.
    private static void band(double x,double y,double w,double rise,double a,double b,double top,double h,int rgb) {
        double l=x+w*a,r=x+w*b,u=y+top+rise*a,d=y+top+rise*b;
        color(rgb,1);
        v(l,u,0);v(r,d,0);v(r,d+h,0);v(l,u+h,0);
    }

    // Extrude the lower and outer edges together so the layers stay joined throughout the turn.
    private static void edge(double x,double y,double w,double rise,double h,double skew,
                             double depth,double a,double b,int face,int side) {
        double u=x+skew*a, v0=x+skew*b, p=y+h+depth*a, q=y+h+depth*b;
        color(side,1);
        v(u+w,p+rise-h,0);v(v0+w,q+rise-h,0);v(v0+w,q+rise,0);v(u+w,p+rise,0);
        color(face,1);
        v(u,p,0);v(u+w,p+rise,0);v(v0+w,q+rise,0);v(v0,q,0);
    }

    private static void stack(double x,double y,double w,double rise,double h,double skew,double depth) {
        double trim=w*.089;
        // Lower leather cover and brass corner plates, visible below the signatures.
        band(x,y,w+trim,rise,0,1,-.45,h+depth+1.56,INK);
        band(x+skew,y+depth,w+trim,rise,0,1,-.36,h+1.48,INK);
        band(x+skew,y+depth,w+trim,rise,0,.945,-.18,h+.86,PLUM);
        band(x+skew,y+depth,w+trim,rise,.77,.963,h-.07,.78,GOLD);
        band(x+skew,y+depth,w+trim,rise,.79,.96,h-.07,.26,LIGHT);
        edge(x,y,w,rise,h,skew,depth,0,1,0x996039,0x8b4933);
        edge(x,y,w,rise,h,skew,depth,.62,.87,0xe6a959,0xbb7543);
        edge(x,y,w,rise,h,skew,depth,.30,.52,0xf7d789,0xdba154);
        edge(x,y,w,rise,h,skew,depth,.08,.24,0xffe9b0,0xf4c570);
        // A flat page, narrow gutter shadow and deckle highlight.
        band(x,y,w,rise,0,1,-.08,h+.1,PAPER);
        band(x,y,w,rise,0,.175,0,h,0xd09a55);
        band(x,y,w,rise,.17,.26,0,h,0xf6cf87);
        band(x,y,w,rise,.26,1,-.04,.48,GLINT);
        band(x,y,w,rise,.9,1,.38,h-.38,0xfff7d8);
        band(x,y,w,rise,.24,.95,h-.28,.32,GLINT);
        // Clasp tips on the outer corners keep the board distinct from the paper at small scales.
        band(x,y,w,rise,.81,1.04,-.22,.56,0xba632d);
        band(x,y,w,rise,.86,1.04,-.25,.39,LIGHT);
        band(x,y,w,rise,.96,1.04,.09,.68,GOLD);
        if(w<0) {
            band(x,y,w,rise,.29,.79,h*.22,.54,0x733d52);
            band(x,y,w,rise,.29,.84,h*.44,.46,0xb26a47);
            band(x,y,w,rise,.29,.71,h*.65,.49,0x986048);
        } else {
            double cy=y+rise*.56+h*.445;
            kite(x+w*.56,cy,0,TAU/4,1.65,1.27,0x914960,1);
            kite(x+w*.56,cy,0,TAU/4,.92,.61,0x5bdac8,1);
            band(x,y,w,rise,.29,.82,h*.79,.42,0x966045);
        }
    }

    private static void cover(double x,double y,double w,double rise,double h) {
        band(x,y,w,rise,-.09,1.05,-.51,h+.93,INK);
        band(x,y,w,rise,-.04,.99,-.19,h+.31,PLUM);
        band(x,y,w,rise,.12,.92,.19,h-.35,GOLD);
        band(x,y,w,rise,.18,.86,.64,h-1.25,LEATHER);
        band(x,y,w,rise,.82,1,-.11,1.24,LIGHT);
        band(x,y,w,rise,.82,1,h-1.07,1.18,GOLD);
        double cy=y+rise*.515+h*.49;
        kite(x+w*.515,cy,0,TAU/4,h*.347,w*.283,INK,1);
        kite(x+w*.515,cy,0,TAU/4,h*.30,w*.232,GOLD,1);
        kite(x+w*.515,cy,0,TAU/4,h*.204,w*.142,0x126078,1);
        kite(x+w*.515,cy-.19,0,TAU/4,h*.149,w*.097,0x53ffe1,1);
    }

    // Only the loose sheet bends. Its width foreshortens to zero at the top of the turn.
    private static void turnPage(double x,double y,double h,double phase,double amount) {
        double angle=phase*Math.PI,lift=Math.sin(angle),w=6.76*Math.cos(angle);
        if(Math.abs(w)<.07 || lift<.01) return;
        double a=amount*ease(lift*3.1);
        for(int i=0;i<14;i++) {
            double f=(i+.5)/14,xx=x+i*w/14;
            double top=y-.58*f-lift*(2.68*f+.53*Math.sin(Math.PI*f));
            rect(xx,top+.09,w/14,h+.29,0x955331,.7*a);
            rect(xx,top-.12,w/14,h,phase<.5?GLINT:0xffe9af,a);
            if(i>3 && i<12) {
                rect(xx,top+h*.28,w/14,.44,0x985650,.78*a);
                rect(xx,top+h*.52,w/14,.42,0xb57b53,.82*a);
            }
        }
    }

    static void book(double t) {
        double open=ease((t-.3)/1.55)*(1-ease((t-5.1)/1.06));
        double x=3.68+4.32*open,y=2.89+2.55*open,h=8.06-2.07*open;
        double tilt=-1.59+1.01*open, skew=1.87-1.53*open, depth=2.88-.53*open;
        double c=Math.cos(Math.PI*open),lift=2.47*Math.sin(Math.PI*open);
        stack(x,y,6.84,tilt,h,skew,depth);
        if(c>.007) cover(x,y,7.29*c,tilt*c-lift,h);
        if(c<-.007) stack(x,y,6.84*c,-tilt*c-lift,h,.34*c,depth);
        // Binding and spine continue beneath both boards, even when seen edge-on.
        double foot=y+h,base=foot+depth;
        double spine=1.59-.82*open;
        rect(x-spine*.73,y-.36,spine,h+depth+1.39,INK,1);
        rect(x-spine*.62,y+.08,spine*.78,h+depth+.47,LEATHER,1);
        rect(x-.65,foot-.23,1.53,depth+1.26,INK,1);
        rect(x-.43,foot+.09,1.12,depth+.62,PLUM,1);
        rect(x-.44,base-.05,1.12,.52,GOLD,1);
        if(open<.9) {
            double a=1-ease((open-.4)/.5);
            rect(x-1.07,y+.62,1.46,.84,GOLD,a);
            rect(x-1.07,foot-1.54,1.46,.8,GOLD,a);
        }
        if(open>.74) turnPage(x,y,h,(t*.97+.35)%1,ease((open-.74)/.26));
        // Split crimson bookmark, hanging from the foot of the printed page.
        double ribbon=x+2.49-1.4*open;
        rect(ribbon-.18,foot-.74,1.4,15.74-foot,INK,1);
        rect(ribbon,foot-.67,1.03,15.43-foot,0xc92952,1);
        rect(ribbon,foot-.67,.35,15.79-foot,0xff7473,1);
        rect(ribbon+.71,foot-.67,.32,15.64-foot,0xbd1f53,1);
        double glow=ease((open-.28)/.72);
        if(glow<=0) return;
        for(int i=0;i<8;i++) {
            double q=(t*.51+i*.3757)%1;
            double px=7.34+(.55+.45*q)*(i-3.5)*1.84+.35*Math.sin(t*3+i*4);
            double py=6.7-q*6.45, a=glow*Math.sin(Math.PI*q);
            int ink=(i%2==0)?0x49ffe3:0xffdc69;
            for(int row=0;row<5;row++) for(int col=0;col<3;col++) {
                if((RUNES[i] & (1<<(row*3+col)))==0) continue;
                rect(px+.45*col-.12,py+row*.45,.74,.74,0x300952,.77*a);
                rect(px+.45*col,py+row*.45-.10,.49,.49,ink,a);
            }
        }
    }
}
