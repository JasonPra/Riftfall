package org.Azkerash.riftfall.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;

import java.util.*;

/** Work on copies; a rejected transaction cannot consume goods or partially deliver its reward. */
public final class InventoryTransactions {
    public static List<ItemStack> copy(Container inventory, int size) {
        var result = new ArrayList<ItemStack>();
        for (int i = 0; i < size; i++) {
            result.add(inventory.getItem(i).copy());
        }
        return result;
    }

    public static void commit(Container inventory, List<ItemStack> stacks) {
        for (int i = 0; i < stacks.size(); i++) {
            inventory.setItem(i, stacks.get(i));
        }
        inventory.setChanged();
    }

    public static int count(List<ItemStack> stacks, ItemCost cost) {
        return stacks.stream().filter(cost::test).mapToInt(ItemStack::getCount).sum();
    }

    public static boolean take(List<ItemStack> stacks, ItemCost cost, int amount) {
        if (count(stacks, cost) < amount) {
            return false;
        }
        for (var stack : stacks) {
            if (cost.test(stack)) {
                int taken = Math.min(amount, stack.getCount());
                stack.shrink(taken);
                amount -= taken;
                if (amount == 0) {
                    break;
                }
            }
        }
        return true;
    }

    public static boolean add(List<ItemStack> stacks, ItemStack goods) {
        return add(stacks, goods, 0);
    }

    public static boolean add(List<ItemStack> stacks, ItemStack goods, int firstSlot) {
        var remaining = goods.copy();
        for (int slot = firstSlot; slot < stacks.size(); slot++) {
            var stack = stacks.get(slot);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, remaining)) {
                int moved =
                        Math.min(
                                remaining.getCount(),
                                Math.max(0, stack.getMaxStackSize() - stack.getCount()));
                stack.grow(moved);
                remaining.shrink(moved);
                if (remaining.isEmpty()) {
                    return true;
                }
            }
        }
        for (int i = firstSlot; i < stacks.size(); i++) {
            if (stacks.get(i).isEmpty()) {
                int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                stacks.set(i, remaining.copyWithCount(moved));
                remaining.shrink(moved);
                if (remaining.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private InventoryTransactions() {}
}
