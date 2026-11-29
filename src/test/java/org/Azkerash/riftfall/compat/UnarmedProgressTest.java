package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class UnarmedProgressTest {
    @Test
    void eachLevelAdvancesOnePercentAndCaps() {
        assertEquals(0, UnarmedProgress.proficiency(-1));
        assertEquals(.37, UnarmedProgress.proficiency(37), 1e-9);
        assertEquals(1, UnarmedProgress.proficiency(200));
    }

    @Test
    void noviceAndMasterHaveDifferentCombatLimits() {
        assertEquals(.55, UnarmedProgress.speed(0), 1e-9);
        assertEquals(.5, UnarmedProgress.damage(0), 1e-9);
        assertEquals(1, UnarmedProgress.speed(100));
        assertEquals(1, UnarmedProgress.damage(100));
        for (int i = 1; i <= 100; i++) {
            assertTrue(UnarmedProgress.speed(i) > UnarmedProgress.speed(i - 1));
            assertTrue(UnarmedProgress.damage(i) > UnarmedProgress.damage(i - 1));
        }
    }

    @Test
    void coinTrainingIncreasesAndStopsAtMastery() {
        assertEquals(122, UnarmedProgress.coins(1));
        assertEquals(22100, UnarmedProgress.coins(100));
        assertEquals(0, UnarmedProgress.coins(101));
        for (int i = 2; i <= 100; i++)
            { assertTrue(UnarmedProgress.coins(i) > UnarmedProgress.coins(i - 1)); }
    }
}
