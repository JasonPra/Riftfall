package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.material.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Opportunistic, bounded source surveys; filling and delivery require an actual carried bucket. */
public final class FluidCollectionGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private StockChest stock;
    private BlockPos source, origin;
    private static final int RADIUS = 24, DIAMETER = 49, VOLUME = 49 * 49 * 17;
    private final Map<BlockPos, Long> failed = new LinkedHashMap<>();
    private boolean sourceTrip;
    private int cursor;
    private long check;

    public FluidCollectionGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean working(VillageResident npc) {
        return ACTIVE.contains(npc);
    }

    private Fluid fluid() {
        return MiningGoal.profession(npc) ? Fluids.LAVA : Fluids.WATER;
    }

    private Item filled() {
        return MiningGoal.profession(npc) ? Items.LAVA_BUCKET : Items.WATER_BUCKET;
    }

    private boolean eligible() {
        return MiningGoal.profession(npc)
                || npc.getVillagerData().getProfession() == VillagerProfession.FISHERMAN;
    }

    private StockChest workplace() {
        var level = (ServerLevel) npc.level();
        var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty() || job.get().dimension() != level.dimension()) return null;
        var station = job.get().pos();
        if (MiningGoal.profession(npc))
            return level.getBlockState(station).is(GatheringContent.MINER.get())
                    ? ProductionWorkplaces.stock(npc, station, "miners_lodge")
                    : null;
        return FishingWorkplace.bounds(npc) != null ? ResidentStock.get(npc) : null;
    }

    static int count(net.minecraft.world.Container c, Item item) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++)
            if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    @Override
    public boolean canUse() {
        var level = (ServerLevel) npc.level();
        if (level.getGameTime() < check) return false;
        check = level.getGameTime() + 20;
        if (!eligible()
                || npc.isBaby()
                || npc.hurtTime > 0
                || npc.getTarget() != null
                || npc.getTradingPlayer() != null
                || npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)) return false;
        stock = workplace();
        if (stock == null) return false;
        var cargo = new WorkerCargo(npc);
        if (count(cargo, filled()) > 0) return true;
        if (level.getDayTime() % 24000 >= 12000
                || count(stock, filled()) >= 4
                || count(cargo, Items.BUCKET) + count(stock, Items.BUCKET) == 0) return false;
        if (source != null && valid(level, source, fluid())) return true;
        if (origin == null || origin.distSqr(npc.blockPosition()) > 12 * 12 || cursor >= VOLUME) {
            origin = npc.blockPosition();
            cursor = 0;
        }
        for (int i = 0; i < 512 && cursor < VOLUME; i++, cursor++) {
            int x = cursor % DIAMETER - RADIUS,
                    z = cursor / DIAMETER % DIAMETER - RADIUS,
                    y = cursor / (DIAMETER * DIAMETER) - 8;
            var p = origin.offset(x, y, z);
            if (valid(level, p, fluid()) && failed.getOrDefault(p, 0L) <= level.getGameTime()) {
                source = p;
                return true;
            }
        }
        return false;
    }

    static boolean valid(ServerLevel level, BlockPos p, Fluid fluid) {
        return level.hasChunkAt(p)
                && level.getFluidState(p).isSourceOfType(fluid)
                && level.getBlockEntity(p) == null
                && !Worksites.protectedBlock(level, p)
                && level.getBlockState(p).getBlock() instanceof BucketPickup;
    }

    @Override
    public boolean canContinueToUse() {
        return eligible()
                && npc.isAlive()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && npc.getTradingPlayer() == null
                && !npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)
                && npc.level().getGameTime() >= npc.getPersistentData().getLong("GatherRetry")
                && (source != null || count(new WorkerCargo(npc), filled()) > 0)
                && stock != null
                && npc.level().getBlockEntity(stock.getBlockPos()) == stock;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        sourceTrip = false;
        failed.entrySet().removeIf(e -> e.getValue() <= npc.level().getGameTime());
        npc.getPersistentData().remove("GatherRetry");
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
    }

    @Override
    public void stop() {
        if (sourceTrip
                && source != null
                && count(new WorkerCargo(npc), filled()) == 0
                && npc.getPersistentData().getLong("GatherRetry") > npc.level().getGameTime()) {
            failed.put(source, npc.level().getGameTime() + 1200);
            source = null;
        }
        check = Math.max(check, npc.getPersistentData().getLong("GatherRetry"));
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
    }

    static boolean fill(VillageResident npc, WorkerCargo cargo, BlockPos source, Fluid fluid) {
        var level = (ServerLevel) npc.level();
        if (!valid(level, source, fluid)
                || npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(source)) > 16
                || !WorkerLogistics.visible(npc, source)) return false;
        var pack = InventoryTransactions.copy(cargo, 9);
        int bucket = -1;
        for (int i = 1; i < 9; i++)
            if (pack.get(i).is(Items.BUCKET)) {
                bucket = i;
                break;
            }
        if (bucket < 0) return false;
        pack.get(bucket).shrink(1);
        var expected = new ItemStack(fluid == Fluids.LAVA ? Items.LAVA_BUCKET : Items.WATER_BUCKET);
        if (!InventoryTransactions.add(pack, expected, 1)) return false;
        var state = level.getBlockState(source);
        var result = ((BucketPickup) state.getBlock()).pickupBlock(null, level, source, state);
        if (result.isEmpty()) return false;
        // Standard fluid sources return their corresponding bucket. Preserve modded components too.
        pack = InventoryTransactions.copy(cargo, 9);
        pack.get(bucket).shrink(1);
        if (!InventoryTransactions.add(pack, result, 1))
            throw new IllegalStateException("Bucket pickup changed its preflight capacity");
        InventoryTransactions.commit(cargo, pack);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        npc.getPersistentData()
                .putInt("FluidPickupWork", npc.getPersistentData().getInt("FluidPickupWork") + 1);
        NpcAccounts.worked(npc);
        return true;
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var level = (ServerLevel) npc.level();
        if (npc.tickCount % 100 == 0 && workplace() == null) {
            WorkerLogistics.pause(npc, "workplace");
            return;
        }
        var cargo = new WorkerCargo(npc);
        int carried = count(cargo, filled());
        if (carried > 0) {
            if (WorkerLogistics.unload(npc, cargo, stock, stock.getBlockPos())) {
                int delivered = Math.max(0, carried - count(cargo, filled()));
                int paid = Math.min(delivered, npc.getPersistentData().getInt("FluidPickupWork"));
                if (paid > 0) {
                    NpcAccounts.contribution(npc, paid);
                    npc.getPersistentData()
                            .putInt(
                                    "FluidPickupWork",
                                    npc.getPersistentData().getInt("FluidPickupWork") - paid);
                }
                int work = npc.getPersistentData().getInt("MinedDeliveryWork");
                if (work >= 16) {
                    NpcAccounts.contribution(npc, work / 16);
                    npc.getPersistentData().putInt("MinedDeliveryWork", work % 16);
                }
                source = null;
                check = level.getGameTime() + 100;
            }
            return;
        }
        if (source == null || !valid(level, source, fluid())) {
            source = null;
            check = level.getGameTime() + 100;
            return;
        }
        if (count(cargo, Items.BUCKET) == 0) {
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            var supplies = InventoryTransactions.copy(stock, stock.getContainerSize());
            var pack = InventoryTransactions.copy(cargo, 9);
            int slot = -1;
            for (int i = 0; i < supplies.size(); i++)
                if (supplies.get(i).is(Items.BUCKET)) {
                    slot = i;
                    break;
                }
            if (slot < 0 || !InventoryTransactions.add(pack, new ItemStack(Items.BUCKET), 1)) {
                WorkerLogistics.pause(npc, "buckets");
                return;
            }
            supplies.get(slot).shrink(1);
            InventoryTransactions.commit(stock, supplies);
            InventoryTransactions.commit(cargo, pack);
            return;
        }
        sourceTrip = true;
        if (WorkerLogistics.approach(npc, source, 3)) fill(npc, cargo, source, fluid());
    }
}
