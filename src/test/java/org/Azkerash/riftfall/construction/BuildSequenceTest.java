package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class BuildSequenceTest {
    private List<BuildSequence.Cell> square() {
        var cells = new ArrayList<BuildSequence.Cell>();
        for (int y = 0; y < 2; y++)
            for (int z = 0; z < 5; z++)
                for (int x = 0; x < 5; x++) cells.add(new BuildSequence.Cell(x, y, z));
        return cells;
    }

    @Test
    void soloCompletesEachOuterRingBeforeMovingInwardAndUp() {
        var cells = square();
        var order = BuildSequence.order(cells, false);
        var visited = new HashSet<Integer>();
        int y = 0, inset = -1;
        for (int index : order) {
            assertTrue(visited.add(index));
            var c = cells.get(index);
            if (c.y() != y) {
                assertTrue(c.y() > y);
                y = c.y();
                inset = -1;
            }
            int ring = Math.min(Math.min(c.x(), 4 - c.x()), Math.min(c.z(), 4 - c.z()));
            assertTrue(ring >= inset);
            inset = ring;
        }
        assertEquals(cells.size(), visited.size());
        for (int i = 1; i < 16; i++) {
            var a = cells.get(order[i - 1]);
            var b = cells.get(order[i]);
            assertEquals(1, Math.abs(a.x() - b.x()) + Math.abs(a.z() - b.z()));
        }
    }

    @Test
    void crewSidesAreDisjointAndTogetherCoverTheEntireBlueprint() {
        var cells = square();
        var sides = new int[2];
        for (int i : BuildSequence.order(cells, true)) sides[BuildSequence.side(cells, i)]++;
        assertEquals(cells.size(), sides[0] + sides[1]);
        assertTrue(sides[0] > 0);
        assertTrue(sides[1] > 0);
        assertEquals(0, BuildSequence.side(cells, 0));
        assertEquals(1, BuildSequence.side(cells, 4));
    }

    @Test
    void civicRegistrationBlocksStayLastDespiteTheirHeight() {
        var cells = List.of(new BuildSequence.Cell(0, 0, 0, 1), new BuildSequence.Cell(0, 5, 0));
        assertArrayEquals(new int[] {1, 0}, BuildSequence.order(cells, false));
        assertArrayEquals(new int[] {1, 0}, BuildSequence.order(cells, true));
    }

    @Test
    void emptyBlueprintHasNoWork() {
        assertArrayEquals(new int[0], BuildSequence.order(List.of(), false));
    }

    @org.junit.jupiter.api.Test
    void demolitionPreservesLayerCrewsWhileWorkingFromTopDown() {
        var cells =
                java.util.List.of(
                        new BuildSequence.Cell(0, 0, 0),
                        new BuildSequence.Cell(2, 2, 0),
                        new BuildSequence.Cell(0, 2, 0),
                        new BuildSequence.Cell(2, 1, 0));
        for (boolean team : new boolean[] {false, true}) {
            int[] order = BuildSequence.order(cells, team, true);
            org.junit.jupiter.api.Assertions.assertEquals(
                    4, java.util.Arrays.stream(order).distinct().count());
            for (int i = 1; i < order.length; i++)
                org.junit.jupiter.api.Assertions.assertTrue(
                        cells.get(order[i - 1]).y() >= cells.get(order[i]).y());
            org.junit.jupiter.api.Assertions.assertNotEquals(
                    BuildSequence.side(cells, 1), BuildSequence.side(cells, 2));
        }
    }
}
