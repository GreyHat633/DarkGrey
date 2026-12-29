package com.greyhat.dark_grey.combat;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.CooldownHelper;
import com.greyhat.dark_grey.component.HeavyStrikeComponent;
import com.greyhat.dark_grey.entity.EntityPenanceThorns;
import com.greyhat.dark_grey.network.PenancePreviewMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 服务端一次施法的快照。使用结束后仍需独立完成俯冲，不能依赖物品的使用回调。 */
public final class PenanceCast {

    private static final String COOLDOWN = "DarkGreyPenanceEndMillis";
    private static final Map<EntityPlayer, PenanceCast> ACTIVE = new IdentityHashMap<>();
    public static final int HOVER_TICKS = 60;
    private static final double EPS = 0.0001;
    private final EntityPlayer player;
    private final World world;
    private final ItemStack sword;
    private final double startY, rise, range;
    private final int chargeTicks, diveTicks, spikeTicks;
    private final float impactRadius, impactDamage, spikeRadius, spikeDamage;
    private final long cooldownMillis;

    private int age;
    private double hoverY;
    private boolean drift;
    private Vec3 from, to;
    private Vec3 lastPreview;
    private int previewTick = -4;
    private float previewYaw, previewPitch;
    private boolean released;
    private double lastX, lastY, lastZ;

    private PenanceCast(EntityPlayer player, ItemStack sword, int chargeTicks, float rise, float range, int diveTicks,
        float impactRadius, float impactDamage, float spikeRadius, float spikeDamage, int spikeTicks, long cooldown) {
        this.player = player;
        this.world = player.worldObj;
        this.sword = sword;
        this.startY = player.boundingBox.minY;
        this.chargeTicks = chargeTicks;
        this.rise = rise;
        this.range = range;
        this.diveTicks = diveTicks;
        this.impactRadius = impactRadius;
        this.impactDamage = impactDamage;
        this.spikeRadius = spikeRadius;
        this.spikeDamage = spikeDamage;
        this.spikeTicks = spikeTicks;
        this.cooldownMillis = cooldown;
        rememberPosition();
    }

    public static void begin(EntityPlayer player, ItemStack sword, int charge, float rise, float range, int dive,
        float impactRadius, float impactMultiplier, float spikeRadius, float spikeMultiplier, int lifetime, int cooldown) {
        if (ACTIVE.containsKey(player)) return;
        long ms = CooldownHelper.ticksToMillis(cooldown);
        long remaining = CooldownHelper.getRemainingMillis(player.getEntityData(), COOLDOWN, ms);
        float power = HeavyStrikeComponent.resolveWeaponAttackDamage(sword);
        if (remaining > 0 || !player.isEntityAlive() || player.isRiding() || player.isPlayerSleeping()
            || !(power > 0) || !Float.isFinite(power * Math.max(impactMultiplier, spikeMultiplier))) {
            player.clearItemInUse();
            if (remaining > 0) player.addChatMessage(new ChatComponentText("永罚冷却中，剩余 "
                + ((remaining + 99) / 100) / 10.0 + " 秒"));
            return;
        }
        ACTIVE.put(player, new PenanceCast(player, sword, charge, rise, range, dive, impactRadius,
            power * impactMultiplier, spikeRadius, power * spikeMultiplier, lifetime, ms));
        player.worldObj.playSoundEffect(player.posX, player.posY, player.posZ, "random.orb", 0.55F, 0.65F);
    }

    public static void release(EntityPlayer player, ItemStack sword) {
        PenanceCast cast = ACTIVE.get(player);
        if (cast != null && cast.sword == sword && cast.to == null) cast.released = true;
    }

    private void rememberPosition() {
        lastX = player.posX;
        lastY = player.boundingBox.minY;
        lastZ = player.posZ;
    }

    private boolean valid() {
        if (!player.isEntityAlive() || player.worldObj != world || player.isRiding() || player.isPlayerSleeping()
            || player.getCurrentEquippedItem() != sword) return false;
        // 保护同维度传送，避免把已被其他逻辑移走的玩家扯回技能轨迹。
        double dx = player.posX - lastX, dy = player.boundingBox.minY - lastY, dz = player.posZ - lastZ;
        return dx * dx + dy * dy + dz * dz < 9.0;
    }

