package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

import org.Azkerash.riftfall.compat.worldgen.LandStructureSites;

import java.util.*;
import java.util.function.ToIntFunction;

/** Search for a supported camp plot after the preferred position proves unsuitable. */
public final class RiftCampSites {
    public static final int SUPPORT_DEPTH = 3, HEIGHT = 7;

    public record Site(int x, int y, int z) {
        public BlockPos position() {
            return new BlockPos(x, y, z);
        }
    }

    public static List<TerrainRules.Column> besideGate(
            BlockPos gate, Direction facing, int distance) {
        var sites = new ArrayList<TerrainRules.Column>();
        for (var forward :
                new Direction[] {
                    facing,
                    facing.getClockWise(),
                    facing.getCounterClockWise(),
                    facing.getOpposite()
                }) {
            for (int side : new int[] {0, -8, 8, -16, 16}) {
                var p = gate.relative(forward, distance).relative(forward.getClockWise(), side);
                sites.add(new TerrainRules.Column(p.getX(), p.getZ()));
            }
        }
        return List.copyOf(sites);
    }

    public static Optional<Site> find(
            GenerationContext context,
            List<TerrainRules.Column> candidates,
            int minBase,
            int maxBase) {
        var columns = new HashMap<TerrainRules.Column, NoiseColumn>();
        java.util.function.Function<TerrainRules.Column, NoiseColumn> column =
                p ->
                        columns.computeIfAbsent(
                                p,
                                c ->
                                        context.chunkGenerator()
                                                .getBaseColumn(
                                                        c.x(),
                                                        c.z(),
                                                        context.heightAccessor(),
                                                        context.randomState()));
        TerrainRules.Sampler sampler =
                (x, y, z) -> {
                    var state = column.apply(new TerrainRules.Column(x, z)).getBlock(y);
                    return state.is(BlockTags.ICE)
                            ? TerrainRules.Cell.FLUID
                            : StructureSites.classify(state);
                };
        return select(
                candidates,
                Math.max(minBase, context.heightAccessor().getMinBuildHeight() + SUPPORT_DEPTH),
                Math.min(maxBase, context.heightAccessor().getMaxBuildHeight() - HEIGHT - 2),
                sampler,
                p ->
                        LandStructureSites.dryGround(
                                column.apply(p),
                                context.heightAccessor().getMinBuildHeight(),
                                context.heightAccessor().getMaxBuildHeight()));
    }

    public static Optional<Site> select(
            List<TerrainRules.Column> candidates,
            int minBase,
            int maxBase,
            TerrainRules.Sampler sampler,
            ToIntFunction<TerrainRules.Column> surface) {
        var footprint = RiftCamp.footprint();
        for (var site : candidates) {
            int ground = surface.applyAsInt(site);
            if (ground == Integer.MIN_VALUE) {
                continue;
            }
            for (int lift = 0; lift <= SUPPORT_DEPTH; lift++) {
                int base = ground + lift;
                if (base < minBase || base > maxBase) {
                    continue;
                }
                if (TerrainRules.fits(
                        footprint,
                        base,
                        HEIGHT,
                        SUPPORT_DEPTH,
                        (dx, y, dz) -> sampler.at(site.x() + dx, y, site.z() + dz))) {
                    return Optional.of(new Site(site.x(), base, site.z()));
                }
            }
        }
        return Optional.empty();
    }

    private RiftCampSites() {}
}
