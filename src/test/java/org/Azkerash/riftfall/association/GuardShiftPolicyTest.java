package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class GuardShiftPolicyTest {
    private List<UUID> roster(int n) {
        var result = new ArrayList<UUID>();
        for (int i = 0; i < n; i++) result.add(new UUID(0, i));
        return result;
    }

    @Test
    void smallForcesKeepEveryGuardOnNightDuty() {
        for (int n = 1; n < 4; n++) assertTrue(GuardShiftPolicy.dayShift(roster(n)).isEmpty());
    }

    @Test
    void rotationLeavesAtLeastTwoGuardsOnEachShift() {
        for (int n = 4; n <= 12; n++) {
            var day = GuardShiftPolicy.dayShift(roster(n));
            assertTrue(day.size() >= 2);
            assertTrue(n - day.size() >= 2);
            assertTrue(Math.abs(n - 2 * day.size()) <= 1);
        }
    }

    @Test
    void rosterIterationOrderDoesNotChangeAssignments() {
        var guards = roster(7);
        var expected = GuardShiftPolicy.dayShift(guards);
        Collections.reverse(guards);
        assertEquals(expected, GuardShiftPolicy.dayShift(guards));
    }

    @Test
    void dayBoundariesAndTimeSkippingUseWorldTime() {
        assertFalse(GuardShiftPolicy.night(11999));
        assertTrue(GuardShiftPolicy.night(12000));
        assertTrue(GuardShiftPolicy.night(23999));
        assertFalse(GuardShiftPolicy.night(24000));
        assertTrue(GuardShiftPolicy.night(24000L * 100 + 14000));
    }
}