    /** 升空只同步速度。1.7.10 的 setPositionAndUpdate 还会回写服务端的旧视角。 */
    private void lift(boolean hovering) {
        double feet = player.boundingBox.minY;
        double dy = Math.max(0, Math.min(rise / chargeTicks, startY + rise - feet));
        if (hovering) {
            // 保持在可达高度。延迟导致偏移时只微调速度，保留鼠标转向。
            double t = (age-chargeTicks)*Math.PI/10;
            double wave = drift ? Math.min(.15,rise*.03) : 0;
            double current = hoverY + wave*(Math.cos(t)-1);
            double next = hoverY + wave*(Math.cos(t+Math.PI/10)-1);
            dy = Math.max(-.16, Math.min(.16, next-current + (current-feet)*.25));
        }
        if (dy != 0 && !clear(player.posX, feet + dy, player.posZ)) dy = 0;
        player.motionX = player.motionZ = 0;
        player.motionY = dy;
        player.fallDistance = 0;
        if (player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            mp.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(mp));
        } else {
            player.velocityChanged = true;
        }
        rememberPosition();
    }

    private Vec3 aimNow() {
        from = Vec3.createVectorHelper(player.posX, player.boundingBox.minY, player.posZ);
        return landingPoint();
    }

    private void preview() {
        // 转动视角时逐刻瞄准；方向不变时每两刻重算，落点不变时只发保活。
        boolean beginHover = age == chargeTicks;
        if (!beginHover && (age & 1) != 0 && player.rotationYaw == previewYaw && player.rotationPitch == previewPitch) return;
        previewYaw = player.rotationYaw;
        previewPitch = player.rotationPitch;
        Vec3 point = aimNow();
        boolean same = point == null ? lastPreview == null : lastPreview != null
            && point.squareDistanceTo(lastPreview) < 0.0001;
        if (!beginHover && same && age - previewTick < 2) return;
        int remaining = age < chargeTicks ? 0 : chargeTicks + HOVER_TICKS - age;
        PenancePreviewMessage.send(player, point, spikeRadius, remaining);
        lastPreview = point;
        previewTick = age;
    }

    private boolean step() {
        if (!valid()) {
            if (to == null) PenancePreviewMessage.send(player, null, 0);
            return false;
        }
        if (to == null) {
            if (!released) {
                if (!player.isUsingItem()) {
                    PenancePreviewMessage.send(player, null, 0);
                    return false;
                }
                if (age < chargeTicks + HOVER_TICKS) {
                    if (age == chargeTicks) {
                        hoverY = Math.min(startY + rise, player.boundingBox.minY + rise / chargeTicks);
                        MinecraftServer server = MinecraftServer.getServer();
                        // 在禁飞的生存世界保留轻微浮动，全程使用普通运动，不修改飞行能力。
                        drift = !player.capabilities.allowFlying && server != null && !server.isFlightAllowed();
                        world.playSoundEffect(player.posX, player.posY, player.posZ, "random.orb", .5F, 1.55F);
                    }
                    lift(age >= chargeTicks);
                    // 只向施法者同步预览，不提前确定落点或生成伤害实体。
                    preview();
                    ++age;
                    return true;
                }
                player.clearItemInUse();
            }
            // 服务端在本刻的移动及视角包处理完成后才取样。松手和悬停结束共用同一套瞄准。
            PenancePreviewMessage.send(player, null, 0);
            to = aimNow();
            age = 0;
            player.motionX = player.motionY = player.motionZ = 0;
            player.velocityChanged = true;
            CooldownHelper.start(player.getEntityData(), COOLDOWN, cooldownMillis);
            if (to == null) return false;
            world.playSoundEffect(player.posX, player.posY, player.posZ, "mob.enderdragon.wings", 0.65F, 1.55F);
            return true;
        }

        double t = ++age / (double) diveTicks;
        double x = from.xCoord + (to.xCoord - from.xCoord) * t;
        double z = from.zCoord + (to.zCoord - from.zCoord) * t;
        double y = from.yCoord + (to.yCoord - from.yCoord) * t * t;
        // 落点选定后仍需逐段复查，防止撞进新放置的方块。
        if (!clear(x, y, z)) {
            Vec3 fallback = ground(player.posX, player.posZ);
            if (fallback == null || !clear(fallback.xCoord, fallback.yCoord, fallback.zCoord)) return false;
            return land(fallback);
        }
        if (age < diveTicks) {
            move(x, y, z);
            return true;
        }
        Vec3 floor = ground(x, z);
        if (floor == null || !clear(x, floor.yCoord, z)) return false;
        return land(floor);
    }

    private void move(double x, double feet, double z) {
        player.motionX = player.motionY = player.motionZ = 0;
        player.fallDistance = 0;
        player.setPositionAndUpdate(x, feet + (player.posY - player.boundingBox.minY), z);
        rememberPosition();
    }

    private boolean land(Vec3 point) {
        move(point.xCoord, point.yCoord, point.zCoord);
        player.velocityChanged = true;
        if (!valid() || Math.abs(lastY - point.yCoord) > 0.1
            || Math.abs(lastX - point.xCoord) > 0.1 || Math.abs(lastZ - point.zCoord) > 0.1) return false;
        EntityPenanceThorns field = new EntityPenanceThorns(world, player, lastX, lastY, lastZ, spikeRadius,
            spikeDamage, spikeTicks);
        if (world.spawnEntityInWorld(field)) {
            field.impact(impactRadius, impactDamage);
            world.playSoundEffect(lastX, lastY, lastZ, "random.explode", 1.0F, 0.72F);
            world.playSoundEffect(lastX, lastY, lastZ, "random.anvil_land", 0.45F, 1.28F);
        }
        return false;
    }

    private boolean clear(double x, double y, double z) {
        if (y < 0 || y + player.height > world.getHeight()) return false;
        AxisAlignedBB sweep = player.boundingBox.addCoord(x - player.posX, y - player.boundingBox.minY,
            z - player.posZ).contract(EPS, EPS, EPS);
        return loaded(sweep) && world.func_147461_a(sweep).isEmpty();
    }

    private boolean loaded(AxisAlignedBB box) {
        return world.checkChunksExist((int) Math.floor(box.minX), 0, (int) Math.floor(box.minZ),
            (int) Math.floor(box.maxX), 255, (int) Math.floor(box.maxZ));
    }

    /** 寻找脚下有支撑、头顶能站立的最近方块表面，兼容台阶及半砖。 */
    private Vec3 ground(double x, double z) {
        double top = player.boundingBox.minY + 0.1;
        double bottom = Math.max(0, startY - 6.0);
        double half = player.width * 0.5 - EPS;
        AxisAlignedBB column = AxisAlignedBB.getBoundingBox(x - half, bottom, z - half, x + half, top, z + half);
        if (!loaded(column)) return null;
        double floor = -1;
        for (Object obj : world.func_147461_a(column)) {
            AxisAlignedBB box = (AxisAlignedBB) obj;
            if (box.maxY <= top && box.maxY > floor) floor = box.maxY;
        }
        if (floor < bottom || floor + player.height > world.getHeight()) return null;
        AxisAlignedBB body = AxisAlignedBB.getBoundingBox(x - half, floor + EPS, z - half, x + half,
            floor + player.height - EPS, z + half);
        return world.func_147461_a(body).isEmpty() ? Vec3.createVectorHelper(x, floor, z) : null;
    }

    /** 由眼睛向准星投射。射程按水平距离计算，先截断方块，再选首次碰到的有效生物。 */
    private double aimDistance(Vec3 aim, double horizontal) {
        double eyeY = player.posY + player.getEyeHeight();
        double length = range / horizontal;
        if (aim.yCoord < -EPS) length = Math.min(length, (eyeY - Math.max(0, startY - 6)) / -aim.yCoord);
        if (aim.yCoord > EPS) length = Math.min(length, (world.getHeight() - eyeY) / aim.yCoord);
        if (length <= 0) return 0;
        Vec3 eye = Vec3.createVectorHelper(from.xCoord, eyeY, from.zCoord);
        Vec3 end = eye.addVector(aim.xCoord * length, aim.yCoord * length, aim.zCoord * length);
        AxisAlignedBB ray = AxisAlignedBB.getBoundingBox(eye.xCoord, eye.yCoord, eye.zCoord,
            eye.xCoord, eye.yCoord, eye.zCoord).addCoord(end.xCoord - eye.xCoord, end.yCoord - eye.yCoord,
                end.zCoord - eye.zCoord).expand(0.3, 0.3, 0.3);
        if (!loaded(ray)) return 0;
        // 旧版方块射线会修改起点，给它传副本。
        MovingObjectPosition block = world.func_147447_a(
            Vec3.createVectorHelper(eye.xCoord, eye.yCoord, eye.zCoord), end, false, true, false);
        if (block != null) end = block.hitVec;
        double closest = eye.distanceTo(end);
        double distance = Math.min(range, closest * horizontal);
        for (Object obj : world.getEntitiesWithinAABB(EntityLivingBase.class, ray)) {
            EntityLivingBase mob = (EntityLivingBase) obj;
            if (!mob.isEntityAlive() || !mob.canBeCollidedWith() || !CombatTargeting.canDamage(player, mob, false)) {
                continue;
            }
            double pad = mob.getCollisionBorderSize();
            AxisAlignedBB bounds = mob.boundingBox.expand(pad, pad, pad);
            if (bounds.isVecInside(eye)) return 0;
            MovingObjectPosition hit = bounds.calculateIntercept(eye, end);
            if (hit == null) continue;
            double d = eye.distanceTo(hit.hitVec);
            if (d >= closest) continue;
            closest = d;
            // 准星指到敌人身体时，选择脚下位置在瞄准方向上的投影，避免落到敌人身后。
            double along = ((mob.posX - eye.xCoord) * aim.xCoord + (mob.posZ - eye.zCoord) * aim.zCoord)
                / horizontal;
            distance = Math.min(Math.min(range, eye.distanceTo(end) * horizontal), Math.max(0, along));
        }
        return distance;
    }

    private Vec3 landingPoint() {
        Vec3 aim = player.getLookVec();
        double horizontal = Math.sqrt(aim.xCoord * aim.xCoord + aim.zCoord * aim.zCoord);
        if (horizontal < EPS) return ground(from.xCoord, from.zCoord);
        double distance = aimDistance(aim, horizontal);
        double dx = aim.xCoord / horizontal;
        double dz = aim.zCoord / horizontal;
        // 首先沿身体宽度探测前方障碍。悬崖、虚空或无站立空间时逐格回退。
        AxisAlignedBB sweep = player.boundingBox.addCoord(dx * distance, 0, dz * distance).contract(EPS, EPS, EPS);
        if (!loaded(sweep)) return ground(from.xCoord, from.zCoord);
        for (Object obj : world.func_147461_a(sweep)) {
            AxisAlignedBB wall = ((AxisAlignedBB) obj).expand(player.width / 2.0, 0, player.width / 2.0);
            double entryX = entry(from.xCoord, dx, wall.minX, wall.maxX);
            double entryZ = entry(from.zCoord, dz, wall.minZ, wall.maxZ);
            double exitX = -entry(from.xCoord, -dx, wall.minX, wall.maxX);
            double exitZ = -entry(from.zCoord, -dz, wall.minZ, wall.maxZ);
            double near = Math.max(entryX, entryZ);
            if (near >= 0 && near <= Math.min(exitX, exitZ)) distance = Math.min(distance, Math.max(0, near - 0.02));
        }
        for (double d = distance; d > 0; d -= 0.5) {
            Vec3 point = ground(from.xCoord + dx * d, from.zCoord + dz * d);
            if (point != null) return point;
        }
        return ground(from.xCoord, from.zCoord);
    }

    private static double entry(double origin, double direction, double min, double max) {
        if (Math.abs(direction) < 1.0E-8) {
            return origin >= min && origin <= max ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
        }
        return ((direction > 0 ? min : max) - origin) / direction;
    }

    public static final class Events {

        public static void register() {
            Events events = new Events();
            MinecraftForge.EVENT_BUS.register(events);
            FMLCommonHandler.instance().bus().register(events);
        }

        @SubscribeEvent
        public void tick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
            for (PenanceCast cast : new ArrayList<>(ACTIVE.values())) {
                if (ACTIVE.get(cast.player) == cast && !cast.step()) ACTIVE.remove(cast.player, cast);
            }
        }

        @SubscribeEvent
        public void death(LivingDeathEvent event) {
            if (!event.entityLiving.worldObj.isRemote) ACTIVE.remove(event.entityLiving);
        }

        @SubscribeEvent
        public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
            ACTIVE.remove(event.player);
        }

        @SubscribeEvent
        public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            ACTIVE.remove(event.player);
        }

        @SubscribeEvent
        public void unload(WorldEvent.Unload event) {
            if (!event.world.isRemote) ACTIVE.values().removeIf(cast -> cast.world == event.world);
        }
    }
}
