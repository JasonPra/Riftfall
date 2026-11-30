package org.Azkerash.riftfall.justice;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class PrisonRestMenu extends AbstractContainerMenu {
    private final Player player;
    private final ContainerData data = new SimpleContainerData(2);

    public PrisonRestMenu(int id, Inventory inventory) {
        super(JusticeContent.REST.get(), id);
        player = inventory.player;
        addDataSlots(data);
    }

    public long remaining() {
        return (data.get(0) & 65535L) | ((data.get(1) & 65535L) << 16);
    }

    @Override
    public void broadcastChanges() {
        if (player instanceof ServerPlayer server) {
            long ticks = JailService.remaining(server);
            data.set(0, (int) (ticks & 65535));
            data.set(1, (int) (ticks >>> 16));
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return JailService.inCustody(player) && JailService.data(player).getBoolean("Resting");
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && player instanceof ServerPlayer server) {
            JailService.stopRest(server);
            server.closeContainer();
            return true;
        }
        return false;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer server) {
            JailService.stopRest(server);
        }
    }
}
