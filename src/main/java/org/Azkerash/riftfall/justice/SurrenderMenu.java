package org.Azkerash.riftfall.justice;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public final class SurrenderMenu extends AbstractContainerMenu {
    public SurrenderMenu(int id, Inventory inventory) {
        super(JusticeContent.SURRENDER.get(), id);
    }

    @Override
    public boolean stillValid(Player player) {
        return JailService.pending(player) && JailService.activeCase(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer server) || !stillValid(player)) {
            return false;
        }
        if (id == 0) {
            boolean accepted = JailService.arrest(server);
            if (!accepted) {
                server.closeContainer();
            }
            return accepted;
        }
        if (id == 1) {
            JailService.resume(server);
            server.closeContainer();
            return true;
        }
        return false;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer server && !JailService.inCustody(player)) {
            JailService.resume(server);
        }
    }
}
