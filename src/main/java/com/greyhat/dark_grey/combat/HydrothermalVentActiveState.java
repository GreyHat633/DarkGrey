package com.greyhat.dark_grey.combat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class HydrothermalVentActiveState {

    private final EntityPlayer player;
    private final ItemStack weaponStack;
    private int remainingTicks;
    private double lastSpawnX;
    private double lastSpawnZ;

    public HydrothermalVentActiveState(EntityPlayer player, ItemStack weaponStack) {
        this.player = player;
        this.weaponStack = weaponStack;
        this.remainingTicks = 200; // 10 seconds
        this.lastSpawnX = player.posX;
        this.lastSpawnZ = player.posZ;
    }

    public EntityPlayer getPlayer() {
        return player;
    }

    public ItemStack getWeaponStack() {
        return weaponStack;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public void decrementTicks() {
        remainingTicks--;
    }

    public double getLastSpawnX() {
        return lastSpawnX;
    }

    public double getLastSpawnZ() {
        return lastSpawnZ;
    }

    public void updateLastSpawn(double x, double z) {
        this.lastSpawnX = x;
        this.lastSpawnZ = z;
    }

    private double accumulatedDistance;

    public double getAccumulatedDistance() {
        return accumulatedDistance;
    }

    public void setAccumulatedDistance(double dist) {
        this.accumulatedDistance = dist;
    }
}
