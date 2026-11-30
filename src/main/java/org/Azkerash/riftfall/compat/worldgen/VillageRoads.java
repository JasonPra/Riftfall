package org.Azkerash.riftfall.compat.worldgen;

import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

import org.Azkerash.riftfall.mixin.VillagePoolElementAccess;

public final class VillageRoads {
    public static void smooth(
            PoolElementStructurePiece piece,
            WorldGenLevel level,
            ChunkGenerator generator,
            BoundingBox clip) {
        if (!(piece.getElement() instanceof SinglePoolElement single)
                || ((VillagePoolElementAccess) single)
                        .riftfall$template()
                        .left()
                        .filter(
                                id ->
                                        id.getNamespace().equals("minecraft")
                                                && id.getPath().contains("/streets/"))
                        .isEmpty()) {
            return;
        }
        var box = piece.getBoundingBox();
        boolean alongX = box.getXSpan() > box.getZSpan();
        int length = alongX ? box.getXSpan() : box.getZSpan();
        if (length < 3) {
            return;
        }
        int[] ground = new int[length];
        var survey =
                new TerrainSurvey(
                        generator, level, level.getLevel().getChunkSource().randomState());
        int fixed = alongX ? (box.minZ() + box.maxZ()) / 2 : (box.minX() + box.maxX()) / 2;
        for (int i = 0; i < length; i++) {
            var p =
                    new BlockPos(
                            alongX ? box.minX() + i : fixed, 0, alongX ? fixed : box.minZ() + i);
            ground[i] = survey.applyAsInt(p);
            if (ground[i] == Integer.MIN_VALUE) {
                return;
            }
        }
        var profile = RoadProfile.smooth(ground);
        Direction forward = alongX ? Direction.EAST : Direction.SOUTH;
        for (int i = 0; i < length; i++) {
            if (Math.abs(profile[i] - ground[i]) > 2) {
                continue;
            }
            for (int width = -1; width <= 1; width++) {
                var p =
                        new BlockPos(
                                alongX ? box.minX() + i : fixed + width,
                                profile[i],
                                alongX ? fixed + width : box.minZ() + i);
                if (!clip.isInside(p)
                        || !natural(level.getBlockState(p))
                        || !natural(level.getBlockState(p.above()))
                        || !natural(level.getBlockState(p.above(2)))
                        || !natural(level.getBlockState(p.above(3)))) {
                    continue;
                }
                level.setBlock(p, Blocks.DIRT_PATH.defaultBlockState(), 2);
                for (int clear = 1; clear <= 3; clear++) {
                    level.setBlock(p.above(clear), Blocks.AIR.defaultBlockState(), 2);
                }
                for (int depth = 1; depth <= 8; depth++) {
                    var below = p.below(depth);
                    if (!level.getBlockState(below).isAir()
                            && level.getFluidState(below).isEmpty()) {
                        break;
                    }
                    if (clip.isInside(below)) {
                        level.setBlock(below, Blocks.DIRT.defaultBlockState(), 2);
                    }
                }
                if (i < length - 1 && profile[i + 1] == profile[i] + 1) {
                    level.setBlock(
                            p.above(),
                            Blocks.COBBLESTONE_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, forward),
                            2);
                } else if (i > 0 && profile[i - 1] == profile[i] + 1) {
                    level.setBlock(
                            p.above(),
                            Blocks.COBBLESTONE_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, forward.getOpposite()),
                            2);
                }
            }
        }
    }

    public static boolean natural(BlockState state) {
        return !state.hasBlockEntity()
                && state.getFluidState().isEmpty()
                && (state.isAir()
                        || state.canBeReplaced()
                        || state.is(BlockTags.DIRT)
                        || state.is(BlockTags.BASE_STONE_OVERWORLD)
                        || state.is(BlockTags.SAND)
                        || state.is(Blocks.GRAVEL)
                        || state.is(Blocks.DIRT_PATH)
                        || state.is(Blocks.COBBLESTONE_STAIRS));
    }

    private VillageRoads() {}
}
