package org.Azkerash.riftfall.construction.binding;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** A base block, rather than a changing centre of mass, is the stable pivot of every move. */
public final class BlueprintGrid {
    public static BlockPos anchor(BoundingBox box) {
        return new BlockPos(
                Math.floorDiv(box.minX() + box.maxX(), 2),
                box.minY(),
                Math.floorDiv(box.minZ() + box.maxZ(), 2));
    }

    public static BlockPos transform(
            BlockPos block, BlockPos from, BlockPos to, Rotation rotation) {
        return StructureTemplate.transform(
                        block.subtract(from), Mirror.NONE, rotation, BlockPos.ZERO)
                .offset(to);
    }

    public static BoundingBox transform(
            BoundingBox box, BlockPos from, BlockPos to, Rotation rotation) {
        var a = transform(new BlockPos(box.minX(), box.minY(), box.minZ()), from, to, rotation);
        var b = transform(new BlockPos(box.maxX(), box.maxY(), box.maxZ()), from, to, rotation);
        return BoundingBox.fromCorners(a, b);
    }

    /** AssemblyTransform counts counterclockwise quarter turns; Minecraft Rotation is clockwise. */
    public static int angle(Rotation rotation) {
        return switch (rotation) {
            case NONE -> 0;
            case CLOCKWISE_90 -> -1;
            case CLOCKWISE_180 -> 2;
            case COUNTERCLOCKWISE_90 -> 1;
        };
    }

    public static Rotation snap(double yawDegrees) {
        if (!Double.isFinite(yawDegrees))
            throw new IllegalArgumentException("A facing requires a finite angle");
        return Rotation.values()[Math.floorMod((int) Math.round(-(yawDegrees % 360.0) / 90.0), 4)];
    }

    private BlueprintGrid() {}
}
