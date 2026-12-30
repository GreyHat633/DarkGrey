package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.block.BlockReefPlant.*;
import static java.lang.Math.*;

/** Each plant occupies a one-block volume. Bits 24..27 select a small animated atlas tile. */
final class ReefPlantShapes {
    private final int[][][] v=new int[16][16][16];
    private static final double TURN=PI*2;
    private static final int STEM=0x104c50, LEAF=0x208477, TIP=0x74d9ac;
    private static final int[] AQUA={0x0c324c,0x135667,0x198884,0x38bdb0,0xa0f9d9};
    private static final int[] INK={0x13172e,0x222d51,0x364b75,0x477796,0x89c8ca};
    private static final int[] RED={0x4c112e,0x82203a,0xb72d3c,0xe85238,0xff9757};
    private static final int[] INDIGO={0x100e2c,0x1d1c41,0x302962,0x514896,0x7a72ba};
    private static final int[] PLUM={0x2b123b,0x501c60,0x793081,0xaa4eaa,0xe272c2};

    static int[][][] cells(int kind,boolean ripe,boolean open){
        ReefPlantShapes model=new ReefPlantShapes();
        switch(kind){
            case LAMP: model.lamps(ripe);break;
            case CAP: model.cap(ripe);break;
            case FAN: model.fan(ripe);break;
            case LILY: model.lily(ripe);break;
            case VINE: model.vine(ripe);break;
            case FERN: model.fern(ripe);break;
            case LOTUS: model.lotus(ripe,open);break;
            case BELL: model.bell(ripe);break;
            default: throw new IllegalArgumentException("plant "+kind);
        }
        return model.v;
    }
    // One 16-cube slice per occupied block. The shared centre column stitches the sections together.
    static int[][][] wild(int k,int level,int height,int color,int tip,boolean ripe){
        ReefPlantShapes s=new ReefPlantShapes();
        if(k!=0 && k!=1 && k!=8){
            s.alpine(k,level,height,color,tip,ripe);
            return s.v;
        }
        int dark=FacetMesh.shade(color,.48),mid=FacetMesh.shade(color,.77);
        int trunk=k==3||k==5?0x70402c:k==0||k==8?0x23616b:0x396235;
        boolean top=level==height-1;
        int g=k==3||k==5?4:2;
        s.box(8-g/2,0,8-g/2,g,top?8:16,g,trunk);
        if(level==0)for(int j=0;j<7;j++){
            double a=j*TURN/7;
            s.branch(8,3,8,rx(a,5),0,rz(a,5),trunk);
        }
        if(!top){
            for(int i=0;i<6;i++){
                double a=i*TURN/6+level*.5;
                int y=2+i*2,rad=k==3?5:k==5?7:6;
                int x=rx(a,rad),z=rz(a,rad),cap=k==5?max(1,y-2):min(14,y+3);
                s.branch(8,y,8,x,cap,z,k==0?mid:trunk);
                if(k==0){s.layer(x,cap,z,1.4,color);s.dot(x,cap+1,z,glow(tip,i));}
                else if(k==5 || k==3){
                    s.layer(x,cap,z,2.3,k==5?mid:0x466d36);
                    s.layer(x,cap+1,z,1.65,k==5?color:0x709741);
                    if(k==3 && level>0 && i%2==0)s.dot(x,cap-1,z,glow(color,i));
                }else{
                    s.layer(rx(a,4),max(1,cap-1),rz(a,4),1.7,k==8?mid:0x528d51);
                    s.dot(x,cap,z,k==8?color:0x99c858);
                }
            }
            return s.v;
        }
        if(k==3 || k==5){
            for(int j=2;j<=14;j++){
                double r=k==5?(15-j)*.49+(j%4==1?1.5:0):sqrt(max(1,42-(j-8)*(j-8)));
                s.layer(7.5,j,7.5,r,k==5?j%4==1?color:mid:j<6?0x446a2e:j<11?0x638938:0x91ad42);
            }
            for(int i=0;i<7;i++){
                double a=i*TURN/7;
                int x=rx(a,6),z=rz(a,6);
                if(ripe){
                    int y=k==3?6:3;
                    s.layer(x,y+1,z,1.6,dark);s.layer(x,y,z,1.5,k==5?0xa85e2c:color);
                    s.dot(x,y-1,z,glow(tip,i));
                }else s.dot(x,k==3?8:3,z,glow(color,i));
            }
        }else if(k==4){
            // Broken yellow porcelain disk, facing the positive Z side, with a raised seed spiral.
            for(int j=-6;j<=6;j++)for(int i=-6;i<=6;i++){
                int d=i*i+j*j;
                if(d>40)continue;
                int c=d>26?tip:d>15?color:((i-j*2)%5==0?dark:0x9b691e);
                s.box(8+i,8+j,7,1,1,3,c);
                if(ripe && d<=16 && ((i+j)&1)==0)s.dot(8+i,8+j,10,glow(color,i+j));
            }
            for(int i=0;i<12;i++){
                double a=i*TURN/12;
                s.box(7+(int)round(6*cos(a)),7+(int)round(6*sin(a)),7,3,3,1,0xf8b637);
            }
        }else if(k==0||k==2||k==9){
            int count=k==9?3:5;
            for(int i=0;i<count;i++){
                double a=i*TURN/count;
                int x=rx(a,4.6),z=rz(a,4.6),h=9+(i*3)%6;
                s.branch(7,3,7,x,h,z,k==0?mid:trunk);
                if(k==0){
                    s.layer(x,h,z,1.7,color);s.layer(x,h+1,z,1.3,glow(tip,i));
                    s.branch(x,h-3,z,x+2,h-1,z,mid);s.dot(x+2,h,z,glow(color,i+3));
                }else{
                    for(int j=0;j<5;j++)s.layer(x,h-j,z,k==2?1+j*.38:2.8-abs(j-2)*.65,j==0?dark:j==4?tip:color);
                    for(int j=-1;j<=1;j+=2)s.dot(x+j,h-5,z,glow(tip,i));
                }
            }
            if(ripe){s.box(7,7,7,2,5,2,dark);s.layer(7.5,12,7.5,2.6,glow(color,0));s.layer(7.5,13,7.5,1.7,tip);}
        }else{
            int count=k==6?6:k==7?10:12;
            for(int i=0;i<count;i++){
                double a=i*TURN/count;
                int y=k==8?3:5;
                for(int j=0;j<7;j++){
                    double r=1+j*.91;
                    int h=k==1?y+j*j/8:k==7?y+j/2+(i%3):k==8?y+j+2*(i%3):y+(int)round(5*sin(j*.47));
                    int w=k==7||k==8?0:j==6?0:1;
                    double q=a+(k==8||k==7?j*.115:0);
                    s.strip(q,r,h,w,j==6?glow(tip,i):j<3?dark:color);
                    if(j>0)s.strip(q,r,h-1,w,mid);
                    if(k==7 || k==8)s.branch(8,4,8,rx(q,r),h,rz(q,r),j==6?glow(tip,i):color);
                }
            }
            s.layer(7.5,6,7.5,2.6,mid);
            if(ripe){s.layer(7.5,7,7.5,2.4,glow(tip,0));s.layer(7.5,8,7.5,1.9,color);s.layer(7.5,9,7.5,1.5,tip);}
        }
        return s.v;
    }

