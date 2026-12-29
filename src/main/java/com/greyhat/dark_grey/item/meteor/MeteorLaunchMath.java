package com.greyhat.dark_grey.item.meteor;

import net.minecraft.util.Vec3;

public class MeteorLaunchMath {

    public static float clampElevation(float viewElevationDeg, float minDeg, float maxDeg) {
        if (viewElevationDeg < minDeg) return minDeg;
        if (viewElevationDeg > maxDeg) return maxDeg;
        return viewElevationDeg;
    }

    public static Vec3 computeInitialVelocity(float yaw, float pitch, int heldTicks, int minChargeTicks,
        int maxChargeTicks, float minSpeed, float maxSpeed, float minLaunchElevationDeg, float maxLaunchElevationDeg) {

        // Minecraft pitch: positive is looking down.
        // We define viewElevationDeg such that positive is looking up.
        float viewElevationDeg = -pitch;
        float launchElevationDeg = clampElevation(viewElevationDeg, minLaunchElevationDeg, maxLaunchElevationDeg);

        float chargeRatio = 0.0f;
        if (heldTicks >= minChargeTicks) {
            chargeRatio = Math
                .min(1.0f, (float) (heldTicks - minChargeTicks) / Math.max(1, maxChargeTicks - minChargeTicks));
        }

        float speed = minSpeed + (maxSpeed - minSpeed) * chargeRatio;

        float radYaw = (float) Math.toRadians(yaw);
        float radPitch = (float) Math.toRadians(launchElevationDeg);

        // Calculate components
        float horizontal = (float) (speed * Math.cos(radPitch));
        float vertical = (float) (speed * Math.sin(radPitch));

        // Minecraft yaw: 0 is Z+, 90 is X-, 180 is Z-, 270 is X+
        float mx = (float) (-Math.sin(radYaw) * horizontal);
        float mz = (float) (Math.cos(radYaw) * horizontal);

        return Vec3.createVectorHelper(mx, vertical, mz);
    }
}
