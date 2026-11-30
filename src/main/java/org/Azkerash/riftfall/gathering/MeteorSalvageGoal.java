package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.StockChest;

import java.util.*;

/** A designated miner salvages only the exact deposits created by tracked village impacts. */
public final class MeteorSalvageGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private StockChest stock;
    private long check;
    private BlockPos face;
    private int hits;

    public MeteorSalvageGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean working(VillageResident npc) {
        return ACTIVE.contains(npc);
    }

    private boolean safe() {
        return MiningGoal.profession(npc)
                && npc.isAlive()
                && !npc.isBaby()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && npc.getTradingPlayer() == null
                && !npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY);
    }

    private long village() {
        return npc.getPersistentData().getLong("WorkerVillage");
    }

    private Collection<CompoundTag> pending() {
        return MeteorRecovery.pending((ServerLevel) npc.level(), village());
    }

    @Override
    public boolean canUse() {
        if (!safe() || npc.level().getGameTime() < check) return false;
        check = npc.level().getGameTime() + 100;
        var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty() || job.get().dimension() != npc.level().dimension()) return false;
        stock = ProductionWorkplaces.stock(npc, job.get().pos(), "miners_lodge");
        return stock != null
                && (npc.getPersistentData().getBoolean("MeteorCarry")
                        || npc.level().getDayTime() % 24000 < 12000 && !pending().isEmpty());
    }

    @Override
    public boolean canContinueToUse() {
        return safe()
                && stock != null
                && npc.level().getBlockEntity(stock.getBlockPos()) == stock
                && (npc.getPersistentData().getBoolean("MeteorCarry") || !pending().isEmpty());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
        face = null;
        hits = 0;
    }

    @Override
    public void stop() {
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
    }

    private CompoundTag claim() {
        var level = (ServerLevel) npc.level();
        for (var r : pending()) {
            if (npc.distanceToSqr(
                            net.minecraft.world.phys.Vec3.atCenterOf(
                                    BlockPos.of(r.getLong("Ground"))))
                    > 128 * 128) continue;
            if (r.hasUUID("Miner")
                    && !r.getUUID("Miner").equals(npc.getUUID())
                    && r.getLong("Until") > level.getGameTime()) continue;
            r.putUUID("Miner", npc.getUUID());
            r.putLong("Until", level.getGameTime() + 200);
            VillageConstructionData.get(level).setDirty();
            return r;
        }
        return null;
    }

    private boolean leave(CompoundTag r) {
        var level = (ServerLevel) npc.level();
        var ground = BlockPos.of(r.getLong("Ground"));
        var exits = new ArrayList<BlockPos>();
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                if (Math.abs(dx) == 4 || Math.abs(dz) == 4)
                    for (int dy = 1; dy <= 3; dy++) {
                        var p = ground.offset(dx, dy, dz);
                        if (MeteorExit.stand(level, p, new BlockPos(Integer.MIN_VALUE, 0, 0)))
                            exits.add(p);
                    }
        exits.sort(
                Comparator.comparingDouble(
                        p -> npc.distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(p))));
        for (var p : exits)
            if (WorkerLogistics.reachable(npc, p)) {
                npc.getPersistentData().putString("GatherStatus", "meteor_exit");
                WorkerLogistics.approach(npc, p, .35);
                if (npc.distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(p)) < 2.25)
                    npc.getMoveControl()
                            .setWantedPosition(p.getX() + .5, p.getY(), p.getZ() + .5, .7);
                return true;
            }
        npc.getPersistentData().putString("GatherStatus", "salvage_access");
        return false;
    }

    private void deposit(WorkerCargo cargo) {
        if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) {
            for (var r : pending())
                if (!MeteorExit.outside(npc.blockPosition(), BlockPos.of(r.getLong("Ground")))) {
                    leave(r);
                    break;
                }
            return;
        }
        if (WorkerLogistics.unload(npc, cargo, stock, stock.getBlockPos())) {
            int work = npc.getPersistentData().getInt("MinedDeliveryWork");
            if (work >= 16) {
                NpcAccounts.contribution(npc, work / 16);
                npc.getPersistentData().putInt("MinedDeliveryWork", work % 16);
            }
        }
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var level = (ServerLevel) npc.level();
        var cargo = new WorkerCargo(npc);
        var data = npc.getPersistentData();
        if (npc.tickCount % 100 == 0) {
            var job = npc.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (job.isEmpty()
                    || ProductionWorkplaces.stock(npc, job.get().pos(), "miners_lodge") == null) {
                WorkerLogistics.pause(npc, "workplace");
                return;
            }
        }
        var impact = claim();
        int load = 0;
        for (int i = 1; i < 9; i++) load += cargo.getItem(i).getCount();
        if (impact == null
                || load >= 32
                || !data.getBoolean("MeteorCarry") && load > 0
                || !cargo.getItem(0).isEmpty()
                        && cargo.getItem(0).getMaxDamage() - cargo.getItem(0).getDamageValue()
                                < 16) {
            if (load > 0) deposit(cargo);
            else if (impact == null) data.remove("MeteorCarry");
            if (impact == null) return;
            if (load > 0) return;
        }
        if (impact == null) return;
        data.putBoolean("MeteorCarry", true);
        if (!WorkerLogistics.tool(
                npc,
                cargo,
                stock,
                stock.getBlockPos(),
                s ->
                        s.getItem() instanceof PickaxeItem
                                && s.isCorrectToolForDrops(
                                        (data.getBoolean("SalvageDiamond")
                                                        ? net.minecraft.world.level.block.Blocks
                                                                .OBSIDIAN
                                                        : net.minecraft.world.level.block.Blocks
                                                                .DIAMOND_ORE)
                                                .defaultBlockState()),
                data.getBoolean("SalvageDiamond") ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE))
            return;
        var ground = BlockPos.of(impact.getLong("Ground"));
        var deposits = impact.getCompound("Deposits");
        var candidates = new ArrayList<CompoundTag>();
        for (String id : deposits.getAllKeys()) {
            var d = deposits.getCompound(id);
            if (!d.getBoolean("Done")) candidates.add(d);
        }
        candidates.sort(
                Comparator.comparingDouble(
                        (CompoundTag d) ->
                                BlockPos.of(d.getLong("Pos")).equals(face)
                                        ? -1
                                        : npc.distanceToSqr(
                                                net.minecraft.world.phys.Vec3.atCenterOf(
                                                        BlockPos.of(d.getLong("Pos"))))));
        boolean exitNeeded = false;
        for (var d : candidates) {
            var p = BlockPos.of(d.getLong("Pos"));
            if (!level.hasChunkAt(p)) continue;
            if (!MeteorExit.safe(level, npc.blockPosition(), ground, p)) {
                exitNeeded = true;
                continue;
            }
            if (npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(p)) > 16
                    || !WorkerLogistics.visible(npc, p)) continue;
            var state = level.getBlockState(p);
            if (state.requiresCorrectToolForDrops()
                    && !cargo.getItem(0).isCorrectToolForDrops(state)) {
                data.putBoolean("SalvageDiamond", true);
                WorkerRequests.need(npc, Items.DIAMOND_PICKAXE, 1);
                WorkerLogistics.pause(npc, "better_pickaxe");
                return;
            }
            npc.getNavigation().stop();
            npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            data.putString("GatherStatus", "meteor_salvage");
            if (!p.equals(face)) {
                face = p;
                hits = 0;
            }
            if (++hits < 4) return;
            if (Mining.harvestApproved(
                    npc,
                    p,
                    cargo,
                    level.getBlockEntity(p) == null && level.getFluidState(p).isEmpty())) {
                MeteorRecovery.harvested(level, d);
                MeteorRecovery.refresh(level, impact);
            }
            face = null;
            hits = 0;
            return;
        }
        if (exitNeeded) {
            leave(impact);
            return;
        }
        for (var d : candidates) {
            var p = BlockPos.of(d.getLong("Pos"));
            if (level.hasChunkAt(p) && WorkerLogistics.reachable(npc, p)) {
                data.putString("GatherStatus", "meteor_approach");
                WorkerLogistics.approach(npc, p, 4);
                return;
            }
        }
        data.putString("GatherStatus", "salvage_access");
    }
}
