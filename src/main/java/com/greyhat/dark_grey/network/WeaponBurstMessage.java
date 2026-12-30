package com.greyhat.dark_grey.network;

import net.minecraft.world.World;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.combat.CycleRain;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** 只传送一次性视觉事件。伤害、击飞、印记仍在服务端原位置结算。 */
public final class WeaponBurstMessage implements IMessage {
    public static final int PILLAR = 0, HIT = 1, CHARGED_HIT = 2, SUN = 3, SHARDS = 4, BONE = 5, WOLF = 6, CYCLE = 7, RAIN = 8, MANTLE = 9, MARTYR = 10;
    public static final int CRUSH = 11, METEOR = 12, STAR = 13, CLOCK = 14, CURSE = 15, FLARE = 16;
    public static final int STASIS=17, KINGDOM_POSE=18;
    public static final int PARRY_GLASS=19, ASH_DETONATION=20, SCYTHE_HIT=21, METEOR_LANDING=22;
    public static final int DEPTH_TRACE=23;
    public static void tracer(World w,net.minecraft.util.Vec3 a,net.minecraft.util.Vec3 b,int mode){
        WeaponBurstMessage m=new WeaponBurstMessage(DEPTH_TRACE,a.xCoord,a.yCoord,a.zCoord,4);
        m.data[0]=(float)(b.xCoord-a.xCoord);m.data[1]=(float)(b.yCoord-a.yCoord);
        m.data[2]=(float)(b.zCoord-a.zCoord);m.data[3]=mode;m.send(w);
    }
    public static final int REST=0, WIND=1, BLOCK=2, READY=3, LEFT=4, RIGHT=5, COLLAPSE=6, RUSH=7;

    /** Observer animation only. Existing HUD and combat packets still drive the wielder. */
    public static void pose(net.minecraft.entity.player.EntityPlayer player,int action,int ticks) {
        if(player.worldObj.isRemote || player.worldObj.playerEntities.size()<2) return;
        WeaponBurstMessage m=new WeaponBurstMessage(KINGDOM_POSE,player.posX,player.posY,player.posZ,0);
        m.caster=player.getEntityId(); m.count=action; m.duration=Math.max(0,Math.min(1200,ticks));
        m.dimension=player.dimension;
        DarkGrey.NETWORK.sendToAllAround(m,new TargetPoint(m.dimension,m.x,m.y,m.z,40));
    }
    public int duration;
    public int[] targets;
    public int caster;
    private static final int BATCH = 32;
    public int dimension, kind, count;
    public double x, y, z;
    public float[] data;

    public WeaponBurstMessage() {}

