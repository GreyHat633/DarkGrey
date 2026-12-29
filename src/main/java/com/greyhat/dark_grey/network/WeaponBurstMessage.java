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
    public static final int PILLAR = 0, HIT = 1, CHARGED_HIT = 2, SUN = 3, SHARDS = 4, BONE = 5, WOLF = 6, CYCLE = 7, RAIN = 8, MANTLE = 9;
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
    public static void mantle(World w,double x,double y,double z,int radius,int travel) {
        WeaponBurstMessage m=new WeaponBurstMessage(MANTLE,x,y,z,2);
        m.data[0]=radius;
        m.data[1]=travel;
        m.send(w);
    }

    public void send(World world) {
        if (world.isRemote) return;
        dimension = world.provider.dimensionId;
        // 岩柱的批次以波心为原点，留出最远一圈的距离。
        double distance = kind == PILLAR ? 80 : kind == SUN ? 96 : 64;
        DarkGrey.NETWORK.sendToAllAround(this, new TargetPoint(dimension, x, y, z, distance));
    }

    @Override
    public void toBytes(ByteBuf out) {
        out.writeByte(kind).writeInt(dimension).writeDouble(x).writeDouble(y).writeDouble(z);
        if (kind == PILLAR) out.writeByte(count);
        if (kind == CYCLE || kind == RAIN) out.writeInt(caster);
        int length = kind == PILLAR ? 4 * count : data.length;
        for (int i = 0; i < length; i++) out.writeFloat(data[i]);
    }

    @Override
    public void fromBytes(ByteBuf in) {
        kind = in.readUnsignedByte();
        dimension = in.readInt();
        x = in.readDouble(); y = in.readDouble(); z = in.readDouble();
        if (kind > MANTLE || !Double.isFinite(x + y + z)) return;
        if (kind == CYCLE || kind == RAIN) {
            if (in.readableBytes() != 12) return;
            caster = in.readInt();
        }
        if (kind == PILLAR) {
            count = in.readUnsignedByte();
            if (count < 1 || count > BATCH) return;
        }
        int length;
        switch (kind) {
            case PILLAR: length = count * 4; break;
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
            if (kind == CYCLE) {
                if (values[i] < (i == 0 ? -1 : 20) || values[i] > 1200) return;
            } else if (kind == MANTLE) {
                if (values[i]<1 || values[i]>(i==0 ? 16 : 320) || values[i]!=(int)values[i]) return;
            } else if (kind == RAIN) {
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
