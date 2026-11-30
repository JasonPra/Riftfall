package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

import org.Azkerash.riftfall.association.AssociationBlocks;
import org.Azkerash.riftfall.economy.VillageEconomy;
import org.Azkerash.riftfall.gathering.GatheringContent;

import java.util.*;
import java.util.function.BiConsumer;

/** Ground-floor stores, broad aisles, covered receiving yard and an ornamental rear loft. */
public final class Warehouse {
    public static final List<BlockPos> BINS;
    public static final BlockPos INTAKE = new BlockPos(6, 1, 18);

    static {
        var bins = new ArrayList<BlockPos>();
        bins.add(INTAKE);
        for (int x : new int[] {4, 8, 16, 20})
            for (int z : new int[] {4, 7, 10, 13}) bins.add(new BlockPos(x, 1, z));
        BINS = List.copyOf(bins);
    }

    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        var origin = base.subtract(new BlockPos(12, 1, 10));
        class Build {
            void set(int x, int y, int z, Block b) {
                set(x, y, z, b.defaultBlockState());
            }

            void set(int x, int y, int z, BlockState s) {
                sink.accept(origin.offset(x, y, z), s);
            }
        }
        var b = new Build();
        for (int x = 0; x < 25; x++)
            for (int z = 0; z < 25; z++) {
                b.set(x, 0, z, Blocks.COBBLESTONE);
                for (int y = 1; y < 13; y++) b.set(x, y, z, Blocks.AIR);
            }
        for (int x = 2; x <= 22; x++)
            for (int z = 2; z <= 19; z++) {
                b.set(x, 0, z, Blocks.SPRUCE_PLANKS);
                if (x == 2 || x == 22 || z == 2 || z == 19)
                    for (int y = 1; y <= 5; y++)
                        b.set(
                                x,
                                y,
                                z,
                                (x % 5 == 2 || z % 5 == 2)
                                        ? Blocks.STRIPPED_SPRUCE_LOG
                                        : y == 1
                                                ? Blocks.STONE_BRICKS
                                                : AssociationBlocks.LIME_PLASTER.get());
            }
        for (int x = 0; x < 25; x++) {
            int roof = 12 - Math.abs(x - 12) / 2;
            for (int z = 0; z <= 21; z++)
                b.set(
                        x,
                        roof,
                        z,
                        x == 12
                                ? Blocks.SPRUCE_SLAB.defaultBlockState()
                                : Blocks.SPRUCE_STAIRS
                                        .defaultBlockState()
                                        .setValue(
                                                StairBlock.FACING,
                                                x < 12 ? Direction.EAST : Direction.WEST));
            if (x >= 2 && x <= 22)
                for (int y = 6; y < roof; y++)
                    for (int z : new int[] {2, 19}) b.set(x, y, z, Blocks.SPRUCE_PLANKS);
        }
        for (int x : new int[] {2, 22})
            for (int z : new int[] {5, 10, 15})
                for (int y = 2; y <= 3; y++) b.set(x, y, z, Blocks.GLASS_PANE);
        for (int x : new int[] {2, 22})
            for (int z = 2; z <= 19; z++)
                b.set(
                        x,
                        6,
                        z,
                        Blocks.SPRUCE_LOG
                                .defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        // Two separate front doorways and a clear central passage; storage never needs stairs.
        for (int x : new int[] {11, 13})
            for (int y = 1; y <= 2; y++)
                b.set(
                        x,
                        y,
                        19,
                        Blocks.SPRUCE_DOOR
                                .defaultBlockState()
                                .setValue(DoorBlock.FACING, Direction.SOUTH)
                                .setValue(
                                        DoorBlock.HALF,
                                        y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        b.set(12, 1, 19, Blocks.SPRUCE_FENCE);
        b.set(12, 2, 19, Blocks.SPRUCE_FENCE);
        for (int x = 2; x <= 22; x++)
            for (int z = 21; z <= 24; z++) b.set(x, 0, z, Blocks.STONE_BRICKS);
        for (int x : new int[] {2, 22})
            for (int z : new int[] {21, 24})
                for (int y = 1; y <= 3; y++) b.set(x, y, z, Blocks.SPRUCE_FENCE);
        for (int x = 1; x <= 23; x++)
            for (int z = 21; z <= 24; z++) b.set(x, 4, z, Blocks.SPRUCE_SLAB);
        // A display loft above the back racks: scenery only, no operational inventory upstairs.
        for (int x = 3; x <= 21; x++)
            for (int z = 3; z <= 6; z++) b.set(x, 6, z, Blocks.SPRUCE_SLAB);
        for (int x = 3; x <= 21; x++) b.set(x, 7, 7, Blocks.SPRUCE_FENCE);
        for (int x : new int[] {4, 5, 19, 20}) b.set(x, 7, 4, Blocks.HAY_BLOCK);
        for (int x : new int[] {6, 12, 18})
            for (int z : new int[] {6, 12, 17})
                b.set(
                        x,
                        5,
                        z,
                        Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (var p : BINS) b.set(p.getX(), p.getY(), p.getZ(), VillageEconomy.STOCK.get());
        for (int x : new int[] {5, 17}) {
            b.set(x, 1, 16, GatheringContent.COURIER.get());
            b.set(x + 1, 1, 16, Blocks.SPRUCE_SLAB);
            b.set(x + 1, 2, 16, Blocks.LANTERN);
        }
        for (int x : new int[] {7, 8, 9, 15, 16, 17}) b.set(x, 1, 17, Blocks.SPRUCE_SLAB);
        // Physical signs label the public receiving point and the dispatch desks.
        b.set(
                6,
                2,
                20,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
        b.set(
                12,
                4,
                20,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
    }

    private Warehouse() {}
}
