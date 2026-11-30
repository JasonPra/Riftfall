package org.Azkerash.riftfall.gathering;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.*;

import org.junit.jupiter.api.Test;

class MineRouteTest {
    @Test
    void descentAlwaysLeavesAnOrdinaryWalkableReturnRoute() {
        var entrance = new BlockPos(-12, 64, -12);
        for (var facing : Direction.Plane.HORIZONTAL) {
            var previous = entrance;
            for (int i = 1; i <= MineRoute.LENGTH; i++) {
                var next = MineRoute.cell(entrance, facing, i, -59);
                assertEquals(
                        1,
                        Math.abs(previous.getX() - next.getX())
                                + Math.abs(previous.getZ() - next.getZ()));
                assertTrue(
                        previous.getY() - next.getY() >= 0 && previous.getY() - next.getY() <= 1);
                assertTrue(next.getY() >= 40);
                previous = next;
            }
        }
    }

    @Test
    void lowTerrainStopsDescendingBeforeBedrockWithoutStoppingHorizontalWork() {
        var entrance = new BlockPos(10, -57, 10);
        assertEquals(-59, MineRoute.cell(entrance, Direction.SOUTH, 96, -59).getY());
        assertEquals(106, MineRoute.cell(entrance, Direction.SOUTH, 96, -59).getZ());
        assertThrows(
                IllegalArgumentException.class,
                () -> MineRoute.cell(entrance, Direction.UP, 1, -59));
    }
}
