package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import org.Azkerash.riftfall.compat.settlement.CivicPlots;
import org.Azkerash.riftfall.compat.worldgen.VillageRoads;

import java.util.*;

/**
 * Survey only loaded, dry land and never overwrite a village plot, container or player building.
 */
public final class RuntimePlots {
    public record Site(BlockPos origin, Rotation rotation) {}

    public static Site find(ServerLevel level, StructureStart village, StructureTemplate template) {
        return find(level, village, template, box -> true);
    }

    public static Site find(
            ServerLevel level,
            StructureStart village,
            StructureTemplate template,
            java.util.function.Predicate<BoundingBox> available) {
        return find(level, village, template, available, null);
    }

    public static Site find(
            ServerLevel level,
            StructureStart village,
            StructureTemplate template,
            java.util.function.Predicate<BoundingBox> available,
            BoundingBox vacating) {
        var center = village.getBoundingBox().getCenter();
        var size = template.getSize();
        if (size.getX() == 0) {
            return null;
        }
        for (int radius = 24; radius <= 112; radius += 12) {
            for (var side : Direction.Plane.HORIZONTAL) {
                for (int lateral = -radius / 2; lateral <= radius / 2; lateral += 12) {
                    var middle =
                            center.relative(side, radius).relative(side.getClockWise(), lateral);
                    var rotation = CivicPlots.rotation(side.getOpposite());
                    var rotated =
                            template.getBoundingBox(
                                    new net.minecraft.world.level.levelgen.structure.templatesystem
                                                    .StructurePlaceSettings()
                                            .setRotation(rotation),
                                    BlockPos.ZERO);
                    var origin =
                            new BlockPos(
                                    middle.getX() - (rotated.minX() + rotated.maxX()) / 2,
                                    0,
                                    middle.getZ() - (rotated.minZ() + rotated.maxZ()) / 2);
                    var box =
                            template.getBoundingBox(
                                    new net.minecraft.world.level.levelgen.structure.templatesystem
                                                    .StructurePlaceSettings()
                                            .setRotation(rotation),
                                    origin);
                    if (village.getPieces().stream()
                            .anyMatch(
                                    p ->
                                            (vacating == null
                                                            || !p.getBoundingBox().equals(vacating))
                                                    && !RelocationJobs.retired(
                                                            VillageConstructionData.get(level)
                                                                    .village(
                                                                            village.getChunkPos()
                                                                                    .toLong()),
                                                            p.getBoundingBox())
                                                    && p.getBoundingBox()
                                                            .intersects(
                                                                    new BoundingBox(
                                                                            box.minX() - 2,
                                                                            p.getBoundingBox()
                                                                                    .minY(),
                                                                            box.minZ() - 2,
                                                                            box.maxX() + 2,
                                                                            p.getBoundingBox()
                                                                                    .maxY(),
                                                                            box.maxZ() + 2)))) {
                        continue;
                    }
                    if (!available.test(box)) {
                        continue;
                    }
                    int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
                    boolean safe = true;
                    for (int x = box.minX(); x <= box.maxX() && safe; x++) {
                        for (int z = box.minZ(); z <= box.maxZ(); z++) {
                            var p = new BlockPos(x, 0, z);
                            if (!level.hasChunkAt(p)) {
                                safe = false;
                                break;
                            }
                            int y =
                                    level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
                                            - 1;
                            boolean cleared =
                                    vacating != null
                                            && x >= vacating.minX()
                                            && x <= vacating.maxX()
                                            && z >= vacating.minZ()
                                            && z <= vacating.maxZ();
                            if (cleared) y = vacating.minY();
                            var state =
                                    cleared
                                            ? Blocks.GRASS_BLOCK.defaultBlockState()
                                            : level.getBlockState(p.atY(y));
                            if (state.is(
                                    org.Azkerash.riftfall.gathering.GatheringContent.SURVEYOR
                                            .get())) {
                                y--;
                                state = level.getBlockState(p.atY(y));
                            }
                            if (!VillageRoads.natural(state)
                                    || state.isAir()
                                    || !state.getFluidState().isEmpty()) {
                                safe = false;
                                break;
                            }
                            low = Math.min(low, y);
                            high = Math.max(high, y);
                            if (high - low > 2) {
                                safe = false;
                                break;
                            }
                            for (int yy = y + 1; yy <= y + size.getY(); yy++) {
                                if (cleared && vacating.isInside(p.atY(yy))) continue;
                                if (!VillageRoads.natural(level.getBlockState(p.atY(yy)))
                                        && !level.getBlockState(p.atY(yy))
                                                .is(
                                                        org.Azkerash.riftfall.gathering
                                                                .GatheringContent.SURVEYOR.get())) {
                                    safe = false;
                                    break;
                                }
                            }
                        }
                    }
                    if (safe) {
                        return new Site(origin.atY(high), rotation);
                    }
                }
            }
        }
        return null;
    }

    private RuntimePlots() {}
}
