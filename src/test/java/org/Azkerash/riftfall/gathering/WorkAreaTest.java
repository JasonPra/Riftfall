package org.Azkerash.riftfall.gathering;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

class WorkAreaTest {
    @Test
    void surveyIncludesExactlyFiveChunksAroundMarker() {
        var area = WorkArea.forest(-2, 3, -64, 319);
        assertEquals(176, area.width());
        assertTrue(area.contains(-112, -64, -32));
        assertTrue(area.contains(63, 319, 143));
        assertFalse(area.contains(-113, 0, 0));
        assertFalse(area.contains(64, 0, 0));
        assertFalse(area.contains(0, 320, 0));
    }

    @Test
    void boundedScanVisitsEveryColumnOnceBeforeRepeating() {
        var area = WorkArea.forest(0, 0, -64, 319);
        var visited = new HashSet<Integer>();
        for (int i = 0; i < area.width() * area.depth(); i++)
            assertTrue(visited.add(area.column(i, 123)));
        assertEquals(123, area.column(area.width() * area.depth(), 123));
    }

    @Test
    void negativeCoordinatesAndLargeCursorsStayInsidePermit() {
        var area = WorkArea.forest(-20, -10, -64, 319);
        for (long i : new long[] {0, 1, 12345, Integer.MAX_VALUE, 100000000L}) {
            int column = area.column(i, 5);
            assertTrue(column >= 0 && column < area.width() * area.depth());
        }
    }
}
