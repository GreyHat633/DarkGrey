package com.greyhat.dark_grey.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.event.MouseEvent;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.component.ComponentMantleCollapse;
import com.greyhat.dark_grey.network.ItanisModeSwitchMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class MantleInput {
    private static final String CLICK = "DarkGreyMantleClick";

    public static boolean press(MouseEvent event) {
        if (event.button != 0 || !event.buttonstate) return false;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (p == null || mc.currentScreen != null || !mc.inGameHasFocus || !p.isEntityAlive()) return false;
        ComponentMantleCollapse skill = ComponentMantleCollapse.held(p);
        if (skill == null) return false;
        NBTTagCompound data = p.getEntityData();
        long wait = data.getLong(CLICK) - p.ticksExisted;
        if (wait > 0 && wait <= skill.swingTicks) return true;
        data.setLong(CLICK, p.ticksExisted + skill.swingTicks);
        p.swingItem();
        Entity target = mc.objectMouseOver == null ? null : mc.objectMouseOver.entityHit;
        if (target != null && !target.isDead && target != p) mc.playerController.attackEntity(p, target);
        else DarkGrey.NETWORK.sendToServer(new ItanisModeSwitchMessage());
        return true;
    }

    @SubscribeEvent
    public void animate(TickEvent.PlayerTickEvent event) {
        EntityPlayer p = event.player;
        if (event.phase != TickEvent.Phase.END || !p.worldObj.isRemote) return;
        NBTTagCompound data = p.getEntityData();
        if (!data.hasKey(ComponentMantleCollapse.ANIMATION)) return;
        long age = p.ticksExisted - data.getLong(ComponentMantleCollapse.ANIMATION);
        ComponentMantleCollapse skill = ComponentMantleCollapse.held(p);
        int length = skill == null ? 0 : Math.round(skill.swingTicks * 0.7F);
        if (length == 0 || age >= length || age < -1) {
            data.removeTag(ComponentMantleCollapse.ANIMATION);
            return;
        }
        p.swingProgress = Math.max(0, age) / (float) length;
    }
}