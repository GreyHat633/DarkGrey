package com.greyhat.dark_grey.client.render;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.client.event.KingdomChargeInput;
import static com.greyhat.dark_grey.network.WeaponBurstMessage.*;
import static com.greyhat.dark_grey.client.render.AstralFx.ease;

/** Local shoulder/wrist tracks. Client interpolates the poses, never the hit or movement rules. */
public final class WeaponMotion {
    enum Kind { ASH, KATANA, SWORD, HAMMER, SCYTHE, STAFF, LANCE, GUN, BOW, ORB }
    private static final Map<EntityPlayer,Motion> TRACKS=new WeakHashMap<>();
    private static final class Motion {
        final double[] frame=new double[14];
        int action,stance,slot,attackLength,stanceLength;
        double attacked=-1000,entered=-1000,run,use,guard,ready,held,last=-1000;
        String weapon;
        boolean casting;
    }
    static Kind kind(String id) {
        if(id==null) return null;
        switch(id) {
            case "ash_and_black": return Kind.ASH;
            case "frost_chord": case "eternal_tide": return Kind.KATANA;
            case "bone_crusher": case "mantle_collapse": case "meteor": return Kind.HAMMER;
            case "helium_flash": case "calamity_scythe": return Kind.SCYTHE;
            case "solar_flare_lance": return Kind.LANCE;
            case "charred_fire_staff": case "shattered_bone_staff": case "bone_meteor_star":
            case "erebus": case "solar_ray": case "nuclear_martyr": return Kind.STAFF;
            case "red_sun": case "suspended_clockhand": case "polarity": case "eternal_punishment":
            case "beyond_star": return Kind.SWORD;
            case "rainbow_bow": case "itanis": case "law_of_cycles": return Kind.BOW;
            case "bone_splasher": case "bone_cannon": case "wolfsbane_m271": case "slag_eruptor":
            case "helios_blast_gun": return Kind.GUN;
            case "hydrothermal_vent": case "underground_sun": return Kind.ORB;
            default: return null;
        }
    }
    // The item and the player's arms must opt in together, including on remote players.
    static boolean customHeld(String id) {
        return customHeld(id,kind(id));
    }
    private static boolean customHeld(String id,Kind k) {
        return k==Kind.ASH || k==Kind.KATANA || k==Kind.GUN || "bone_crusher".equals(id);
    }
    static String id(EntityPlayer p) {
        ItemStack s=p.getCurrentEquippedItem();
        return s!=null && s.getItem() instanceof IRPGItemContainer?((IRPGItemContainer)s.getItem()).getRpgItemId():null;
    }
    private static Motion track(EntityPlayer p,String weapon) {
        Motion m=TRACKS.get(p);
        if(m==null || m.slot!=p.inventory.currentItem || !weapon.equals(m.weapon)) {
            m=new Motion(); m.slot=p.inventory.currentItem;m.weapon=weapon;TRACKS.put(p,m);
        }
        return m;
    }
    private static double time(EntityPlayer p){return p.ticksExisted+FrostEffects.partial;}
    static void observe(Entity e,int action,int length) {
        if(!(e instanceof EntityPlayer) || e==Minecraft.getMinecraft().thePlayer) return;
        EntityPlayer p=(EntityPlayer)e;
        if(!"ash_and_black".equals(id(p))) return;
        if(action>READY) { attack(p,action,action==RUSH?length+3:length); return; }
        Motion m=track(p,"ash_and_black");
        m.entered=time(p);m.stance=action;m.stanceLength=length;
    }
    static void attack(EntityPlayer p,int action,int length) {
        Motion m=track(p,"ash_and_black");
        m.action=action;m.attacked=time(p);m.attackLength=Math.max(1,length);
    }
    public static void dash(EntityPlayer p) { attack(p,RUSH,7); }
    static double charge(EntityPlayer p) {
        if(p==null) return 0;
        Motion m=TRACKS.get(p);
        if(m!=null && m.action==COLLAPSE && time(p)-m.attacked<10)
            return 1-ease((time(p)-m.attacked-3)/7);
        if(p==Minecraft.getMinecraft().thePlayer) return KingdomChargeInput.INSTANCE.percent()/100.;
        if(m==null || m.stance!=WIND || time(p)-m.entered>m.stanceLength+1200) return 0;
        return Math.max(0,Math.min(1,(4+time(p)-m.entered)/Math.max(1,m.stanceLength)));
    }
    static double riftLight(EntityPlayer p) {
        Motion m=p==null?null:TRACKS.get(p);
        return m==null?0:ease(m.ready);
    }

