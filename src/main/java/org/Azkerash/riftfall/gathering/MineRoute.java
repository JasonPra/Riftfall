package org.Azkerash.riftfall.gathering;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * A walkable one-in-two descent, then a level drift; the traversed route is saved per workplace.
 */
final class MineRoute {
    static final int LENGTH = 96, DEPTH = 24;

    static BlockPos cell(BlockPos entrance, Direction facing, int step, int minimumY) {
        if (!facing.getAxis().isHorizontal() || step < 0 || step > LENGTH)
            throw new IllegalArgumentException("Invalid mine route");
        int depth = Math.min(Math.min(step / 2, DEPTH), Math.max(0, entrance.getY() - minimumY));
        return entrance.relative(facing, step).below(depth);
    }

    private MineRoute() {}
}
