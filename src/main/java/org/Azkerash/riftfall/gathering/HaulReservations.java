package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.VillageConstructionData;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.inventory.InventoryTransactions;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Saved quantity reservations are promises against real bins, never a second inventory. */
final class HaulReservations {
    static CompoundTag board(VillageResident npc) {
        var root =
                VillageConstructionData.get((ServerLevel) npc.level())
                        .village(npc.getPersistentData().getLong("WorkerVillage"));
        if (!root.contains("HaulReservations")) root.put("HaulReservations", new CompoundTag());
        return root.getCompound("HaulReservations");
    }

    private static List<ItemStack> stacks(VillageResident npc, CompoundTag r) {
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(r.getCompound("Items"), items, npc.registryAccess());
        return items;
    }

    private static boolean take(List<ItemStack> from, ItemStack goods) {
        int count = goods.getCount();
        for (var s : from)
            if (ItemStack.isSameItemSameComponents(s, goods)) {
                int used = Math.min(count, s.getCount());
                s.shrink(used);
                count -= used;
                if (count == 0) return true;
            }
        return count == 0;
    }

    private static List<ItemStack> exportable(
            VillageResident npc, StockChest stock, boolean production) {
        var items = InventoryTransactions.copy(stock, stock.getContainerSize());
        var kept = new HashSet<Item>();
        for (var s : items)
            if (!s.isEmpty() && kept.add(s.getItem())) {
                var item = s.getItem();
                int keep =
                        npc.getUUID().equals(stock.owner())
                                        || production
                                                && item == Items.IRON_INGOT
                                                && Smithing.usesSharedStore(npc, stock)
                                ? 0
                                : WarehouseService.keep(stock, item);
                for (var q : items)
                    if (q.is(item)) {
                        int n = Math.min(keep, q.getCount());
                        q.shrink(n);
                        keep -= n;
                        if (keep == 0) break;
                    }
            }
        return items;
    }

    static SimpleContainer productionAvailable(VillageResident npc, StockChest stock) {
        return available(npc, stock, true);
    }

    static SimpleContainer available(VillageResident npc, StockChest stock) {
        return available(npc, stock, false);
    }

    private static SimpleContainer available(
            VillageResident npc, StockChest stock, boolean production) {
        var items = exportable(npc, stock, production);
        var all = board(npc);
        boolean changed = false;
        for (String k : new ArrayList<>(all.getAllKeys())) {
            var r = all.getCompound(k);
            if (r.getLong("Until") < npc.level().getGameTime()) {
                all.remove(k);
                changed = true;
                continue;
            }
            if (r.getLong("Source") == stock.getBlockPos().asLong())
                for (var s : stacks(npc, r)) if (!s.isEmpty()) take(items, s);
        }
        if (changed) VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
        var virtual = new SimpleContainer(stock.getContainerSize());
        InventoryTransactions.commit(virtual, items);
        return virtual;
    }

    static boolean canReserve(
            VillageResident npc, StockChest stock, List<QuestRequirement> requirements) {
        return QuestHandIns.plan(
                        requirements,
                        available(npc, stock),
                        new SimpleContainer(9),
                        new CompoundTag(),
                        s -> 0)
                .isPresent();
    }

    static boolean reserve(
            VillageResident npc, StockChest stock, List<QuestRequirement> requirements) {
        var pack = new SimpleContainer(9);
        var plan =
                QuestHandIns.plan(
                        requirements, available(npc, stock), pack, new CompoundTag(), s -> 0);
        if (plan.isEmpty() || !plan.get().commit()) return false;
        var r = new CompoundTag();
        r.putLong("Source", stock.getBlockPos().asLong());
        r.putLong("Until", npc.level().getGameTime() + 2400);
        if (stock.owner() != null) r.putUUID("Owner", stock.owner());
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) items.set(i, pack.getItem(i).copy());
        var tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, npc.registryAccess());
        r.put("Items", tag);
        board(npc).put(npc.getStringUUID(), r);
        VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
        return true;
    }

    static boolean pickup(VillageResident npc, StockChest stock, DeliveryCargo cargo) {
        var r = board(npc).getCompound(npc.getStringUUID());
        if (r.isEmpty()
                || r.getLong("Until") < npc.level().getGameTime()
                || r.getLong("Source") != stock.getBlockPos().asLong()
                || !r.hasUUID("Owner")
                || !r.getUUID("Owner").equals(stock.owner())) return false;
        // A reserved load can become unavailable while the courier is walking, e.g. a smith
        // has used some of the room's protected iron. Never dip into the live reserve at pickup.
        var free = exportable(npc, stock, false);
        for (var s : stacks(npc, r)) if (!s.isEmpty() && !take(free, s)) return false;
        var contents = InventoryTransactions.copy(stock, stock.getContainerSize());
        var pack = InventoryTransactions.copy(cargo, 9);
        for (var s : stacks(npc, r))
            if (!s.isEmpty() && (!take(contents, s) || !InventoryTransactions.add(pack, s)))
                return false;
        InventoryTransactions.commit(stock, contents);
        InventoryTransactions.commit(cargo, pack);
        release(npc);
        return true;
    }

    static void release(VillageResident npc) {
        board(npc).remove(npc.getStringUUID());
        VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
    }

    private HaulReservations() {}
}
