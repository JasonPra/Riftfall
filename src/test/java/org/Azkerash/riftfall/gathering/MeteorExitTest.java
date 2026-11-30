package org.Azkerash.riftfall.gathering;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import java.util.*;

class MeteorExitTest {
    private final BlockPos start = new BlockPos(0, -2, 0), ground = BlockPos.ZERO;

    private Set<BlockPos> ramp() {
        return new HashSet<>(
                List.of(
                        start,
                        new BlockPos(1, -1, 0),
                        new BlockPos(2, 0, 0),
                        new BlockPos(3, 1, 0),
                        new BlockPos(4, 1, 0)));
    }

    @Test
    void shallowStepsProvideAnExit() {
        var cells = ramp();
        assertTrue(MeteorExit.safe(start, ground, cells::contains, p -> true));
    }

    @Test
    void removingTheOnlyStepRequiresLeavingFirst() {
        var cells = ramp();
        cells.remove(new BlockPos(2, 0, 0));
        assertFalse(MeteorExit.safe(start, ground, cells::contains, p -> true));
        assertTrue(MeteorExit.safe(new BlockPos(4, 1, 0), ground, cells::contains, p -> true));
    }

    @Test
    void lowCeilingPreventsAnImaginaryJump() {
        var cells = ramp();
        assertFalse(MeteorExit.safe(start, ground, cells::contains, p -> !p.equals(start)));
    }
}
