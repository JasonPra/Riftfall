package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;

/** Short three-wide, supported connector reserved separately from the native jigsaw budget. */
public final class CivicRoadPiece extends StructurePiece {
    public static final net.neoforged.neoforge.registries.DeferredRegister<StructurePieceType>
            TYPES =
                    net.neoforged.neoforge.registries.DeferredRegister.create(
                            net.minecraft.core.registries.Registries.STRUCTURE_PIECE, "riftfall");
    public static final java.util.function.Supplier<StructurePieceType> TYPE =
            TYPES.register(
                    "civic_road", () -> (StructurePieceType.ContextlessType) CivicRoadPiece::new);
    private final BlockPos from, to;

    public CivicRoadPiece(BlockPos from, BlockPos to) {
        super(
                TYPE.get(),
                0,
                new BoundingBox(
                        Math.min(from.getX(), to.getX()) - 1,
                        Math.min(from.getY(), to.getY()) - 8,
                        Math.min(from.getZ(), to.getZ()) - 1,
                        Math.max(from.getX(), to.getX()) + 1,
                        Math.max(from.getY(), to.getY()) + 4,
                        Math.max(from.getZ(), to.getZ()) + 1));
        this.from = from;
        this.to = to;
    }

    private CivicRoadPiece(CompoundTag tag) {
        super(TYPE.get(), tag);
        from = BlockPos.of(tag.getLong("From"));
        to = BlockPos.of(tag.getLong("To"));
    }

    @Override
    protected void addAdditionalSaveData(
            StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("From", from.asLong());
        tag.putLong("To", to.asLong());
    }

    @Override
    public void postProcess(
            WorldGenLevel level,
            StructureManager structures,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox clip,
            ChunkPos chunk,
            BlockPos origin) {
        int length = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ()));
        var direction =
                Direction.fromDelta(
                        Integer.signum(to.getX() - from.getX()),
                        0,
                        Integer.signum(to.getZ() - from.getZ()));
        if (direction == null) {
            return;
        }
        for (int i = 0; i <= length; i++) {
            int y =
                    (int)
                            Math.round(
                                    from.getY()
                                            + (to.getY() - from.getY())
                                                    * (double) i
                                                    / Math.max(1, length));
            var center = from.relative(direction, i).atY(y);
            for (int width = -1; width <= 1; width++) {
                var p = center.relative(direction.getClockWise(), width);
                if (clip.isInside(p)) {
                    level.setBlock(p, Blocks.DIRT_PATH.defaultBlockState(), 2);
                    for (int clear = 1; clear <= 3; clear++) {
                        if (clip.isInside(p.above(clear))) {
                            level.setBlock(p.above(clear), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
                for (int depth = 1; depth <= 8; depth++) {
                    var under = p.below(depth);
                    if (!level.getBlockState(under).isAir()
                            && level.getFluidState(under).isEmpty()) {
                        break;
                    }
                    if (clip.isInside(under)) {
                        level.setBlock(under, Blocks.DIRT.defaultBlockState(), 2);
                    }
                }
                int next =
                        (int)
                                Math.round(
                                        from.getY()
                                                + (to.getY() - from.getY())
                                                        * (double) Math.min(length, i + 1)
                                                        / Math.max(1, length));
                int previous =
                        (int)
                                Math.round(
                                        from.getY()
                                                + (to.getY() - from.getY())
                                                        * (double) Math.max(0, i - 1)
                                                        / Math.max(1, length));
                var ascent =
                        next == y + 1
                                ? direction
                                : previous == y + 1 ? direction.getOpposite() : null;
                if (ascent != null && clip.isInside(p.above())) {
                    level.setBlock(
                            p.above(),
                            Blocks.COBBLESTONE_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, ascent),
                            2);
                }
            }
        }
    }
}
