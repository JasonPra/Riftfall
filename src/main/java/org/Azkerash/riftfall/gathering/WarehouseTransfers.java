package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Internal stock balancing uses the same claim/task/hand-in contracts as external requests. */
final class WarehouseTransfers implements QuestProviders.Provider {
    static final ResourceLocation ID = ResourceLocation.parse("riftfall:warehouse_transfer");

    private static CompoundTag jobs(CompoundTag root) {
        if (!root.contains("WarehouseTransfers")) root.put("WarehouseTransfers", new CompoundTag());
        return root.getCompound("WarehouseTransfers");
    }

    private static void post(
            CompoundTag root,
            String key,
            String kind,
            StockChest source,
            StockChest target,
            Item item,
            int count) {
        var all = jobs(root);
        var old = all.getCompound(key);
        if (!old.isEmpty()
                && !old.getBoolean("Done")
                && (old.hasUUID("Claimant")
                        || old.getInt("Count") == count
                                && old.getLong("Source") == source.getBlockPos().asLong()
                                && old.getLong("Destination") == target.getBlockPos().asLong()))
            return;
        var r = new CompoundTag();
        r.putString("Id", UUID.randomUUID().toString());
        r.putString("Kind", kind);
        r.putString(
                "Item",
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());
        r.putInt("Count", count);
        r.putLong("Source", source.getBlockPos().asLong());
        r.putLong("Destination", target.getBlockPos().asLong());
        r.putUUID("SourceOwner", source.owner());
        r.putUUID("DestinationOwner", target.owner());
        all.put(key, r);
    }

    private static boolean room(StockChest target, Item item, int count) {
        var pack = new SimpleContainer(9);
        pack.setItem(0, new ItemStack(item, count));
        return QuestHandIns.plan(
                        List.of(new QuestRequirement.ItemsOf(item, count)),
                        pack,
                        target,
                        new CompoundTag(),
                        s -> 0)
                .isPresent();
    }

