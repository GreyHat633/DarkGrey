package com.greyhat.dark_grey.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 复用原版粒子图集和渲染批次，大片薄雾轻轻散开，细金屑更亮、更短。 */
@SideOnly(Side.CLIENT)
public final class EntityPenanceMistFX extends EntityFX {

    private final boolean spark;
    private final float size;

    public EntityPenanceMistFX(World world, double x, double y, double z, double vx, double vy, double vz,
        boolean spark) {
        super(world, x, y, z);
        this.spark = spark;
        noClip = true;
        motionX = vx;
        motionY = vy;
        motionZ = vz;
        particleMaxAge = (spark ? 7 : 12) + rand.nextInt(5);
        size = (spark ? 0.55F : 2.35F) * (0.85F + rand.nextFloat() * 0.3F);
        particleRed = 1.0F;
        particleGreen = spark ? 0.88F : 0.76F;
        particleBlue = spark ? 0.52F : 0.32F;
        particleScale = size;
        particleAlpha = spark ? 0.78F : 0.07F;
        setParticleTextureIndex(spark ? 1 : 7);
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (++particleAge >= particleMaxAge) {
            setDead();
            return;
        }
        float t = particleAge / (float) particleMaxAge;
        if (spark) {
            particleAlpha = 0.78F * (1 - t * t);
            particleScale = size * (1 - 0.6F * t);
            motionY -= 0.012;
        } else {
            particleAlpha = 0.19F * Math.min(1, 0.4F + 4 * t) * (1 - t * t);
            particleScale = size * (0.84F + 0.85F * t);
            setParticleTextureIndex(7 - (int) (3 * t));
        }
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.94;
        motionY *= 0.96;
        motionZ *= 0.94;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return spark ? 0xF000F0 : super.getBrightnessForRender(partialTicks) | 0xD0;
    }
}
