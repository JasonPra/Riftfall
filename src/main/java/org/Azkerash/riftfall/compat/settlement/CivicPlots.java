package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

import org.Azkerash.riftfall.compat.worldgen.*;
import org.Azkerash.riftfall.mixin.VillagePoolElementAccess;

import java.util.*;

/** Road-connected civic plots and designated replacements for vanilla production buildings. */
public final class CivicPlots {
    public enum Kind {
        ASSOCIATION("association", new BlockPos(12, 0, 30)),
        JAIL("jailhouse", new BlockPos(10, 0, 25)),
        BUILDER("builders_hut", new BlockPos(6, 0, 14)),
        FORESTER("foresters_hut", new BlockPos(6, 0, 14)),
        MINER("miners_lodge", new BlockPos(6, 0, 14)),
        MASON("masons_quarry", new BlockPos(6, 0, 14)),
        WAREHOUSE("warehouse", new BlockPos(12, 0, 24)),
        SMITHY("smithing_workshop", new BlockPos(10, 0, 24));
        public final String path;
        public final BlockPos entrance;

        Kind(String path, BlockPos entrance) {
            this.path = path;
            this.entrance = entrance;
        }

        public ResourceLocation id(String style) {
            return ResourceLocation.parse("riftfall:village/" + style + "/" + path);
        }
    }

    public static boolean civic(ResourceLocation id) {
        return id.getNamespace().equals("riftfall")
                && Arrays.stream(Kind.values())
                        .anyMatch(
                                k ->
                                        id.getPath().startsWith("village/")
                                                && id.getPath().endsWith("/" + k.path));
    }

    public static Optional<Kind> replacement(ResourceLocation id) {
        if (!id.getNamespace().equals("minecraft")
                || !id.getPath().startsWith("village/")
                || !id.getPath().contains("/houses/")) return Optional.empty();
        String name = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
        if (name.matches("[a-z]+_(weapon_?smith|tool_smith|armorer(_house)?)_[0-9]+"))
            return Optional.of(Kind.SMITHY);
        if (name.matches("[a-z]+_masons?(_house)?_[0-9]+")) return Optional.of(Kind.MASON);
        return Optional.empty();
    }

