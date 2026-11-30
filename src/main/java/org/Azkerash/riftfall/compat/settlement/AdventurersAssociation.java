package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.function.BiConsumer;

/** Furnished village Association hall used by the generated village templates. */
public final class AdventurersAssociation {
    public static final int HALF = 8;

    public static void build(WorldGenLevel level, BlockPos base, BoundingBox clip) {
        plan(
                (pos, state) -> {
                    if (clip.isInside(pos)) {
                        level.setBlock(pos, state, 18);
                    }
                },
                base);
        BlockPos sign = base.offset(0, 3, 8);
        if (clip.isInside(sign) && level.getBlockEntity(sign) instanceof SignBlockEntity entity) {
            var text =
                    entity.getFrontText()
                            .setColor(DyeColor.YELLOW)
                            .setHasGlowingText(true)
                            .setMessage(0, Component.literal("ADVENTURERS"))
                            .setMessage(1, Component.literal("ASSOCIATION"));
            entity.setText(text, true);
            entity.setChanged();
        }
    }

    /** A deterministic plan lets clipping and chunk order be checked without a live level. */
    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        var b = new Building(sink, base);
        for (int x = -8; x <= 8; x++) {
            for (int z = -12; z <= 8; z++) {
                b.set(
                        x,
                        -1,
                        z,
                        Math.abs(x) <= 6 && z >= -10 && z <= 6
                                ? Blocks.SPRUCE_PLANKS
                                : Blocks.STONE_BRICKS);
                for (int y = 0; y <= 9; y++) {
                    b.set(x, y, z, Blocks.AIR);
                }
            }
        }
        // Stone plinth, plaster infill and timber structure. One continuous envelope.
        for (int x = -7; x <= 7; x++) {
            for (int z = -11; z <= 7; z++) {
                if (Math.abs(x) != 7 && z != -11 && z != 7) {
                    continue;
                }
                for (int y = 0; y <= 3; y++) {
                    boolean post =
                            (Math.abs(x) == 7 && (z == -11 || z == 0 || z == 7))
                                    || ((z == -11 || z == 7)
                                            && (x == -7 || x == -3 || x == 3 || x == 7));
                    b.set(
                            x,
                            y,
                            z,
                            post
                                    ? Blocks.STRIPPED_SPRUCE_LOG
                                    : y == 0
                                            ? Blocks.STONE_BRICKS
                                            : y == 3
                                                    ? Blocks.SPRUCE_PLANKS
                                                    : org.Azkerash.riftfall.association
                                                            .AssociationBlocks.LIME_PLASTER.get());
                }
            }
        }
        // Broad three-block entrance fits the existing golem guards.
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 2; y++) {
                b.set(x, y, 7, Blocks.AIR);
            }
        }
        for (int x = -2; x <= 2; x++) {
            b.set(
                    x,
                    3,
                    7,
                    Blocks.SPRUCE_LOG
                            .defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        for (int x : new int[] {-7, 7}) {
            for (int z : new int[] {-4, 3}) {
                for (int y = 1; y <= 2; y++) {
                    b.set(x, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                }
            }
        }
        for (int x : new int[] {-5, 5}) {
            for (int y = 1; y <= 2; y++) {
                b.set(x, y, 7, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        // Stepped gable roof, with half-block pitches and an enclosed north/south gable.
        for (int x = -8; x <= 8; x++) {
            int top = 8 - (Math.abs(x) + 1) / 2;
            for (int z = -12; z <= 8; z++) {
                if (x == 0) {
                    b.set(x, top, z, Blocks.DARK_OAK_SLAB);
                } else {
                    b.set(
                            x,
                            top,
                            z,
                            Blocks.DARK_OAK_STAIRS
                                    .defaultBlockState()
                                    .setValue(
                                            StairBlock.FACING,
                                            x < 0 ? Direction.EAST : Direction.WEST));
                }
            }
            if (Math.abs(x) <= 7) {
                for (int y = 4; y < top; y++) {
                    for (int z : new int[] {-11, 7}) {
                        b.set(
                                x,
                                y,
                                z,
                                Math.abs(x) % 3 == 0
                                        ? Blocks.SPRUCE_PLANKS
                                        : org.Azkerash.riftfall.association.AssociationBlocks
                                                .LIME_PLASTER.get());
                    }
                }
            }
        }
        // Cross beams and a lit, unobstructed central meeting aisle.
        for (int z : new int[] {-8, -4, 1, 5}) {
            for (int x = -6; x <= 6; x++) {
                b.set(
                        x,
                        4,
                        z,
                        Blocks.SPRUCE_LOG
                                .defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
            b.set(0, 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        for (int z = -9; z <= 6; z++) {
            b.set(0, 0, z, Blocks.RED_CARPET);
        }
        // Rear service rooms have real thresholds; the front remains a welcoming public hall.
        for (int x : new int[] {-2, 2}) {
            for (int z = -10; z <= -2; z++) {
                for (int y = 0; y <= 2; y++) {
                    b.set(
                            x,
                            y,
                            z,
                            y == 0
                                    ? Blocks.SPRUCE_PLANKS
                                    : org.Azkerash.riftfall.association.AssociationBlocks
                                            .LIME_PLASTER.get());
                }
                b.set(x, 3, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int x = 3; x <= 6; x++) {
                for (int y = 0; y <= 2; y++) {
                    b.set(
                            side * x,
                            y,
                            -2,
                            y == 0
                                    ? Blocks.SPRUCE_PLANKS
                                    : org.Azkerash.riftfall.association.AssociationBlocks
                                            .LIME_PLASTER.get());
                }
                b.set(
                        side * x,
                        3,
                        -2,
                        Blocks.SPRUCE_LOG
                                .defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
        }
        b.door(-4, 0, -2, Direction.NORTH);
        b.door(4, 0, -2, Direction.NORTH);
        // Reception counter, ledgers and shelving. Staff have a clear route around either end.
        for (int x = -2; x <= 2; x++) {
            b.set(
                    x,
                    0,
                    0,
                    Blocks.DARK_OAK_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        b.set(-2, 0, 0, Blocks.BARREL);
        b.set(2, 0, 0, Blocks.BARREL);
        b.set(-2, 1, 0, Blocks.LANTERN);
        b.set(2, 1, 0, Blocks.FLOWER_POT);
        b.set(
                0,
                0,
                -4,
                Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
        for (int x : new int[] {-1, 1}) {
            for (int y = 0; y <= 1; y++) {
                b.set(x, y, -6, Blocks.BOOKSHELF);
            }
        }
        // Browse jobs from the commons, without going behind the reception desk.
        b.set(
                6,
                1,
                5,
                org.Azkerash.riftfall
                        .association
                        .AssociationBlocks
                        .NOTICEBOARD
                        .get()
                        .defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        // Large appraisal workroom: room to circulate around a freestanding examination table.
        for (int x = -6; x <= -5; x++) {
            for (int z = -8; z <= -6; z++) {
                b.set(x, 0, z, Blocks.POLISHED_ANDESITE);
            }
        }
        for (int x = -6; x <= -3; x++) {
            b.set(x, 0, -10, Blocks.BARREL);
        }
        b.set(-3, 1, -10, Blocks.LANTERN);
        b.set(-6, 0, -3, Blocks.CAULDRON);
        b.set(-3, 0, -8, Blocks.CRAFTING_TABLE);
        b.set(-3, 0, -9, Blocks.BOOKSHELF);
        // Receiving is a working storeroom, not accommodation.
        for (int x = 3; x <= 6; x++) {
            for (int y = 0; y <= 1; y++) {
                b.set(x, y, -10, Blocks.BARREL);
            }
        }
        for (int z = -8; z <= -6; z++) {
            b.set(6, 0, z, Blocks.BARREL);
            b.set(6, 1, z, Blocks.BARREL);
        }
        b.set(3, 0, -7, Blocks.CRAFTING_TABLE);
        b.set(3, 1, -10, Blocks.LANTERN);
        b.set(4, 0, -5, Blocks.SPRUCE_PLANKS);
        b.set(5, 0, -5, Blocks.SPRUCE_PLANKS);
        // Signs face the public lobby, above the relevant room doors.
        b.set(
                -4,
                2,
                -1,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
        b.set(
                4,
                2,
                -1,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
        for (int x = 4; x <= 6; x++) {
            b.set(
                    x,
                    0,
                    1,
                    Blocks.BARREL
                            .defaultBlockState()
                            .setValue(BarrelBlock.FACING, Direction.SOUTH));
        }
        b.set(6, 1, 1, Blocks.LANTERN);
        // Waiting area: timber tables, inward-facing seating, and an enclosed stone hearth.
        for (int x : new int[] {-4, 4}) {
            b.set(x, 0, 4, Blocks.SPRUCE_FENCE);
            b.set(x, 1, 4, Blocks.SPRUCE_PRESSURE_PLATE);
            b.set(
                    x - 1,
                    0,
                    4,
                    Blocks.SPRUCE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, Direction.WEST));
            b.set(
                    x + 1,
                    0,
                    4,
                    Blocks.SPRUCE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, Direction.EAST));
            b.set(x, 0, 5, Blocks.BROWN_CARPET);
        }
        for (int z = 2; z <= 4; z++) {
            b.set(-7, 1, z, Blocks.STONE_BRICKS);
            b.set(-7, 2, z, Blocks.STONE_BRICKS);
            b.set(
                    -6,
                    2,
                    z,
                    Blocks.STONE_BRICK_SLAB
                            .defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        b.set(
                -6,
                0,
                3,
                Blocks.FURNACE
                        .defaultBlockState()
                        .setValue(FurnaceBlock.FACING, Direction.EAST)
                        .setValue(FurnaceBlock.LIT, true));
        b.set(-6, 0, 2, Blocks.STONE_BRICKS);
        b.set(-6, 0, 4, Blocks.STONE_BRICKS);
        b.set(-6, 1, 2, Blocks.STONE_BRICK_WALL);
        b.set(-6, 1, 4, Blocks.STONE_BRICK_WALL);
        b.set(
                4,
                1,
                6,
                org.Azkerash.riftfall
                        .association
                        .AssociationBlocks
                        .NOTICEBOARD
                        .get()
                        .defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        for (int z = -9; z <= 6; z++) {
            for (int x = -1; x <= 1; x++) {
                if (z == -6 && x != 0)
                    continue; // Preserve the lower bookcases beneath the upper shelves.
                b.set(
                        x,
                        0,
                        z,
                        z == 0
                                ? Blocks.DARK_OAK_SLAB
                                        .defaultBlockState()
                                        .setValue(SlabBlock.TYPE, SlabType.TOP)
                                : Blocks.RED_CARPET.defaultBlockState());
            }
        }
        // Benches beside the entrance and a sign integrated into the front beam.
        b.set(-3, 0, 8, Blocks.LANTERN);
        b.set(3, 0, 8, Blocks.LANTERN);
        b.set(
                0,
                3,
                8,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
    }

    private record Building(BiConsumer<BlockPos, BlockState> sink, BlockPos base) {
        void set(int x, int y, int z, Block block) {
            set(x, y, z, block.defaultBlockState());
        }

        void set(int x, int y, int z, BlockState state) {
            sink.accept(base.offset(x, y, z), state);
        }

        void bed(int x, int y, int z, Direction facing) {
            var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, facing);
            set(x, y, z, state.setValue(BedBlock.PART, BedPart.FOOT));
            var head = new BlockPos(x, y, z).relative(facing);
            set(head.getX(), head.getY(), head.getZ(), state.setValue(BedBlock.PART, BedPart.HEAD));
        }

        void door(int x, int y, int z, Direction facing) {
            var state = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing);
            set(x, y, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(x, y + 1, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    private AdventurersAssociation() {}
}
