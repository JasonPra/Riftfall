package org.Azkerash.riftfall.compat.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RoadProfileTest {
    @Test
    void removesIsolatedHolesAndMoundsWithoutMutatingTheSurvey() {
        int[] terrain = {64, 64, 60, 64, 64, 68, 64, 64};
        assertArrayEquals(new int[] {64, 64, 64, 64, 64, 64, 64, 64}, RoadProfile.smooth(terrain));
        assertEquals(60, terrain[2]);
    }

    @Test
    void steepRoadsRemainWalkableInBothDirections() {
        for (int[] terrain : new int[][] {{60, 61, 68, 69, 70}, {70, 69, 68, 61, 60}}) {
            int[] road = RoadProfile.smooth(terrain);
            for (int i = 1; i < road.length; i++) assertTrue(Math.abs(road[i] - road[i - 1]) <= 1);
        }
    }
}
