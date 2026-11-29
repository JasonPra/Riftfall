package org.Azkerash.riftfall.association;

import com.mojang.serialization.MapCodec;

import dev.kubas.playersystem.block.HunterBoardBlock;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

/** A single wall-mounted board retaining Player System's existing Contracts/shop entry point. */
public final class AssociationNoticeboard extends HunterBoardBlock {
    public static final MapCodec<AssociationNoticeboard> CODEC =
            simpleCodec(AssociationNoticeboard::new);

    public AssociationNoticeboard(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var face = context.getClickedFace();
        if (!face.getAxis().isHorizontal()) { return null; }
        var state = defaultBlockState().setValue(FACING, face);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var back = pos.relative(state.getValue(FACING).getOpposite());
        return level.getBlockState(back).isFaceSturdy(level, back, state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighbor,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighborPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(1, 2, 14, 15, 14, 16);
            case SOUTH -> Block.box(1, 2, 0, 15, 14, 2);
            case EAST -> Block.box(0, 2, 1, 2, 14, 15);
            case WEST -> Block.box(14, 2, 1, 16, 14, 15);
            default -> Shapes.empty();
        };
    }
}
