package org.Azkerash.riftfall.territory;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class RegionShapeTest {
    @Test
    void bordersCoverNegativeCoordinatesAndPartialEdgeChunks() {
        assertEquals(
                Set.of(
                        RegionShape.chunk(-1, -1),
                        RegionShape.chunk(0, -1),
                        RegionShape.chunk(-1, 0),
                        RegionShape.chunk(0, 0)),
                RegionShape.rectangle(-1, -1, 15, 15));
    }

    @Test
    void lastPlayerLeavingReleasesWholeRegion() {
        var r = new RegionShape(Set.of(1L, 2L), Set.of(3L));
        assertEquals(Set.of(1L, 2L, 3L), RegionShape.active(List.of(r), Set.of(1L)));
        assertTrue(RegionShape.active(List.of(r), Set.of(8L)).isEmpty());
    }

    @Test
    void overlapIsKeptWhileAnyRegionRemainsOccupied() {
        var a = new RegionShape(Set.of(1L, 2L), Set.of());
        var b = new RegionShape(Set.of(2L, 3L), Set.of());
        assertEquals(Set.of(1L, 2L, 3L), RegionShape.active(List.of(a, b), Set.of(2L)));
        assertEquals(Set.of(2L, 3L), RegionShape.active(List.of(a, b), Set.of(3L)));
    }

    @Test
    void annexesDoNotPretendToBeVillageBorders() {
        var r = new RegionShape(Set.of(1L), Set.of(2L));
        assertTrue(RegionShape.active(List.of(r), Set.of(2L)).isEmpty());
    }

    @Test
    void changingBordersChangesLoadingWithoutAWorldRestart() {
        var old = new RegionShape(Set.of(1L), Set.of());
        var grown = new RegionShape(Set.of(1L, 2L, 3L), Set.of());
        assertEquals(Set.of(1L), RegionShape.active(List.of(old), Set.of(1L)));
        assertEquals(Set.of(1L, 2L, 3L), RegionShape.active(List.of(grown), Set.of(1L)));
    }
}
