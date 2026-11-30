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
        return MiningGoal.profession(n)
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
            if (stock != null) return stock;
            var p = BlockPos.of(d.getLong("DeliveryStock"));
            return level.hasChunkAt(p)
                            && level.getBlockEntity(p) instanceof StockChest c
                            && npc.getUUID().equals(c.owner())
                    ? c
                    : null;
        }
        if (!producer(npc)) return null;
        var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty() || job.get().dimension() != level.dimension()) return null;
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
        if (!safe() || npc.level().getGameTime() < next) return false;
        if (npc.getPersistentData().contains("DeliveryOrder") || carrying(new DeliveryCargo(npc)))
            return true;
        next = npc.level().getGameTime() + 100;
        if (npc.level().getDayTime() % 24000 >= 12000) return false;
        var stock = source();
        if (stock == null) return false;
        var actor = actor();
        var offers =
                QuestProviders.supplies(actor, npc.getPersistentData().getLong("WorkerVillage"));
        offers.sort(
                Comparator.comparingDouble(
                        o ->
                                npc.distanceToSqr(
                                        net.minecraft.world.phys.Vec3.atCenterOf(
                                                o.destination()))));
        for (var offer : offers) {
            if (offer.destination().equals(stock.getBlockPos())
                    || npc.distanceToSqr(
                                    net.minecraft.world.phys.Vec3.atCenterOf(offer.destination()))
                            > 128 * 128
                    || !DeliveryRouting.fallbackAllowed(npc, offer)) continue;
            // Only fully stocked, whole material orders fitting the real pack can be reserved.
            if (offer.requirements().isEmpty()
                    || offer.requirements().stream()
                            .anyMatch(r -> !(r instanceof QuestRequirement.ItemsOf))) continue;
            if (QuestHandIns.plan(
                            offer.requirements(),
                            stock,
                            actor.inventory(),
                            new net.minecraft.nbt.CompoundTag(),
                            s -> 0)
                    .isEmpty()) continue;
            if (!offer.reserve().getAsBoolean()) continue;
            var data = npc.getPersistentData();
            data.put("DeliveryOrder", offer.locator().copy());
            data.putLong("DeliveryStock", stock.getBlockPos().asLong());
            data.putString("DeliveryDimension", npc.level().dimension().location().toString());
            data.putLong("DeliverySince", npc.level().getGameTime());
            data.putBoolean("DeliveryPicked", false);
            return true;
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
    }

    private void finish() {
        var d = npc.getPersistentData();
        for (String k :
                List.of(
                        "DeliveryOrder",
                        "DeliveryPicked",
                        "DeliveryReturning",
                        "DeliverySince",
                        "DeliveryStock",
                        "DeliveryDimension")) d.remove(k);
        next = npc.level().getGameTime() + 100;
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
            var transfer =
                    QuestHandIns.plan(task.requirements(), stock, cargo, task.progress(), s -> 0);
            if (transfer.isEmpty() || !transfer.get().commit()) {
                release(npc);
                finish();
                return;
            }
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
            finish();
            return;
        }
        d.putString("GatherStatus", "delivery_wait");
    }
}
