package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Shared shift, transport, tools, bounded cargo and path recovery for resource professions. */
public final class GatheringGoal extends Goal {
    private static final Set<VillageResident> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final VillageResident npc;
    private Forestry.Tree tree;
    private int cutting;
    private long revision, failedSince;
    private Vec3 progressPosition;
    private org.Azkerash.riftfall.economy.StockChest workplace;

    public GatheringGoal(VillageResident npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean profession(VillageResident n) {
        return Smithing.profession(n)
                || n.getVillagerData().getProfession() == GatheringContent.FORESTER_JOB.get()
                || WarehouseService.courier(n)
                || MiningGoal.profession(n)
                || MasonryGoal.profession(n)
                || QuarryStaff.employed(n);
    }

    public static boolean working(VillageResident n) {
        return SmithingGoal.working(n)
                || MeteorSalvageGoal.working(n)
                || DeliveryGoal.working(n)
                || ACTIVE.contains(n)
                || MiningGoal.working(n)
                || MasonryGoal.working(n)
                || QuarryGoal.working(n)
                || FluidCollectionGoal.working(n);
    }

    private Optional<BlockPos> station() {
        return npc.getBrain()
                .getMemory(MemoryModuleType.JOB_SITE)
                .filter(p -> p.dimension() == npc.level().dimension())
                .map(GlobalPos::pos)
                .filter(
                        p ->
                                npc.level().hasChunkAt(p)
                                        && npc.level()
                                                .getBlockState(p)
                                                .is(GatheringContent.FORESTER.get()));
    }

    @Override
    public boolean canUse() {
        if (npc.getVillagerData().getProfession() != GatheringContent.FORESTER_JOB.get()
                || npc.isBaby()
                || npc.hurtTime > 0
                || npc.getTarget() != null
                || npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)
                || npc.level().getDayTime() % 24000 >= 12000
                || npc.level().getGameTime() < npc.getPersistentData().getLong("GatherRetry"))
            return false;
        return station()
                .map(
                        p -> {
                            workplace = ProductionWorkplaces.stock(npc, p, "foresters_hut");
                            if (workplace == null) {
                                npc.getPersistentData().putString("GatherStatus", "workplace");
                                return false;
                            }
                            return true;
                        })
                .orElse(false);
    }

