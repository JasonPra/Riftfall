package org.Azkerash.riftfall.gathering;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

/** An open timber frame; work and its physical input/output stay in the operator's saved pack. */
public final class GravelSieveBlock extends Block {
    private static final VoxelShape SHAPE =
            Shapes.or(
                    box(0, 10, 0, 16, 14, 16),
                    box(1, 0, 1, 4, 10, 4),
                    box(12, 0, 1, 15, 10, 4),
                    box(1, 0, 12, 4, 10, 15),
                    box(12, 0, 12, 15, 10, 15));

    public GravelSieveBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