    static double swing(EntityPlayer p) {
        if(p==null)return 0;
        Motion m=TRACKS.get(p);
        if(m==null)return 0;
        double f=(time(p)-m.attacked)/Math.max(1,m.attackLength);
        return f>0 && f<1?Math.sin(Math.PI*f):0;
    }
    static double pull(EntityPlayer p) {
        if(p==null || !p.isUsingItem()) return 0;
        return ease((p.getItemInUseDuration()+FrostEffects.partial)/19.);
    }

    // Weight, torso, right XYZ, left XYZ, local roll/yaw, grip XY, scabbard, wrist.
    private static void layer(double[] v,double a,double yaw,double rx,double ry,double rz,
        double lx,double ly,double lz,double roll,double turn,double x,double y,double wrist) {
        if(a<=0)return;
        double w=1-a;
        v[0]=1-w*(1-v[0]);v[1]=w*v[1]+a*yaw;
        v[2]=w*v[2]+a*rx;v[3]=w*v[3]+a*ry;v[4]=w*v[4]+a*rz;
        v[5]=w*v[5]+a*lx;v[6]=w*v[6]+a*ly;v[7]=w*v[7]+a*lz;
        v[8]=w*v[8]+a*roll;v[9]=w*v[9]+a*turn;
        v[10]=w*v[10]+a*x;v[11]=w*v[11]+a*y;v[13]=w*v[13]+a*wrist;
    }
    static double[] pose(EntityPlayer p) {
        if(p==null || p.isPlayerSleeping())return null;
        String name=id(p);
        Kind kind=kind(name);
        if(!customHeld(name,kind)) { if(!TRACKS.isEmpty())TRACKS.remove(p);return null; }
        Motion m=track(p,name);
        double now=time(p),dt=now-m.last;
        boolean local=p==Minecraft.getMinecraft().thePlayer;
        int stance=m.stance;
        if(kind==Kind.ASH) {
            if(local) stance=KingdomHud.INSTANCE.guarding(p)?BLOCK:KingdomHud.INSTANCE.locked(p)?READY:
                KingdomChargeInput.INSTANCE.visible()?WIND:REST;
            else if(now-m.entered>m.stanceLength+(stance==WIND?1200:0)) stance=REST;
        }
        boolean use=kind==Kind.ASH?stance==WIND:p.isUsingItem();
        boolean run=p.isSprinting()&&!p.isRiding()&&!p.isSneaking()&&!use;
        if(dt>5 || dt<0) {
            m.run=run?1:0;m.use=use?1:0;
            m.guard=stance==BLOCK?1:0;m.ready=stance==READY?1:0;
            dt=0;
        }
        m.guard=Math.min(1,Math.max(0,m.guard+(stance==BLOCK?dt/1.65:-dt/2.8)));
        m.ready=Math.min(1,Math.max(0,m.ready+(stance==READY?dt:-dt)/3.));
        m.last=now;
        m.run=Math.min(1,Math.max(0,m.run+(run?dt:-dt)/4));
        m.use=Math.min(1,Math.max(0,m.use+(use?dt:-dt)/4));
        if(use!=m.casting){m.held=now;m.casting=use;}
        double[] v=m.frame;
        java.util.Arrays.fill(v,0);
        double stride=Math.sin(p.limbSwing*.67),sprint=ease(m.run),lift=ease(m.use);
        double swing=p.getSwingProgress(FrostEffects.partial);
        if(sprint>0) {
            boolean heavy=kind==Kind.HAMMER || kind==Kind.SCYTHE;
            layer(v,sprint,heavy?-16:-10,-49+stride*13,heavy?26:16,-23,-41-stride*31,13,8,
                heavy?-7:kind==Kind.ASH?16:12,-12,.02+stride*.055,-.15+.063*Math.abs(stride),heavy?22:51);
        }
        if(kind==Kind.ASH) {
            ash(v,m,now,stance,lift,charge(p),swing);
        } else if(kind==Kind.KATANA) {
            if(lift>0 && "eternal_tide".equals(name)){
                double q=ease((now-m.held)/100.);
                layer(v,lift,-15-9*q,-57-17*q,-22,-5,-63-12*q,31,9,
                    -21-12*q,-16,-.18-.06*q,.10+.07*q,-32-10*q);
            }
        } else {
            if(lift>0) ready(v,kind,lift,now-m.held,p.rotationPitch);
            if(swing>0 && swing<1) strike(v,kind,swing);
        }
        return v[0]>0?v:null;
    }
    private static void ash(double[] v,Motion m,double now,int stance,double lift,double q,double swing) {
        double breathe=Math.sin(now*.17),age=now-m.attacked;
        if(lift>0) {
            // Draw the sword back, then set both hands as the nebula condenses.
            layer(v,lift,-17-16*q,-69-31*q,23+9*q,-16-q*11,-66-11*q,32,7,
                -21+12*q+breathe*1.6,9-20*q,-.08-.12*q,.05+.17*q+.015*breathe,-28-9*q);
        }
        if(m.guard>0) layer(v,ease(m.guard),-18,-88,-32,12,-78,31,6,62,-14,-.38,.43,-53);
        if(m.ready>0) layer(v,.92*ease(m.ready),21,-41,27,-26,-51,12,19,34+breathe*2,-14,.02,-.13,26);
        if(age<0 || age>=m.attackLength) {
            if(swing>0 && swing<1 && age>12 && stance==REST && lift<.02)sweep(v,swing,1);
            return;
        }
        double t=age/m.attackLength;
        if(m.action==RUSH) {
            double k=ease((1-t)/.45);
            layer(v,k,-35,-26,46,-33,-99,11,16,-46+88*ease(t),-21,.11-.17*t,-.21+.10*t,66-40*t);
        } else if(m.action==COLLAPSE) {
            double s=ease((t-.06)/.36);
            layer(v,ease((1-t)/.49),-34+69*s,-113+72*s,26-72*s,-32+49*s,-87+62*s,29,14,
                -10+119*s,-11+38*s,-.28-.39*s,.23-.44*s,-35+56*s);
        } else {
            sweep(v,t,m.action==LEFT?1:-1);
        }
    }

