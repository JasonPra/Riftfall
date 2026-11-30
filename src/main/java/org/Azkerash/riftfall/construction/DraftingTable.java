package org.Azkerash.riftfall.construction;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public final class DraftingTable extends Block {
    public static final MapCodec<DraftingTable> CODEC = simpleCodec(DraftingTable::new);
    private static final VoxelShape SHAPE =
            Shapes.or(
                    box(0, 12, 0, 16, 16, 16),
                    box(1, 0, 1, 4, 12, 4),
                    box(12, 0, 1, 15, 12, 4),
                    box(1, 0, 12, 4, 12, 15),
                    box(12, 0, 12, 15, 12, 15));

    public DraftingTable(Properties properties) {
        super(properties.noOcclusion());
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(
            BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        // The open legs are cosmetic space, not a corridor through the full-width tabletop.
        return false;
    }
}
