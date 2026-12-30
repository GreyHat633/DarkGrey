package com.greyhat.dark_grey.combat;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.api.CombatTargeting;
import com.greyhat.dark_grey.api.IRPGItemContainer;
import com.greyhat.dark_grey.api.RPGDamageSources;
import com.greyhat.dark_grey.component.ComponentAshKingdom;
import com.greyhat.dark_grey.component.HeavyStrikeComponent;
import com.greyhat.dark_grey.entity.EntityKingdomArc;
import com.greyhat.dark_grey.entity.EntityRedSunFireball;
import com.greyhat.dark_grey.entity.EntityUndergroundSunOrb;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.api.MarkRemovalReason;
import com.greyhat.dark_grey.mark.type.AshScarMarkType;
import com.greyhat.dark_grey.network.KingdomStatusMessage;
import com.greyhat.dark_grey.network.KingdomChargeMessage;
import com.greyhat.dark_grey.network.WeaponBurstMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.IThrowableEntity;

public final class KingdomCombat {

    private static final String READY = "DarkGreyAshGuardReady";
    private static final Map<EntityPlayer, State> ACTIVE = new IdentityHashMap<>();

    private static final class State {
        final KingdomWindow time = new KingdomWindow();
        final World world;
        final ComponentAshKingdom skill;
        EntityKingdomArc lastWave;
        Rush rush;
        long burstWindow;
        final Map<Integer, Integer> bursts = new java.util.HashMap<>();
        int sentCount = -1;
        int stance, stroke;
        long lastSent = -100;
        ItemStack charging;
        long began, seen;
        int chargeSlot, sequence, sentCharge;

        void cancelCharge() {
            charging = null;
        }

        State(EntityPlayer player, ComponentAshKingdom skill) {
            this.skill = skill;
            world = player.worldObj;
            long ready = player.getEntityData().getLong(READY);
            long now = world.getTotalWorldTime();
            if (ready > now && ready <= now + skill.guardTicks + skill.guardCooldownTicks) time.guardReady = ready;
        }
    }

