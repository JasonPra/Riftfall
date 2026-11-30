package org.Azkerash.riftfall.economy;

import static org.junit.jupiter.api.Assertions.*;

import org.Azkerash.riftfall.compat.worldgen.RoadProfile;
import org.Azkerash.riftfall.justice.SentenceRules;
import org.junit.jupiter.api.Test;

class VillageRulesTest {
    @Test
    void sentencesEscalateWithoutOverflow() {
        assertEquals(12000, SentenceRules.ticks(0));
        assertEquals(18000, SentenceRules.ticks(1));
        assertEquals(42000, SentenceRules.ticks(Integer.MAX_VALUE));
        assertEquals(12000, SentenceRules.ticks(-1));
    }

    @Test
    void roadsRemovePotholesAndStayWalkable() {
        int[] raw = {64, 64, 60, 64, 64, 70, 71, 71};
        var smooth = RoadProfile.smooth(raw);
        assertEquals(64, smooth[2]);
        for (int i = 1; i < smooth.length; i++) {
            assertTrue(Math.abs(smooth[i] - smooth[i - 1]) <= 1);
        }
        assertEquals(60, raw[2]);
    }
}
