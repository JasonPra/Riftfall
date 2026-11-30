package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.inventory.InventoryTransactions;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/**
 * Whole-order, exclusively claimed delivery trips. Production and delivery inventories stay
 * separate.
 */
public final class DeliveryGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private long next;

    public DeliveryGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean working(VillageResident n) {
        return ACTIVE.contains(n);
    }

    private static boolean carrying(DeliveryCargo c) {
        for (int i = 0; i < 9; i++) if (!c.getItem(i).isEmpty()) return true;
        return false;
    }

    private QuestActor actor() {
        return QuestActor.npc(npc, new DeliveryCargo(npc));
    }

    private static boolean producer(VillageResident n) {
        return Smithing.profession(n)
                || n.getVillagerData().getProfession()
                        == net.minecraft.world.entity.npc.VillagerProfession.FISHERMAN
                || MiningGoal.profession(n)
                || MasonryGoal.profession(n)
                || n.getVillagerData().getProfession() == GatheringContent.FORESTER_JOB.get();
    }

    private StockChest source() {
        var d = npc.getPersistentData();
        var level = (ServerLevel) npc.level();
        var stock = ResidentStock.get(npc);
        if (d.contains("DeliveryOrder")) {
            if (!d.getString("DeliveryDimension").equals(level.dimension().location().toString()))
                return null;
            if (d.hasUUID("DeliveryStockOwner")) {
                var pos = BlockPos.of(d.getLong("DeliveryStock"));
                return level.hasChunkAt(pos)
                                && level.getBlockEntity(pos) instanceof StockChest chest
                                && d.getUUID("DeliveryStockOwner").equals(chest.owner())
                        ? chest
                        : null;
            }
            if (stock != null) return stock;
            var pos = BlockPos.of(d.getLong("DeliveryStock"));
            return level.hasChunkAt(pos)
                            && level.getBlockEntity(pos) instanceof StockChest chest
                            && npc.getUUID().equals(chest.owner())
                    ? chest
                    : null;
        }
        if (!producer(npc)) return null;
        if (Smithing.profession(npc)) {
            var h = Smithing.workplace(npc);
            return h == null ? null : h.sales();
        }
        var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty() || job.get().dimension() != level.dimension()) return null;
        if (npc.getVillagerData().getProfession()
                == net.minecraft.world.entity.npc.VillagerProfession.FISHERMAN)
            return FishingWorkplace.bounds(npc) == null ? null : stock;
        return ProductionWorkplaces.stock(
                npc,
                job.get().pos(),
                MiningGoal.profession(npc)
                        ? "miners_lodge"
                        : MasonryGoal.profession(npc) ? "masons_quarry" : "foresters_hut");
    }

    private boolean safe() {
        return npc.isAlive()
                && !npc.isBaby()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && npc.getTradingPlayer() == null
                && !npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY);
    }

    @Override
    public boolean canUse() {
        if (!safe()
                || npc.level().getGameTime() < next
                || Smithing.profession(npc) && SmithingGoal.busy(npc)) return false;
        if (npc.getPersistentData().contains("DeliveryOrder") || carrying(new DeliveryCargo(npc)))
            return true;
        next = npc.level().getGameTime() + 100;
        if (npc.level().getDayTime() % 24000 >= 12000) {
            if (WarehouseService.courier(npc))
                npc.getPersistentData().putString("GatherStatus", "off_shift");
            return false;
        }
        boolean courier = WarehouseService.courier(npc);
        var stock = courier ? null : source();
        if (courier ? WarehouseService.workplace(npc) == null : stock == null) {
            if (courier) npc.getPersistentData().putString("GatherStatus", "workplace");
            return false;
        }
        if (courier) npc.getPersistentData().putString("GatherStatus", "dispatch_wait");
        var actor = actor();
        long village = npc.getPersistentData().getLong("WorkerVillage");
        var offers = QuestProviders.supplies(actor, village);
        offers.sort(
                Comparator.<QuestProviders.SupplyOffer>comparingInt(
                                o ->
                                        o.locator()
                                                        .getString("Provider")
                                                        .equals(WarehouseTransfers.ID.toString())
                                                ? (o.locator()
                                                                .getString("TransferKind")
                                                                .equals("RESTOCK")
                                                        ? 3
                                                        : 4)
                                                : o.requirements().stream()
                                                                .anyMatch(
                                                                        r ->
                                                                                r
                                                                                                instanceof
                                                                                                QuestRequirement
                                                                                                        .Equipment
                                                                                        || r
                                                                                                instanceof
                                                                                                QuestRequirement
                                                                                                        .Tool)
                                                        ? 0
                                                        : o.locator()
                                                                        .getString("Provider")
                                                                        .equals(
                                                                                WorkerRequests.ID
                                                                                        .toString())
                                                                ? 1
                                                                : 2)
                        .thenComparingDouble(
                                o ->
                                        npc.distanceToSqr(
                                                net.minecraft.world.phys.Vec3.atCenterOf(
                                                        o.destination()))));
        boolean wasWorking = GatheringGoal.working(npc);
        WorkerLogistics.shift(npc, true);
        try {
            for (var offer : offers) {
                if (npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(offer.destination()))
                                > 128 * 128
                        || !courier && !DeliveryRouting.fallbackAllowed(npc, offer)) continue;
                if (offer.requirements().isEmpty()
                        || offer.requirements().stream()
                                .anyMatch(
                                        r ->
                                                r instanceof QuestRequirement.Counter
                                                        || r instanceof QuestRequirement.Durability
                                                        || !courier
                                                                && !(r
                                                                        instanceof
                                                                        QuestRequirement.ItemsOf)
                                                                && !(r
                                                                        instanceof
                                                                        QuestRequirement.Equipment)
                                                                && !(r
                                                                        instanceof
                                                                        QuestRequirement.Tool)))
                    continue;
                var choices = new ArrayList<StockChest>();
                if (courier) choices.addAll(WarehouseService.sources(npc, offer));
                else {
                    choices.add(stock);
                    if (Smithing.profession(npc)) {
                        var forge = Smithing.workplace(npc);
                        if (forge != null) choices.addAll(forge.room().bins());
                    }
                    var h = WarehouseService.house((ServerLevel) npc.level(), village);
                    if (h != null) choices.addAll(h.bins());
                }
                if (!WorkerLogistics.reachable(npc, offer.destination())) continue;
                for (var from : choices) {
                    if (from.owner() == null
                            || from.getBlockPos().equals(offer.destination())
                            || offer.locator().contains("Source")
                                    && offer.locator().getLong("Source")
                                            != from.getBlockPos().asLong()
                            || !HaulReservations.canReserve(npc, from, offer.requirements())
                            || !WorkerLogistics.reachable(npc, from.getBlockPos())) continue;
                    if (!offer.reserve().getAsBoolean()) break;
                    if (!HaulReservations.reserve(npc, from, offer.requirements())) {
                        var task = QuestProviders.resolve(actor, offer.locator());
                        if (task != null) task.release(actor);
                        continue;
                    }
                    var d = npc.getPersistentData();
                    d.put("DeliveryOrder", offer.locator().copy());
                    d.putLong("DeliveryStock", from.getBlockPos().asLong());
                    d.putUUID("DeliveryStockOwner", from.owner());
                    d.putString("DeliveryDimension", npc.level().dimension().location().toString());
                    d.putLong("DeliverySince", npc.level().getGameTime());
                    d.putBoolean("DeliveryPicked", false);
                    d.putBoolean("DeliveryReserved", true);
                    return true;
                }
            }
        } finally {
            if (!wasWorking) WorkerLogistics.shift(npc, false);
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return safe()
                && (npc.getPersistentData().contains("DeliveryOrder")
                        || carrying(new DeliveryCargo(npc)));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
    }

    @Override
    public void stop() {
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
    }

    static void release(VillageResident npc) {
        var actor = QuestActor.npc(npc, new DeliveryCargo(npc));
        var task =
                QuestProviders.resolve(actor, npc.getPersistentData().getCompound("DeliveryOrder"));
        if (task != null) task.release(actor);
        HaulReservations.release(npc);
    }

    private void finish() {
        HaulReservations.release(npc);
        var d = npc.getPersistentData();
        for (String k :
                List.of(
                        "DeliveryOrder",
                        "DeliveryPicked",
                        "DeliveryReturning",
                        "DeliverySince",
                        "DeliveryStock",
                        "DeliveryDimension",
                        "DeliveryStockOwner",
                        "DeliveryReserved",
                        "QuestStockTransfer",
                        "QuestMaterialOwner")) d.remove(k);
        next = npc.level().getGameTime() + 100;
        if (WarehouseService.courier(npc)) d.putString("GatherStatus", "dispatch_wait");
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var d = npc.getPersistentData();
        var cargo = new DeliveryCargo(npc);
        var actor = QuestActor.npc(npc, cargo);
        var task = QuestProviders.resolve(actor, d.getCompound("DeliveryOrder"));
        var stock = source();
        if (task == null || npc.level().getGameTime() - d.getLong("DeliverySince") > 2400) {
            release(npc);
            d.putBoolean("DeliveryReturning", true);
        }
        if (d.getBoolean("DeliveryReturning")) {
            if (!carrying(cargo)) {
                finish();
                return;
            }
            if (stock == null) {
                d.putString("GatherStatus", "delivery_return_storage");
                return;
            }
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            var contents = InventoryTransactions.copy(stock, stock.getContainerSize());
            for (int i = 0; i < 9; i++)
                if (!cargo.getItem(i).isEmpty()
                        && !InventoryTransactions.add(contents, cargo.getItem(i))) {
                    d.putString("GatherStatus", "stockroom_full");
                    return;
                }
            InventoryTransactions.commit(stock, contents);
            for (int i = 0; i < 9; i++) cargo.setItem(i, ItemStack.EMPTY);
            cargo.setChanged();
            finish();
            return;
        }
        if (!d.getBoolean("DeliveryPicked")) {
            if (stock == null) {
                release(npc);
                finish();
                return;
            }
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            boolean taken;
            if (d.getBoolean("DeliveryReserved"))
                taken = HaulReservations.pickup(npc, stock, cargo);
            else {
                var transfer =
                        QuestHandIns.plan(
                                task.requirements(), stock, cargo, task.progress(), v -> 0);
                taken =
                        HaulReservations.canReserve(npc, stock, task.requirements())
                                && transfer.isPresent()
                                && transfer.get().commit();
            }
            if (!taken) {
                release(npc);
                finish();
                return;
            }
            boolean carriedForAnother =
                    WarehouseService.courier(npc) || !npc.getUUID().equals(stock.owner());
            d.putBoolean("QuestStockTransfer", carriedForAnother);
            var root =
                    VillageConstructionData.get((ServerLevel) npc.level())
                            .village(d.getLong("WorkerVillage"));
            if (carriedForAnother
                    && stock.owner() != null
                    && (!root.hasUUID("WarehouseOwner")
                            || !root.getUUID("WarehouseOwner").equals(stock.owner())))
                d.putUUID("QuestMaterialOwner", stock.owner());
            d.putBoolean("DeliveryPicked", true);
        }
        var target = task.destination();
        if (target == null) {
            release(npc);
            d.putBoolean("DeliveryReturning", true);
            return;
        }
        d.putString("GatherStatus", "delivering");
        if (!WorkerLogistics.approach(npc, target, 3)) return;
        if (task.canSubmit(actor) && task.submit(actor)) {
            if (WarehouseService.courier(npc)) {
                NpcAccounts.contribution(npc, 1);
                npc.setVillagerXp(Math.max(1, npc.getVillagerXp()));
            }
            finish();
            return;
        }
        d.putString("GatherStatus", "delivery_wait");
    }
}
