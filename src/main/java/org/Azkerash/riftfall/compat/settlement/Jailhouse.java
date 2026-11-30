package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

import org.Azkerash.riftfall.association.AssociationBlocks;
import org.Azkerash.riftfall.justice.JusticeContent;

import java.util.function.BiConsumer;

/**
 * Fortified civic annex: two proper cells, a watch office and evidence storage outside the bars.
 */
public final class Jailhouse {
    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos vault) {
        var layout = new java.util.LinkedHashMap<BlockPos, BlockState>();
        class Build {
            void set(int x, int y, int z, Block block) {
                set(x, y, z, block.defaultBlockState());
            }

            void set(int x, int y, int z, BlockState state) {
                layout.put(vault.offset(x, y, z), state);
            }
        }
        var b = new Build();
        for (int x = -10; x <= 10; x++) {
            for (int z = -12; z <= 13; z++) {
                b.set(
                        x,
                        -1,
                        z,
                        Math.abs(x) <= 8 && z <= 8 ? Blocks.STONE_BRICKS : Blocks.COARSE_DIRT);
                for (int y = 0; y <= 9; y++) {
                    b.set(x, y, z, Blocks.AIR);
                }
            }
        }
        for (int x = -8; x <= 8; x++) {
            for (int z = -10; z <= 8; z++) {
                if (Math.abs(x) == 8 || z == -10 || z == 8) {
                    for (int y = 0; y <= 3; y++) {
                        b.set(
                                x,
                                y,
                                z,
                                y == 0 || Math.abs(x) % 4 == 0
                                        ? Blocks.STONE_BRICKS
                                        : AssociationBlocks.LIME_PLASTER.get());
                    }
                    b.set(x, 4, z, Blocks.SPRUCE_LOG);
                }
            }
        }
        for (int x = -9; x <= 9; x++) {
            int y = 9 - (Math.abs(x) + 1) / 2;
            for (int z = -11; z <= 9; z++) {
                b.set(
                        x,
                        y,
                        z,
                        x == 0
                                ? Blocks.DARK_OAK_SLAB.defaultBlockState()
                                : Blocks.DARK_OAK_STAIRS
                                        .defaultBlockState()
                                        .setValue(
                                                StairBlock.FACING,
                                                x < 0 ? Direction.EAST : Direction.WEST));
            }
            if (Math.abs(x) <= 8) {
                for (int upper = 5; upper < y; upper++) {
                    for (int z : new int[] {-10, 8}) {
                        b.set(x, upper, z, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
        }
        for (int z : new int[] {-5, 3}) {
            for (int x = -7; x <= 7; x++) {
                b.set(
                        x,
                        4,
                        z,
                        Blocks.SPRUCE_LOG
                                .defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int z = -9; z <= -2; z++) {
                for (int y = 0; y <= 2; y++) {
                    b.set(side * 2, y, z, Blocks.IRON_BARS);
                }
            }
            for (int x = 3; x <= 7; x++) {
                for (int y = 0; y <= 2; y++) {
                    b.set(side * x, y, -2, Blocks.IRON_BARS);
                }
            }
            for (int y = 0; y <= 1; y++) {
                b.set(
                        side * 2,
                        y,
                        -5,
                        Blocks.IRON_DOOR
                                .defaultBlockState()
                                .setValue(
                                        DoorBlock.FACING,
                                        side < 0 ? Direction.WEST : Direction.EAST)
                                .setValue(
                                        DoorBlock.HALF,
                                        y == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
            }
            for (int part = 0; part < 2; part++) {
                b.set(
                        side * 6,
                        0,
                        -6 - part,
                        JusticeContent.BUNK
                                .get()
                                .defaultBlockState()
                                .setValue(BedBlock.FACING, Direction.NORTH)
                                .setValue(BedBlock.PART, part == 0 ? BedPart.FOOT : BedPart.HEAD));
            }
            b.set(side * 6, 0, -3, Blocks.CAULDRON);
            b.set(side * 4, 0, -9, Blocks.SPRUCE_SLAB);
            for (int y = 1; y <= 2; y++) {
                b.set(side * 8, y, -6, Blocks.IRON_BARS);
            }
            b.set(
                    side * 5,
                    3,
                    -5,
                    Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        b.set(
                6,
                0,
                1,
                JusticeContent.VAULT
                        .get()
                        .defaultBlockState()
                        .setValue(
                                org.Azkerash.riftfall.justice.EvidenceVaultBlock.WALL_SIDE, true));
        for (int x = -6; x <= -4; x++) {
            b.set(x, 0, 3, Blocks.SPRUCE_PLANKS);
        }
        b.set(-6, 1, 3, Blocks.LANTERN);
        b.set(-4, 1, 3, Blocks.LECTERN);
        b.set(
                -5,
                0,
                5,
                Blocks.SPRUCE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.SOUTH));
        b.set(6, 0, 2, Blocks.BARREL);
        b.set(6, 0, 3, Blocks.BARREL);
        b.set(6, 0, 5, Blocks.CRAFTING_TABLE);
        b.set(5, 0, 5, Blocks.ANVIL);
        for (int x : new int[] {-4, 4}) {
            for (int y = 1; y <= 2; y++) {
                b.set(x, y, 8, Blocks.GLASS_PANE);
            }
        }
        for (int y = 0; y <= 1; y++) {
            b.set(
                    0,
                    y,
                    8,
                    Blocks.SPRUCE_DOOR
                            .defaultBlockState()
                            .setValue(DoorBlock.FACING, Direction.SOUTH)
                            .setValue(
                                    DoorBlock.HALF,
                                    y == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        }
        b.set(
                0,
                3,
                9,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
        b.set(0, 3, 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int z = -1; z <= 12; z++) {
            for (int x = -1; x <= 1; x++) {
                b.set(x, -1, z, z > 8 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE);
            }
        }
        for (var entry : layout.entrySet()) {
            var state = entry.getValue();
            if (state.getBlock() instanceof IronBarsBlock) {
                for (var direction : Direction.Plane.HORIZONTAL) {
                    var p = entry.getKey().relative(direction);
                    var neighbor = layout.getOrDefault(p, Blocks.AIR.defaultBlockState());
                    var property =
                            switch (direction) {
                                case NORTH -> IronBarsBlock.NORTH;
                                case SOUTH -> IronBarsBlock.SOUTH;
                                case EAST -> IronBarsBlock.EAST;
                                case WEST -> IronBarsBlock.WEST;
                                default -> throw new IllegalStateException();
                            };
                    state =
                            state.setValue(
                                    property,
                                    neighbor.getBlock() instanceof IronBarsBlock
                                            || Block.isShapeFullBlock(
                                                    neighbor.getCollisionShape(
                                                            net.minecraft.world.level
                                                                    .EmptyBlockGetter.INSTANCE,
                                                            p)));
                }
            }
            sink.accept(entry.getKey(), state);
        }
    }

    private Jailhouse() {}
}
