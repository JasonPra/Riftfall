package org.Azkerash.riftfall.compat.settlement;

import dev.kubas.playersystem.block.HubFacingBlock;
import dev.kubas.playersystem.block.PsBlocks;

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
            for (int z = -8; z <= 8; z++) {
                b.set(
                        x,
                        -1,
                        z,
                        Math.abs(x) <= 6 && Math.abs(z) <= 6
                                ? Blocks.SPRUCE_PLANKS
                                : Blocks.STONE_BRICKS);
                for (int y = 0; y <= 9; y++) {
                    b.set(x, y, z, Blocks.AIR);
                }
            }
        }
        // Stone plinth, plaster infill and timber structure. One continuous envelope.
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                if (Math.abs(x) != 7 && Math.abs(z) != 7) {
                    continue;
                }
                for (int y = 0; y <= 3; y++) {
                    boolean post =
                            (Math.abs(x) == 7 && (z == -7 || z == 0 || z == 7))
                                    || (Math.abs(z) == 7
                                            && (x == -7 || x == -3 || x == 3 || x == 7));
                    b.set(
                            x,
                            y,
                            z,
                            post
                                    ? Blocks.STRIPPED_SPRUCE_LOG
                                    : y == 0
                                            ? Blocks.STONE_BRICKS
                                            : y == 3 ? Blocks.SPRUCE_PLANKS : Blocks.CALCITE);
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
            for (int z = -8; z <= 8; z++) {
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
                    for (int z : new int[] {-7, 7}) {
                        b.set(
                                x,
                                y,
                                z,
                                Math.abs(x) % 3 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.CALCITE);
                    }
                }
            }
        }
        // Cross beams and a lit, unobstructed central meeting aisle.
        for (int z : new int[] {-4, 1, 5}) {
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
        for (int z = -3; z <= 6; z++) {
            b.set(0, 0, z, Blocks.RED_CARPET);
        }
        // Sleeping alcove and workshop flank the hall, with real beds and reachable workstations.
        for (int x : new int[] {-4, 4}) {
            for (int z = -5; z <= 3; z++) {
                for (int y = 0; y <= 2; y++) {
                    b.set(x, y, z, z == 0 ? Blocks.AIR : Blocks.SPRUCE_PLANKS);
                }
                b.set(
                        x,
                        3,
                        z,
                        Blocks.SPRUCE_LOG
                                .defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            }
            b.door(x, 0, 0, x < 0 ? Direction.WEST : Direction.EAST);
        }
        for (int x : new int[] {-6, -5}) {
            b.bed(x, 0, 2, Direction.NORTH);
        }
        // Receiving/appraisal counter reserved for the planned corpse and material services.
        for (int x : new int[] {-6, -5}) {
            for (int z : new int[] {-5, -4}) {
                b.set(
                        x,
                        0,
                        z,
                        Blocks.POLISHED_ANDESITE_SLAB
                                .defaultBlockState()
                                .setValue(SlabBlock.TYPE, SlabType.TOP));
            }
        }
        b.set(
                -6,
                2,
                -6,
                Blocks.SPRUCE_WALL_SIGN
                        .defaultBlockState()
                        .setValue(WallSignBlock.FACING, Direction.SOUTH));
        b.set(-6, 0, -2, Blocks.BOOKSHELF);
        b.set(-6, 1, -2, Blocks.LANTERN);
        b.set(6, 0, -4, Blocks.SMITHING_TABLE);
        b.set(6, 0, -3, Blocks.FURNACE);
        b.set(6, 0, -1, Blocks.CARTOGRAPHY_TABLE);
        b.set(6, 0, 1, Blocks.CRAFTING_TABLE);
        b.set(6, 0, 2, Blocks.LECTERN);
        b.set(6, 1, -3, Blocks.LANTERN);
        // Reception desk leaves the original two-block shop terminal in its original location.
        for (int x = -3; x <= 3; x++) {
            b.set(x, 0, -6, Blocks.DARK_OAK_PLANKS);
        }
        b.set(-3, 1, -6, Blocks.LANTERN);
        b.set(3, 1, -6, Blocks.LANTERN);
        b.set(
                0,
                0,
                -5,
                PsBlocks.HUNTER_BOARD
                        .get()
                        .defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                        .setValue(HubFacingBlock.VARIANT, 0));
        b.set(
                0,
                1,
                -5,
                PsBlocks.HUNTER_BOARD
                        .get()
                        .defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                        .setValue(HubFacingBlock.VARIANT, 1));
        // Benches beside the entrance and a sign integrated into the front beam.
        for (int x : new int[] {-5, 5}) {
            for (int z = 5; z <= 6; z++) {
                b.set(
                        x,
                        0,
                        z,
                        Blocks.SPRUCE_STAIRS
                                .defaultBlockState()
                                .setValue(
                                        StairBlock.FACING,
                                        x < 0 ? Direction.WEST : Direction.EAST));
            }
        }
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
