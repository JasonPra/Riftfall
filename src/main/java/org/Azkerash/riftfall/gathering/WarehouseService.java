package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.Warehouse;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

public final class WarehouseService {
    public record House(
            long village,
            CompoundTag root,
            CompoundTag building,
            UUID owner,
            List<StockChest> bins) {}

    public static boolean courier(VillageResident n) {
        return Smithing.profession(n)
                || n.getVillagerData().getProfession() == GatheringContent.COURIER_JOB.get();
    }

    public static House house(ServerLevel level, long village) {
        var data = VillageConstructionData.get(level);
        var root = data.village(village);
        var b = root.getCompound("Buildings").getCompound("warehouse");
        if (b.isEmpty() || !ProductionWorkplaces.intact(level, b)) return null;
        if (!root.hasUUID("WarehouseOwner")) {
            root.putUUID("WarehouseOwner", UUID.randomUUID());
            data.setDirty();
        }
        var owner = root.getUUID("WarehouseOwner");
        var bins = new ArrayList<StockChest>();
        for (var local : Warehouse.BINS) {
            var pos = ArchitectProjects.worldPosition(b, local);
            if (!(level.getBlockEntity(pos) instanceof StockChest stock)
                    || stock.owner() != null && !stock.owner().equals(owner)) return null;
            bins.add(stock);
        }
        for (var stock : bins) if (stock.owner() == null) stock.claim(owner);
        return new House(village, root, b, owner, List.copyOf(bins));
    }

    public static House workplace(VillageResident npc) {
        if (!courier(npc) || !(npc.level() instanceof ServerLevel level)) return null;
        var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty()
                || job.get().dimension() != level.dimension()
                || !level.getBlockState(job.get().pos()).is(GatheringContent.COURIER.get()))
            return null;
        var data = VillageConstructionData.get(level);
        for (var entry : data.records().entrySet()) {
            var b = entry.getValue().getCompound("Buildings").getCompound("warehouse");
            var a = b.getIntArray("Bounds");
            if (a.length == 6
                    && new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5])
                            .isInside(job.get().pos())) {
                npc.getPersistentData().putLong("WorkerVillage", entry.getKey());
                return house(level, entry.getKey());
            }
        }
        var start = ArchitectProjects.start(level, job.get().pos());
        if (start.isValid()) {
            var root = data.village(start.getChunkPos().toLong());
            var requests = root.getCompound("WorkplaceRequests");
            requests.putBoolean("warehouse", true);
            root.put("WorkplaceRequests", requests);
            data.setDirty();
        }
        return null;
    }

    static boolean producer(VillageResident n) {
        return n.getVillagerData().getProfession()
                        == net.minecraft.world.entity.npc.VillagerProfession.FISHERMAN
                || MiningGoal.profession(n)
                || MasonryGoal.profession(n)
                || n.getVillagerData().getProfession() == GatheringContent.FORESTER_JOB.get();
    }

    static List<StockChest> producerStores(ServerLevel level, long village) {
        var out = new ArrayList<StockChest>();
        for (var e : level.getAllEntities())
            if (e instanceof VillageResident n
                    && n.isAlive()
                    && producer(n)
                    && n.getPersistentData().contains("WorkerVillage")
                    && n.getPersistentData().getLong("WorkerVillage") == village) {
                if (Smithing.profession(n)) {
                    var h = Smithing.workplace(n);
                    if (h != null) {
                        if (!out.contains(h.sales())) out.add(h.sales());
                        for (var bin : h.room().bins()) if (!out.contains(bin)) out.add(bin);
                    }
                    continue;
                }
                var stock = ResidentStock.get(n);
                var job = n.getBrain().getMemory(MemoryModuleType.JOB_SITE);
                if (stock == null || job.isEmpty()) continue;
                if (n.getVillagerData().getProfession()
                        == net.minecraft.world.entity.npc.VillagerProfession.FISHERMAN) {
                    if (FishingWorkplace.bounds(n) != null) out.add(stock);
                    continue;
                }
                var kind =
                        MiningGoal.profession(n)
                                ? "miners_lodge"
                                : MasonryGoal.profession(n) ? "masons_quarry" : "foresters_hut";
                var b =
                        VillageConstructionData.get(level)
                                .village(village)
                                .getCompound("Buildings")
                                .getCompound(kind);
                if (ProductionWorkplaces.intact(level, b)) out.add(stock);
            }
        return out;
    }

    static int keep(StockChest stock, Item item) {
        if (item == Items.IRON_INGOT) {
            int protectedIron = Smithing.reservedIron(stock);
            if (protectedIron >= 0) return protectedIron;
        }
        if (!(stock.getLevel() instanceof ServerLevel level)
                || stock.owner() == null
                || !(level.getEntity(stock.owner()) instanceof VillageResident n)
                || !producer(n)) return 0;
        if (Smithing.profession(n)) return 0;
        if (MiningGoal.profession(n) && (item == Items.COAL || item == Items.CHARCOAL)) return 0;
        if (item instanceof DiggerItem || item == Items.BUCKET) return 1;
        if (item == Items.COAL || item == Items.CHARCOAL) return 8;
        if (item == Items.SAND || item == Items.COBBLESTONE || item == Items.GRAVEL) return 32;
        if (new ItemStack(item).is(net.minecraft.tags.ItemTags.LOGS)
                || new ItemStack(item).is(net.minecraft.tags.ItemTags.SAPLINGS)) return 32;
        return 0;
    }

    static List<StockChest> sources(VillageResident npc, QuestProviders.SupplyOffer offer) {
        var house = workplace(npc);
        if (house == null) return List.of();
        var all = new ArrayList<StockChest>(house.bins());
        all.addAll(producerStores((ServerLevel) npc.level(), house.village()));
        all.removeIf(
                s ->
                        s.getBlockPos().equals(offer.destination())
                                || offer.locator().contains("Source")
                                        && offer.locator().getLong("Source")
                                                != s.getBlockPos().asLong());
        all.sort(
                Comparator.comparingDouble(
                        s ->
                                npc.distanceToSqr(
                                        net.minecraft.world.phys.Vec3.atCenterOf(
                                                s.getBlockPos()))));
        return all;
    }

    static boolean covered(VillageResident worker, QuestProviders.SupplyOffer offer) {
        if (!(worker.level() instanceof ServerLevel level)) return false;
        long village = worker.getPersistentData().getLong("WorkerVillage");
        for (var e : level.getAllEntities())
            if (e instanceof VillageResident n
                    && courier(n)
                    && n.isAlive()
                    && !n.isNoAi()
                    && !n.isBaby()
                    && n.hurtTime == 0
                    && n.getTarget() == null
                    && n.getTradingPlayer() == null
                    && !n.getPersistentData().contains("DeliveryOrder")
                    && new DeliveryCargo(n).isEmpty()
                    && !n.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)) {
                var h = workplace(n);
                if (h == null || h.village() != village) continue;
                WorkerLogistics.shift(n, true);
                boolean reachable = WorkerLogistics.reachable(n, offer.destination());
                if (reachable)
                    for (var s : sources(n, offer))
                        if (HaulReservations.canReserve(n, s, offer.requirements())
                                && WorkerLogistics.reachable(n, s.getBlockPos())) {
                            WorkerLogistics.shift(n, false);
                            return true;
                        }
                WorkerLogistics.shift(n, false);
            }
        return false;
    }

    public static void register() {
        DeliveryRouting.registerPreferred(WarehouseService::covered);
        QuestProviders.register(WarehouseTransfers.ID, new WarehouseTransfers());
    }

    private WarehouseService() {}
}
