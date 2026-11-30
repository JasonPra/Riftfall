package org.Azkerash.riftfall.economy;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A private merchant chest. Automation cannot extract its stock. */
public final class StockChestBlock extends BaseEntityBlock {
    public static final MapCodec<StockChestBlock> CODEC = simpleCodec(StockChestBlock::new);

    public StockChestBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StockChest(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StockChest chest) {
            if (player.isShiftKeyDown() && chest.owner() == null) {
                var resident =
                        level
                                .getEntitiesOfClass(
                                        org.Azkerash.riftfall.association.VillageResident.class,
                                        new net.minecraft.world.phys.AABB(pos).inflate(8),
                                        r ->
                                                ResidentStock.get(r) == null
                                                        && !r.isBaby()
                                                        && r.getVillagerData().getProfession()
                                                                != net.minecraft.world.entity.npc
                                                                        .VillagerProfession.NONE
                                                        && r.getVillagerData().getProfession()
                                                                != net.minecraft.world.entity.npc
                                                                        .VillagerProfession.NITWIT)
                                .stream()
                                .min(
                                        java.util.Comparator.comparingDouble(
                                                r -> r.distanceToSqr(player)));
                resident.ifPresent(r -> ResidentStock.assign(r, chest));
                player.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable(
                                resident.isPresent()
                                        ? "message.riftfall.stock_assigned"
                                        : "message.riftfall.stock_no_owner"));
            } else {
                player.openMenu(chest);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof StockChest chest) {
            Containers.dropContents(level, pos, chest);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