    @Override
    public boolean canContinueToUse() {
        return npc.getVillagerData().getProfession() == GatheringContent.FORESTER_JOB.get()
                && npc.isAlive()
                && npc.hurtTime == 0
                && npc.getTarget() == null
                && !npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)
                && npc.level().getDayTime() % 24000 < 12000
                && npc.level().getGameTime() >= npc.getPersistentData().getLong("GatherRetry")
                && station().isPresent();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        WorkerLogistics.shift(npc, true);
        tree = null;
        cutting = 0;
        failedSince = 0;
        progressPosition = npc.position();
    }

    @Override
    public void stop() {
        ACTIVE.remove(npc);
        WorkerLogistics.shift(npc, false);
        npc.getNavigation().stop();
        tree = null;
        cutting = 0;
    }

    private void pause(String status) {
        npc.getPersistentData().putString("GatherStatus", status);
        npc.getPersistentData().putLong("GatherRetry", npc.level().getGameTime() + 200);
    }

    private boolean visible(BlockPos p) {
        var hit =
                npc.level()
                        .clip(
                                new net.minecraft.world.level.ClipContext(
                                        npc.getEyePosition(),
                                        Vec3.atCenterOf(p),
                                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        npc));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                || hit.getBlockPos().equals(p);
    }

    private boolean approach(BlockPos p, double range) {
        if (npc.distanceToSqr(p.getX() + .5, npc.getY(), p.getZ() + .5) <= range * range
                && Math.abs(npc.getY() - p.getY()) <= 4
                && visible(p)) {
            failedSince = 0;
            npc.getNavigation().stop();
            return true;
        }
        if (failedSince == 0
                || progressPosition == null
                || npc.position().distanceToSqr(progressPosition) > 4) {
            failedSince = npc.level().getGameTime();
            progressPosition = npc.position();
        }
        if (npc.level().getGameTime() - failedSince > 200) {
            pause("path_blocked");
            return false;
        }
        var destination = Vec3.atBottomCenterOf(p);
        var delta = destination.subtract(npc.position());
        if (delta.horizontalDistanceSqr() > 28 * 28) {
            destination = npc.position().add(delta.normalize().scale(24));
            var probe = BlockPos.containing(destination);
            if (!npc.level().hasChunkAt(probe)) {
                pause("marker_unloaded");
                return false;
            }
            destination =
                    new Vec3(
                            destination.x,
                            npc.level()
                                    .getHeight(
                                            net.minecraft.world.level.levelgen.Heightmap.Types
                                                    .MOTION_BLOCKING_NO_LEAVES,
                                            probe.getX(),
                                            probe.getZ()),
                            destination.z);
        }
        npc.getNavigation().moveTo(destination.x, destination.y, destination.z, 1);
        return false;
    }

    private boolean survey(
            ServerLevel level,
            BlockPos station,
            CompoundTag permit,
            net.minecraft.world.Container chest) {
        if (permit.contains("Marker")) {
            var old = BlockPos.of(permit.getLong("Marker"));
            if (!level.hasChunkAt(old)) {
                pause("marker_unloaded");
                return false;
            }
            if (!level.getBlockState(old).is(GatheringContent.SURVEYOR.get())) {
                permit.remove("Marker");
                ForestrySurvey.removed(npc, station);
                Worksites.get(level).setDirty();
            } else if (!permit.getBoolean("Relocate")) return true;
            else {
                if (!approach(old, 2.5)) return false;
                level.removeBlock(old, false);
                permit.remove("Marker");
                permit.putBoolean("CarryingMarker", true);
                ForestrySurvey.removed(npc, station);
                npc.getPersistentData().putBoolean("CarryingSurveyor", true);
                tree = null;
                Worksites.get(level).setDirty();
            }
        }
        var next =
                permit.contains("Destination")
                        ? BlockPos.of(permit.getLong("Destination"))
                        : ForestrySurvey.candidate(
                                level,
                                station,
                                permit,
                                p -> {
                                    if (npc.distanceToSqr(Vec3.atBottomCenterOf(p)) > 48 * 48)
                                        return true;
                                    var path = npc.getNavigation().createPath(p, 1);
                                    return path != null && path.canReach();
                                });
        if (next == null) {
            WorkerRequests.land(npc, station, permit);
            pause("prepare_woodland");
            return false;
        }
        if (!ForestrySurvey.suitable(level, next)) {
            permit.remove("Destination");
            Worksites.get(level).setDirty();
            pause("survey_changed");
            return false;
        }
        permit.putLong("Destination", next.asLong());
        Worksites.get(level).setDirty();
        if (!permit.getBoolean("CarryingMarker")) {
            if (!approach(
                    ((net.minecraft.world.level.block.entity.BlockEntity) chest).getBlockPos(), 3))
                return false;
            int slot = -1;
            for (int i = 0; i < chest.getContainerSize(); i++)
                if (chest.getItem(i).is(GatheringContent.SURVEYOR.get().asItem())) {
                    slot = i;
                    break;
                }
            if (slot < 0) {
                WorkerRequests.need(npc, GatheringContent.SURVEYOR.get().asItem(), 1);
                pause("surveyor");
                return false;
            }
            chest.getItem(slot).shrink(1);
            chest.setChanged();
            WorkerRequests.supplied(npc, GatheringContent.SURVEYOR.get().asItem());
            permit.putBoolean("CarryingMarker", true);
            npc.getPersistentData().putBoolean("CarryingSurveyor", true);
        }
        if (!approach(next, 2.5)) return false;
        level.setBlock(next, GatheringContent.SURVEYOR.get().defaultBlockState(), 3);
        permit.putLong("Marker", next.asLong());
        permit.remove("Destination");
        permit.remove("CarryingMarker");
        permit.remove("Relocate");
        npc.getPersistentData().remove("CarryingSurveyor");
        permit.putLong("Revision", permit.getLong("Revision") + 1);
        var area = Worksites.get(level).area(permit, level).orElseThrow();
        permit.putInt(
                "ScanStart",
                Math.clamp(station.getZ() - area.minZ(), 0, area.depth() - 1) * area.width()
                        + Math.clamp(station.getX() - area.minX(), 0, area.width() - 1));
        ForestrySurvey.annex(npc, station, next);
        Worksites.get(level).setDirty();
        return true;
    }

    @Override
    public void tick() {
        if (npc.tickCount % 10 != 0) return;
        var level = (ServerLevel) npc.level();
        var anchor = station().orElse(null);
        if (anchor == null) return;
        var data = Worksites.get(level);
        var permit = data.site(anchor);
        if (npc.tickCount % 100 == 0) {
            workplace = ProductionWorkplaces.stock(npc, anchor, "foresters_hut");
            if (workplace == null) {
                pause("workplace");
                return;
            }
        }
        var chest = workplace;
        if (chest == null || level.getBlockEntity(chest.getBlockPos()) != chest) {
            pause("stockroom");
            return;
        }
        if (!survey(level, anchor, permit, chest)) return;
        var area = data.area(permit, level).orElseThrow();
        if (revision != permit.getLong("Revision")) {
            tree = null;
            cutting = 0;
            revision = permit.getLong("Revision");
        }
        var cargo = new WorkerCargo(npc);
        // Unload before taking more work. The same real stockroom supplies tools and seeds.
        boolean carrying = false;
        for (int i = 1; i < 9; i++)
            if (!cargo.getItem(i).isEmpty()
                    && !(cargo.getItem(i).getItem() instanceof BlockItem b
                            && Forestry.SAPLINGS.containsValue(b.getBlock()))) carrying = true;
        if (carrying) {
            if (!approach(chest.getBlockPos(), 3)) return;
            var stock = InventoryTransactions.copy(chest, chest.getContainerSize());
            var pack = InventoryTransactions.copy(cargo, 9);
            boolean moved = false;
            for (int i = 1; i < 9; i++) {
                var s = pack.get(i);
                if (s.isEmpty()) continue;
                if (InventoryTransactions.add(stock, s)) {
                    pack.set(i, ItemStack.EMPTY);
                    moved = true;
                }
            }
            if (moved) {
                InventoryTransactions.commit(chest, stock);
                InventoryTransactions.commit(cargo, pack);
            } else pause("stockroom_full");
            return;
        }
        int logs = 0;
        for (int i = 0; i < chest.getContainerSize(); i++)
            if (chest.getItem(i).is(net.minecraft.tags.ItemTags.LOGS))
                logs += chest.getItem(i).getCount();
        if (logs >= 256) {
            pause("stock_target");
            return;
        }
        var tool = cargo.getItem(0);
        if ((!(tool.getItem() instanceof AxeItem)
                        || tool.getMaxDamage() - tool.getDamageValue() < 32)
                && (!tool.isEmpty()
                        || npc.distanceToSqr(
                                        net.minecraft.world.phys.Vec3.atCenterOf(
                                                chest.getBlockPos()))
                                <= 9
                        || npc.level().getGameTime()
                                >= npc.getPersistentData().getLong("ForesterToolCheck"))) {
            if (!approach(chest.getBlockPos(), 3)) return;
            var stock = InventoryTransactions.copy(chest, chest.getContainerSize());
            int replacement = -1;
            for (int i = 0; i < stock.size(); i++)
                if (stock.get(i).getItem() instanceof AxeItem
                        && stock.get(i).getMaxDamage() - stock.get(i).getDamageValue() >= 32) {
                    replacement = i;
                    break;
                }
            if (replacement < 0) {
                WorkerRequests.need(npc, Items.WOODEN_AXE, 1);
                npc.getPersistentData()
                        .putLong("ForesterToolCheck", npc.level().getGameTime() + 1200);
                if (!tool.isEmpty()) {
                    if (!InventoryTransactions.add(stock, tool)) {
                        pause("stockroom_full");
                        return;
                    }
                    InventoryTransactions.commit(chest, stock);
                    cargo.setItem(0, ItemStack.EMPTY);
                }
            } else {
                var next = stock.get(replacement).copyWithCount(1);
                stock.get(replacement).shrink(1);
                if (!tool.isEmpty() && !InventoryTransactions.add(stock, tool)) {
                    pause("stockroom_full");
                    return;
                }
                InventoryTransactions.commit(chest, stock);
                cargo.setItem(0, next);
                cargo.setChanged();
                WorkerRequests.supplied(npc, Items.WOODEN_AXE);
                WorkerRequests.supplied(npc, Items.IRON_AXE);
                cutting = 0;
                return;
            }
        }
        // Natural leaf decay supplies replacement saplings, never fabricated seeds.
        for (var item :
                level.getEntitiesOfClass(
                        net.minecraft.world.entity.item.ItemEntity.class,
                        npc.getBoundingBox().inflate(3))) {
            var pos = item.blockPosition();
            var s = item.getItem();
            if (!area.contains(pos.getX(), pos.getY(), pos.getZ())
                    || !(s.getItem() instanceof BlockItem b)
                    || !Forestry.SAPLINGS.containsValue(b.getBlock())
                    || item.getTarget() != null && !item.getTarget().equals(npc.getUUID()))
                continue;
            var pack = InventoryTransactions.copy(cargo, 9);
            if (InventoryTransactions.add(pack, s, 1)) {
                InventoryTransactions.commit(cargo, pack);
                item.discard();
            }
        }
        if (tree == null) {
            tree = Forestry.find(level, area, permit);
            cutting = 0;
            if (tree == null) {
                npc.getPersistentData().putString("GatherStatus", "surveying");
                data.setDirty();
                return;
            }
        }
        int seed = -1;
        for (int i = 1; i < 9; i++)
            if (cargo.getItem(i).is(tree.sapling().asItem())) {
                seed = i;
                break;
            }
        if (seed < 0) {
            if (!approach(chest.getBlockPos(), 3)) return;
            for (int i = 0; i < chest.getContainerSize(); i++)
                if (chest.getItem(i).is(tree.sapling().asItem())) {
                    var pack = InventoryTransactions.copy(cargo, 9);
                    var s = chest.getItem(i).copyWithCount(1);
                    if (InventoryTransactions.add(pack, s, 1)) {
                        chest.getItem(i).shrink(1);
                        chest.setChanged();
                        InventoryTransactions.commit(cargo, pack);
                        WorkerRequests.supplied(npc, tree.sapling().asItem());
                        return;
                    }
                }
            WorkerRequests.need(npc, tree.sapling().asItem(), 1);
            pause("sapling");
            return;
        }
        if (!approach(tree.root().above(), 2.5)) return;
        npc.getLookControl()
                .setLookAt(
                        tree.root().getX() + .5, tree.root().getY() + 1, tree.root().getZ() + .5);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        npc.getPersistentData().putString("GatherStatus", "cutting");
        cutting += 10;
        if (cutting
                < SmithingPolicy.treeWorkTicks(
                        tree.logs().size(), cargo.getItem(0).getItem() instanceof AxeItem)) return;
        if (ProductionWorkplaces.stock(npc, anchor, "foresters_hut") == null) {
            pause("workplace");
            return;
        }
        if (!Forestry.fell(npc, cargo, tree, area, permit)) pause("tree_changed_or_cargo_full");
        tree = null;
        cutting = 0;
    }
}
