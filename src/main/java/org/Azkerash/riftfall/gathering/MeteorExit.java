package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Keep a walkable exit while mining the shallow bowl; mine its last step from outside. */
final class MeteorExit {
    static BlockState state(ServerLevel level, BlockPos p, BlockPos removed) {
        return p.equals(removed) ? Blocks.AIR.defaultBlockState() : level.getBlockState(p);
    }

    static boolean stand(ServerLevel level, BlockPos p, BlockPos removed) {
        return level.hasChunkAt(p)
                && state(level, p, removed).getCollisionShape(level, p).isEmpty()
                && state(level, p.above(), removed).getCollisionShape(level, p.above()).isEmpty()
                && state(level, p, removed).getFluidState().isEmpty()
                && state(level, p.below(), removed).isFaceSturdy(level, p.below(), Direction.UP)
                && !state(level, p.below(), removed).is(Blocks.MAGMA_BLOCK);
    }

    static boolean outside(BlockPos p, BlockPos ground) {
        return Math.abs(p.getX() - ground.getX()) >= 4 || Math.abs(p.getZ() - ground.getZ()) >= 4;
    }

    static boolean safe(ServerLevel level, BlockPos start, BlockPos ground, BlockPos removed) {
        return safe(
                start,
                ground,
                p -> stand(level, p, removed),
                p ->
                        state(level, p.above(2), removed)
                                .getCollisionShape(level, p.above(2))
                                .isEmpty());
    }

    static boolean safe(
            BlockPos start,
            BlockPos ground,
            java.util.function.Predicate<BlockPos> stand,
            java.util.function.Predicate<BlockPos> headroom) {
        var seen = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && seen.size() < 2048) {
            var p = queue.remove();
            if (outside(p, ground)) return true;
            for (var dir : Direction.Plane.HORIZONTAL)
                for (int dy : new int[] {0, 1, -1}) {
                    var q = p.relative(dir).above(dy);
                    if (Math.abs(q.getX() - ground.getX()) > 5
                            || Math.abs(q.getZ() - ground.getZ()) > 5
                            || q.getY() < ground.getY() - 5
                            || q.getY() > ground.getY() + 4
                            || seen.contains(q)
                            || !stand.test(q)) continue;
                    if (dy > 0 && !headroom.test(p)) continue;
                    seen.add(q);
                    queue.add(q);
                }
        }
        return false;
    }

    private MeteorExit() {}
}