    // Branches and small leaf clusters use fixed colour variation, so a chunk rebuild never reseeds them.
    private void tuft(int x,int y,int z,double wx,double wy,int color,boolean snow,int seed){
        for(int i=(int)ceil(-wx);i<=wx;i++)for(int j=(int)ceil(-wx);j<=wx;j++){
            int h=Integer.MIN_VALUE;
            for(int v=(int)ceil(-wy);v<=wy;v++){
                double d=(i*i+j*j)/(wx*wx)+v*v/(wy*wy);
                int noise=(i*47+j*79+v*29+seed*37)&31;
                if(d>1.1 || d>.67 && noise<6)continue;
                dot(x+i,y+v,z+j,FacetMesh.shade(color,.81+.23*(v/wy)+noise*.009));h=v;
            }
            if(snow && h>=0 && ((i+j*7+seed)&7)>1)dot(x+i,y+h+1,z+j,((i+j)&3)==0?0xc2dfed:0xebf8ff);
        }
    }
    private void fruit(int x,int y,int z,int radius,int rgb,int tip,int seed){
        layer(x,y,z,radius+.18,FacetMesh.shade(rgb,.65));
        layer(x,y+1,z,radius+.18,rgb);dot(x,y+2,z,0x725135);
        dot(x-1,y+1,z,glow(tip,seed));
    }
    private void foliage(double a,int h,int rise,int length,int color,boolean frost){
        int px=8,py=h,pz=8;
        for(int n=1;n<=length;n++){
            double q=(double)n/length;
            int y=h+(int)round(rise*q+1.7*sin(q*PI));
            int x=rx(a,n),z=rz(a,n);
            int c=FacetMesh.shade(color,.7+.39*q);
            branch(px,py,pz,x,y,z,c);
            if(n>=2 && n<length)strip(a,n,y,1,c);
            if(frost && n>=3 && n<length)dot(x,y+1,z,0xd7f5ff);
            else if(n>2)dot(x,y,z,FacetMesh.shade(c,1.1));
            px=x;py=y;pz=z;
        }
    }
    private void crown(int k,int level,boolean top,int c,int tip,boolean ripe){
        boolean pine=k==5,winter=k==11;
        int bark=pine?0x52382f:winter?0x543338:0x704329;
        int g=top?2:winter?2:level==0?4:3, end=top?11:16;
        box(8-g/2,0,8-g/2,g,end,g,bark);
        for(int y=0;y<end;y++)dot(8-g/2,y,8-g/2,(y%6<4)?0x96603a:0x70432f);
        if(!top && level==0)for(int i=0;i<5;i++){
            double a=i*TURN/5;
            branch(7,4,8,rx(a,5),0,rz(a,5),bark);
        }
        if(pine){
            for(int j=0;j<3;j++){
                int y=j*5+3;
                int span=top?6-j*2:level==0?((j==0)?3:6):7-j%2;
                for(int i=0;i<7;i++){
                    double a=i*TURN/7+.43*j+.72*level;
                    int x=rx(a,span),z=rz(a,span);
                    branch(8,y+1,8,x,y-2,z,bark);
                    for(int n=1;n<=span;n++){
                        int h=y+1-(n*3)/span;
                        strip(a,n,h,n==span?0:1,FacetMesh.shade(c,.62+n*.052));
                        strip(a,n,h+1,n<span-1?1:0,FacetMesh.shade(c,1.11));
                    }
                    if(ripe && top && j==0 && i%2==0)fruit(x,0,z,1,0xb36538,tip,i);
                }
            }
            if(top)dot(8,15,8,glow(tip,5));
            return;
        }
        int n=winter?7:top?9:level==0?3:6;
        for(int i=0;i<n;i++){
            double a=i*TURN/n+.62*level;
            int span=4+(i&1),x=rx(a,span),z=rz(a,span);
            int h=top?4+(i*5%8):7+(i*3%6);
            int tx=rx(a,span*.55),tz=rz(a,span*.55);
            branch(8,h-4,8,tx,h-2,tz,bark);
            branch(tx,h-2,tz,x,h,z,bark);
            if(winter)branch(x,h,z,rx(a+.32,6),h+2,rz(a+.32,6),bark);
            int green=winter?(i%2==0?0x436576:0x38645a):(i%3==0?0x7f9f39:i%3==1?0x549338:0x426d38);
            tuft(x,h+1,z,winter?2.35:top?3.45:2.95,winter?1.3:2.5,green,winter,i);
            if(ripe && top && i%3!=1){
                int xx=rx(a,6),zz=rz(a,6);
                branch(x,h,z,xx,h-1,zz,bark);fruit(xx,h-3,zz,1,c,tip,i);
                if(winter)fruit(x,h-2,z,1,0xd62748,tip,i+1);
            }
        }
        if(top)tuft(8,12,8,3.85,2.2,winter?0x53798a:0x78a138,winter,2);
    }
    private void alpine(int k,int level,int height,int c,int tip,boolean ripe){
        boolean top=level==height-1,chaos=(k>=15&&k<=19)||k==22||k==23;
        boolean snow=k>=10&&k<=14, water=k>=20;
        int bark=chaos?0x25162d:water?0x20596e:snow?0x29545b:0x35552e;
        int leaf=chaos?0x552464:water?0x297d96:snow?0x4c8186:0x649342;
        int shadow=FacetMesh.shade(c,.55);
        if(k==3||k==5||k==11){crown(k,level,top,c,tip,ripe);return;}
        if(level==0){
            for(int i=0;i<8;i++){
                double a=i*TURN/8+.6;
                if(chaos){
                    int x=rx(a,6),z=rz(a,6);
                    branch(8,1,8,x,0,z,bark);dot(x,1,z,i%2==0?0x786382:0x583b70);
                    branch(rx(a,3),1,rz(a,3),rx(a+.35,5),2+i%3,rz(a+.35,5),0x76608b);
                }else foliage(a,0,1+(i*3)%5,5+i%3,i%2==1?leaf:FacetMesh.shade(leaf,.75),snow);
            }
        }
        box(7,0,7,2,top?6:16,2,bark);
        if(k==13){
            for(int i=0;i<3;i++){
                int x=4+i*4,z=5+(i*5)%7,h=top?6+(i*7)%9:16;
                for(int y=0;y<h;y++)box(x,y,z,2,1,2,(y%6==0)?0xcce7fa:((i+y)%4==0)?0x5a8794:0x355c68);
                if(level==0)branch(8,0,8,x,0,z,bark);
                for(int j=0;j<2;j++){
                    int y=h-4-j*5;if(y<0)continue;
                    double a=i*2.+j*2.8;
                    branch(x,y,z,rx(a,6),y+3,rz(a,6),0x6589a4);
                    branch(x,y+1,z,rx(a+.34,6),y+2,rz(a+.34,6),tip);
                }
                if(top){
                    for(int j=0;j<3;j++)dot(x,h+j,z,glow(tip,i));
                    if(ripe)fruit(x-1,h-3,z+1,1,0xb7dbdc,tip,i);
                }
            }
            return;
        }
        if(!top){
            for(int i=0;i<6;i++){
                double a=i*TURN/6+level*.56;
                int h=2+i*2;
                if(chaos){
                    layer(7.5,h,7.5,2.45,0x725377);
                    int x=rx(a,5+i%2),z=rz(a,5+i%2);
                    branch(8,h,8,x,h+1,z,0x4c325e);branch(x,h+1,z,x,h+3,z,0x8e7395);
                    dot(x,h+3,z,glow(c,i));dot(7,h+1,7,glow(tip,i));
                }else foliage(a,h,2+i%2,4+i%3,k==12?c:leaf,snow);
            }
            return;
        }
        if(k==2||k==12||k==14||k==17){
            int n=k==14?4:6;
            for(int i=0;i<n;i++){
                double a=i*TURN/n;
                int x=rx(a,4.9),z=rz(a,4.9),h=10+(i*3)%5;
                branch(7,4,7,rx(a,3),h,rz(a,3),bark);
                branch(rx(a,3),h,rz(a,3),x,h-1,z,bark);
                int clr=k==12 && i%2==0?0x9682e7:c;
                for(int j=1;j<=5;j++){
                    double width=k==17?1.2:k==12?1.8-abs(j-3)*.4:.65+j*.27;
                    layer(x,h-j,z,width,j==5?glow(tip,i):j==1?shadow:clr);
                    if(k==17)dot(x+1,h-j,z,j%2==0?0xb79b9d:0x8f718d);
                }
                dot(x,h-6,z,glow(k==17?0xe3bcff:tip,i));
                if(ripe && (i&1)==0)fruit(x,h-7,z,1,k==2?0xf0c463:clr,tip,i);
            }
            return;
        }
        if(k==4 || k==15){
            for(int j=-6;j<=6;j++)for(int i=-6;i<=6;i++){
                double d=i*i+(k==15?1.75:1)*j*j;if(d>43)continue;
                int x=7+i,h=8+j;
                dot(x,h,6,shadow);dot(x,h,7,c);
                if(k==15){
                    int iris=d>30?0x24152f:d>18?0x705277:abs(i)<2?0x100c19:tip;
                    dot(x,h,8,glow(iris,i+j));dot(x,h,9,iris);
                    if(ripe && d<=16)dot(x,h,10,abs(i)<1?0x1f102b:glow(0xf5a2ff,j));
                }else{
                    int cc=d>30?0xf1a22a:d>19?tip:((i*j+3*i)%5==0?shadow:0x865129);
                    dot(x,h,8,cc);if(ripe && d<16 && ((i+j)&1)==0)dot(x,h,9,glow(c,i+j));
                }
            }
            for(int j=0;j<12;j++){
                double a=j*TURN/12;
                int x=7+(int)round(6*cos(a)),y=8+(int)round((k==15?4:6)*sin(a));
                branch(x,y,7,x+(int)round(cos(a)),y+(int)round(sin(a)),9,j%2==0?tip:c);
            }
            return;
        }
        if(k==16||k==18||k==19||k==22||k==23){
            layer(7.5,3,7.5,4,shadow);layer(7.5,4,7.5,3.8,c);
            int n=k==18?15:k==22?6:10;
            for(int i=0;i<n;i++){
                double a=i*TURN/n;
                int x=rx(a,5.4),z=rz(a,5.4),h=k==19?11+i%4:k==22?10+(i%3)*2:k==18?2+i%4:k==16?7+i%3:5+i%2;
                int v=rx(a+.23,6.8),w=rz(a+.23,6.8);
                branch(8,3,8,x,4,z,shadow);
                branch(x,4,z,v,h,w,c);
                branch(x,3,z,v,h-1,w,0x301535);
                if(k==19||k==23)branch(v,h,w,rx(a,5),h+1,rz(a,5),0xa98cae);
                if(k==18)branch(v,h,w,rx(a+.6,5),h+1,rz(a+.6,5),0x8b2861);
                if(k==22){
                    for(int j=0;j<6;j++)strip(a,3+j*.46,h-6+j,(j==5?0:1),j%2==0?0x9454b4:0x51265d);
                }
                if(k==16 && i%2==0){
                    layer(x,h-2,z,1.8,0x65643e);layer(x,h-1,z,1.6,0x90a549);
                }
                dot(v,h,w,glow(tip,i));
            }
            if(k==23)for(int i=0;i<7;i++){
                double a=i*TURN/7;branch(rx(a,3),4,rz(a,3),rx(a,2),7,rz(a,2),0xc9b9ac);
            }
            int mid=k==19?9:k==16?8:k==22?8:k==23?6:4;
            if(k!=19)branch(8,3,8,7,mid-1,7,c);
            if(ripe)for(int h=-3;h<=3;h++){
                double radius=(3.5-abs(h)*.76)*(k==18?.65:k==23?.64:1.);
                layer(7.5,mid+h,7.5,radius,h==1||h==0?glow(tip,h):h<0?shadow:0x9353a3);
            }
            return;
        }
        if(k==21 || k==7){
            for(int i=0;i<12;i++){
                double a=i*TURN/12;int h=8+i*5%8;
                for(int j=0;j<h;j++){
                    double r=1+5.*j/h,q=a+(k==7?1.1:.47)*j/h;
                    strip(q,r,j,k==21&&j>2&&j<h-2?1:0,j==h-1?glow(tip,i):j<5?shadow:c);
                    if(k==21 && j>4)dot(rx(q,r),j,rz(q,r),0xaee6ef);
                }
                if(ripe && i%3==0)fruit(rx(a,3),7+i/3,rz(a,3),1,k==7?0xb88143:0x7ab9d6,tip,i);
            }
            return;
        }
        // Lotus, lantern, iris and mirror cup: two staggered crowns with visible stamens.
        for(int i=0;i<10;i++){
            double a=i*TURN/10;
            if(k==9){
                int x=rx(a,4),z=rz(a,4),h=10+(i%3);
                branch(8,4,8,x,h,z,leaf);
                if(i%2==0)for(int j=0;j<6;j++)layer(x,h-j,z,2.4-abs(j-3)*.45,j==0?leaf:ripe?glow(j==3?tip:c,i):0x4c6e37);
                continue;
            }
            for(int j=1;j<=6;j++){
                int rise=k==20?j*j/7:k==10?j*j/10:(int)(5*sin(.49*j));
                int h=5+rise+(i%2)*2;
                strip(a,j,h-1,1,j>4?c:shadow);
                strip(a,j,h,j==6?0:1,j==6?glow(tip,i):j<3?tip:c);
            }
        }
        if(ripe){
            for(int i=0;i<4;i++)layer(7.5,8+i,7.5,2.7-abs(1.5-i)*.91,glow(i==2?0xffffff:tip,i));
            if(k==20)dot(7,12,7,glow(0xf8ffff,4));
        }
    }
    private static int glow(int rgb,int offset){return rgb|((1+(offset&7))<<24);}
    private void dot(int x,int y,int z,int c){
        if(x>=0 && x<16 && y>=0 && y<16 && z>=0 && z<16)v[x][y][z]=c;
    }
    private void box(int x,int y,int z,int w,int h,int d,int c){
        for(int i=0;i<w;i++)for(int j=0;j<h;j++)for(int k=0;k<d;k++)dot(x+i,y+j,z+k,c);
    }
    private void layer(double x,int y,double z,double r,int c){
        for(int i=(int)ceil(x-r);i<=x+r;i++)for(int k=(int)ceil(z-r);k<=z+r;k++)
            if((i-x)*(i-x)+(k-z)*(k-z)<=r*r)dot(i,y,k,c);
    }
    // A six-connected stair path keeps thin stems joined even on diagonals.
    private void branch(int x,int y,int z,int u,int h,int w,int c){
        int n=max(1,max(abs(u-x),max(abs(h-y),abs(w-z))));
        int a=x,b=y,d=z;dot(a,b,d,c);
        for(int i=1;i<=n;i++){
            int nx=x+round((u-x)*i/(float)n),ny=y+round((h-y)*i/(float)n),nz=z+round((w-z)*i/(float)n);
            if(ny!=b)dot(a,ny,d,c);
            if(nx!=a)dot(nx,ny,d,c);
            dot(nx,ny,nz,c);a=nx;b=ny;d=nz;
        }
    }
    private static int rx(double a,double r){return (int)round(7.5+cos(a)*r);}
    private static int rz(double a,double r){return (int)round(7.5+sin(a)*r);}
    private void strip(double angle,double r,int y,int half,int c){
        int x=rx(angle,r),z=rz(angle,r);
        dot(x,y,z,c);
        for(int i=1;i<=half;i++)for(int d=-1;d<=1;d+=2)
            branch(x,y,z,(int)round(7.5+cos(angle)*r-sin(angle)*i*d),y,
                (int)round(7.5+sin(angle)*r+cos(angle)*i*d),c);
    }
    private void roots(int[] p,boolean ceiling){
        int base=ceiling?15:0,s=ceiling?-1:1;
        layer(7.5,base,7.5,2.7,p[0]);
        for(int j=0;j<7;j++){
            double a=j*TURN/7+.4;
            int end=5+j%3;
            int px=7,py=base,pz=7;
            for(int r=1;r<=end;r++){
                int y=base+s*(max(0,r-3)+(j%2==0&&r>=4?1:0));
                branch(px,py,pz,rx(a,r),y,rz(a,r),p[1]);
                px=rx(a,r);py=y;pz=rz(a,r);
                strip(a,r,y,r>=2&&r<end?1:0,p[min(4,1+r/2)]);
                if(r>=4)strip(a,r,y-s,0,p[1]);
                if(r>=2 && r<end)strip(a,r,y,0,p[2]);
            }
        }
    }
    // Three hanging lanterns at different depths with a larger harvestable centre.
    private void lamps(boolean ripe){
        roots(AQUA,true);
        int[] xs={3,12,9},zs={7,5,12},ys={8,6,3};
        for(int k=0;k<3;k++){
            int x=xs[k],z=zs[k],y=ys[k];
            branch(7,15,7,x,14,z,STEM);
            box(x, y+2,z,1,13-y,1,AQUA[1]);
            for(int m=12;m>=y+3;m-=3){
                int s=(m+k)%2==0?1:-1;
                branch(x,m,z,x+2*s,m-1,z+1,LEAF);dot(x+2*s,m-2,z+1,TIP);
            }
            if(k==2 && !ripe){
                layer(x,y+2,z,1.45,LEAF);dot(x,y+1,z,TIP);
                continue;
            }
            int phase=k*2;
            double r=k==2?2.6:2.1;
            layer(x,y+2,z,1.45,AQUA[2]);
            layer(x,y+1,z,r-.38,glow(0x4ef3de,phase));
            layer(x,y,z,r,glow(0xc8ffe4,phase));
            layer(x,y-1,z,r-.38,glow(0x53e5da,phase));
            layer(x,y-2,z,1.1,AQUA[2]);
            for(int s=-1;s<=1;s+=2){
                dot(x+s,y+1,z,0x268a97);dot(x+2*s,y,z,0x1a919a);
                dot(x,y,z+2*s,0x28ada7);
            }
            dot(x,y-3,z,glow(0x9bffdc,phase));
        }
    }
    // Vaulted bone-white cap, cobalt lamellae and a smaller fruiting shelf.
    private void cap(boolean ripe){
        roots(INK,false);
        for(int j=0;j<=9;j++){
            double cx=j<4?7:8;
            layer(cx,j,7,j==0?2.6:j<3||j>7?1.95:1.45,j<3?0x8293a1:0xc5c5b5);
            dot((int)cx-1,j,8,0xf2e6c7);
        }
        for(int k=0;k<12;k++){
            double a=k*TURN/12;
            for(int r=2;r<=6;r++)strip(a,r,9,0,glow(0x7deafa,k));
            strip(a,6,8,0,0x4da0bc);
            if(k%3!=0)strip(a,6,7-k%2,0,glow(0xb1faff,k));
            if(k%3!=0 && k%2!=0)strip(a,6,7,0,0x467b9e);
        }
        layer(7.5,10,7.5,7.55,0x81acb9);
        layer(7.5,11,7.5,7.55,0xffefcf);
        layer(7.5,12,7.5,6.6,0xc8c4b8);
        layer(7.5,13,7.5,5.4,0xe3d7bf);
        layer(7.5,14,7.5,3.5,0xfff1d4);
        for(int k=0;k<7;k++){
            double a=k*TURN/7;
            strip(a,4.1,13,0,0xfff8df);strip(a,5.8,12,0,k%2==0?0xfdeacc:0xa0abb5);
        }
        if(ripe){
            branch(7,1,8,4,4,11,0xe0cbae);
            layer(4,4,11,2.9,glow(0x69dcea,3));layer(4,5,11,3,0xffe9bf);
            layer(4,6,11,2.1,0xfff5d9);
        }
    }
    // Main fan bends in depth. A second smaller fan grows at right angles.
    private void fan(boolean ripe){
        roots(INDIGO,false);
        box(7,1,7,2,4,2,0x51368a);
        for(int k=-3;k<=3;k++){
            int x=8+k*2,y=13-abs(k)+(k&1),z=6+abs(k)+k%2;
            int mx=8+k,mz=6+abs(k)/2;
            branch(8,3,7,mx,6,mz,0x57369e);
            branch(mx,6,mz,x,y,z,0x8562e2);
            int s=k<=0?-1:1;
            branch(x-s,y-3,z,x+s,y-1,z-1,0xad78e6);
            dot(x+s,y,z-1,glow(0xffc3fd,k+4));
            box(x,y,z-1,1,1,3,0xb58ef4);
            dot(x,y,z,glow(0x8aeaff,k));
            // The same tip shifts a voxel each way using the atlas animation.
            for(int i=-1;i<=1;i++)dot(x,y+1,z+i,((10+i)<<24)|0xffddff);
        }
        for(int s=-1;s<=1;s+=2){
            branch(7,3,8,6,7,8+s*5,0x5d459d);
            branch(6,7,8+s*5,4,9,8+s*6,0x9f75e9);
            branch(6,7,8+s*5,8,9,8+s*6,0x9f75e9);
            dot(4,10,8+s*6,glow(0xffdbfa,2));dot(8,10,8+s*6,glow(0x9bf9ff,0));
        }
        if(ripe){
            branch(8,3,8,11,7,12,0x387fb4);
            box(10,7,11,3,2,2,0x51d4ef);
            dot(11,9,12,glow(0xfbffff,0));dot(11,8,13,glow(0x98f8ff,0));
        }
    }
    private void lily(boolean ripe){
        roots(AQUA,false);
        int[] xs={2,13,7},zs={8,5,11},heights={10,11,15};
        for(int i=0;i<3;i++){
            int x=xs[i],z=zs[i],h=heights[i],sx=(x+8)/2,sz=(z+7)/2;
            branch(7,1,7,sx,h-3,sz,STEM);
            branch(sx,h-3,sz,sx,h,sz,LEAF);
            branch(sx,h,sz,x,h,z,LEAF);
            dot(x,h-1,z,TIP);
            layer(x,h-2,z,1.45,0x88cdd1);
            layer(x,h-3,z,1.9,0xd4f6ef);
            layer(x,h-4,z,2.28,0xf4ffff);
            layer(x,h-4,z,1.15,0x78bfd0);
            for(int j=0;j<4;j++){
                int a=(int)round(cos(j*PI/2)),b=(int)round(sin(j*PI/2));
                dot(x+2*a,h-5,z+2*b,0xafe7ee);
            }
            dot(x,h-5,z,ripe?0xffc156:0x509bad);
            if(ripe){layer(x,h-6,z,1.05,glow(0xffcc52,i*3));dot(x,h-7,z,0xffea91);}
        }
    }
    private void vine(boolean ripe){
        roots(INK,false);
        for(int k=0;k<3;k++){
            double a=k*TURN/3;
            int px=8,pz=8;
            for(int y=1;y<13-k;y++){
                a+=.32;
                double r=3.3+1.5*cos(y*.54);
                int x=rx(a,r),z=rz(a,r);
                branch(px,y-1,pz,x,y,z,INK[1]);
                layer(x,y,z,y<9?1.25:.8,INK[2]);
                dot(x,y,z,INK[3]);
                if(y%3==1){
                    int tx=rx(a,r+2.4),tz=rz(a,r+2.4);
                    branch(x,y,z,tx,y+1,tz,INK[3]);
                    dot(tx,y+2,tz,0xb2ded6);
                }
                px=x;pz=z;
            }
            int h=12-k;
            branch(px,h,pz,rx(a,6),h+2,rz(a,6),INK[2]);
            branch(rx(a,6),h+2,rz(a,6),rx(a+.55,6),h+2,rz(a+.55,6),INK[3]);
            dot(rx(a+.55,6),h+1,rz(a+.55,6),INK[4]);
        }
        if(ripe){
            branch(7,0,7,8,12,8,0x4890a0);
            box(7,9,7,2,4,2,0x8dc9bd);box(7,12,7,2,2,2,0xd8ecd0);
        }
    }
    private void fern(boolean ripe){
        roots(RED,false);
        for(int j=0;j<7;j++){
            double a=j*TURN/7;
            int h=7+(j*3)%5,x=rx(a,6),z=rz(a,6);
            for(int s=0;s<h;s++){
                double r=1+5.*s/(h-1);
                int y=s+1;
                if(s>0)branch(rx(a,1+5.*(s-1)/(h-1)),y,rz(a,1+5.*(s-1)/(h-1)),
                    rx(a,r),y,rz(a,r),RED[2]);
                strip(a,r,y,0,RED[2]);
                strip(a,r,y+1,0,RED[3]);
                if(s%2==1 && s<h-1){
                    strip(a,r,y,2,RED[1]);strip(a,r,y+1,1,RED[3]);
                    for(int d=-1;d<=1;d+=2)dot((int)round(7.5+cos(a)*r-2*d*sin(a)),y+1,
                        (int)round(7.5+sin(a)*r+2*d*cos(a)),RED[4]);
                }
            }
            dot(x,h+1,z,0xd6a485);dot(x,h+2,z,0xffeeca);
        }
        box(7,1,7,2,10,2,RED[1]);
        for(int i=0;i<4;i++){
            double a=i*PI/2+.4;
            branch(8,6,8,rx(a,2.4),11,rz(a,2.4),RED[2]);
            box(rx(a,2.4),12,rz(a,2.4),1,2+i%2,1,0xe3c8a8);
            dot(rx(a,2.4),14+i%2,rz(a,2.4),0xfff4d5);
        }
        if(ripe){
            layer(7.5,10,7.5,2.5,0xc42931);
            layer(7.5,11,7.5,2.5,0xf95f38);
            layer(7.5,12,7.5,1.7,0xffbc58);
            box(7,13,7,2,1,2,0xffdf82);
        }
    }
    private void lotus(boolean ripe,boolean pulling){
        roots(INDIGO,false);
        for(int y=0;y<6;y++)layer(7.5,y,7.5,2.2+y*.6,INDIGO[1]);
        for(int j=0;j<8;j++){
            double a=j*TURN/8;
            for(int row=0;row<6;row++){
                int half=row==5?0:row==0||row>=3?1:2;
                double r=2.5+row*.90;
                strip(a,r,3+row,half,INDIGO[1]);
                strip(a,r,4+row,half,INDIGO[2]);
                strip(a,r,4+row,0,INDIGO[3]);
                if(row==5)strip(a,r,10,0,INDIGO[4]);
            }
            double b=a+PI/8;
            for(int u=0;u<=4;u++){
                double r=3.55+u*(pulling?.24:.55);
                strip(b,r,6+u,u==4?0:1,INDIGO[1]);
                strip(b,r,7+u,u==4?0:1,INDIGO[u==4?4:2]);
            }
        }
        layer(7.5,6,7.5,6.65,INDIGO[1]);layer(7.5,7,7.5,4.2,0x12377a);
        for(int x=4;x<=11;x++)for(int z=4;z<=11;z++){
            double r=hypot(x-7.5,z-7.5);
            if(r>4.05)continue;
            double spin=atan2(z-7.5,x-7.5)+r*1.22;
            int phase=(int)round(8*spin/TURN);
            int c=r<1?0xf3ffff:sin(spin*2)>.2?0x63e6ff:0x238af8;
            dot(x,8,z,glow(c,phase));
            if(pulling && r<3)dot(x,9,z,glow(0x87faff,phase+1));
        }
        if(ripe)for(int k=0;k<3;k++){
            double a=k*TURN/3+.72;
            strip(a,3.2,9,1,0x53b4e4);strip(a,3.2,10,0,0xd8dcff);strip(a,3.2,11,0,0xa69de8);
        }
    }
    private void bell(boolean ripe){
        roots(PLUM,true);
        box(6,10,6,4,6,4,PLUM[1]);
        for(int y=5;y<=12;y++){
            double r=2.3+(12-y)*.64;
            layer(7.5,y,7.5,r,PLUM[y>=10?2:1]);
            if(y<11)layer(7.5,y,7.5,r-1.35,0);
        }
        for(int k=0;k<8;k++){
            double a=TURN*k/8+PI/8;
            for(int i=0;i<8;i++){
                double r=2.4+i*.65;
                strip(a,r,12-i,1,PLUM[2]);strip(a,r,12-i,0,PLUM[3]);
            }
            strip(a,6.9,4,1,PLUM[4]);
            strip(a,6.9,3,0,glow(0xff99d1,k));
            int x=rx(a,3.25),z=rz(a,3.25),end=3+k%2;
            box(x,end,z,1,12-end,1,PLUM[2]);
            dot(x,end,z,glow(0xffb1cb,k));
        }
        if(ripe){
            box(7,3,7,2,8,2,0xd76aa4);
            layer(7.5,3,7.5,2.15,0xad4f89);
            layer(7.5,2,7.5,2.15,glow(0xff90b5,5));
            box(7,0,7,2,2,2,0xffceac);
        }
    }
}