    private WeaponBurstMessage(int kind, double x, double y, double z, int size) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        data = new float[size];
    }

    public static WeaponBurstMessage pillars(double x, double y, double z) {
        return new WeaponBurstMessage(PILLAR, x, y, z, 4 * BATCH);
    }

    public boolean pillar(double px, double py, double pz, float height) {
        int i = 4 * count++;
        data[i] = (float) (px - x);
        data[i + 1] = (float) (py - y);
        data[i + 2] = (float) (pz - z);
        data[i + 3] = height;
        return count == BATCH;
    }

    public static void hit(World world, double x, double y, double z,
        double fx, double fy, double fz, boolean charged) {
        WeaponBurstMessage m = new WeaponBurstMessage(charged ? CHARGED_HIT : HIT, x, y, z, 3);
        m.data[0] = (float) fx;
        m.data[1] = (float) fy;
        m.data[2] = (float) fz;
        m.send(world);
    }

    public static void sun(World world, double x, double y, double z, float size, double radius) {
        WeaponBurstMessage m = new WeaponBurstMessage(SUN, x, y, z, 2);
        m.data[0] = size;
        m.data[1] = (float) radius;
        m.send(world);
    }

    public static void shards(World world, double x, double y, double z, float yaw, float pitch,
        float angle, float range, float height, int ammo) {
        WeaponBurstMessage m = new WeaponBurstMessage(SHARDS, x, y, z, 6);
        m.data[0] = (float) Math.toRadians(yaw % 360);
        m.data[1] = (float) Math.toRadians(pitch % 360);
        m.data[2] = (float) Math.toRadians(angle);
        m.data[3] = range;
        m.data[4] = height;
        m.data[5] = ammo;
        m.send(world);
    }

    public static void bone(World world, double x, double y, double z) {
        new WeaponBurstMessage(BONE, x, y, z, 0).send(world);
    }

    public static void wolf(World world, double x, double y, double z) {
        new WeaponBurstMessage(WOLF, x, y, z, 0).send(world);
    }

    // 位置在起手时记录。后续心跳只更新进度，旁观者中途靠近也看到同一个锚点。
    private static final java.util.Map<net.minecraft.entity.player.EntityPlayer,double[]> seals =
        new java.util.WeakHashMap<>();

    public static void cycle(net.minecraft.entity.player.EntityPlayer player,int ticks,int duration) {
        if (player.worldObj.isRemote) return;
        double[] anchor = seals.get(player);
        if (ticks==0 || anchor==null) {
            anchor = new double[]{player.posX,player.boundingBox.maxY+CycleRain.SEAL_HEIGHT,player.posZ};
            seals.put(player,anchor);
        }
        if (ticks<0) seals.remove(player);
        WeaponBurstMessage m = new WeaponBurstMessage(CYCLE,anchor[0],anchor[1],anchor[2],2);
        m.caster = player.getEntityId();
        m.dimension = player.dimension;
        m.data[0] = ticks;
        m.data[1] = duration;
        DarkGrey.NETWORK.sendToAllAround(m,new TargetPoint(m.dimension,player.posX,player.posY,player.posZ,35.01));
    }

    /** 只传定位箭飞行、光雨开始及结束事件，每束光不占用服务端实体。 */
    public static void rain(net.minecraft.entity.player.EntityPlayer player, double x, double y, double z,
        float radius, int ticks) {
        if (player.worldObj.isRemote) return;
        WeaponBurstMessage m = new WeaponBurstMessage(RAIN,x,y,z,2);
        m.caster = player.getEntityId();
        m.dimension = player.dimension;
        m.data[0] = ticks;
        m.data[1] = radius;
        if (radius>0) {
            DarkGrey.NETWORK.sendToAllAround(m,new TargetPoint(m.dimension,x,y,z,96));
            if (player.getDistanceSq(x,y,z)<96*96) return;
        }
        if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            DarkGrey.NETWORK.sendTo(m,(net.minecraft.entity.player.EntityPlayerMP)player);
        }
    }
    public static void warning(net.minecraft.entity.player.EntityPlayer p, float radius, int remaining) {
        if(p.worldObj.isRemote) return;
        WeaponBurstMessage m=new WeaponBurstMessage(MARTYR,p.posX,p.boundingBox.minY,p.posZ,2);
        m.caster=p.getEntityId();
        m.data[0]=remaining;
        m.data[1]=radius;
        m.send(p.worldObj);
    }

    public static void mantle(World w,double x,double y,double z,int radius,int travel) {
        WeaponBurstMessage m=new WeaponBurstMessage(MANTLE,x,y,z,2);
        m.data[0]=radius;
        m.data[1]=travel;
        m.send(w);
    }

    // A single authoritative origin and extent, independent of the number of visual fragments.
    public static void impact(World world, int kind, double x, double y, double z, double radius) {
        if (world.isRemote || kind < CRUSH || kind > FLARE || !(radius > 0)) return;
        WeaponBurstMessage m = new WeaponBurstMessage(kind, x, y, z, 1);
        m.data[0] = (float)Math.min(radius, 64);
        m.send(world);
    }

    public static void stasis(World world,double x,double y,double z,int[] ids,int size) {
        if(world.isRemote || size<0 || size>BATCH) return;
        WeaponBurstMessage m=new WeaponBurstMessage(STASIS,x,y,z,0);
        m.targets=java.util.Arrays.copyOf(ids,size);
        m.send(world);
    }

    // 一次判定只同步一批已命中的位置。使用相对坐标，击杀后也能正确显示。
    public static WeaponBurstMessage contacts(int kind,double x,double y,double z) {
        if(kind<PARRY_GLASS || kind>SCYTHE_HIT) throw new IllegalArgumentException("Unknown visual");
        return new WeaponBurstMessage(kind,x,y,z,4*(kind==PARRY_GLASS?1:BATCH));
    }

    public void contact(double px,double py,double pz,double size) {
        if(count>=data.length/4) return;
        int i=count++*4;
        data[i]=(float)(px-x);
        data[i+1]=(float)(py-y);
        data[i+2]=(float)(pz-z);
        data[i+3]=(float)Math.max(.42,Math.min(2.5,size));
    }

    public boolean contacts() {return kind>=PARRY_GLASS && kind<=SCYTHE_HIT;}

    public static void landing(net.minecraft.entity.player.EntityPlayer p,double x,double y,double z,double radius) {
        if(p.worldObj.isRemote) return;
        WeaponBurstMessage m=new WeaponBurstMessage(METEOR_LANDING,x,y,z,1);
        m.caster=p.getEntityId();
        m.data[0]=(float)Math.max(.5,Math.min(radius,16));
        m.send(p.worldObj);
    }

    public void send(World world) {
        if (world.isRemote) return;
        dimension = world.provider.dimensionId;
        // 岩柱的批次以波心为原点，留出最远一圈的距离。
        if(kind==DEPTH_TRACE && data[3]<=2){
            double dx=data[0],dy=data[1],dz=data[2],len=Math.sqrt(dx*dx+dy*dy+dz*dz);
            if(len>64){
                // One packet around the actual line. No additional per-tick broadcasts.
                DarkGrey.NETWORK.sendToAllAround(this,new TargetPoint(dimension,
                    x+dx*.5,y+dy*.5,z+dz*.5,Math.max(64,len*.5+16)));
                return;
            }
        }
        double distance = kind == PILLAR ? 80 : kind == SUN ? 96 : 64;
        DarkGrey.NETWORK.sendToAllAround(this, new TargetPoint(dimension, x, y, z, distance));
    }

    @Override
    public void toBytes(ByteBuf out) {
        out.writeByte(kind).writeInt(dimension).writeDouble(x).writeDouble(y).writeDouble(z);
        if(kind==KINGDOM_POSE) {
            out.writeInt(caster).writeByte(count).writeShort(duration);
            return;
        }
        if(kind==STASIS) {
            out.writeByte(targets.length);
            for(int id:targets) out.writeInt(id);
            return;
        }
        if (kind == PILLAR || contacts()) out.writeByte(count);
        if (kind == CYCLE || kind == RAIN || kind == MARTYR || kind == METEOR_LANDING) out.writeInt(caster);
        int length = kind == PILLAR || contacts() ? 4 * count : data.length;
        for (int i = 0; i < length; i++) out.writeFloat(data[i]);
    }

    @Override
    public void fromBytes(ByteBuf in) {
        data = null;
        if (in.readableBytes() < 29) return;
        kind = in.readUnsignedByte();
        dimension = in.readInt();
        x = in.readDouble(); y = in.readDouble(); z = in.readDouble();
        targets=null;
        if (kind > DEPTH_TRACE || !Double.isFinite(x + y + z)) return;
        if(kind==KINGDOM_POSE) {
            if(in.readableBytes()!=7) return;
            caster=in.readInt(); count=in.readUnsignedByte(); duration=in.readUnsignedShort();
            if(count>RUSH || duration>1200) return;
            data=new float[0];
            return;
        }
        if (kind==STASIS) {
            if (!in.isReadable()) return;
            int n=in.readUnsignedByte();
            if(n>BATCH || in.readableBytes()!=4*n) return;
            targets=new int[n];
            for(int i=0;i<n;i++) targets[i]=in.readInt();
            data=new float[0];
            return;
        }
        if(kind==DEPTH_TRACE) {
            if(in.readableBytes()!=16)return;
            float[] v={in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat()};
            for(float f:v)if(!Float.isFinite(f))return;
            double limit=com.greyhat.dark_grey.combat.GunRange.LONG+.01;
            if(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]>limit*limit)return;
            if(v[3]<0 || v[3]>4 || v[3]!=(int)v[3])return;
            data=v;return;
        }
        if(kind==METEOR_LANDING) {
            if(in.readableBytes()!=8) return;
            caster=in.readInt();
            float radius=in.readFloat();
            if(!Float.isFinite(radius) || radius<.5 || radius>16) return;
            data=new float[]{radius};
            return;
        }
        if (kind == CYCLE || kind == RAIN || kind == MARTYR) {
            if (in.readableBytes() != 12) return;
            caster = in.readInt();
        }
        if (kind == PILLAR || contacts()) {
            if (!in.isReadable()) return;
            count = in.readUnsignedByte();
            if (count < 1 || count > BATCH || (kind==PARRY_GLASS && count!=1)) return;
        }
        int length;
        switch (kind) {
            case PARRY_GLASS:
            case ASH_DETONATION:
            case SCYTHE_HIT:
            case PILLAR: length = count * 4; break;
            case CRUSH:
            case METEOR:
            case STAR:
            case CLOCK:
            case CURSE:
            case FLARE: length = 1; break;
            case MARTYR:
            case MANTLE:
            case RAIN:
            case CYCLE:
            case SUN: length = 2; break;
            case SHARDS: length = 6; break;
            case BONE:
            case WOLF: length = 0; break;
            default: length = 3;
        }
        if (in.readableBytes() != length * 4) return;
        float[] values = new float[length];
        for (int i = 0; i < length; i++) {
            values[i] = in.readFloat();
            if (!Float.isFinite(values[i])) return;
            if (contacts()) {
                if(i%4==3 ? values[i]<.4F || values[i]>2.5F : Math.abs(values[i])>64) return;
                continue;
            }
            if (kind >= CRUSH && (values[i] <= 0 || values[i] > 64)) return;
            if (kind == CYCLE) {
                if (values[i] < (i == 0 ? -1 : 20) || values[i] > 1200) return;
            } else if (kind == MANTLE) {
                if (values[i]<1 || values[i]>(i==0 ? 16 : 320) || values[i]!=(int)values[i]) return;
            } else if (kind == RAIN || kind == MARTYR) {
                if (values[i]<0 || values[i]>(i==0 ? 300 : 32)) return;
            } else if (kind == SHARDS && i == 5) {
                if (values[i] < 0 || values[i] > 65535 || values[i] != (int) values[i]) return;
            } else if (Math.abs(values[i]) > 256) return;
        }
        data = values;
    }

    public static final class Handler implements IMessageHandler<WeaponBurstMessage, IMessage> {
        @Override
        public IMessage onMessage(WeaponBurstMessage m, MessageContext ctx) {
            if (ctx.side.isClient() && m.data != null) DarkGrey.proxy.scheduleWeaponBurst(m);
            return null;
        }
    }
}
