package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

import org.Azkerash.riftfall.association.AssociationBlocks;
import org.Azkerash.riftfall.economy.VillageEconomy;

import java.util.*;
import java.util.function.BiConsumer;

/** Three open work bays, a separate eight-bin store room and three personal sales counters. */
public final class SmithingWorkshop {
    public static final BlockPos SMELTER = new BlockPos(5, 1, 8),
            BENCH = new BlockPos(10, 1, 6),
            INTAKE = new BlockPos(3, 1, 15);
    public static final List<BlockPos> BINS =
            List.of(
                    INTAKE,
                    new BlockPos(7, 1, 15),
                    new BlockPos(13, 1, 15),
                    new BlockPos(17, 1, 15),
                    new BlockPos(3, 1, 19),
                    new BlockPos(7, 1, 19),
                    new BlockPos(13, 1, 19),
                    new BlockPos(17, 1, 19));
    public static final List<BlockPos> SALES =
            List.of(new BlockPos(4, 1, 5), new BlockPos(10, 1, 5), new BlockPos(16, 1, 5));
    public static final List<BlockPos> STATIONS =
            List.of(new BlockPos(4, 1, 3), new BlockPos(10, 1, 3), new BlockPos(16, 1, 3));

    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        var origin = base.subtract(new BlockPos(10, 1, 10));
        class B {
            void set(int x, int y, int z, Block block) {
                sink.accept(origin.offset(x, y, z), block.defaultBlockState());
            }

            void set(int x, int y, int z, BlockState state) {
                sink.accept(origin.offset(x, y, z), state);
            }
        }
        var b = new B();
        for (int x = 0; x < 21; x++)
            for (int z = 0; z < 25; z++) {
                b.set(x, 0, z, Blocks.COBBLESTONE);
                for (int y = 1; y < 11; y++) b.set(x, y, z, Blocks.AIR);
            }
        for (int x = 1; x < 20; x++)
            for (int z = 1; z < 23; z++) {
                b.set(x, 0, z, z < 12 ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS);
                if (x == 1 || x == 19 || z == 1 || z == 22)
                    for (int y = 1; y <= 5; y++)
                        b.set(
                                x,
                                y,
                                z,
                                (x == 1 || x == 19) && (z == 1 || z == 22)
                                        ? Blocks.STRIPPED_SPRUCE_LOG
                                        : y == 1
                                                ? Blocks.STONE_BRICKS
                                                : AssociationBlocks.LIME_PLASTER.get());
            }
        for (int x = 0; x < 21; x++) {
            int y = 10 - Math.abs(x - 10) / 2;
            for (int z = 0; z <= 23; z++)
                b.set(
                        x,
                        y,
                        z,
                        x == 10
                                ? Blocks.SPRUCE_SLAB.defaultBlockState()
                                : Blocks.SPRUCE_STAIRS
                                        .defaultBlockState()
                                        .setValue(
                                                StairBlock.FACING,
                                                x < 10 ? Direction.EAST : Direction.WEST));
            for (int yy = 6; yy < y; yy++)
                for (int z : new int[] {1, 22}) b.set(x, yy, z, Blocks.SPRUCE_PLANKS);
        }
        for (int x = 2; x < 19; x++)
            if (x != 9 && x != 10)
                for (int y = 1; y <= 4; y++)
                    b.set(
                            x,
                            y,
                            12,
                            y == 4
                                    ? Blocks.STRIPPED_SPRUCE_LOG
                                    : AssociationBlocks.LIME_PLASTER.get());
        for (int z : new int[] {5, 9, 16, 20})
            for (int x : new int[] {1, 19})
                for (int y = 2; y <= 3; y++) b.set(x, y, z, Blocks.GLASS_PANE);
        for (int x : new int[] {9, 10})
            for (int y = 1; y <= 2; y++) {
                b.set(
                        x,
                        y,
                        22,
                        Blocks.SPRUCE_DOOR
                                .defaultBlockState()
                                .setValue(DoorBlock.FACING, Direction.SOUTH)
                                .setValue(
                                        DoorBlock.HINGE,
                                        x == 9 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT)
                                .setValue(
                                        DoorBlock.HALF,
                                        y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
            }
        for (int z = 23; z <= 24; z++)
            for (int x = 9; x <= 10; x++) b.set(x, 0, z, Blocks.DIRT_PATH);
        for (var p : BINS)
            sink.accept(origin.offset(p), VillageEconomy.STOCK.get().defaultBlockState());
        for (var p : SALES)
            sink.accept(origin.offset(p), VillageEconomy.STOCK.get().defaultBlockState());
        sink.accept(
                origin.offset(STATIONS.get(0)),
                Blocks.GRINDSTONE
                        .defaultBlockState()
                        .setValue(
                                net.minecraft.world.level.block.state.properties
                                        .BlockStateProperties.ATTACH_FACE,
                                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        sink.accept(origin.offset(STATIONS.get(1)), Blocks.SMITHING_TABLE.defaultBlockState());
        sink.accept(origin.offset(STATIONS.get(2)), Blocks.BLAST_FURNACE.defaultBlockState());
        sink.accept(origin.offset(SMELTER), Blocks.FURNACE.defaultBlockState());
        sink.accept(origin.offset(BENCH), Blocks.CRAFTING_TABLE.defaultBlockState());
        for (int x : new int[] {4, 10, 16}) {
            b.set(x, 1, 9, Blocks.POLISHED_ANDESITE);
            b.set(x, 2, 9, Blocks.STONE_SLAB);
            b.set(
                    x,
                    4,
                    10,
                    Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            b.set(x, 5, 10, Blocks.CHAIN);
        }
        // Solid beam immediately above each hanging light; no unsupported lantern renovation loops.
        for (int x = 2; x <= 18; x++) b.set(x, 6, 10, Blocks.STRIPPED_SPRUCE_LOG);
        for (int x : new int[] {5, 15}) {
            b.set(x, 1, 17, Blocks.BARREL);
            b.set(x, 2, 17, Blocks.LANTERN);
        }
    }

    private SmithingWorkshop() {}
}
