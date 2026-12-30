package com.greyhat.dark_grey.client.render;

import static com.greyhat.dark_grey.client.render.ForgeParts.*;
import static com.greyhat.dark_grey.client.render.FacetMesh.shade;

/** Models share fittings and grip units, not a billboard or an extruded inventory icon. */
final class ArsenalModels {
    private final ForgeParts b=new ForgeParts();
    final FacetMesh body=b.mesh;
    final WeaponMotion.Kind kind;
    final String id;
    int accent=0xffc45a;
    double size=.089,third=.079,roll=8,yaw=24,glowY,glowZ,glowR;
    double stringX,stringY;

    ArsenalModels(String id) {
        this.id=id;
        kind=WeaponMotion.kind(id);
        switch(kind) {
            case HAMMER: hammer();break;
            case SCYTHE: scythe();break;
            case STAFF: staff();break;
            case LANCE: lance();break;
            case BOW: bow();break;
            case SWORD: sword();break;
            default:throw new IllegalArgumentException(id);
        }
    }
    private void glow(int light,double y,double z,double r) {
        accent=light;glowY=y;glowZ=z;glowR=r;
    }
    private void hammer() {
        boolean meteor="meteor".equals(id);
        size=meteor?.101:.097;third=.085;roll=14;yaw=28;
        int basalt=meteor?0x532427:0x403648, iron=meteor?0x884534:0x544c68;
        int fire=meteor?0xff6424:0xffa31a,copper=meteor?0xba5940:0xdc8242;
        b.band(INK,-6,.63,19);
        b.grip(-4.37,4.06,.63,meteor?0x542536:0x702731,copper);
        b.shaft(iron,4.13,9.96,.72,1.1);
        for(int i=0;i<3;i++)b.band(i==1?fire:copper,5.48+i*1.26,.89+i*.11,.25);
        b.shaft(copper,-6.39,-5,.35,.97);
        b.stone(fire,0,-6,0,.52,.68,.59);
        double y=11.9;
        for(int s=-1;s<=1;s+=2) {
            // The mantle has two flat striking faces. Meteor has a poll and a volcanic pick.
            double bulk=meteor&&s<0?2.23:3.13;
            b.rod(basalt,0,y,0,4.03*s,y,0,3.02,bulk);
            b.rod(iron,s*1.3,y,0,s*2.75,y,0,3.16,bulk+.26);
            b.rod(copper,s*2.54,y,0,s*2.92,y,0,bulk+.34,bulk+.25);
            b.rod(fire,s*3.08,y,0,s*3.55,y,0,bulk+.18,bulk+.15);
            if(meteor && s<0) {
                b.rod(iron,-3.82,y,0,-5.47,y+.43,0,2.48,1.40);
                b.rod(copper,-5.42,y+.43,0,-7.58,y-.6,0,1.47,.02);
                b.rod(fire,-4.4,y+1.54,.35,-6.4,y+.5,.62,.32,.06);
            } else {
                b.rod(INK,3.64*s,y,0,4.9*s,y,0,3.41,3.48);
                b.rod(iron,4.84*s,y,0,5.71*s,y,0,3.5,3.03);
                b.rod(copper,5.69*s,y,0,5.95*s,y,0,2.69,2.60);
                b.rod(INK,5.91*s,y,0,6.07*s,y,0,2.12,2.06);
                b.rod(fire,6.04*s,y,0,6.15*s,y,0,1.39,.97);
            }
            for(int face=-1;face<=1;face+=2) {
                b.rod(EMBER,.42*s,y+.53,face*2.99,s*1.94,y+1.25,face*2.96,.21,.095);
                b.rod(fire,.49*s,y-.53,face*2.99,2.34*s,y-1.52,face*2.72,.19,.062);
                b.stone(copper,1.88*s,y+.11,face*3,.26,.27,.28);
            }
            b.rim(0,y,3.01*s,1.36,1.65,.23,copper,8);
            b.stone(EMBER,0,y,s*3.01,1.24,1.4,.61);
            b.stone(fire,0,y+.08,s*3.43,.63,.93,.29);
            b.stone(WHITE,0,y+.14,s*3.69,.22,.54,.10);
            b.rod(iron,.57*s,y+2.5,0,1.46*s,y+(meteor?4.9:3.58),0,.78,.12);
        }
        b.band(copper,y+2.84,.97,.49);
        glow(fire,y,3.85,1.34);
    }
    private void scythe() {
        boolean ice="helium_flash".equals(id);
        size=.079;third=.072;roll=-4;yaw=33;
        int trim=ice?GOLD:0x99353e,metal=ice?0x5245b0:0x42152c;
        int core=ice?0xbd69fc:0xd82731,edge=ice?0x77f2ff:0xff6951;
        b.shaft(metal,-9,17,.51,.61);
        b.grip(-4.6,4.2,.60,ice?0x412784:0x452432,trim);
        for(double y:new double[]{-8.6,-6.2,5.1,9.5,12.9,15.5}) b.band(trim,y,.79,.44);
        b.shaft(trim,-10.34,-8.54,.05,.81);
        b.stone(core,0,16.32,0,1.38,1.62,1.07);
        double x=1.62,y=16.37,r=.19;
        for(int i=1;i<=22;i++) {
            double t=i/22.,u=1.62-16.8*t,v=16.37+3.5*Math.sin(t*Math.PI)-6.53*t*t*t;
            double R=(.29+1.89*Math.sin(Math.PI*Math.pow(t,.68)))*Math.min(1,(1-t)*6);
            // Diamond-section crescent: heavy back, coloured inset and a keen, tapering inner edge.
            for(int s=-1;s<=1;s+=2) {
                double z=s*.38*r,Z=s*.38*R;
                b.mesh.face(shade(metal,.84+.32*t),x,y+r,0,u,v+R,0,u,v+.28*R,Z,x,y+.28*r,z);
                b.mesh.face(i%3==0?shade(core,1.27):core,x,y+.28*r,z,u,v+.28*R,Z,
                    u,v-.46*R,Z*.84,x,y-.46*r,z*.84);
                b.mesh.face(edge,x,y-.46*r,z*.84,u,v-.46*R,Z*.84,u,v-R,0,x,y-r,0);
                if(i%3==0) b.stone(ice?WHITE:EMBER,u,v+.26*R,Z,.082,.165,.065);
            }
            if(!ice && i%4==0 && i<19) b.rod(INK,u,v+R-.42,0,u-1.58,v+R+.89,0,.57,.02);
            x=u;y=v;r=R;
        }
        b.rim(0,16.33,0,1.74,1.74,.28,trim,12);
        for(int s=-1;s<=1;s+=2) {
            b.stone(trim,0,16.33,s*1.05,1.05,1.24,.4);
            b.stone(edge,0,16.33,s*1.4,.47,.74,.17);
            b.rod(trim,.29*s,13.27,0,2.2*s,16.01,0,.22,.45);
        }
        b.rod(trim,1.31,16.13,0,ice?3.6:4.6,15.15,0,.66,.07);
        glow(edge,16.33,1.61,.96);
    }
    private void bow() {
        boolean cycle="law_of_cycles".equals(id),rainbow="rainbow_bow".equals(id);
        size=.093;third=.078;roll=6;yaw=44;
        int frame=cycle?0xffe9dd:rainbow?0xad447d:0xbb843a;
        int gem=cycle?0xff8eb5:rainbow?0xff7bce:0x69d7ff;
        b.grip(-2.14,2.14,.58,cycle?0x793752:rainbow?0x682457:0x273652,GOLD);
        int[] spectrum={0xff71b7,0xffbe72,0xf8ee8b,0x9af89b,0x77f6ef,0x8b8afb,0xcf82ff};
        for(int s=-1;s<=1;s+=2) {
            double x=0,y=2.0*s;
            for(int i=1;i<=9;i++) {
                double t=i/9.,u=rainbow?5.3*(1-Math.cos(.5*Math.PI*t)):
                    cycle?4.98*t*t+.89*Math.sin(2*Math.PI*t):3.58*t*t+1.24*Math.sin(2.7*Math.PI*t);
                double v=(2.0+(cycle?11.6:rainbow?9.63:10.7)*t)*s;
                double r=.99-.54*t;
                b.rod(frame,x,y,0,u,v,0,r+.07,r);
                b.rod(rainbow?spectrum[(i-1)%7]:cycle?0xffbd98:IVORY,x-.55,y,.12,u-.55,v,.12,r*.40,r*.39);
                if(i==2||i==6) {
                    b.stone(GOLD,u,v,0,1.09,1.22,.87);
                    for(int f=-1;f<=1;f+=2)b.stone(gem,u,v,f*.68,.48,.7,.45);
                    b.rod(frame,u-.62,v,0,u-(cycle?2.81:1.68),v+s*(cycle?3.36:1.96),0,.53,.01);
                }
                if(rainbow) {
                    for(int f=-1;f<=1;f+=2)
                        b.rod(spectrum[(i-1)%7],x,y,f*(r+.04),u,v,f*r,.31,.26);
                } else if(!cycle && i==4) {
                    for(int n=0;n<3;n++) {
                        b.rod(n==0?GOLD:IVORY,u-.13,v+.37*n*s,0,u-2.41+n*.55,v+s*(1.8+n*.67),0,.51,.025);
                    }
                    b.stone(gem,u,v,.88,.49,.83,.31);
                }
                if(cycle && i==3) b.rim(u-1.05,v,0,1.39,1.69,.17,GOLD,12);
                x=u;y=v;
            }
            b.rod(GOLD,x,y,0,x-.67,y+s*1.51,0,.53,.015);
            stringX=x;stringY=Math.abs(y);
        }
        accent=gem;
    }
    private void sword() {
        boolean red="red_sun".equals(id),clock="suspended_clockhand".equals(id);
        boolean thorn="eternal_punishment".equals(id),pole="polarity".equals(id);
        int trim=red?0xff9434:pole?STEEL:GOLD;
        int stone=red?0xffe159:pole?0x8fc8fa:clock?0xffdf91:thorn?0xffefb2:0xffb334;
        size=thorn?.083:.092;third=thorn?.082:.076;
        b.grip(-4.15,3.14,.56,red?0x9c3432:thorn?0x784226:0x302b42,trim);
        b.stone(trim,0,-4.67,0,.79,.94,.75);
        b.quillons(pole?INK:0x683c2b,trim,stone,3.68,clock?3.91:3.40,red?2.31:1.14);
        if(pole) {
            for(int s=-1;s<=1;s+=2) {
                int c=s>0?0x3288ff:0xe7344c;
                b.rod(INK,.73*s,3.66,0,.73*s,18.84,0,.86,.69);
                b.rod(c,.74*s,4.08,0,.74*s,18.35,0,.92,.73);
                b.rod(STEEL,.74*s,18.35,0,0,20.2,0,.78,.02);
                for(int f=-1;f<=1;f+=2) {
                    b.rod(shade(c,1.5),.74*s,4.48,.87*f,.74*s,18,.68*f,.16,.08);
                    b.mesh.box(WHITE,.74*s-.35,16,.76*f-.05,.70,.16,.10);
                    if(s<0)b.mesh.box(WHITE,.74*s-.08,15.75,.76*f-.05,.16,.73,.1);
                }
            }
        } else if(clock) {
            b.blade(0x353043,GOLD,0x141225,3.4,1.21,.38,8,.81,.31,16,.61,.26,18.6,1.09,.29,23,0,0);
            b.rim(0,5.82,0,2.32,2.32,.28,GOLD,24);
            for(int i=0;i<12;i++) {
                double a=i*TAU/12;
                b.rod(SUN,Math.cos(a)*2.13,5.82+Math.sin(a)*2.13,0,
                    Math.cos(a)*2.74,5.82+Math.sin(a)*2.74,0,.16,.13);
            }
            b.rod(GOLD,0,5.84,.42,-1.46,6.69,.42,.28,.03);
            b.rod(IVORY,0,5.84,.47,.65,7.72,.47,.19,.035);
            b.stone(SUN,0,5.84,0,.55,.64,.63);
            for(int i=0;i<8;i++)b.band(GOLD,8.5+i*1.06,.37,.16);
        } else if(thorn) {
            b.blade(0xbf702f,SUN,0xffeca0,3.5,1.02,.46,7,.73,.39,20,.58,.27,24,0,0);
            for(int s=-1;s<=1;s+=2)for(int i=0;i<6;i++) {
                double u=4.55+2.78*i,w=(2.69-i*.23)*s;
                b.rod(GOLD,.42*s,u,0,w,u+1.64,.13*s,.51,.29);
                b.rod(WHITE,w,u+1.64,.13*s,w*1.32,u+3.55,.11*s,.31,0);
                b.rod(SUN,w,u+1.62,0,.42*s,u+3.17,0,.25,.16);
            }
        } else {
            b.blade(red?0xe03b24:0x393655,red?0xffc045:SUN,red?0xffb428:INK,
                3.59,1.50,.48,5.95,1.96,.55,16.3,1.57,.49,19.02,1.22,.31,21.94,0,0);
            for(int s=-1;s<=1;s+=2) {
                b.rod(red?0xffef7b:GOLD,0,5.19,s*.55,0,19.83,s*.29,.26,.07);
                for(int i=0;i<5;i++) {
                    double y=5.41+i*2.42;
                    if(red) b.rod(i%2==0?0xff6123:0xffbc39,s*1.4,y,0,s*(2.49-i*.11),y+2.5,0,.62,0);
                    else b.stone(i%2==0?SUN:GOLD,0,y,s*.56,.34,.58,.15);
                }
            }
        }
        glow(stone,3.68,1.19,.7);
    }

