package com.greyhat.dark_grey.combat;

/** All deadlines are exclusive world ticks. A guard and a rift may overlap. */
final class KingdomWindow {

    long lastSwing = Long.MIN_VALUE;
    long guardEnd, guardReady, riftEnd, dashReady;
    int count;
    boolean parried;

    void expire(long now, int gap) {
        if (count > 0 && now - lastSwing > gap) count = 0;
    }

    boolean swing(long now, int gap, int required, int duration, int interval) {
        if (now < riftEnd || lastSwing != Long.MIN_VALUE && now - lastSwing < interval) return false;
        expire(now, gap);
        lastSwing = now;
        // 未判定成功的格挡预留失败冷却。冷却期间可挥剑，但不攒下一次撕裂。
        if (now < guardReady) {
            count = 0;
            return true;
        }
        if (++count >= required) {
            count = 0;
            riftEnd = now + duration;
        }
        return true;
    }

    boolean guard(long now, int length, int cooldown) {
        if (now < riftEnd || now < guardEnd || now < guardReady) return false;
        guardEnd = now + length;
        // Reserve the miss cooldown up front so a slot change cannot bypass it.
        guardReady = guardEnd + cooldown;
        count = 0;
        parried = false;
        return true;
    }

    boolean parry(long now, int duration) {
        if (now >= guardEnd || parried) return false;
        parried = true;
        guardReady = 0;
        riftEnd = now + duration;
        return true;
    }

    boolean dash(long now, int cooldown) {
        if (now < guardReady || now >= riftEnd || now < dashReady) return false;
        dashReady = now + cooldown;
        return true;
    }

    static int left(long end, long now) {
        return (int) Math.max(0, end - now);
    }
}
