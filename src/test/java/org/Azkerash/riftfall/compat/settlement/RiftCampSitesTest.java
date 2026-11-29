package org.Azkerash.riftfall.compat.settlement;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.List;

class RiftCampSitesTest {
    private TerrainRules.Cell ground(int y, int surface) {
        return y <= surface ? TerrainRules.Cell.GROUND : TerrainRules.Cell.CLEAR;
    }

    @Test
    void gentleSlopeHasACompleteSupportedPlot() {
        var result =
                RiftCampSites.select(
                        List.of(new TerrainRules.Column(0, 0)),
                        60,
                        70,
                        (x, y, z) -> ground(y, x < 0 ? 62 : 64),
                        p -> 64);
        assertEquals(new RiftCampSites.Site(0, 64, 0), result.orElseThrow());
    }

    @Test
    void badFirstCandidateDoesNotDiscardAValidNearbySite() {
        var result =
                RiftCampSites.select(
                        List.of(new TerrainRules.Column(0, 0), new TerrainRules.Column(30, 0)),
                        60,
                        70,
                        (x, y, z) -> ground(y, x < 10 ? 40 : 64),
                        p -> 64);
        assertEquals(new RiftCampSites.Site(30, 64, 0), result.orElseThrow());
    }

    @Test
    void waterAndDeepVoidsAreNotApprovedByTheSearch() {
        var candidates = List.of(new TerrainRules.Column(0, 0));
        assertTrue(
                RiftCampSites.select(
                                candidates,
                                60,
                                70,
                                (x, y, z) ->
                                        x == 5 && y == 64 ? TerrainRules.Cell.FLUID : ground(y, 64),
                                p -> 64)
                        .isEmpty());
        assertTrue(
                RiftCampSites.select(
                                candidates,
                                60,
                                70,
                                (x, y, z) -> ground(y, x == 5 ? 59 : 64),
                                p -> 64)
                        .isEmpty());
    }

    @Test
    void selectedCampMustStayWithinTheAllowedElevationBand() {
        assertTrue(
                RiftCampSites.select(
                                List.of(new TerrainRules.Column(0, 0)),
                                60,
                                65,
                                (x, y, z) -> ground(y, 80),
                                p -> 80)
                        .isEmpty());
    }
}
