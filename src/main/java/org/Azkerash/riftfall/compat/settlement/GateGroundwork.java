package org.Azkerash.riftfall.compat.settlement;

import dev.kubas.playersystem.gate.*;
import dev.kubas.playersystem.gate.layout.GateLayout;

import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Shallow supports beneath the platform, never beneath the intentionally floating rift shards. */
public final class GateGroundwork {
    public static void prepare(
            WorldGenLevel level, BlockPos base, Direction facing, GateData data, BoundingBox clip) {
        var platform = StructureSites.platformFootprint(data.rank(), data.style(), facing);
        var footprint = StructureSites.gateFootprint(data.rank(), data.style(), facing);
        var foundation = GateBuilder.moundBlock(data.rank()).defaultBlockState();
        for (var column : platform) {
            for (int down = 0; down <= 3; down++) {
                var pos = base.offset(column.x(), -down, column.z());
                if (!clip.isInside(pos)) {
                    continue;
                }
                var state = level.getBlockState(pos);
                if (StructureSites.classify(state) == TerrainRules.Cell.GROUND) {
                    break;
                }
                if (!state.getFluidState().isEmpty() || !GateBuilder.replaceable(level, pos)) {
                    break;
                }
                level.setBlock(pos, foundation, 18);
            }
        }
        int height =
                data.style().isNew()
                        ? GateLayout.groundDepth(data.rank())
                                + 1
                                + GateLayout.height(data.style(), data.rank())
                                + 2
                        : 15;
        for (var column : footprint) {
            for (int up = 1; up <= height; up++) {
                var pos = base.offset(column.x(), up, column.z());
                if (!clip.isInside(pos)) {
                    continue;
                }
                var state = level.getBlockState(pos);
                if (!state.isAir()
                        && state.getFluidState().isEmpty()
                        && (state.canBeReplaced() || state.is(BlockTags.LEAVES))
                        && !GateBuilder.isGateBlock(state)
                        && level.getBlockEntity(pos) == null) {
                    level.setBlock(
                            pos,
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                            18);
                }
            }
        }
    }

    private GateGroundwork() {}
}
