package org.Azkerash.riftfall.compat.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.*;

import java.util.*;

/**
 * Probe pre-structure terrain without requesting neighboring chunks or sampling our own platform.
 */
public final class LandStructureSites {
    public static int dryGround(
            ChunkGenerator generator, LevelHeightAccessor level, RandomState random, BlockPos p) {
        return dryGround(
                generator.getBaseColumn(p.getX(), p.getZ(), level, random),
                level.getMinBuildHeight(),
                level.getMaxBuildHeight());
    }

    public static int dryGround(NoiseColumn column, int minY, int maxY) {
        for (int y = maxY - 1; y >= minY; y--) {
            var state = column.getBlock(y);
            if (state.isAir()) {
                continue;
            }
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.ICE)) {
                return Integer.MIN_VALUE;
            }
            if (!state.canBeReplaced()) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    public static boolean tower(
            Structure.GenerationContext context, PoolElementStructurePiece piece) {
        var b = piece.getBoundingBox();
        var survey =
                new TerrainSurvey(
                        context.chunkGenerator(), context.heightAccessor(), context.randomState());
        // A dry center must not hide water beneath the platform edges.
        for (int x = b.minX(); ; x = Math.min(b.maxX(), x + 1)) {
            for (int z = b.minZ(); ; z = Math.min(b.maxZ(), z + 1)) {
                int ground = survey.applyAsInt(new BlockPos(x, b.minY(), z));
                if (ground == Integer.MIN_VALUE || b.minY() - ground > 8 || ground - b.minY() > 3) {
                    return false;
                }
                if (z == b.maxZ()) {
                    break;
                }
            }
            if (x == b.maxX()) {
                break;
            }
        }
        return true;
    }

    private LandStructureSites() {}
}
