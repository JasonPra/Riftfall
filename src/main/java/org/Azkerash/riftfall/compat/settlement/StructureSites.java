package org.Azkerash.riftfall.compat.settlement;

import dev.kubas.playersystem.dungeon.DungeonRank;
import dev.kubas.playersystem.gate.*;
import dev.kubas.playersystem.gate.layout.GateLayout;

import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

import java.util.*;

/**
 * Planning uses generator noise columns, so it neither loads neighbor chunks nor sees its own roof.
 */
public final class StructureSites {
    public static Set<TerrainRules.Column> hallFootprint() {
        var out = new LinkedHashSet<TerrainRules.Column>();
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                out.add(new TerrainRules.Column(x, z));
            }
        }
        return out;
    }

    public static Set<TerrainRules.Column> platformFootprint(
            DungeonRank rank, GateStyle style, Direction facing) {
        var out = new LinkedHashSet<TerrainRules.Column>();
        int r = GateShape.moundRadius(rank) + 1;
        for (int u = -r; u <= r; u++) {
            for (int w = -r; w <= r; w++) {
                int height =
                        style.isNew()
                                ? GateLayout.groundColumn(style, rank, u, w)
                                : GateShape.moundColumn(rank, u, w);
                if (height > 0) {
                    var pos = BlockPos.ZERO.relative(facing.getClockWise(), u).relative(facing, w);
                    out.add(new TerrainRules.Column(pos.getX(), pos.getZ()));
                }
            }
        }
        return out;
    }

    public static Set<TerrainRules.Column> gateFootprint(
            DungeonRank rank, GateStyle style, Direction facing) {
        var out = new LinkedHashSet<>(platformFootprint(rank, style, facing));
        // Keep a usable approach on both sides of the actual opening as well.
        for (int u = -2; u <= 2; u++) {
            for (int w = -3; w <= 3; w++) {
                var pos = BlockPos.ZERO.relative(facing.getClockWise(), u).relative(facing, w);
                out.add(new TerrainRules.Column(pos.getX(), pos.getZ()));
            }
        }
        return out;
    }

    public static int choose(
            GenerationContext context,
            int x,
            int y,
            int z,
            Collection<TerrainRules.Column> footprint,
            int height) {
        return choose(context, x, y, z, footprint, height, 3);
    }

    public static int choose(
            GenerationContext context,
            int x,
            int y,
            int z,
            Collection<TerrainRules.Column> footprint,
            int height,
            int depth) {
        var columns = new HashMap<TerrainRules.Column, NoiseColumn>();
        TerrainRules.Sampler sampler =
                (dx, dy, dz) ->
                        classify(
                                columns.computeIfAbsent(
                                                new TerrainRules.Column(dx, dz),
                                                col ->
                                                        context.chunkGenerator()
                                                                .getBaseColumn(
                                                                        x + col.x(),
                                                                        z + col.z(),
                                                                        context.heightAccessor(),
                                                                        context.randomState()))
                                        .getBlock(dy));
        for (int lift = 0; lift <= 2; lift++) {
            int base = y + lift;
            if (base - depth < context.heightAccessor().getMinBuildHeight()
                    || base + height + 1 >= context.heightAccessor().getMaxBuildHeight()) {
                continue;
            }
            if (TerrainRules.fits(footprint, base, height, depth, sampler)) {
                return base;
            }
        }
        return Integer.MIN_VALUE;
    }

    public static TerrainRules.Cell classify(BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return TerrainRules.Cell.FLUID;
        }
        if (state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES)) {
            return TerrainRules.Cell.CLEAR;
        }
        if (!state.is(BlockTags.LOGS)
                && state.isCollisionShapeFullBlock(
                        net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
            return TerrainRules.Cell.GROUND;
        }
        return TerrainRules.Cell.BLOCKED;
    }

    private StructureSites() {}
}
