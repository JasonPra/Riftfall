package org.Azkerash.riftfall.compat.settlement;

import dev.kubas.playersystem.block.HubFacingBlock;
import dev.kubas.playersystem.block.PsBlocks;
import dev.kubas.playersystem.dungeon.DungeonRank;
import dev.kubas.playersystem.gate.*;

import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;
import java.util.function.BiConsumer;

/** A small field camp; the full association hall belongs to village streets. */
public final class RiftCamp {
    public static Set<TerrainRules.Column> footprint() {
        var out = new LinkedHashSet<TerrainRules.Column>();
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 6; z++) {
                out.add(new TerrainRules.Column(x, z));
            }
        }
        return out;
    }

    public static void build(
            WorldGenLevel level, BlockPos base, DungeonRank rank, long seed, BoundingBox clip) {
        for (var column : footprint()) {
            var top = base.offset(column.x(), -1, column.z());
            if (!clip.isInside(top)) {
                continue;
            }
            // Planning guarantees shallow dry support; build the complete apron, not four isolated
            // legs.
            var p = top.mutable();
            for (int depth = 0; depth <= RiftCampSites.SUPPORT_DEPTH; depth++) {
                if (!clip.isInside(p)) {
                    break;
                }
                if (StructureSites.classify(level.getBlockState(p)) == TerrainRules.Cell.GROUND) {
                    break;
                }
                level.setBlock(p, Blocks.COBBLESTONE.defaultBlockState(), 18);
                p.move(Direction.DOWN);
            }
        }
        plan(
                (p, state) -> {
                    if (clip.isInside(p)) {
                        level.setBlock(p, state, 18);
                    }
                },
                base,
                OutpostRules.kindFor(rank) == OutpostRules.Kind.RUINED);
    }

    public static void plan(BiConsumer<BlockPos, BlockState> sink, BlockPos base, boolean ruined) {
        for (var col : footprint()) {
            set(
                    sink,
                    base,
                    col.x(),
                    -1,
                    col.z(),
                    (col.z() == 6 ? Blocks.COARSE_DIRT : Blocks.MOSSY_COBBLESTONE)
                            .defaultBlockState());
            for (int y = 0; y <= 6; y++) {
                set(sink, base, col.x(), y, col.z(), Blocks.AIR.defaultBlockState());
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(x) == 5 || Math.abs(z) == 5) {
                    if (z == 5 && Math.abs(x) <= 1) {
                        continue;
                    }
                    for (int y = 0; y <= 2; y++) {
                        if (!ruined || Math.floorMod(x * 13 + z * 7 + y, 5) != 0) {
                            set(
                                    sink,
                                    base,
                                    x,
                                    y,
                                    z,
                                    (y == 0 ? Blocks.COBBLESTONE : Blocks.SPRUCE_LOG)
                                            .defaultBlockState());
                        }
                    }
                    if ((Math.abs(x) == 5 && Math.abs(z) == 5) || z == 5 && Math.abs(x) == 2) {
                        set(sink, base, x, 3, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                        if (!ruined) {
                            set(sink, base, x, 4, z, Blocks.LANTERN.defaultBlockState());
                        }
                    }
                }
            }
        }
        // A weatherproof lean-to bunk room along the west wall, with two beds and storage.
        for (int z = -4; z <= 3; z++) {
            for (int x = -4; x <= -2; x++) {
                set(sink, base, x, 3, z, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
            if (z == -4 || z == 3) {
                for (int y = 0; y < 3; y++) {
                    set(sink, base, -2, y, z, Blocks.SPRUCE_LOG.defaultBlockState());
                }
            }
        }
        for (int z : new int[] {-2, 1}) {
            var bed = Blocks.GRAY_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST);
            set(sink, base, -3, 0, z, bed.setValue(BedBlock.PART, BedPart.FOOT));
            set(sink, base, -4, 0, z, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        set(sink, base, -4, 0, -4, Blocks.BARREL.defaultBlockState());
        set(sink, base, -3, 0, -4, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(sink, base, 3, 0, 2, Blocks.SMITHING_TABLE.defaultBlockState());
        set(sink, base, 3, 0, 3, Blocks.BARREL.defaultBlockState());
        set(
                sink,
                base,
                3,
                0,
                -2,
                Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, !ruined));
        for (int y = 0; y < 2; y++) {
            set(
                    sink,
                    base,
                    0,
                    y,
                    -5,
                    PsBlocks.HUNTER_BOARD
                            .get()
                            .defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                            .setValue(HubFacingBlock.VARIANT, y));
        }
        // A small supply awning shelters the retained quest/shop terminal.
        for (int x = -1; x <= 1; x++) {
            for (int z = -5; z <= -4; z++) {
                set(sink, base, x, 3, z, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        for (int x : new int[] {-2, 2}) {
            set(
                    sink,
                    base,
                    x,
                    0,
                    5,
                    Blocks.SPRUCE_FENCE_GATE
                            .defaultBlockState()
                            .setValue(FenceGateBlock.FACING, Direction.SOUTH)
                            .setValue(FenceGateBlock.OPEN, true));
        }
    }

    private static void set(
            BiConsumer<BlockPos, BlockState> sink,
            BlockPos base,
            int x,
            int y,
            int z,
            BlockState state) {
        sink.accept(base.offset(x, y, z), state);
    }

    private RiftCamp() {}
}