    private void lance() {
        size=.078;third=.074;roll=5;yaw=20;
        b.shaft(0x80402b,-11,16,.46,.62);
        b.grip(-3,3,.59,0x522435,GOLD);
        for(int i=0;i<6;i++) b.band(i%2==0?SUN:GOLD,4.25+i*1.41,.72,.32);
        b.shaft(GOLD,-12.8,-10.83,0,.75);
        b.blade(0xff9c28,SUN,0xe03c15,13.2,.86,.51,17.5,1.47,.53,25.6,0,0);
        b.rim(0,14.05,0,2.51,2.51,.41,GOLD,16);
        for(int i=0;i<10;i++){
            double a=TAU*i/10;
            b.rod(EMBER,Math.cos(a)*2.41,14.05+Math.sin(a)*2.41,0,
                Math.cos(a+.23)*3.61,14.05+Math.sin(a+.23)*3.61,0,.48,.02);
        }
        b.stone(EMBER,0,14.05,0,1.82,1.82,1.28);
        b.stone(WHITE,0,14.05,0,1.07,1.07,1.64);
        glow(SUN,14.05,1.67,1.48);
    }
    private void staff() {
        boolean bone="shattered_bone_staff".equals(id),meteor="bone_meteor_star".equals(id),
            fire="charred_fire_staff".equals(id),voidStaff="erebus".equals(id),
            sol="solar_ray".equals(id),atom="nuclear_martyr".equals(id);
        int metal=bone||meteor?BONE:fire?0x68422b:voidStaff?0x574265:sol?GOLD:0xb88f42;
        int trim=bone||meteor?IVORY:fire?EMBER:voidStaff?0x9763d1:SUN;
        int jewel=bone?0x89f0cb:meteor?0xfe4612:fire?0xffba30:voidStaff?0xb268ff:sol?0xff9c1c:0x9cfe27;
        size=.089;third=.077;roll=7;
        b.shaft(sol?0xc77334:atom?0x224e36:INK,-6.5,13.23,.51,.61);
        b.grip(-3.22,3.07,.59,voidStaff?0x634474:fire?0x745040:0x523749,metal);
        for(int f=-1;f<=1;f+=2) {
            b.rod(metal,.26,4.74,.49*f,-.26,9.97,.49*f,.12,.14);
            b.stone(trim,0,10.94,.73*f,.32,.56,.11);
        }
        b.stone(metal,0,-6.24,0,.79,1,.76);
        for(double y:new double[]{-5.54,4.12,10.09,11.32})b.band(metal,y,.75,.43);
        b.shaft(metal,11.8,13.2,.72,1.16);
        if(bone || meteor) {
            for(int i=0;i<4;i++) {
                double a=TAU*i/4+(bone?.3:.78),c=Math.cos(a),s=Math.sin(a);
                b.rod(BONE,c*.44,12,s*.44,c*1.84,14.48,s*1.84,.63,.69);
                b.rod(IVORY,c*1.84,14.48,s*1.84,c*2.13,16.25,s*2.13,.72,.47);
                b.rod(WHITE,c*2.13,16.25,s*2.13,c*(bone?2.63:1.05),17.65,s*(bone?2.63:1.05),.53,.05);
            }
            if(!bone) {
                b.rim(0,15.85,0,2.67,2.42,.4,0x784631,10);
                b.stone(0xa32d15,0,15.83,0,1.92,1.95,1.68);
                b.rod(BONE,0,12.89,0,0,10.44,0,1.37,.61);
                for(int f=-1;f<=1;f+=2) {
                    b.rod(BONE,.78*f,12.71,0,3.13*f,16.13,0,.72,.12);
                    b.stone(EMBER,f*2.27,15.79,.88,.44,.67,.37);
                    b.stone(SUN,0,16.19,1.82*f,.49,.65,.27);
                }
            } else {
                b.rod(IVORY,-.3,12.4,.64,-.71,16.07,.9,.21,.06);
                for(int i=0;i<3;i++) b.band(IVORY,8.36+i*.41,.89,.19);
            }
            for(int s=-1;s<=1;s+=2)b.stone(jewel,0,15.83,(bone?.42:1.33)*s,bone?.52:.94,1.1,.51);
            glow(jewel,15.83,bone?.94:1.84,1.2);
        } else if(fire) {
            b.stone(0xe04413,0,14.34,0,1.72,2.3,1.63);
            for(int i=0;i<7;i++){
                double a=TAU*i/7,c=Math.cos(a),s=Math.sin(a),h=15.28+(i%3)*1.15;
                b.rod(metal,c*.85,12.16,s*.85,c*1.96,14.32,s*1.96,.59,.4);
                b.rod(i%2==0?EMBER:jewel,c*1.77,14,s*1.77,c*1.66+.7,h,s*1.63,.61,.005);
            }
            b.rod(SUN,0,15,0,.58,18.38,0,1.31,.01);
            glow(WHITE,15.1,1.85,1.31);
        } else {
            b.rim(0,15.1,0,2.55,2.55,.49,metal,16);
            b.stone(shade(jewel,.75),0,15.1,0,1.92,1.92,1.57);
            if(sol) {
                b.rim(0,15.1,0,4,4,.14,SUN,32);
                for(int i=0;i<4;i++) {
                    double a=i*TAU/4,x=Math.cos(a),y=Math.sin(a);
                    b.rim(x*3.46,15.1+y*3.46,0,1.34,1.34,.21,GOLD,16);
                    b.stone(EMBER,x*3.46,15.1+y*3.46,0,.87,.87,.77);
                    b.rod(SUN,x*4.47,15.1+y*4.47,0,x*5.65,15.1+y*5.65,0,.49,.015);
                }
            } else if(atom) {
                for(int i=0;i<3;i++){
                    double a=TAU*i/3+.51,x=Math.cos(a),y=Math.sin(a);
                    b.rod(0x425444,x*2.19,15.1+y*2.19,0,x*3.39,15.1+y*3.39,0,.65,1.1);
                    b.stone(trim,x*3.26,15.1+y*3.26,0,.74,.91,1.12);
                }
                for(int i=0;i<4;i++)b.band(0x70f232,5.51+i*1.24,.62,.41);
            } else {
                for(int i=0;i<8;i++){
                    double a=TAU*i/8;
                    b.rod(INK,2.26*Math.cos(a),15.1+2.26*Math.sin(a),0,4.21*Math.cos(a+.41),
                        15.1+4.21*Math.sin(a+.41),0,.69,.05);
                }
            }
            for(int s=-1;s<=1;s+=2) {
                b.stone(jewel,0,15.1,s*1.2,1.2,1.37,.68);
                b.stone(voidStaff?INK:WHITE,0,15.1,s*1.82,voidStaff?.28:.48,.89,.29);
            }
            glow(jewel,15.1,2.14,1.48);
        }
    }
}
