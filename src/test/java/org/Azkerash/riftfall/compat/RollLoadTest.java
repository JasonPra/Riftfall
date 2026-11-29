package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RollLoadTest {
    @Test
    void boundariesIncludeEveryLoadWithoutTreatingInventoryAsCapacity() {
        assertEquals(RollLoad.Tier.LIGHT, RollLoad.tier(0));
        assertEquals(RollLoad.Tier.LIGHT, RollLoad.tier(20));
        assertEquals(RollLoad.Tier.MEDIUM, RollLoad.tier(20.01));
        assertEquals(RollLoad.Tier.MEDIUM, RollLoad.tier(40));
        assertEquals(RollLoad.Tier.HEAVY, RollLoad.tier(40.01));
        assertEquals(RollLoad.Tier.HEAVY, RollLoad.tier(Double.NaN));
    }

    @Test
    void heavierRollsAreSlowerShorterAndMoreExpensive() {
        var l = RollLoad.Tier.LIGHT;
        var m = RollLoad.Tier.MEDIUM;
        var h = RollLoad.Tier.HEAVY;
        assertTrue(l.speed > m.speed && m.speed > h.speed);
        assertTrue(l.distance > m.distance && m.distance > h.distance);
        assertTrue(l.stamina < m.stamina && m.stamina < h.stamina);
    }

    @Test
    void slowingTheClipDoesNotExtendTheHeavyInvulnerabilityWindow() {
        for (var tier : RollLoad.Tier.values()) {
            float start = tier.invulnerabilityStart, end = start + tier.invulnerabilityDuration;
            assertFalse(tier.invulnerable((start - .01F) * tier.speed));
            assertTrue(tier.invulnerable((start + .01F) * tier.speed));
            assertFalse(tier.invulnerable((end + .01F) * tier.speed));
            assertFalse(tier.invulnerable(.5F * tier.speed));
        }
        assertEquals(.1F, RollLoad.Tier.HEAVY.invulnerabilityDuration, .0001F);
    }
}