    // Shoulder yaw carries the cut across the body. Keep the elbow near chest
    // height and turn the wrist into the leading edge instead of lifting overhead.
    private static void sweep(double[] v,double t,int side) {
        double weight=ease(t/.19)*ease((1-t)/.33);
        double stroke=ease((t-.17)/.48);
        double reach=Math.sin(Math.PI*stroke);
        double across=side*(1-2*stroke);
        double settle=ease((t-.59)/.33);
        layer(v,weight,10*across,-86-4*across-4*reach,-6+48*across,-3-6*across,
            -42-9*reach,16-13*across,12+6*across,
            -9+10*side,6-56*across,-.52+.50*across,.37+.085*reach-.13*settle,-113-4*reach-4*across+7*side*across);
        // Channel 12 is free on this sword (the katana uses it for its scabbard).
        v[12]=weight;
    }
    private static void ready(double[] v,Kind k,double a,double age,float pitch) {
        double drift=Math.sin(age*.19);
        switch(k) {
            case HAMMER:layer(v,a,-26,-119,26,-16,-93,44,15,-22,-21,-.12,.25,-27);break;
            case BOW:layer(v,a,0,-90+pitch,-6,0,-90+pitch,36,0,-4,3,-.17,.38,0);break;
            case STAFF:case ORB:layer(v,a,13,-94+drift*2,-11,-9,-68,17,15,10+drift*2,11,-.19,.16+.03*drift,-21);break;
            case GUN:layer(v,a,0,-87+pitch,-4,0,-81+pitch,24,4,0,0,0,0,0);break;
            case SCYTHE:layer(v,a,-24,-101,28,-17,-61,28,11,-16,21,-.1,.11,-29);break;
            case LANCE:layer(v,a,23,-85,-8,-4,-46,15,14,17,-19,-.19,.25,-56);break;
            default:layer(v,a,-20,-98,-23,7,-78,28,5,32,-21,-.31,.25,-32);
        }
    }
    private static void strike(double[] v,Kind kind,double t) {
        double a=ease(t/.18)*ease((1-t)/.35),f=ease((t-.24)/.34);
        switch(kind) {
            case HAMMER:
                f=ease((t-.33)/.26);
                layer(v,a,-25+48*f,-151+114*f,12-34*f,-12+23*f,-120+91*f,34,13,
                    -23+75*f,11-17*f,-.08-.24*f,.48-.69*f,-36+75*f);break;
            case SCYTHE:
                layer(v,a,-39+81*f,-89,60-119*f,-34+61*f,-65,24,13,-33+118*f,
                    -33+53*f,.06-.67*f,.13,-32+83*f);break;
            case GUN:layer(v,a,-7,-95,-10,-6,-80,19,6,0,0,0,0,0);break;
            case LANCE:case STAFF:case ORB:
                layer(v,a,19-37*f,-61-38*f,17-28*f,-7,-33,13,12,-8+33*f,
                    -21+9*f,.04-.27*f,.19-.11*f,-29-35*f);break;
            default:layer(v,a,-18+41*f,-119+65*f,26-63*f,-18+35*f,-41,19,8,
                -19+100*f,-13+28*f,.04-.52*f,.33-.43*f,-23+46*f);
        }
    }
}
