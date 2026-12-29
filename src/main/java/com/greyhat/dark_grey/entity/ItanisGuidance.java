package com.greyhat.dark_grey.entity;

import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import com.greyhat.dark_grey.api.CombatTargeting;

/** One short-lived candidate snapshot per volley. No global player or world references. */
public final class ItanisGuidance {
    private List<EntityLivingBase> nearby;
    private long stamp;
    private double x, y, z, radius;

    @SuppressWarnings("unchecked")
    private void refresh(EntityItanisArrow a, double range) {
        long now = a.worldObj.getTotalWorldTime();
        if (nearby != null && now >= stamp && now - stamp < 4 && range == radius
            && Math.abs(x - a.posX) <= 5 && Math.abs(y - a.posY) <= 5 && Math.abs(z - a.posZ) <= 5) return;
        stamp = now;
        x = a.posX;
        y = a.posY;
        z = a.posZ;
        radius = range;
        double r = range + 5;
        nearby = a.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, a.boundingBox.expand(r, r, r));
    }

    static boolean valid(EntityItanisArrow a, EntityLivingBase owner, EntityLivingBase e, AxisAlignedBB box) {
        return e.worldObj == a.worldObj && e.isEntityAlive() && box.intersectsWith(e.boundingBox)
            && !a.alreadyHit(e) && CombatTargeting.canDamage(owner, e, false);
    }

    static boolean clear(EntityItanisArrow a, EntityLivingBase e) {
        return a.worldObj.rayTraceBlocks(Vec3.createVectorHelper(a.posX, a.posY, a.posZ),
            Vec3.createVectorHelper(e.posX, e.boundingBox.minY + e.height * .5, e.posZ)) == null;
    }

    // Compare the aim ray to the silhouette. On a direct overlap the nearer body wins.
    static double score(double dx, double dy, double dz, double width, double height, Vec3 aim) {
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double along = aim.xCoord * dx + aim.yCoord * dy + aim.zCoord * dz;
        if (along <= 0) return 2 - along / Math.max(.001, distance) + distance * .00001;
        double ex = Math.max(0, Math.abs(dx - along * aim.xCoord) - width * .5);
        double ey = Math.max(0, Math.abs(dy - along * aim.yCoord) - height * .5);
        double ez = Math.max(0, Math.abs(dz - along * aim.zCoord) - width * .5);
        return Math.sqrt(ex * ex + ey * ey + ez * ez) / Math.max(.001, distance) + distance * .00001;
    }

    EntityLivingBase select(EntityItanisArrow a, EntityLivingBase owner, double range, boolean initial) {
        refresh(a, range);
        AxisAlignedBB box = a.boundingBox.expand(range, range, range);
        Vec3 aim = initial ? owner.getLookVec() : Vec3.createVectorHelper(a.motionX, a.motionY, a.motionZ).normalize();
        double ox = initial ? owner.posX : a.posX;
        double oy = initial ? owner.posY + owner.getEyeHeight() : a.posY;
        double oz = initial ? owner.posZ : a.posZ;
        EntityLivingBase best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EntityLivingBase e : nearby) {
            if (!valid(a, owner, e, box)) continue;
            double dx = e.posX - ox, dy = e.boundingBox.minY + e.height * .5 - oy, dz = e.posZ - oz;
            double s = score(dx, dy, dz, e.width, e.height, aim);
            if (s >= bestScore || (initial && !owner.canEntityBeSeen(e)) || !clear(a, e)) continue;
            best = e;
            bestScore = s;
        }
        return best;
    }
}
