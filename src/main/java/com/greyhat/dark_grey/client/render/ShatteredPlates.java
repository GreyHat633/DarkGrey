package com.greyhat.dark_grey.client.render;

/** 粉碎骸骨套。象牙骨片、暗金固定环、冰蓝魂火。坐标以各自的关节为原点。 */
final class ShatteredPlates {
    private static final int DARK=0x171522, STEEL=0x302c39, EDGE=0x504858, GOLD=0xb38743, LIGHT=0xf0ca78;
    private static final int BONE=0xd9c8a4, IVORY=0xffefd0, ROOT=0x89745f, SHADE=0xaf9978;
    private static final int BLUE=0x1960ad, ICE=0x4fd7ff, SOUL=0xd7fcff;

    private ShatteredPlates() {}

    static void build(int slot, FacetMesh center, FacetMesh left, FacetMesh right) {
        switch (slot) {
            case 0: helmet(center); break;
            case 1:
                ribs(center);
                shoulder(left,1);
                shoulder(right,-1);
                break;
            case 2:
                center.box(STEEL,-4.42,9.7,-2.55,8.84,2.66,5.1);
                center.box(GOLD,-4.56,10.21,-2.66,9.12,.61,5.32);
                center.box(ROOT,-1.46,9.93,-2.9,2.92,2.17,5.8);
                jewel(center,0,11,-3.07,.82);
                leg(left,1);
                leg(right,-1);
                break;
            case 3:
                greave(left,1);
                greave(right,-1);
                break;
        }
    }

    // 横截面为菱形，沿骨刺的生长方向收尖。折面明暗在构建时确定。
    private static void fang(FacetMesh m,int rgb,double x,double y,double z,double w,
        double tx,double ty,double tz) {
        m.face(rgb,x-w,y,z, x,y,z-w, tx,ty,tz, tx,ty,tz);
        m.face(FacetMesh.shade(rgb,1.08),x,y,z-w, x+w,y,z, tx,ty,tz, tx,ty,tz);
        m.face(FacetMesh.shade(rgb,.68),x+w,y,z, x,y,z+w, tx,ty,tz, tx,ty,tz);
        m.face(FacetMesh.shade(rgb,.82),x,y,z+w, x-w,y,z, tx,ty,tz, tx,ty,tz);
    }

    private static void jewel(FacetMesh m,double x,double y,double z,double r) {
        m.box(BLUE,x-r*.60,y-r,z,r*1.2,2*r,.28);
        m.box(ICE,x-r*.85,y-r*.52,z-.09,1.7*r,1.04*r,.26);
        m.box(SOUL,x-.20*r,y-.67*r,z-.16,.40*r,1.25*r,.2);
    }

    private static void helmet(FacetMesh m) {
        m.box(DARK,-4.47,-8.56,-4.48,8.94,8.74,8.96);
        m.box(SHADE,-4.63,-8.38,-4.64,9.26,2.93,9.28);
        m.box(BONE,-4.28,-8.82,-4.71,8.56,2.28,9.42);
        m.box(IVORY,-2.58,-9.02,-4.83,5.16,1.13,9.66);
        m.box(GOLD,-.58,-9.1,-4.96,1.16,2.62,9.92);
        jewel(m,0,-7.12,-5.25,.98);
        m.box(BONE,-.68,-6.42,-4.97,1.36,2.97,.53);
        m.box(IVORY,-.42,-6.05,-5.05,.84,1.92,.52);
        m.box(ROOT,-2.85,-2.86,-4.86,5.7,1.02,.64);
        for (int s : new int[]{-1,1}) {
            // 两块斜眉压在空眼窝上，保留鼻腔和牙间的深色缝隙。
            m.box(IVORY,2.72*s-1.69,-6.15,-5.04,3.38,.74,.62);
            m.box(BONE,1.32*s-.84,-5.82,-5.08,1.68,.89,.7);
            m.box(BLUE,2.33*s-1.39,-4.64,-4.65,2.78,1.17,.27);
            m.box(ICE,2.21*s-1.07,-4.53,-4.77,2.14,.64,.21);
            m.box(SOUL,1.94*s-.31,-4.62,-4.86,.62,.88,.18);
            m.box(SHADE,s*4.13-.69,-5.43,-4.74,1.38,4.15,9.48);
            m.box(BONE,s*3.36-1.08,-3.61,-4.99,2.16,1.54,1.25);
            m.box(GOLD,s*4.7-.54,-4.66,-2.52,1.08,1.42,4.8);
            for (int i=0;i<3;i++) {
                double h=i==2 ? 2.22 : i==0 ? 1.7 : 1.31;
                m.box(i==2?IVORY:BONE,s*(.47+i*.93)-.36,-2.42,-5.08,.72,h,.8);
            }
            m.box(ROOT,4.88*s-.94,-7.91,-2.12,1.88,2.33,3.36);
            m.box(LIGHT,5.44*s-.87,-8.25,-2.09,1.74,1.0,3.17);
            fang(m,BONE,s*5.43,-7.98,-.46,1.46,s*6.93,-11.31,1.69);
            fang(m,ICE,s*5.19,-7.84,-1.78,.86,s*5.60,-10.73,-1.08);
            fang(m,IVORY,s*4.46,-7.16,2.6,1.08,s*5.35,-9.41,4.19);
        }
        m.box(ROOT,-2.48,-5.48,4.52,4.96,.55,.32);
        for (int i=0;i<3;i++) m.box(i==0?GOLD:ROOT,-.8,-5.25+1.61*i,4.51,1.6,1.2,.38);
        for (int s : new int[]{-1,1}) {
            m.box(BONE,2.75*s-.68,-5.34,4.64,1.36,2.24,.35);
            m.box(SHADE,2.18*s-.53,-3.28,4.65,1.06,1.54,.33);
            m.box(GOLD,4.81*s-.22,-4.76,-2.67,.44,1.72,5.24);
        }
        m.box(ICE,-.33,-4.94,4.88,.66,.62,.13);
    }

