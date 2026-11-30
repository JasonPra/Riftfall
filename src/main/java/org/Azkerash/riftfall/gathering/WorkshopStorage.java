package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.construction.ArchitectProjects;
import org.Azkerash.riftfall.economy.StockChest;

import java.util.*;

/**
 * Planning may inspect the room; actual withdrawal/deposit still requires reaching each real bin.
 */
public record WorkshopStorage(List<StockChest> bins) {
    public WorkshopStorage {
        bins = List.copyOf(bins);
    }

    public static WorkshopStorage at(
            ServerLevel level, CompoundTag building, List<BlockPos> locals, UUID owner) {
        var bins = new ArrayList<StockChest>();
        for (var local : locals) {
            var pos = ArchitectProjects.worldPosition(building, local);
            if (!level.hasChunkAt(pos)
                    || !(level.getBlockEntity(pos) instanceof StockChest c)
                    || c.owner() != null && !owner.equals(c.owner())) return null;
            bins.add(c);
        }
        for (var c : bins) if (c.owner() == null) c.claim(owner);
        return new WorkshopStorage(bins);
    }

    public Container view() {
        Container c = new SimpleContainer(0);
        for (var bin : bins) c = new CompoundContainer(c, bin);
        return c;
    }

    public StockChest source(ItemStack stack) {
        for (var c : bins)
            for (int i = 0; i < c.getContainerSize(); i++)
                if (ItemStack.isSameItemSameComponents(c.getItem(i), stack)
                        && c.getItem(i).getCount() >= stack.getCount()) return c;
        return null;
    }

    public StockChest roomFor(ItemStack stack) {
        for (var c : bins) {
            var copy =
                    org.Azkerash.riftfall.inventory.InventoryTransactions.copy(
                            c, c.getContainerSize());
            if (org.Azkerash.riftfall.inventory.InventoryTransactions.add(copy, stack)) return c;
        }
        return null;
    }

    public int count(Item item) {
        int n = 0;
        for (var c : bins)
            for (int i = 0; i < c.getContainerSize(); i++)
                if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }
}
