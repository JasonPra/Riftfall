package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiConsumer;

/** Covered cutting/smelting workshop with a separately contained vanilla-fluid quarry yard. */
public final class MasonsQuarry {
    public static final BlockPos SIEVE = new BlockPos(4, 1, 3), CRUSHER = new BlockPos(2, 1, 7);
    public static final BlockPos WATER = new BlockPos(15, 1, 6),
            PIT = new BlockPos(16, 0, 6),
            OUTPUT = new BlockPos(17, 1, 6),
            LAVA = new BlockPos(18, 1, 6),
            FURNACE = new BlockPos(7, 1, 2);

    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        ForestersHut.plan(sink, base);
        sink.accept(
                base.offset(-2, 0, -3),
                org.Azkerash.riftfall.gathering.GatheringContent.SIEVE.get().defaultBlockState());
        sink.accept(base.offset(-3, 0, -3), Blocks.STONECUTTER.defaultBlockState());
        sink.accept(base.offset(-4, 0, 1), Blocks.ANVIL.defaultBlockState());
        sink.accept(
                base.offset(1, 0, -4),
                Blocks.FURNACE
                        .defaultBlockState()
                        .setValue(AbstractFurnaceBlock.FACING, Direction.SOUTH));
        for (int x = 2; x <= 3; x++)
            sink.accept(base.offset(x, 0, -4), Blocks.CHEST.defaultBlockState());
        for (int x = 7; x <= 14; x++)
            for (int z = -4; z <= 5; z++) {
                sink.accept(base.offset(x, -1, z), Blocks.COBBLESTONE.defaultBlockState());
                for (int y = 0; y <= 4; y++)
                    sink.accept(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
                if (x == 7 || x == 14 || z == -4 || z == 5)
                    sink.accept(base.offset(x, 0, z), Blocks.COBBLESTONE_WALL.defaultBlockState());
            }
        // These cells start empty. Workers excavate the catch pit and supply real buckets.
        var origin = base.subtract(new BlockPos(6, 1, 6));
        for (int x = 14; x <= 19; x++)
            for (int z = 5; z <= 7; z++)
                if (z != 6 || x == 14 || x == 19)
                    sink.accept(origin.offset(x, 1, z), Blocks.STONE_BRICKS.defaultBlockState());
        sink.accept(origin.offset(PIT), Blocks.AIR.defaultBlockState());
        for (int z = 3; z <= 4; z++)
            sink.accept(base.offset(7, 0, z), Blocks.AIR.defaultBlockState());
    }

    private MasonsQuarry() {}
}
