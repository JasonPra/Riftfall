package org.Azkerash.riftfall.compat;

/** Shared, bounded balance rules for the one proficiency counter. */
public final class UnarmedProgress {
    public static final int MAX = 100;

    public static int level(int level) {
        return Math.clamp(level, 0, MAX);
    }

    public static double proficiency(int level) {
        return level(level) / 100.0;
    }

    public static double speed(int level) {
        return .55 + .45 * proficiency(level);
    }

    public static double damage(int level) {
        return .50 + .50 * proficiency(level);
    }

    public static long coins(int nextLevel) {
        return nextLevel < 1 || nextLevel > MAX
                ? 0
                : 100L + 20L * nextLevel + 2L * nextLevel * nextLevel;
    }

    private UnarmedProgress() {}
}