    public static boolean attachAll(
            Structure.GenerationContext context,
            String style,
            StructurePiecesBuilder builder,
            LiquidSettings liquids) {
        var roads =
                builder.build().pieces().stream()
                        .filter(PoolElementStructurePiece.class::isInstance)
                        .map(PoolElementStructurePiece.class::cast)
                        .filter(CivicPlots::street)
                        .toList();
        if (roads.isEmpty()) {
            return false;
        }
        var required = EnumSet.of(Kind.ASSOCIATION, Kind.JAIL, Kind.BUILDER);
        var retained = new ArrayList<StructurePiece>();
        for (var piece : builder.build().pieces()) {
            Optional<Kind> replacement = Optional.empty();
            if (piece instanceof PoolElementStructurePiece pool
                    && pool.getElement() instanceof SinglePoolElement single) {
                replacement =
                        ((VillagePoolElementAccess) single)
                                .riftfall$template()
                                .left()
                                .flatMap(CivicPlots::replacement);
            }
            if (replacement.isPresent()) required.add(replacement.get());
            else retained.add(piece);
        }
        builder.clear();
        retained.forEach(builder::addPiece);
        var plots = new ArrayList<>(required);
        plots.add(Kind.FORESTER);
        plots.add(Kind.WAREHOUSE);
        java.util.function.ToIntFunction<BlockPos> surface =
                new TerrainSurvey(
                        context.chunkGenerator(), context.heightAccessor(), context.randomState());
        // Required institutions get first choice of land. Production plots are optional:
        // unsuitable terrain must not suppress an otherwise valid village.
        for (var kind : plots) {
            boolean added = false;
            var element =
                    StructurePoolElement.single(kind.id(style).toString())
                            .apply(StructureTemplatePool.Projection.RIGID);
            search:
            for (var road : roads) {
                var roadBox = road.getBoundingBox();
                for (var side : Direction.Plane.HORIZONTAL) {
                    for (int along = -4; along <= 4; along += 4) {
                        for (int gap = 2; gap <= 6; gap += 2) {
                            int x = (roadBox.minX() + roadBox.maxX()) / 2,
                                    z = (roadBox.minZ() + roadBox.maxZ()) / 2;
                            if (side == Direction.NORTH) {
                                z = roadBox.minZ();
                            }
                            if (side == Direction.SOUTH) {
                                z = roadBox.maxZ();
                            }
                            if (side == Direction.WEST) {
                                x = roadBox.minX();
                            }
                            if (side == Direction.EAST) {
                                x = roadBox.maxX();
                            }
                            var edge = new BlockPos(x, 0, z).relative(side.getClockWise(), along);
                            if (!roadBox.isInside(edge.atY(roadBox.minY()))) {
                                continue;
                            }
                            var door = edge.relative(side, gap);
                            int height = surface.applyAsInt(door),
                                    roadHeight = surface.applyAsInt(edge);
                            if (height == Integer.MIN_VALUE
                                    || roadHeight == Integer.MIN_VALUE
                                    || Math.abs(height - roadHeight) > 2) {
                                continue;
                            }
                            var rotation = rotation(side.getOpposite());
                            var rotated =
                                    StructureTemplate.transform(
                                            kind.entrance, Mirror.NONE, rotation, BlockPos.ZERO);
                            var origin =
                                    new BlockPos(
                                            door.getX() - rotated.getX(),
                                            height,
                                            door.getZ() - rotated.getZ());
                            var box =
                                    element.getBoundingBox(
                                            context.structureTemplateManager(), origin, rotation);
                            if (Math.abs(
                                                    (box.minX() + box.maxX()) / 2
                                                            - context.chunkPos().getMiddleBlockX())
                                            > 112
                                    || Math.abs(
                                                    (box.minZ() + box.maxZ()) / 2
                                                            - context.chunkPos().getMiddleBlockZ())
                                            > 112) {
                                continue;
                            }
                            if (builder.findCollisionPiece(box) != null) {
                                continue;
                            }
                            var corners =
                                    List.of(
                                            new BlockPos(box.minX(), height, box.minZ()),
                                            new BlockPos(box.maxX(), height, box.maxZ()),
                                            new BlockPos(box.minX(), height, box.maxZ()),
                                            new BlockPos(box.maxX(), height, box.minZ()));
                            if (corners.stream()
                                    .anyMatch(
                                            p -> {
                                                int y = surface.applyAsInt(p);
                                                return y == Integer.MIN_VALUE
                                                        || height - y > 6
                                                        || y - height > 2;
                                            })) {
                                continue;
                            }
                            if (!VillageFoundations.fits(
                                    element,
                                    context.structureTemplateManager(),
                                    origin,
                                    rotation,
                                    surface)) {
                                continue;
                            }
                            var connector =
                                    new CivicRoadPiece(edge.atY(roadHeight), door.atY(height));
                            if (builder.build().pieces().stream()
                                    .anyMatch(
                                            p ->
                                                    p != road
                                                            && p.getBoundingBox()
                                                                    .intersects(
                                                                            connector
                                                                                    .getBoundingBox()))) {
                                continue;
                            }
                            builder.addPiece(
                                    new PoolElementStructurePiece(
                                            context.structureTemplateManager(),
                                            element,
                                            origin,
                                            1,
                                            rotation,
                                            box,
                                            liquids));
                            builder.addPiece(connector);
                            added = true;
                            break search;
                        }
                    }
                }
            }
            if (!added && required.contains(kind)) {
                return false;
            }
        }
        return true;
    }

    private static boolean street(PoolElementStructurePiece piece) {
        return piece.getElement() instanceof SinglePoolElement single
                && ((VillagePoolElementAccess) single)
                        .riftfall$template()
                        .left()
                        .map(
                                id ->
                                        id.getNamespace().equals("minecraft")
                                                && id.getPath().contains("/streets/"))
                        .orElse(false);
    }

    public static Rotation rotation(Direction facing) {
        return switch (facing) {
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            case WEST -> Rotation.CLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private CivicPlots() {}
}
