package com.greyhat.dark_grey.combat;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Ranges in blocks. Scatter guns have their own cone / grenade logic. */
public final class GunRange {
    public static final int LONG = 128, RAIN = 35;
    private GunRange() {}

    public static int traceLength(int mode) { return mode == 4 ? RAIN : LONG; }

    // Keep diagonal shots within the vanilla block ray walk limit.
    public static MovingObjectPosition wall(World w, Vec3 a, Vec3 b) {
        if (a.squareDistanceTo(b) <= 64 * 64) return RelicCombat.blockHit(w,a,b);
        Vec3 mid = Vec3.createVectorHelper((a.xCoord+b.xCoord)*.5,(a.yCoord+b.yCoord)*.5,(a.zCoord+b.zCoord)*.5);
        MovingObjectPosition first = RelicCombat.blockHit(w,a,mid);
        return first != null ? first : RelicCombat.blockHit(w,mid,b);
    }

    // Limit the broad phase along long diagonals. Overlapping segments hit a given target once.
    @SuppressWarnings("unchecked")
    public static Iterable<?> candidates(World w, AxisAlignedBB base, double x, double y, double z, double r) {
        int n = (int)Math.ceil(Math.sqrt(x*x+y*y+z*z)/32.);
        if (n < 3 || (Math.abs(x)<12 && Math.abs(z)<12) ||
            (Math.abs(y)<12 && (Math.abs(x)<12 || Math.abs(z)<12))) {
            return w.getEntitiesWithinAABB(EntityLivingBase.class,base.addCoord(x,y,z).expand(r,r,r));
        }
        Set<EntityLivingBase> result = new LinkedHashSet<EntityLivingBase>();
        AxisAlignedBB part = base.addCoord(x/n,y/n,z/n).expand(r,r,r);
        for(int i=0;i<n;i++){
            result.addAll(w.getEntitiesWithinAABB(EntityLivingBase.class,part.getOffsetBoundingBox(x*i/n,y*i/n,z*i/n)));
        }
        return result;
    }
}
