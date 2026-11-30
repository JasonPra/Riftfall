package org.Azkerash.riftfall.compat.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;

import org.Azkerash.riftfall.mixin.NoiseGeneratorFluidAccess;

import java.util.*;
import java.util.function.ToIntFunction;

/** Exact pre-structure surface columns, sharing interpolation setup across each noise cell. */
public final class TerrainSurvey implements ToIntFunction<BlockPos> {
    private static final DensityFunctions.BeardifierOrMarker UNBUILT =
            new DensityFunctions.BeardifierOrMarker() {
                @Override
                public double compute(DensityFunction.FunctionContext context) {
                    return 0;
                }

                @Override
                public double minValue() {
                    return 0;
                }

                @Override
                public double maxValue() {
                    return 0;
                }
            };
    private final ChunkGenerator generator;
    private final LevelHeightAccessor level;
    private final RandomState random;
    private final Map<Long, int[]> cells = new HashMap<>();

    public TerrainSurvey(ChunkGenerator generator, LevelHeightAccessor level, RandomState random) {
        this.generator = generator;
        this.level = level;
        this.random = random;
    }

    @Override
    public int applyAsInt(BlockPos p) {
        if (!(generator instanceof NoiseBasedChunkGenerator noise)) {
            return LandStructureSites.dryGround(generator, level, random, p);
        }
        var settings =
                noise.generatorSettings().value().noiseSettings().clampToHeightAccessor(level);
        int width = settings.getCellWidth(),
                cx = Math.floorDiv(p.getX(), width),
                cz = Math.floorDiv(p.getZ(), width);
        var heights =
                cells.computeIfAbsent(
                        ChunkPos.asLong(cx, cz),
                        key -> sample(noise, settings, cx * width, cz * width));
        return heights[Math.floorMod(p.getX(), width) * width + Math.floorMod(p.getZ(), width)];
    }

    private int[] sample(
            NoiseBasedChunkGenerator generator, NoiseSettings settings, int startX, int startZ) {
        int width = settings.getCellWidth(), height = settings.getCellHeight();
        var result = new int[width * width];
        Arrays.fill(result, Integer.MIN_VALUE);
        if (settings.height() / height <= 0) {
            return result;
        }
        var found = new boolean[result.length];
        int remaining = result.length;
        var noise =
                new Probe(
                        random,
                        startX,
                        startZ,
                        settings,
                        generator.generatorSettings().value(),
                        ((NoiseGeneratorFluidAccess) generator).riftfall$fluids().get());
        noise.initializeForFirstCellX();
        noise.advanceCellX(0);
        try {
            for (int cell = settings.height() / height - 1; cell >= 0 && remaining > 0; cell--) {
                noise.selectCellYZ(cell, 0);
                for (int dy = height - 1; dy >= 0 && remaining > 0; dy--) {
                    int y = (Math.floorDiv(settings.minY(), height) + cell) * height + dy;
                    noise.updateForY(y, (double) dy / height);
                    for (int x = 0; x < width; x++) {
                        noise.updateForX(startX + x, (double) x / width);
                        for (int z = 0; z < width; z++) {
                            int index = x * width + z;
                            if (found[index]) {
                                continue;
                            }
                            noise.updateForZ(startZ + z, (double) z / width);
                            var state = noise.state();
                            if (state == null) {
                                state = generator.generatorSettings().value().defaultBlock();
                            }
                            if (state.isAir()) {
                                continue;
                            }
                            if (!state.getFluidState().isEmpty()
                                    || state.is(BlockTags.ICE)
                                    || !state.canBeReplaced()) {
                                found[index] = true;
                                remaining--;
                                if (state.getFluidState().isEmpty() && !state.is(BlockTags.ICE)) {
                                    result[index] = y;
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            noise.stopInterpolation();
        }
        return result;
    }

    private static final class Probe extends NoiseChunk {
        Probe(
                RandomState random,
                int x,
                int z,
                NoiseSettings settings,
                NoiseGeneratorSettings generator,
                Aquifer.FluidPicker fluids) {
            super(1, random, x, z, settings, UNBUILT, generator, fluids, Blender.empty());
        }

        BlockState state() {
            return getInterpolatedState();
        }
    }
}
