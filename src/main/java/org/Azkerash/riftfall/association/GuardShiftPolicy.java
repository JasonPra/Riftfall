package org.Azkerash.riftfall.association;

import java.util.*;

/** Two-person patrols where staffing permits; small forces concentrate on night protection. */
public final class GuardShiftPolicy {
    public static boolean night(long dayTime) {
        return Math.floorMod(dayTime, 24000) >= 12000;
    }

    public static Set<UUID> dayShift(Collection<UUID> guards) {
        var roster = guards.stream().distinct().sorted().toList();
        if (roster.size() < 4) return Set.of();
        var day = new HashSet<UUID>();
        for (int i = 0; i < roster.size() / 2; i++) day.add(roster.get(i));
        return Set.copyOf(day);
    }

    private GuardShiftPolicy() {}
}
