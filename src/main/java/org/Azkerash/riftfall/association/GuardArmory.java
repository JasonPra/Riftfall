package org.Azkerash.riftfall.association;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Real military stock, using the existing private-inventory and theft-aware container. */
public final class GuardArmory extends org.Azkerash.riftfall.economy.StockChest {
    public GuardArmory(BlockPos p, BlockState state) {
        super(GuardStations.ARMORY.get(), p, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.riftfall.guard_armory");
    }
}