    private static void ribs(FacetMesh m) {
        m.box(DARK,-4.46,-.25,-2.5,8.92,10.42,5);
        m.box(GOLD,-4.62,-.23,-2.69,9.24,.94,5.38);
        for (int i=0;i<4;i++) {
            double w=4.61-i*.24, y=1.02+i*2.04;
            m.box(i%2==0?BONE:SHADE,-.67,y+.34,2.72,1.34,1.72,.56);
            for (int s:new int[]{-1,1}) {
                m.box(ROOT,s*(w-.45)-.65,y,-2.84,1.30,1.38,5.68);
                m.box(BONE,s*(w*.5+.91)-(w-1.82)*.5,y+.28,-3.01,w-1.82,1.03,6.02);
                m.box(i==0?IVORY:BONE,s*1.58-1.09,y+.87,-3.13,2.18,.86,6.26);
                m.box(SHADE,s*1.14-.49,y+1.47,-3.15,.98,.43,.66);
            }
        }
        m.box(ROOT,-.54,1,-3.21,1.08,8.82,6.42);
        m.box(IVORY,-.26,4.31,-3.35,.52,4.83,.48);
        m.box(GOLD,-1.45,2.04,-3.32,2.90,2.85,.63);
        m.box(STEEL,-1.11,2.23,-3.45,2.22,2.48,.32);
        jewel(m,0,3.47,-3.66,1.15);
        m.box(GOLD,-4.34,9.38,-2.77,8.68,.49,5.54);
    }

    private static void shoulder(FacetMesh m,int s) {
        m.box(STEEL,-2.37,-2.4,-2.41,4.74,11.86,4.82);
        m.box(ROOT,s*.52-2.92,-2.61,-2.93,5.84,3.02,5.86);
        m.box(BONE,s*.66-2.86,-3.08,-3,5.72,2.3,6);
        m.box(GOLD,s*.63-2.94,-.84,-3.08,5.88,.62,6.16);
        for(int i=-1;i<=1;i++) {
            fang(m,i==0?IVORY:SHADE,s*2.1,-2.6,i*1.74,1.14,s*(i==0?4.18:3.63),i==0?-5.41:-4.63,i*2.37);
        }
        m.box(DARK,s*1.24-1.29,-2.44,-3.12,2.58,1.23,.56);
        m.box(ICE,s*1.24-.59,-2.26,-3.24,1.18,.74,.33);
        m.box(SHADE,s*.34-2.59,.13,-2.69,5.18,1.18,5.38);
        m.box(EDGE,-2.44,2.28,-2.48,4.88,.82,4.96);
        m.box(GOLD,-2.53,5.58,-2.58,5.06,.53,5.16);
        for(int i=-1;i<=1;i++) m.box(i==0?IVORY:SHADE,i*1.46-.48,6.06,-2.63,.96,2.97,5.26);
        m.box(ROOT,-2.5,8.94,-2.53,5,.58,5.06);
    }

    private static void leg(FacetMesh m,int s) {
        m.box(STEEL,s*.18-2.16,-.2,-2.31,4.32,6.58,4.62);
        m.box(ROOT,s*.26-2.22,.39,-2.47,4.44,.82,4.94);
        for(int i=0;i<3;i++) {
            m.box(i==0?BONE:SHADE,s*1.84-.87,.55+1.51*i,-2.59,1.74,1.15,5.18);
        }
        m.box(BONE,s*.17-.67,.63,-2.57,1.34,3.49,.47);
        m.box(GOLD,s*.17-1.59,4.24,-2.54,3.18,.77,5.08);
        m.box(SHADE,s*.23-1.79,4.68,-2.72,3.58,1.59,5.44);
        jewel(m,s*.25,5.38,-2.98,.73);
    }

    private static void greave(FacetMesh m,int s) {
        m.box(DARK,s*.22-2.19,6.32,-2.36,4.38,5.87,4.72);
        m.box(GOLD,s*.23-2.26,6.43,-2.52,4.52,.61,5.04);
        m.box(BONE,s*.20-.78,7.09,-2.63,1.56,3.54,5.26);
        m.box(SHADE,s*1.85-.62,7.17,-2.51,1.24,3.31,5.02);
        m.box(ROOT,s*.24-2.25,10.13,-3.08,4.50,1.79,5.77);
        for(int i=-1;i<=1;i++) {
            double x=s*.26+i*1.36;
            m.box(i==0?IVORY:BONE,x-.55,10.28,-3.51,1.10,1.37,1.21);
        }
        m.box(EDGE,s*.24-2.26,11.79,-3.43,4.52,.53,6.11);
    }
}
