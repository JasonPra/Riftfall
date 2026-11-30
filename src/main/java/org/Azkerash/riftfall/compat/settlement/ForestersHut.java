package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import org.Azkerash.riftfall.gathering.GatheringContent;

import java.util.function.BiConsumer;

/** A covered tool-and-sapling workshop, drying porch and physical log stockroom. */
public final class ForestersHut {
    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        BuildersHut.plan(sink, base);
        for (int y = 2; y <= 4; y++)
            sink.accept(base.offset(0, y, -4), Blocks.AIR.defaultBlockState());
        sink.accept(
                base.offset(0, 5, -4),
                Blocks.LANTERN
                        .defaultBlockState()
                        .setValue(
                                net.minecraft.world.level.block.state.properties
                                        .BlockStateProperties.HANGING,
                                true));
        // Retain the proven shell, but give the forester an open sorting room and outdoor log rack.
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (int y = 0; y <= 1; y++)
                    sink.accept(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
        sink.accept(
                base.offset(3, 0, -3),
                org.Azkerash.riftfall.economy.VillageEconomy.STOCK.get().defaultBlockState());
        sink.accept(base.offset(-3, 0, -3), GatheringContent.FORESTER.get().defaultBlockState());
        sink.accept(base.offset(-3, 0, -4), Blocks.CRAFTING_TABLE.defaultBlockState());
        for (int x = 1; x <= 3; x++)
            sink.accept(base.offset(x, 0, -4), Blocks.BARREL.defaultBlockState());
        // Saplings belong in supplies, not planted on a wooden floor.
        sink.accept(base.offset(-4, 0, 1), Blocks.FLOWER_POT.defaultBlockState());
        for (int x = -3; x <= 3; x += 6)
            for (int z = 6; z <= 7; z++)
                sink.accept(
                        base.offset(x, 0, z),
                        Blocks.OAK_LOG
                                .defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
    }

    private ForestersHut() {}
}
