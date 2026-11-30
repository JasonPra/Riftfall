package org.Azkerash.riftfall.justice;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class EvidenceVaultBlock extends BaseEntityBlock {
    public static final BooleanProperty WALL_SIDE = BooleanProperty.create("wall_side");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final MapCodec<EvidenceVaultBlock> CODEC = simpleCodec(EvidenceVaultBlock::new);

    public EvidenceVaultBlock(Properties p) {
        super(p);
        registerDefaultState(
                stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(WALL_SIDE, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, WALL_SIDE);
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockState getStateForPlacement(
            net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(
            BlockState state,
            net.minecraft.world.level.BlockGetter level,
            BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) {
        return Block.box(1, 0, 1, 15, 14, 15);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(
                type,
                JusticeContent.VAULT_ENTITY.get(),
                (l, p, s, v) -> {
                    if (l.isClientSide) v.tickLid();
                    else v.repairConnections();
                });
    }

    @Override
    protected void tick(
            BlockState state,
            net.minecraft.server.level.ServerLevel level,
            BlockPos pos,
            net.minecraft.util.RandomSource random) {
        if (level.getBlockEntity(pos) instanceof EvidenceVault vault) vault.recheckOpeners();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new EvidenceVault(p, s);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState s, Level l, BlockPos p, Player player, BlockHitResult hit) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server
                && l.getBlockEntity(p) instanceof EvidenceVault vault) {
            vault.open(server);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
