package com.greyhat.dark_grey.combat;

/** Both sides use world time rather than the locally observed age of a player. */
public final class SupernovaOrbit {
    private SupernovaOrbit() {}

    public static double angle(long time, int id, double partial) {
        return ((time % 144) + partial) * (2 * Math.PI / 144) + (id & 31) * .16;
    }

    public static double radius(double angle) {
        return 1.21 + .09 * Math.cos(2 * angle);
    }

    public static double lift(double angle) {
        return .23 * Math.sin(angle) + .095 * Math.sin(3 * angle);
    }

    public static final double SPEED = 8.0 / 20.0;
    public static final int LIFETIME = 10 * 20;

    /** Bound the lead on fast entities and teleports. Aim directly on the final approach. */
    public static double lead(double delta, double distance) {
        return Math.max(-.48, Math.min(.48, delta)) * Math.min(3, Math.max(0, distance / SPEED - 1));
    }
}
