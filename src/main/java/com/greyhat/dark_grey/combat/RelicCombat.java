package com.greyhat.dark_grey.combat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import com.greyhat.dark_grey.api.*;
import com.greyhat.dark_grey.entity.*;
import com.greyhat.dark_grey.mark.*;
import com.greyhat.dark_grey.mark.api.MarkRemovalReason;
import com.greyhat.dark_grey.mark.type.DepthMark;
import com.greyhat.dark_grey.util.DirectAttackClassifier;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class RelicCombat {
    public static final String BOOK="abyss_pages", TIDE="eternal_tide", WAND="defilement", ANCHOR="ocean_anchor";
    public static final String WARD="GreyPageWard", RESCUE="GreyPageRescue", PULL="GreyAnchorFall";
    public static final String FORM="GreyTideEnd", CHAIN="GreyTideHits", FILTH="GreyDefilement";
    private static final String RIGHT="GreyPageRight", LEFT="GreyPageLeft";
    private final List<Runnable> conversions=new ArrayList<>();

    // 1.7.10's block ray marcher writes its current voxel boundary into the start vector.
    // Never pass the muzzle / preview origin itself: entities and trails need the whole segment.
    public static MovingObjectPosition blockHit(World world, Vec3 start, Vec3 end) {
        return world.func_147447_a(Vec3.createVectorHelper(start.xCoord,start.yCoord,start.zCoord),end,false,true,false);
    }

    public static String id(ItemStack stack) {
        return stack!=null && stack.getItem() instanceof IRPGItemContainer
            ? ((IRPGItemContainer)stack.getItem()).getRpgItemId() : "";
    }
    public static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }
    public static boolean active(ItemStack s, World w) {
        return s!=null && s.hasTagCompound() && s.getTagCompound().getLong(FORM)>w.getTotalWorldTime();
    }
    public static boolean protectedNow(EntityLivingBase e) {
        return e instanceof EntityPlayer && e.getEntityData().getLong(WARD)>e.worldObj.getTotalWorldTime();
    }
    public static void fixed(EntityLivingBase t, EntityLivingBase src, String id, float amount) {
        if(t.worldObj.isRemote || !t.isEntityAlive() || !(amount>0) || protectedNow(t)
            || t instanceof EntityPlayer && ((EntityPlayer)t).capabilities.disableDamage) return;
        if(GunGear.block(t))return;
        DamageSource source=RPGDamageSources.causeMarkDamage(id,src);
        float hp=t.getHealth();
        t.setHealth(Math.max(0,hp-amount));
        t.func_110142_aN().func_94547_a(source,hp,Math.min(hp,amount));
        if(t.getHealth()<=0) t.onDeath(source);
    }

    public static void launch(EntityPlayer p, boolean volley) {
        World w=p.worldObj;
        if(w.isRemote || !p.isEntityAlive() || (volley && !protectedNow(p))) return;
        long now=w.getTotalWorldTime();
        String key=volley?LEFT:RIGHT;
        if(now<p.getEntityData().getLong(key)) return;
        EntityLivingBase target=EntityAbyssPage.acquire(p);
        boolean fired=false;
        for(int i=0;i<(volley?4:1);i++) fired|=w.spawnEntityInWorld(new EntityAbyssPage(p,target,volley?i:-1));
        if(!fired)return;
        p.getEntityData().setLong(key,now+24);
        w.playSoundAtEntity(p,"mob.ghast.fireball",.35F,1.65F);
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void save(LivingDeathEvent e) {
        if(!(e.entityLiving instanceof EntityPlayer) || e.entityLiving.worldObj.isRemote) return;
        EntityPlayer p=(EntityPlayer)e.entityLiving;
        if(MartyrCast.isCharging(p)) return;
        long now=p.worldObj.getTotalWorldTime();
        NBTTagCompound data=p.getEntityData();
        if (!protectedNow(p)) {
            if(!BOOK.equals(id(p.getHeldItem())) || data.getLong(RESCUE)>now) return;
            data.setLong(RESCUE,now+600);
            data.setLong(WARD,now+200);
            p.worldObj.playSoundAtEntity(p,"mob.endermen.portal",.6F,.65F);
            p.addChatMessage(new ChatComponentText("§b渊之页 §7· §f生命锁定为 1，庇护持续 10 秒"));
        }
        e.setCanceled(true);
        p.setHealth(1);
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void guard(LivingAttackEvent e) {
        if(!e.entityLiving.worldObj.isRemote && protectedNow(e.entityLiving)) e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void heal(LivingHealEvent e) {
        if(!e.entityLiving.worldObj.isRemote && protectedNow(e.entityLiving)) e.setCanceled(true);
    }
    @SubscribeEvent public void clone(PlayerEvent.Clone e) {
        if(e.entityPlayer.worldObj.isRemote) return;
        NBTTagCompound old=e.original.getEntityData(), n=e.entityPlayer.getEntityData();
        for(String key:new String[]{RESCUE,RIGHT,LEFT,WARD})
            if(!e.wasDeath || !WARD.equals(key)) n.setLong(key,old.getLong(key));
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer p=event.player;
        if(event.phase!=TickEvent.Phase.END || p.worldObj.isRemote) return;
        if(protectedNow(p) && p.getHealth()!=1) p.setHealth(1);
        if(p.onGround && p.getEntityData().hasKey(PULL)) p.getEntityData().removeTag(PULL);
    }
    @SubscribeEvent public void fall(LivingFallEvent e) {
        if(e.entityLiving instanceof EntityPlayer && !e.entityLiving.worldObj.isRemote
            && e.entityLiving.getEntityData().getLong(PULL)>e.entityLiving.worldObj.getTotalWorldTime()) {
            e.entityLiving.getEntityData().removeTag(PULL);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public void hurt(LivingHurtEvent event) {
        EntityLivingBase t=event.entityLiving;
        DamageSource s=event.source;
        if(t.worldObj.isRemote || !(event.ammount>0) || ClockStop.settling(t,s)
            || RPGDamageSources.isFoolsHangingDamage(s) || s instanceof MartyrCast.BlastDamage) return;
        if(protectedNow(t)) {event.setCanceled(true);return;}
        MarkContainer marks=MarkContainer.get(t);
        if(marks==null || marks.isEmpty()) return;
        if(marks.hasMark(DepthMark.PRESSURE)) event.ammount=DepthMark.amplify(t,event.ammount);
        Entity source=s.getEntity();
        if(!marks.hasMark(DepthMark.SEAL) || !(source instanceof EntityPlayer) || source==t) return;
        if(!DirectAttackClassifier.isDirectAttack(s) && !(s.getSourceOfDamage() instanceof EntityArrow)
            && !"arrow".equals(s.damageType)) return;
        MarkManager.remove(t,DepthMark.SEAL,MarkRemovalReason.CONSUMED);
        // Wait until the triggering hit has deducted health. Do not re-enter its damage pipeline.
        conversions.add(()->DepthMark.give(t,DepthMark.PRESSURE,2,(EntityPlayer)source));
    }
    @SubscribeEvent public void end(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || conversions.isEmpty()) return;
        for(Runnable r:conversions) r.run();
        conversions.clear();
    }
}
