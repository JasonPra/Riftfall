package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OrcStompTimingTest {
    @Test
    void keepsTheExistingWindupInterruptibleUntilTheLastTwoFrames() {
        long impact = 1040;
        for (long now = 1000; now < 1038; now++) {
            assertFalse(OrcStompTiming.committed(impact, now));
        }
        assertTrue(OrcStompTiming.committed(impact, 1038));
        assertTrue(OrcStompTiming.committed(impact, 1039));
        // Telegraph updates every other tick: poise lasts until the authoritative release.
        assertTrue(OrcStompTiming.committed(impact, 1041));
    }

    @Test
    void rippleExpandsToTheExactDamageBoundaryWithoutOvershooting() {
        double previous = 0;
        for (int tick = 0; tick < OrcStompTiming.RIPPLE_TICKS; tick++) {
            double radius = OrcStompTiming.rippleRadius(4, tick);
            assertTrue(radius > previous && radius <= 4);
            previous = radius;
        }
        assertEquals(4, previous);
        assertEquals(4, OrcStompTiming.rippleRadius(4, 100));
    }
}
