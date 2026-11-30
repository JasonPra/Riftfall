package org.Azkerash.riftfall.justice;

import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A baked two-part bunk: never triggers vanilla overnight skipping or a respawn-point change. */
public final class PrisonBunk extends BedBlock {
    public PrisonBunk(Properties p) {
        super(DyeColor.GRAY, p);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server) {
            JailService.rest(server, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