    public static void register() {
        KingdomCombat events = new KingdomCombat();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    public static boolean held(EntityPlayer p) {
        ItemStack item = p.getCurrentEquippedItem();
        return item != null && item.getItem() instanceof IRPGItemContainer
            && "ash_and_black".equals(((IRPGItemContainer) item.getItem()).getRpgItemId());
    }

    private static State state(EntityPlayer p, ComponentAshKingdom skill) {
        State s = ACTIVE.get(p);
        if (s == null || s.world != p.worldObj || s.skill != skill) {
            s = new State(p, skill);
            ACTIVE.put(p, s);
        }
        return s;
    }

    public static boolean swing(EntityPlayer p, ItemStack item, ComponentAshKingdom skill) {
        if (!p.isEntityAlive() || !held(p)) return false;
        State s = state(p, skill);
        long now = s.world.getTotalWorldTime();
        s.cancelCharge();
        return launch(p, item, s, now, false);
    }

    private static boolean launch(EntityPlayer p, ItemStack item, State s, long now, boolean charged) {
        ComponentAshKingdom skill = s.skill;
        if (!s.time.swing(now, skill.comboGapTicks, skill.comboHits, skill.riftWindowTicks, skill.swingTicks)) return false;
        float power = HeavyStrikeComponent.resolveWeaponAttackDamage(item);
        s.lastWave = EntityKingdomArc.wave(p, skill, power * skill.waveMultiplier, charged);
        if (charged) {
            s.world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "mob.enderdragon.wings", 0.75F, 0.76F);
        }
        s.world.spawnEntityInWorld(s.lastWave);
        s.stroke^=1;
        WeaponBurstMessage.pose(p,charged ? WeaponBurstMessage.COLLAPSE :
            s.stroke==1 ? WeaponBurstMessage.LEFT : WeaponBurstMessage.RIGHT,charged?10:skill.swingTicks);
        s.world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "mob.irongolem.throw", 0.42F, 1.35F);
        s.world.playSoundEffect(p.posX, p.posY + 1, p.posZ, "random.bow", 0.38F, 1.06F + 0.06F * (s.time.count % 3));
        if (s.time.riftEnd > now) readySound(p);
        return true;
    }

    private static void chargeInput(EntityPlayerMP p, State s, long now,
        java.util.List<KingdomChargeMessage> inputs) {
        if (s.time.riftEnd > now || s.time.guardEnd > now || p.isPlayerSleeping()) {
            s.cancelCharge();
            return;
        }
        if (s.charging != null && (p.inventory.currentItem != s.chargeSlot
            || p.getCurrentEquippedItem() != s.charging || now - s.seen > 30)) s.cancelCharge();
        if (inputs == null) return;
        for (KingdomChargeMessage input : inputs) {
            if (input.slot != p.inventory.currentItem) continue;
            if (input.action == KingdomChargeMessage.BEGIN) {
                s.charging = p.getCurrentEquippedItem();
                s.chargeSlot = input.slot;
                s.sequence = input.sequence;
                s.began = s.seen = now;
                s.sentCharge = -1;
                continue;
            }
            if (s.charging == null || input.sequence != s.sequence) continue;
            if (input.action == KingdomChargeMessage.HOLD) {
                s.seen = now;
                continue;
            }
            boolean ready = now - s.began >= s.skill.chargeTicks;
            ItemStack sword = s.charging;
            s.cancelCharge();
            if (ready && input.action == KingdomChargeMessage.RELEASE) {
                launch(p, sword, s, now, true);
                if (s.time.riftEnd > now) break;
            }
        }
    }

    public static void meleeHit(EntityPlayer p, EntityLivingBase target) {
        State s = ACTIVE.get(p);
        if (s != null && s.lastWave != null && s.time.lastSwing == s.world.getTotalWorldTime()) {
            s.lastWave.rewardHit(target);
        }
    }

    public static void grantResistance(EntityPlayer p, ComponentAshKingdom skill) {
        if (!p.isEntityAlive()) return;
        PotionEffect current = p.getActivePotionEffect(Potion.resistance);
        int cap = skill.resistanceLevels - 1;
        if (current != null && current.getAmplifier() > cap) return;
        int level = current == null ? 0 : Math.min(cap, current.getAmplifier() + 1);
        p.addPotionEffect(new PotionEffect(Potion.resistance.id, skill.resistanceTicks, level));
    }

    public static void use(EntityPlayer p, ItemStack item, ComponentAshKingdom skill) {
        if (!p.isEntityAlive() || !held(p) || p.isRiding() || p.isPlayerSleeping()) return;
        State s = state(p, skill);
        long now = s.world.getTotalWorldTime();
        s.cancelCharge();
        if (s.time.dash(now, skill.dashCooldownTicks)) {
            follow(p, s, now);
            dash(p, s, HeavyStrikeComponent.resolveWeaponAttackDamage(item));
        } else if (s.time.guard(now, skill.guardTicks, skill.guardCooldownTicks)) {
            p.getEntityData().setLong(READY, s.time.guardReady);
            s.world.playSoundEffect(p.posX, p.posY, p.posZ, "random.anvil_land", 0.18F, 1.85F);
            intercept(p, s, now);
        }
    }

    private static void readySound(EntityPlayer p) {
        p.worldObj.playSoundEffect(p.posX, p.posY + 1, p.posZ, "random.orb", 0.6F, 1.65F);
    }

    private static void parry(EntityPlayer p, State s, Entity shot, long now) {
        if (shot instanceof EntityKingdomArc) ((EntityKingdomArc) shot).dissolve();
        else if (shot != null && !(shot instanceof EntityLivingBase) && projectile(shot)) shot.setDead();
        if (s.time.parry(now, s.skill.riftWindowTicks)) {
            s.cancelCharge();
            p.getEntityData().removeTag(READY);
            readySound(p);
            Vec3 look=p.getLookVec();
            double x=p.posX+look.xCoord*1.34,y=p.posY+p.getEyeHeight()+look.yCoord*1.34-.19,z=p.posZ+look.zCoord*1.34;
            WeaponBurstMessage glass=WeaponBurstMessage.contacts(WeaponBurstMessage.PARRY_GLASS,x,y,z);
            glass.contact(x,y,z,.81);
            glass.send(s.world);
        }
    }

    static boolean projectile(Entity e) {
        return e instanceof IProjectile || e instanceof IThrowableEntity || e instanceof EntityThrowable
            || e instanceof EntityArrow || e instanceof EntityFireball || e instanceof EntityFishHook
            || e instanceof EntityRedSunFireball || e instanceof EntityUndergroundSunOrb
            || (e instanceof EntityKingdomArc && ((EntityKingdomArc) e).isWave());
    }

    private static boolean own(Entity e, EntityPlayer p) {
        if (e instanceof EntityArrow) return ((EntityArrow) e).shootingEntity == p;
        if (e instanceof EntityFireball) return ((EntityFireball) e).shootingEntity == p;
        if (e instanceof EntityThrowable) return ((EntityThrowable) e).getThrower() == p;
        if (e instanceof EntityFishHook) return ((EntityFishHook) e).angler == p;
        if (e instanceof EntityRedSunFireball) return p.getUniqueID().equals(((EntityRedSunFireball) e).getOwnerUuid());
        if (e instanceof EntityUndergroundSunOrb) return p.getUniqueID().equals(((EntityUndergroundSunOrb) e).getOwnerUuid());
        return e instanceof IThrowableEntity && ((IThrowableEntity) e).getThrower() == p;
    }

    // Catch non-damaging projectiles (including potions) before their onImpact callback.
    private static void intercept(EntityPlayer p, State s, long now) {
        AxisAlignedBB body = p.boundingBox.expand(0.3, 0.3, 0.3);
        for (Object obj : s.world.getEntitiesWithinAABBExcludingEntity(p, body.expand(8, 8, 8))) {
            Entity shot = (Entity) obj;
            if (shot.isDead || shot instanceof EntityLivingBase || shot instanceof EntityKingdomArc
                || !projectile(shot) || own(shot, p)) continue;
            double dx = shot.motionX, dy = shot.motionY, dz = shot.motionZ;
            if (dx * dx + dy * dy + dz * dz < 1.0E-8) continue;
            // Grounded arrows can retain a non-zero impact vector for their entire lifetime.
            if (shot instanceof EntityArrow && shot.ticksExisted > 1
                && shot.getDistanceSq(shot.lastTickPosX, shot.lastTickPosY, shot.lastTickPosZ) < 1.0E-9) continue;
            Vec3 from = Vec3.createVectorHelper(shot.posX, shot.posY, shot.posZ);
            Vec3 to = from.addVector(dx, dy, dz);
            MovingObjectPosition contact = body.calculateIntercept(from, to);
            if (!body.isVecInside(from) && (contact == null
                || s.world.func_147447_a(from, contact.hitVec, false, true, false) != null)) continue;
            parry(p, s, shot, now);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void block(LivingAttackEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer) || e.entityLiving.worldObj.isRemote) return;
        EntityPlayer p = (EntityPlayer) e.entityLiving;
        State s = ACTIVE.get(p);
        if (s == null || s.world != p.worldObj || !held(p)) return;
        long now = s.world.getTotalWorldTime();
        if (now >= s.time.guardEnd || e.source.getEntity() == p) return;
        Entity shot = e.source.getSourceOfDamage();
        if (!e.source.isProjectile() && !projectile(shot)) return;
        e.setCanceled(true);
        parry(p, s, shot, now);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void preventDig(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        EntityPlayer p = event.entityPlayer;
        if (event.action != net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.LEFT_CLICK_BLOCK
            || p.worldObj.isRemote || !held(p)) return;
        State s = ACTIVE.get(p);
        if (s != null && (s.charging != null || p.worldObj.getTotalWorldTime() < s.time.riftEnd)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void beforeWorld(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.START || e.world.isRemote || ACTIVE.isEmpty()) return;
        long now = e.world.getTotalWorldTime();
        for (Object obj : e.world.playerEntities) {
            EntityPlayer p = (EntityPlayer) obj;
            State s = ACTIVE.get(p);
            if (s != null && s.world == e.world && now < s.time.guardEnd && p.isEntityAlive() && held(p)) {
                intercept(p, s, now);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.worldObj.isRemote || !(p instanceof EntityPlayerMP)) return;
        java.util.List<KingdomChargeMessage> inputs = KingdomChargeMessage.drain((EntityPlayerMP) p);
        State s = ACTIVE.get(p);
        if (!p.isEntityAlive() || !held(p)) {
            if (s != null) {
                s.cancelCharge();
                if(s.stance!=0) WeaponBurstMessage.pose(p,WeaponBurstMessage.REST,0);
                s.stance=0;
            }
            if (s != null && p.isEntityAlive() && s.world == p.worldObj
                && (s.time.riftEnd > s.world.getTotalWorldTime()
                    || s.time.lastSwing > s.world.getTotalWorldTime() - s.skill.swingTicks)) {
                s.rush = null;
                s.time.count = 0;
                s.time.guardEnd = 0;
                s.sentCount = -1;
            } else ACTIVE.remove(p);
            return;
        }
        if (s == null || s.world != p.worldObj) {
            IRPGItemContainer container = (IRPGItemContainer) p.getCurrentEquippedItem().getItem();
            for (Object component : container.getAllComponents()) {
                if (component instanceof ComponentAshKingdom) s = state(p, (ComponentAshKingdom) component);
            }
            if (s == null || s.world != p.worldObj) return;
        }
        long now = s.world.getTotalWorldTime();
        KingdomWindow t = s.time;
        chargeInput((EntityPlayerMP) p, s, now, inputs);
        follow(p, s, now);
        t.expire(now, s.skill.comboGapTicks);
        if (s.lastWave != null && s.lastWave.isDead) s.lastWave = null;
        if (now == t.guardReady && t.guardReady != 0) p.getEntityData().removeTag(READY);
        int elapsed = s.charging == null ? 0 : (int) Math.min(s.skill.chargeTicks, now - s.began);
        int stance=t.riftEnd>now ? WeaponBurstMessage.READY : t.guardEnd>now ? WeaponBurstMessage.BLOCK :
            elapsed>=4 ? WeaponBurstMessage.WIND : WeaponBurstMessage.REST;
        if(s.stance!=stance) {
            s.stance=stance;
            int duration=stance==WeaponBurstMessage.WIND ? s.skill.chargeTicks :
                stance==WeaponBurstMessage.READY ? KingdomWindow.left(t.riftEnd,now) : KingdomWindow.left(t.guardEnd,now);
            WeaponBurstMessage.pose(p,stance,duration);
        }
        if (s.sentCharge == elapsed && s.sentCount == t.count && now - s.lastSent < 10
            && now > t.guardEnd && now > t.riftEnd
            && (now > t.guardReady || now - s.lastSent < 2)) return;
        s.sentCount = t.count;
        s.lastSent = now;
        s.sentCharge = elapsed;
        KingdomStatusMessage status = new KingdomStatusMessage(t.count, s.skill.comboHits, KingdomWindow.left(t.guardEnd, now),
            KingdomWindow.left(t.guardReady, now), KingdomWindow.left(t.riftEnd, now),
            KingdomWindow.left(t.dashReady, now));
        if (s.charging != null) {
            status.charge = elapsed;
            status.chargeTicks = s.skill.chargeTicks;
            status.sequence = s.sequence;
        }
        DarkGrey.NETWORK.sendTo(status, (EntityPlayerMP) p);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        ACTIVE.remove(e.player);
        if (e.player instanceof EntityPlayerMP) KingdomChargeMessage.drain((EntityPlayerMP) e.player);
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { ACTIVE.remove(e.player); }

    @SubscribeEvent
    public void death(LivingDeathEvent e) {
        if (!e.entityLiving.worldObj.isRemote && e.entityLiving instanceof EntityPlayer) ACTIVE.remove(e.entityLiving);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload e) {
        if (!e.world.isRemote) ACTIVE.values().removeIf(state -> state.world == e.world);
    }

    /** 伤害沿服务器实际收到的运动轨迹推进，不能提前命中终点。 */
    private static final class Rush {
        final EntityKingdomArc trail;
        final float power;
        final long expires;
        final java.util.Set<Integer> struck = new java.util.HashSet<>();
        Vec3 last;
        double remaining;
        boolean rewarded;

        Rush(EntityKingdomArc trail, Vec3 from, float power, long now) {
            this.trail = trail;
            this.power = power;
            this.last = from;
            this.remaining = trail.range;
            this.expires = now + KingdomRush.TICKS + 4;
        }
    }

    private static Vec3 body(EntityPlayer p) {
        return Vec3.createVectorHelper(p.posX, p.boundingBox.minY + p.height * 0.5, p.posZ);
    }

    private static void dash(EntityPlayer p, State s, float power) {
        if (!(p instanceof EntityPlayerMP)) return;
        double angle = Math.toRadians(p.rotationYaw);
        double fx = -Math.sin(angle), fz = Math.cos(angle);
        double range = KingdomRush.clearDistance(p, fx, fz, s.skill.dashRange);
        if (range <= 0) return;
        if (s.burstWindow != s.time.riftEnd) {
            s.bursts.clear();
            s.burstWindow = s.time.riftEnd;
        }
        Vec3 from = body(p);
        EntityKingdomArc trail = EntityKingdomArc.trail(p, from, fx, fz, range);
        s.rush = new Rush(trail, from, power, s.world.getTotalWorldTime());
        DarkGrey.NETWORK.sendTo(new com.greyhat.dark_grey.network.KingdomDashMessage(
            p.dimension, fx * range, fz * range), (EntityPlayerMP) p);
        s.world.spawnEntityInWorld(trail);
        WeaponBurstMessage.pose(p,WeaponBurstMessage.RUSH,KingdomRush.TICKS);
        s.world.playSoundEffect(from.xCoord, from.yCoord, from.zCoord, "mob.enderdragon.wings", 0.45F, 1.85F);
    }

    private static void follow(EntityPlayer p, State s, long now) {
        Rush rush = s.rush;
        if (rush == null) return;
        if (now > rush.expires || p.isRiding() || p.isPlayerSleeping() || rush.trail.isDead) {
            s.rush = null;
            return;
        }
        Vec3 from = rush.last;
        Vec3 current = body(p);
        double dx = current.xCoord - from.xCoord, dz = current.zCoord - from.zCoord;
        double forward = dx * rush.trail.fx + dz * rush.trail.fz;
        double lateral = Math.abs(dx * rush.trail.fz - dz * rush.trail.fx);
        if (lateral > 0.85 || forward > rush.remaining + 0.85 || Math.abs(current.yCoord - from.yCoord) > 2) {
            s.rush = null;
            return;
        }
        if (forward <= 0.01) return;
        double d = Math.min(forward, rush.remaining);
        Vec3 to = Vec3.createVectorHelper(from.xCoord + rush.trail.fx * d, current.yCoord,
            from.zCoord + rush.trail.fz * d);
        rush.remaining -= d;
        rush.last = to;
        if (rush.remaining < 0.025) s.rush = null;
        double half = p.height * 0.5;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(from.xCoord, from.yCoord, from.zCoord,
            from.xCoord, from.yCoord, from.zCoord).addCoord(to.xCoord - from.xCoord,
                to.yCoord - from.yCoord, to.zCoord - from.zCoord).expand(0.75, half, 0.75);
        World world = s.world;
        if (!loaded(world, area) || world.func_147447_a(
            Vec3.createVectorHelper(from.xCoord, from.yCoord, from.zCoord),
            Vec3.createVectorHelper(to.xCoord, to.yCoord, to.zCoord), false, true, false) != null) {
            s.rush = null;
            return;
        }
        ComponentAshKingdom skill = s.skill;
        float power = rush.power;
        WeaponBurstMessage scars=null;
        DamageSource hit = new EntityDamageSourceIndirect("player", rush.trail, p);
        for (Object obj : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            EntityLivingBase mob = (EntityLivingBase) obj;
            if (rush.struck.contains(mob.getEntityId()) || !mob.isEntityAlive()
                || !CombatTargeting.canDamage(p, mob, false)) continue;
            AxisAlignedBB b = mob.boundingBox.expand(0.75, p.height * 0.5, 0.75);
            if (!b.isVecInside(from) && !b.isVecInside(to) && b.calculateIntercept(from, to) == null) continue;
            if (world.func_147447_a(Vec3.createVectorHelper(from.xCoord, from.yCoord, from.zCoord),
                Vec3.createVectorHelper(mob.posX, mob.boundingBox.minY + mob.height * 0.5, mob.posZ),
                false, true, false) != null) continue;
            rush.struck.add(mob.getEntityId());
            if (!RPGDamageSources.dealIndependentProjectileDamage(mob, hit, power * skill.dashMultiplier)) continue;
            if (!rush.rewarded) grantResistance(p, skill);
            rush.rewarded = true;
            int detonations = s.bursts.getOrDefault(mob.getEntityId(), 0);
            if (!mob.isEntityAlive() || detonations >= 2) continue;
            MarkManager.apply(mob, AshScarMarkType.ID, 1, p);
            if (MarkManager.getStacks(mob, AshScarMarkType.ID) >= AshScarMarkType.MAX) {
                if(scars==null) scars=WeaponBurstMessage.contacts(WeaponBurstMessage.ASH_DETONATION,p.posX,p.posY,p.posZ);
                scars.contact(mob.posX,mob.boundingBox.minY+mob.height*.54,mob.posZ,.55+.37*mob.width);
                s.bursts.put(mob.getEntityId(), detonations + 1);
                MarkManager.remove(mob, AshScarMarkType.ID, MarkRemovalReason.CONSUMED);
                RPGDamageSources.dealIndependentProjectileDamage(mob, hit, power * skill.burstMultiplier);
                world.playSoundEffect(mob.posX, mob.posY, mob.posZ, "random.glass", 0.7F, 0.7F);
            }
        }
        if(scars!=null) scars.send(world);
    }

    public static boolean loaded(World world, AxisAlignedBB box) {
        return world.checkChunksExist((int) Math.floor(box.minX), 0, (int) Math.floor(box.minZ),
            (int) Math.floor(box.maxX), 255, (int) Math.floor(box.maxZ));
    }
}
