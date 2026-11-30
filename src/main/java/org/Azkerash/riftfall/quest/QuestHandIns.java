package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;
import java.util.function.ToLongFunction;

/**
 * Preflight all objectives and capacity, then commit exactly once against unchanged inventories.
 */
public final class QuestHandIns {
    public static final class Transfer {
        private final Container source, destination;
        private final List<ItemStack> beforeSource,
                beforeDestination,
                afterSource,
                afterDestination;
        private final long effort;
        private boolean committed;
        private java.util.function.BooleanSupplier stillEligible = () -> true;

        private Transfer(
                Container source,
                Container destination,
                List<ItemStack> beforeSource,
                List<ItemStack> beforeDestination,
                List<ItemStack> afterSource,
                List<ItemStack> afterDestination,
                long effort) {
            this.source = source;
            this.destination = destination;
            this.beforeSource = beforeSource;
            this.beforeDestination = beforeDestination;
            this.afterSource = afterSource;
            this.afterDestination = afterDestination;
            this.effort = effort;
        }

        public long effort() {
            return effort;
        }

        public boolean commit() {
            if (committed
                    || !stillEligible.getAsBoolean()
                    || !same(source, beforeSource)
                    || !same(destination, beforeDestination)) {
                return false;
            }
            InventoryTransactions.commit(source, afterSource);
            InventoryTransactions.commit(destination, afterDestination);
            committed = true;
            return true;
        }
    }

    private static boolean same(Container c, List<ItemStack> expected) {
        for (int i = 0; i < expected.size(); i++) {
            if (!ItemStack.matches(c.getItem(i), expected.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static List<ItemStack> clone(List<ItemStack> input) {
        return input.stream()
                .map(ItemStack::copy)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    public static Optional<Transfer> plan(
            List<QuestRequirement> requirements,
            Container source,
            Container destination,
            CompoundTag progress,
            ToLongFunction<ItemStack> effort) {
        if (source == destination) {
            return Optional.empty();
        }
        var before = InventoryTransactions.copy(source, QuestRequirement.slots(source));
        var oldDestination =
                InventoryTransactions.copy(destination, destination.getContainerSize());
        var inventory = clone(before);
        var storage = clone(oldDestination);
        long value = 0;
        for (var requirement : requirements) {
            if (requirement instanceof QuestRequirement.Counter counter) {
                if (counter.current(source, progress) < counter.required()) {
                    return Optional.empty();
                }
                continue;
            }
            int remaining = requirement.required();
            for (var stack : inventory) {
                if (remaining == 0) {
                    break;
                }
                if (requirement instanceof QuestRequirement.ItemsOf items
                        && stack.is(items.icon())) {
                    int moved = Math.min(remaining, stack.getCount());
                    var goods = stack.copyWithCount(moved);
                    if (!InventoryTransactions.add(storage, goods)) {
                        return Optional.empty();
                    }
                    stack.shrink(moved);
                    remaining -= moved;
                    value += Math.max(0, effort.applyAsLong(goods));
                } else if (requirement instanceof QuestRequirement.Equipment equipment
                        && stack.is(equipment.icon())
                        && QuestRequirement.usable(stack) >= equipment.minimumDurability()) {
                    var goods = stack.copyWithCount(1);
                    if (!InventoryTransactions.add(storage, goods)) return Optional.empty();
                    stack.shrink(1);
                    remaining--;
                    value += Math.max(0, effort.applyAsLong(goods));
                } else if (requirement instanceof QuestRequirement.Tool tool
                        && QuestRequirement.usable(stack) >= tool.minimumDurability()) {
                    var goods = stack.copyWithCount(1);
                    if (!InventoryTransactions.add(storage, goods)) {
                        return Optional.empty();
                    }
                    stack.shrink(1);
                    remaining--;
                    value += Math.max(0, effort.applyAsLong(goods));
                } else if (requirement instanceof QuestRequirement.Durability
                        && QuestRequirement.usable(stack) > 0) {
                    var goods = stack.copyWithCount(1);
                    if (!InventoryTransactions.add(storage, goods)) {
                        return Optional.empty();
                    }
                    remaining = Math.max(0, remaining - QuestRequirement.usable(goods));
                    stack.shrink(1);
                    value += Math.max(0, effort.applyAsLong(goods));
                }
            }
            if (remaining > 0) {
                return Optional.empty();
            }
        }
        var transfer =
                new Transfer(
                        source, destination, before, oldDestination, inventory, storage, value);
        transfer.stillEligible = () -> QuestRequirement.complete(requirements, source, progress);
        return Optional.of(transfer);
    }

    private QuestHandIns() {}
}
