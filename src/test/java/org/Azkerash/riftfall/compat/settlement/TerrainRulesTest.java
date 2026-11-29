package org.Azkerash.riftfall.compat.settlement;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class TerrainRulesTest {
    private List<TerrainRules.Column> footprint() {
        var cells = new ArrayList<TerrainRules.Column>();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                cells.add(new TerrainRules.Column(x, z));
            }
        }
        return cells;
    }

    private TerrainRules.Cell ground(int y, int top) {
        return y <= top ? TerrainRules.Cell.GROUND : TerrainRules.Cell.CLEAR;
    }

    @Test
    void flatAndShallowSupportedSitesPass() {
        assertTrue(TerrainRules.fits(footprint(), 64, 10, 3, (x, y, z) -> ground(y, 64)));
        assertTrue(
                TerrainRules.fits(
                        footprint(), 64, 10, 3, (x, y, z) -> ground(y, x == 3 ? 61 : 64)));
    }

    @Test
    void aCliffOrHoleAnywhereInTheFootprintFailsEvenWithASoundCenter() {
        assertFalse(
                TerrainRules.fits(
                        footprint(), 64, 10, 3, (x, y, z) -> ground(y, x == 3 ? 40 : 64)));
        assertFalse(
                TerrainRules.fits(
                        footprint(),
                        64,
                        10,
                        3,
                        (x, y, z) -> ground(y, x == 1 && z == 1 ? 40 : 64)));
    }

    @Test
    void hillsideAndOverhangClearanceAreCheckedAboveEveryColumn() {
        assertFalse(
                TerrainRules.fits(
                        footprint(), 64, 10, 3, (x, y, z) -> ground(y, x == 3 ? 70 : 64)));
        assertFalse(
                TerrainRules.fits(
                        footprint(),
                        64,
                        10,
                        3,
                        (x, y, z) ->
                                y == 72 && x == -2 ? TerrainRules.Cell.GROUND : ground(y, 64)));
    }

    @Test
    void associationsRequireFlatterGroundThanRiftPlatforms() {
        TerrainRules.Sampler slope = (x, y, z) -> ground(y, x == 3 ? 62 : 64);
        assertTrue(TerrainRules.fits(footprint(), 64, 10, 3, slope));
        assertFalse(TerrainRules.fits(footprint(), 64, 10, 1, slope));
    }

    @Test
    void fluidsAndNonTerrainSupportsAreRejected() {
        assertFalse(
                TerrainRules.fits(
                        footprint(),
                        64,
                        10,
                        3,
                        (x, y, z) -> x == 2 && y == 64 ? TerrainRules.Cell.FLUID : ground(y, 63)));
        assertFalse(
                TerrainRules.fits(
                        footprint(),
                        64,
                        10,
                        3,
                        (x, y, z) ->
                                x == 2 && y == 64 ? TerrainRules.Cell.BLOCKED : ground(y, 63)));
        assertFalse(TerrainRules.fits(List.of(), 64, 10, 3, (x, y, z) -> ground(y, 64)));
    }
}
