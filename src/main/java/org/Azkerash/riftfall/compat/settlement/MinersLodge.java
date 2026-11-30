package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import org.Azkerash.riftfall.gathering.GatheringContent;

import java.util.function.BiConsumer;

/** Covered tool room and ore-sorting stockroom, with the mine approach behind the workshop. */
public final class MinersLodge {
    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        ForestersHut.plan(sink, base);
        sink.accept(base.offset(-3, 0, -3), GatheringContent.MINER.get().defaultBlockState());
        sink.accept(base.offset(-4, 0, 1), Blocks.ANVIL.defaultBlockState());
        for (int x : new int[] {-3, 3})
            for (int z = 6; z <= 7; z++)
                sink.accept(base.offset(x, 0, z), Blocks.COBBLESTONE_WALL.defaultBlockState());
        sink.accept(
                base.offset(1, 0, -4),
                Blocks.BLAST_FURNACE
                        .defaultBlockState()
                        .setValue(AbstractFurnaceBlock.FACING, Direction.SOUTH));
        sink.accept(base.offset(2, 1, -4), Blocks.LANTERN.defaultBlockState());
        sink.accept(base.offset(-2, 0, 1), Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
    }

    private MinersLodge() {}
}
