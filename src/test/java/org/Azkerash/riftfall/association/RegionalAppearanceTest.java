package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RegionalAppearanceTest {
    @Test
    void regionalPopulationsDifferButKeepEveryPalette() {
        double[] mean = new double[3];
        int r = 0;
        for (var region : RegionalAppearance.Region.values()) {
            var seen = new java.util.HashSet<Integer>();
            for (int seed = 0; seed < 10000; seed++) {
                int skin = RegionalAppearance.skin(seed, region);
                seen.add(skin);
                mean[r] += skin;
                assertEquals(skin, RegionalAppearance.skin(seed, region));
            }
            assertEquals(6, seen.size());
            mean[r++] /= 10000;
        }
        assertTrue(mean[0] < mean[1] - 1);
        assertTrue(mean[2] > mean[1] + 1);
    }

    @Test
    void everyEyeColorAppearsWithGentleRegionalBias() {
        int coldLight = 0, sunnyLight = 0;
        for (var region : RegionalAppearance.Region.values()) {
            var seen = new java.util.HashSet<Integer>();
            for (int seed = 0; seed < 10000; seed++) {
                int eye = RegionalAppearance.eyes(seed, region);
                seen.add(eye);
                if (eye == 0 || eye == 4) {
                    if (region == RegionalAppearance.Region.COLD) {
                        coldLight++;
                    }
                    if (region == RegionalAppearance.Region.SUNNY) {
                        sunnyLight++;
                    }
                }
            }
            assertEquals(6, seen.size());
        }
        assertTrue(coldLight > sunnyLight);
        assertTrue(sunnyLight > 1000);
    }
}
