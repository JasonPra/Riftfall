package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.territory.*;

import java.util.*;

/** The worker, not the architect, owns marker placement and physical relocation. */
final class ForestrySurvey {
    static BlockPos candidate(
            ServerLevel level,
            BlockPos home,
            CompoundTag permit,
            java.util.function.Predicate<BlockPos> reachable) {
        for (int r = 0; r <= 5; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = ((home.getX() >> 4) + dx) * 16 + 8,
                            z = ((home.getZ() >> 4) + dz) * 16 + 8;
                    var column = new BlockPos(x, home.getY(), z);
                    if (!level.hasChunkAt(column)) continue;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    var p = new BlockPos(x, y, z);
                    if (permit.contains("Marker")
                            && p.equals(BlockPos.of(permit.getLong("Marker")))) continue;
                    int[] a = permit.getIntArray("Avoid");
                    if (a.length == 6
                            && new BoundingBox(
                                            a[0],
                                            level.getMinBuildHeight(),
                                            a[2],
                                            a[3],
                                            level.getMaxBuildHeight(),
                                            a[5])
                                    .isInside(p)) continue;
                    if (suitable(level, p) && reachable.test(p)) return p;
                }
        return null;
    }

    static boolean suitable(ServerLevel level, BlockPos p) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                var q = p.offset(dx, 0, dz);
                if (!level.hasChunkAt(q)
                        || Worksites.protectedBlock(level, q)
                        || !level.getBlockState(q.below()).is(BlockTags.DIRT)
                        || !level.getBlockState(q).isAir()
                                && !level.getBlockState(q).canBeReplaced()
                        || !level.getFluidState(q).isEmpty()
                        || !level.getBlockState(q.above()).isAir()) return false;
            }
        return level.getBlockState(p).canBeReplaced() || level.getBlockState(p).isAir();
    }

    static void annex(VillageResident npc, BlockPos station, BlockPos marker) {
        var level = (ServerLevel) npc.level();
        var regions = SettlementRegions.get(level);
        var chunks = new HashSet<Long>();
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++)
                chunks.add(
                        net.minecraft.world.level.ChunkPos.asLong(
                                (marker.getX() >> 4) + x, (marker.getZ() >> 4) + z));
        regions.annex(
                SettlementRegions.village(npc.getPersistentData().getLong("WorkerVillage")),
                "forestry:" + station.asLong(),
                chunks);
    }

    static void removed(VillageResident npc, BlockPos station) {
        var level = (ServerLevel) npc.level();
        SettlementRegions.get(level)
                .removeAnnex(
                        SettlementRegions.village(npc.getPersistentData().getLong("WorkerVillage")),
                        "forestry:" + station.asLong());
    }

    private ForestrySurvey() {}
}