    private static void refresh(VillageResident actor, WarehouseService.House h) {
        var level = (ServerLevel) actor.level();
        if (h.root().getLong("WarehouseScan") > level.getGameTime()) return;
        h.root().putLong("WarehouseScan", level.getGameTime() + 100);
        for (String key : jobs(h.root()).getAllKeys()) {
            var r = jobs(h.root()).getCompound(key);
            if (r.getBoolean("Done") || r.hasUUID("Claimant")) continue;
            var item =
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                            ResourceLocation.parse(r.getString("Item")));
            var source = level.getBlockEntity(BlockPos.of(r.getLong("Source")));
            var target = level.getBlockEntity(BlockPos.of(r.getLong("Destination")));
            if (!(source instanceof StockChest from)
                    || !(target instanceof StockChest to)
                    || r.getString("Kind").equals("SURPLUS")
                            && FluidCollectionGoal.count(from, item) <= 128
                    || FluidCollectionGoal.count(from, item) - WarehouseService.keep(from, item)
                            < r.getInt("Count")) r.putBoolean("Done", true);
        }
        for (var store : WarehouseService.producerStores(level, h.village())) {
            var counts = new LinkedHashMap<Item, Integer>();
            for (int i = 0; i < store.getContainerSize(); i++) {
                var s = store.getItem(i);
                if (!s.isEmpty()) counts.merge(s.getItem(), s.getCount(), Integer::sum);
            }
            for (var entry : counts.entrySet())
                if (entry.getValue() - WarehouseService.keep(store, entry.getKey()) > 128) {
                    int amount =
                            Math.min(
                                    64,
                                    entry.getValue()
                                            - WarehouseService.keep(store, entry.getKey())
                                            - 64);
                    for (var bin : h.bins())
                        if (room(bin, entry.getKey(), amount)) {
                            post(
                                    h.root(),
                                    "surplus:"
                                            + store.owner()
                                            + ":"
                                            + net.minecraft.core.registries.BuiltInRegistries.ITEM
                                                    .getKey(entry.getKey()),
                                    "SURPLUS",
                                    store,
                                    bin,
                                    entry.getKey(),
                                    amount);
                            break;
                        }
                }
            var owner = level.getEntity(store.owner());
            var targets = new LinkedHashMap<Item, Integer>();
            if (owner instanceof VillageResident n && MasonryGoal.profession(n)) {
                if (FluidCollectionGoal.count(store, Items.COAL) < 4) targets.put(Items.COAL, 8);
                if (FluidCollectionGoal.count(store, Items.COBBLESTONE) < 16)
                    targets.put(Items.COBBLESTONE, 64);
                if (FluidCollectionGoal.count(store, Items.SAND) < 8) targets.put(Items.SAND, 32);
            }
            if (owner instanceof VillageResident n
                    && MiningGoal.profession(n)
                    && FluidCollectionGoal.count(store, Items.BUCKET) == 0)
                targets.put(Items.BUCKET, 1);
            for (var entry : targets.entrySet())
                for (var bin : h.bins()) {
                    int amount =
                            Math.min(
                                    64,
                                    Math.min(
                                            entry.getValue()
                                                    - FluidCollectionGoal.count(
                                                            store, entry.getKey()),
                                            FluidCollectionGoal.count(bin, entry.getKey())));
                    if (amount > 0 && room(store, entry.getKey(), amount)) {
                        post(
                                h.root(),
                                "restock:"
                                        + store.owner()
                                        + ":"
                                        + net.minecraft.core.registries.BuiltInRegistries.ITEM
                                                .getKey(entry.getKey()),
                                "RESTOCK",
                                bin,
                                store,
                                entry.getKey(),
                                amount);
                        break;
                    }
                }
        }
        VillageConstructionData.get(level).setDirty();
    }

    private static List<QuestRequirement> requirements(CompoundTag r) {
        var item =
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                        ResourceLocation.parse(r.getString("Item")));
        return List.of(new QuestRequirement.ItemsOf(item, r.getInt("Count")));
    }

    @Override
    public List<QuestProviders.SupplyOffer> supplies(QuestActor actor, long village) {
        if (!(actor.entity() instanceof VillageResident n)
                || !(n.level() instanceof ServerLevel level)) return List.of();
        var h = WarehouseService.house(level, village);
        if (h == null) return List.of();
        refresh(n, h);
        var out = new ArrayList<QuestProviders.SupplyOffer>();
        for (String key : jobs(h.root()).getAllKeys()) {
            var r = jobs(h.root()).getCompound(key);
            if (r.getBoolean("Done") || r.hasUUID("Claimant")) continue;
            var target = BlockPos.of(r.getLong("Destination"));
            var source = BlockPos.of(r.getLong("Source"));
            if (!level.hasChunkAt(source)
                    || !level.hasChunkAt(target)
                    || !(level.getBlockEntity(source) instanceof StockChest from)
                    || !(level.getBlockEntity(target) instanceof StockChest to)
                    || !r.getUUID("SourceOwner").equals(from.owner())
                    || !r.getUUID("DestinationOwner").equals(to.owner())) {
                r.putBoolean("Done", true);
                VillageConstructionData.get(level).setDirty();
                continue;
            }
            var loc = new CompoundTag();
            loc.putString("Provider", ID.toString());
            loc.putString("Owner", actor.id().toString());
            loc.putLong("Village", village);
            loc.putString("Order", r.getString("Id"));
            loc.putString("Dimension", level.dimension().location().toString());
            loc.putLong("Source", source.asLong());
            loc.putString("TransferKind", r.getString("Kind"));
            out.add(
                    new QuestProviders.SupplyOffer(
                            loc,
                            target,
                            requirements(r),
                            () -> {
                                boolean claimed =
                                        QuestClaims.claim(r, actor.id(), QuestClaims.Kind.NPC);
                                if (claimed) VillageConstructionData.get(level).setDirty();
                                return claimed;
                            }));
        }
        return out;
    }

    @Override
    public QuestProviders.Task resolve(QuestActor actor, CompoundTag loc) {
        if (!(actor.entity().level() instanceof ServerLevel level)
                || !loc.getString("Dimension").equals(level.dimension().location().toString()))
            return null;
        var root = VillageConstructionData.get(level).village(loc.getLong("Village"));
        for (String key : jobs(root).getAllKeys()) {
            var r = jobs(root).getCompound(key);
            if (!r.getString("Id").equals(loc.getString("Order"))
                    || r.getBoolean("Done")
                    || !QuestClaims.owns(r, actor.id(), actor.kind())) continue;
            return new QuestProviders.Task() {
                public BlockPos destination() {
                    return BlockPos.of(r.getLong("Destination"));
                }

                public List<QuestRequirement> requirements() {
                    return WarehouseTransfers.requirements(r);
                }

                public boolean canSubmit(QuestActor a) {
                    var p = destination();
                    if (r.getBoolean("Done")
                            || !QuestClaims.owns(r, a.id(), a.kind())
                            || a.entity().level() != level
                            || !(level.getBlockEntity(p) instanceof StockChest target)
                            || !r.getUUID("DestinationOwner").equals(target.owner())
                            || a.entity().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(p))
                                    > 12.25) return false;
                    var hit =
                            level.clip(
                                    new net.minecraft.world.level.ClipContext(
                                            a.entity().getEyePosition(),
                                            net.minecraft.world.phys.Vec3.atCenterOf(p),
                                            net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                            net.minecraft.world.level.ClipContext.Fluid.NONE,
                                            a.entity()));
                    return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                            || hit.getBlockPos().equals(p);
                }

                public boolean submit(QuestActor a) {
                    if (!canSubmit(a)) return false;
                    var target = (StockChest) level.getBlockEntity(destination());
                    var plan =
                            QuestHandIns.plan(
                                    requirements(),
                                    a.inventory(),
                                    target,
                                    new CompoundTag(),
                                    s -> (long) ConstructionMaterials.value(s) * s.getCount());
                    if (plan.isEmpty() || !plan.get().commit()) return false;
                    r.putBoolean("Done", true);
                    // Association acquires the surplus once. Later use of communal reserves carries
                    // no second material reward.
                    if (r.getString("Kind").equals("SURPLUS") && a.creditMaterials())
                        NpcAccounts.credit(
                                level,
                                loc.getLong("Village"),
                                a.materialContributor(),
                                ContributionPayments.employeeTotal(plan.get().effort()));
                    VillageConstructionData.get(level).setDirty();
                    return true;
                }

                public boolean release(QuestActor a) {
                    boolean released = QuestClaims.release(r, a.id(), a.kind());
                    if (released) VillageConstructionData.get(level).setDirty();
                    return released;
                }
            };
        }
        return null;
    }
}
