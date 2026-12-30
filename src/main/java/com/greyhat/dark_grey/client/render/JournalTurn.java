package com.greyhat.dark_grey.client.render;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** Local-only turning leaf. Two GPU copies per navigation, no pixel readback. */
final class JournalTurn {
    private static final long DURATION=305000000L;
    private static final int STRIPS=40;
    private final int[] tex=new int[2];
    private int px,py,pw,ph,x0,x1,fold,y0,y1;
    private long start;
    private boolean forward;

    void close(){
        start=0;
        for(int i=0;i<2;i++)if(tex[i]!=0){GL11.glDeleteTextures(tex[i]);tex[i]=0;}
    }
    void stop(){start=0;}
    boolean active(){return start!=0 && System.nanoTime()-start<DURATION;}
    boolean prepare(Minecraft mc,int l,int t,int r,int b,int spine,boolean next){
        int scale=new ScaledResolution(mc,mc.displayWidth,mc.displayHeight).getScaleFactor();
        int w=(r-l)*scale,h=(b-t)*scale;
        if(pw!=w || ph!=h)close();
        pw=w;ph=h;px=l*scale;py=mc.displayHeight-b*scale;
        x0=l;x1=r;fold=spine;y0=t;y1=b;forward=next;
        int max=GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
        return px>=0 && py>=0 && w>0 && h>0 && w<=max && h<=max && px+w<=mc.displayWidth && py+h<=mc.displayHeight;
    }
    void capture(int i){
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
        try{
            if(tex[i]==0){
                tex[i]=GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D,tex[i]);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_S,33071);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_T,33071);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGB,pw,ph,0,GL11.GL_RGB,GL11.GL_UNSIGNED_BYTE,(java.nio.ByteBuffer)null);
            }else GL11.glBindTexture(GL11.GL_TEXTURE_2D,tex[i]);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,px,py,pw,ph);
        }finally{GL11.glPopAttrib();}
        if(i==1)start=System.nanoTime();
    }
    static double eased(double t){t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);}
    static double span(double progress,boolean forward,int left,int right){
        double d=Math.cos(Math.PI*eased(progress))*(forward?1:-1);
        return d*(d>0?right:left);
    }
    private void edges(double x,double raise,double u){
        GL11.glTexCoord2d(u,1);GL11.glVertex2d(x,y0-raise);
        GL11.glTexCoord2d(u,0);GL11.glVertex2d(x,y1+raise*.75);
    }
    void draw(){
        if(!active())return;
        double p=(System.nanoTime()-start)/(double)DURATION;
        if(p>=1)return;
        double phase=eased(p),turn=Math.sin(Math.PI*phase);
        double extent=span(p,forward,fold-x0,x1-fold);
        double hinge=(double)(fold-x0)/(x1-x0);
        int side=extent>0?1:-1;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try{
            GL11.glDisable(GL11.GL_DEPTH_TEST);GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_BLEND);
            // Preserve the old stationary page until the back of the leaf covers it.
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,tex[0]);GL11.glColor4f(1,1,1,1);
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            edges(forward?x0:x1,0,forward?0:1);edges(fold,0,hinge);
            GL11.glEnd();
            GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glShadeModel(GL11.GL_SMOOTH);
            double edge=fold+extent,limit=side>0?x1:x0;
            double width=Math.min(Math.abs(limit-edge),2+turn*18);
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            GL11.glColor4d(.17,.09,.02,.35*turn);edges(edge,0,0);
            GL11.glColor4d(.17,.09,.02,0);edges(edge+side*width,0,0);
            GL11.glEnd();
            GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glBindTexture(GL11.GL_TEXTURE_2D,tex[phase<.5?0:1]);
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            for(int i=0;i<=STRIPS;i++){
                double s=i/(double)STRIPS;
                double curve=Math.sin(s*Math.PI);
                double x=fold+extent*(s+turn*.11*curve);
                double lift=turn*(curve*5+s*2);
                double shade=1-turn*(.16+.13*Math.cos(s*Math.PI*1.6));
                GL11.glColor4d(shade,shade,shade,1);
                edges(x,lift,hinge+s*(side>0?1-hinge:-hinge));
            }
            GL11.glEnd();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glColor4d(1,.9,.67,turn*.94);
            GL11.glBegin(GL11.GL_QUAD_STRIP);edges(edge,turn*2,0);edges(edge-side*1.35,turn*2,0);GL11.glEnd();
        }finally{GL11.glPopAttrib();}
    }
}