package org.Azkerash.riftfall.compat.worldgen;

import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

import org.Azkerash.riftfall.mixin.*;

import java.util.*;
import java.util.function.ToIntFunction;

/** Foundation columns come from the actual template floor, never its roof or bounding rectangle. */
public final class VillageFoundations {
    public static final int MAX_DEPTH = 8;
    private static final Map<StructureTemplate, List<StructureTemplate.StructureBlockInfo>> FLOORS =
            Collections.synchronizedMap(new WeakHashMap<>());

    public static boolean building(StructurePoolElement element) {
        if (!(element instanceof SinglePoolElement single)
                || element.getProjection() != StructureTemplatePool.Projection.RIGID) {
            return false;
        }
        return ((VillagePoolElementAccess) single)
                .riftfall$template()
                .left()
                .filter(VillageFoundations::building)
                .isPresent();
    }

    private static boolean building(ResourceLocation id) {
        return org.Azkerash.riftfall.compat.settlement.VillageAssociations.isHall(id)
                || id.getNamespace().equals("minecraft")
                        && id.getPath().startsWith("village/")
                        && (id.getPath().contains("/houses/")
                                || id.getPath().contains("/town_centers/"));
    }

    private static StructureTemplate template(
            StructurePoolElement element, StructureTemplateManager manager) {
        return ((VillagePoolElementAccess) element)
                .riftfall$template()
                .map(manager::getOrCreate, t -> t);
    }

    private static List<StructureTemplate.StructureBlockInfo> floor(StructureTemplate template) {
        return FLOORS.computeIfAbsent(
                template,
                t -> {
                    var palettes = ((VillageTemplateAccess) t).riftfall$palettes();
                    if (palettes.isEmpty()) {
                        return List.of();
                    }
                    var columns = new LinkedHashMap<Long, StructureTemplate.StructureBlockInfo>();
                    for (var block : palettes.getFirst().blocks()) {
                        var state = block.state();
                        var p = block.pos();
                        if (p.getY() > 1
                                || state.isAir()
                                || state.is(Blocks.JIGSAW)
                                || state.is(Blocks.STRUCTURE_BLOCK)
                                || state.hasBlockEntity()
                                || state.is(BlockTags.LEAVES)
                                || !state.getFluidState().isEmpty()
                                || !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, p)) {
                            continue;
                        }
                        long key = ChunkPos.asLong(p.getX(), p.getZ());
                        var old = columns.get(key);
                        if (old == null || old.pos().getY() > p.getY()) {
                            columns.put(key, block);
                        }
                    }
                    return List.copyOf(columns.values());
                });
    }

    public static boolean fits(
            StructurePoolElement element,
            StructureTemplateManager manager,
            BlockPos origin,
            Rotation rotation,
            ToIntFunction<BlockPos> ground) {
        if (!building(element)) {
            return true;
        }
        for (var block : floor(template(element, manager))) {
            var p =
                    StructureTemplate.transform(block.pos(), Mirror.NONE, rotation, BlockPos.ZERO)
                            .offset(origin);
            int surface = ground.applyAsInt(p);
            if (surface == Integer.MIN_VALUE) {
                return false;
            }
            int depth = p.getY() - 1 - surface;
            if (depth > MAX_DEPTH || depth < -2) {
                return false;
            }
        }
        return true;
    }

    public static void support(
            StructurePoolElement element,
            StructureTemplateManager manager,
            WorldGenLevel level,
            BlockPos origin,
            Rotation rotation,
            BoundingBox chunk) {
        if (!building(element)) {
            return;
        }
        for (var block : floor(template(element, manager))) {
            var base =
                    StructureTemplate.transform(block.pos(), Mirror.NONE, rotation, BlockPos.ZERO)
                            .offset(origin);
            if (!chunk.isInside(base)) {
                continue;
            }
            var actual = level.getBlockState(base);
            if (actual.hasBlockEntity() || !actual.isCollisionShapeFullBlock(level, base)) {
                continue;
            }
            var fill = material(actual);
            var below = base.mutable();
            int depth = 0;
            while (depth <= MAX_DEPTH && below.getY() > level.getMinBuildHeight() + 1) {
                below.move(Direction.DOWN);
                var state = level.getBlockState(below);
                if (!replaceable(state)) {
                    break;
                }
                depth++;
            }
            if (depth == 0 || depth > MAX_DEPTH || replaceable(level.getBlockState(below))) {
                continue;
            }
            // Only fill after finding real support. Never leave an eight-block pillar hanging in
            // air.
            below.set(base);
            for (int i = 0; i < depth; i++) {
                below.move(Direction.DOWN);
                if (chunk.isInside(below)) {
                    level.setBlock(below, fill, 2);
                }
            }
        }
    }

    private static boolean replaceable(BlockState state) {
        return state.isAir()
                || state.canBeReplaced()
                || !state.getFluidState().isEmpty()
                || state.is(BlockTags.LEAVES);
    }

    private static BlockState material(BlockState floor) {
        if (floor.is(Blocks.GRASS_BLOCK) || floor.is(Blocks.PODZOL) || floor.is(Blocks.MYCELIUM)) {
            return Blocks.DIRT.defaultBlockState();
        }
        return floor.is(BlockTags.PLANKS) || floor.is(BlockTags.LOGS)
                ? Blocks.COBBLESTONE.defaultBlockState()
                : floor;
    }

    private VillageFoundations() {}
}
