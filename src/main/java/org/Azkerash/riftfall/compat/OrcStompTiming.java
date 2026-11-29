package org.Azkerash.riftfall.compat;

/** Authored at twenty frames per second: the final two frames are two game ticks. */
public final class OrcStompTiming {
    public static final int COMMIT_TICKS = 2;
    public static final int RIPPLE_TICKS = 8;

    public static boolean committed(long impactTick, long now) {
        return now >= impactTick - COMMIT_TICKS;
    }

    public static double rippleRadius(double radius, long elapsed) {
        return Math.max(0, radius) * Math.clamp((elapsed + 1.0) / RIPPLE_TICKS, 0, 1);
    }

    private OrcStompTiming() {}
}
