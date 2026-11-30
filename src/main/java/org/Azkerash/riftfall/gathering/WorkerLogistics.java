package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.function.Predicate;

/** Physical access, whole-stack transport and real tool exchange shared by production workers. */
final class WorkerLogistics {
    private static final net.minecraft.resources.ResourceLocation PATH_RANGE =
            net.minecraft.resources.ResourceLocation.parse("riftfall:worker_pathfinding");

    static void shift(VillageResident npc, boolean active) {
        var range =
                npc.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
        if (range != null) {
            range.removeModifier(PATH_RANGE);
            if (active)
                range.addTransientModifier(
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                PATH_RANGE,
                                48,
                                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation
                                        .ADD_VALUE));
        }
        npc.getNavigation().setMaxVisitedNodesMultiplier(active ? 2 : 1);
    }

    static void pause(VillageResident npc, String status) {
        npc.getPersistentData().putString("GatherStatus", status);
        npc.getPersistentData().putLong("GatherRetry", npc.level().getGameTime() + 100);
    }

    static boolean visible(VillageResident npc, BlockPos p) {
        var hit =
                npc.level()
                        .clip(
                                new net.minecraft.world.level.ClipContext(
                                        npc.getEyePosition(),
                                        Vec3.atCenterOf(p),
                                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        npc));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(p);
    }

    static boolean approach(VillageResident npc, BlockPos p, double range) {
        var destination =
                npc.level().getBlockState(p).getCollisionShape(npc.level(), p).isEmpty()
                        ? Vec3.atBottomCenterOf(p)
                        : Vec3.atCenterOf(p);
        if (npc.distanceToSqr(destination) <= range * range && visible(npc, p)) {
            npc.getNavigation().stop();
            return true;
        }
        if (npc.level().getFluidState(p).isEmpty()
                && npc.level().getBlockState(p).getCollisionShape(npc.level(), p).isEmpty()) {
            var path = npc.getNavigation().createPath(p, 0);
            if (path != null && path.canReach()) {
                npc.getNavigation().moveTo(path, 1);
                finishApproach(npc, p);
                return false;
            }
        }
        for (var point : accessPoints(npc, p, range)) {
            var path = npc.getNavigation().createPath(point, 0);
            if (path != null && path.canReach()) {
                npc.getNavigation().moveTo(path, 1);
                finishApproach(npc, point);
                return false;
            }
        }
        pause(npc, "path_blocked");
        return false;
    }

    // A path can finish at the edge of its last node while that edge still hides the chest/block.
    // Complete the last short step to the validated, visible access point instead of retrying
    // forever.
    private static void finishApproach(VillageResident npc, BlockPos point) {
        if (npc.distanceToSqr(Vec3.atBottomCenterOf(point)) < 2.25)
            npc.getMoveControl()
                    .setWantedPosition(point.getX() + .5, point.getY(), point.getZ() + .5, .7);
    }

    static boolean reachable(VillageResident npc, BlockPos p) {
        if (npc.distanceToSqr(Vec3.atCenterOf(p)) <= 9 && visible(npc, p)) return true;
        for (var point : accessPoints(npc, p, 3)) {
            var path = npc.getNavigation().createPath(point, 0);
            if (path != null && path.canReach()) return true;
        }
        return false;
    }

    private static java.util.List<BlockPos> accessPoints(
            VillageResident npc, BlockPos p, double range) {
        var candidates = new java.util.ArrayList<BlockPos>();
        for (var q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 2, 2))) {
            var point = q.immutable();
            var feet = Vec3.atBottomCenterOf(point);
            if (point.equals(p)
                    || !npc.level().getFluidState(point).isEmpty()
                    || npc.level()
                            .getBlockState(point.below())
                            .is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                    || feet.distanceToSqr(Vec3.atCenterOf(p))
                            > Math.pow(Math.max(.25, range - .75), 2)
                    || !npc.level()
                            .getBlockState(point.below())
                            .isFaceSturdy(npc.level(), point.below(), Direction.UP)
                    || !npc.level()
                            .noCollision(
                                    npc, npc.getBoundingBox().move(feet.subtract(npc.position()))))
                continue;
            var hit =
                    npc.level()
                            .clip(
                                    new net.minecraft.world.level.ClipContext(
                                            feet.add(0, npc.getEyeHeight(), 0),
                                            Vec3.atCenterOf(p),
                                            net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                            net.minecraft.world.level.ClipContext.Fluid.NONE,
                                            npc));
            if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(p))
                candidates.add(point);
        }
        candidates.sort(
                java.util.Comparator.comparingDouble(
                        q -> npc.distanceToSqr(Vec3.atBottomCenterOf(q))));
        return candidates;
    }

    static boolean carrying(WorkerCargo cargo) {
        for (int i = 1; i < 9; i++) if (!cargo.getItem(i).isEmpty()) return true;
        return false;
    }

    static boolean unload(VillageResident npc, WorkerCargo cargo, Container chest, BlockPos pos) {
        if (!approach(npc, pos, 3)) return false;
        var stock = InventoryTransactions.copy(chest, chest.getContainerSize());
        var pack = InventoryTransactions.copy(cargo, 9);
        boolean moved = false;
        for (int i = 1; i < 9; i++)
            if (!pack.get(i).isEmpty() && InventoryTransactions.add(stock, pack.get(i))) {
                pack.set(i, ItemStack.EMPTY);
                moved = true;
            }
        if (!moved) {
            pause(npc, "stockroom_full");
            return false;
        }
        InventoryTransactions.commit(chest, stock);
        InventoryTransactions.commit(cargo, pack);
        return true;
    }

    static boolean tool(
            VillageResident npc,
            WorkerCargo cargo,
            Container chest,
            BlockPos pos,
            Predicate<ItemStack> allowed,
            Item requested) {
        return tool(npc, cargo, chest, pos, allowed, requested, npc);
    }

    static boolean tool(
            VillageResident npc,
            WorkerCargo cargo,
            Container chest,
            BlockPos pos,
            Predicate<ItemStack> allowed,
            Item requested,
            VillageResident issuer) {
        var tool = cargo.getItem(0);
        if (allowed.test(tool) && tool.getMaxDamage() - tool.getDamageValue() >= 16) return true;
        if (!approach(npc, pos, 3)) return false;
        var stock = InventoryTransactions.copy(chest, chest.getContainerSize());
        int index = -1;
        for (int i = 0; i < stock.size(); i++)
            if (allowed.test(stock.get(i))
                    && stock.get(i).getMaxDamage() - stock.get(i).getDamageValue() >= 16) {
                index = i;
                break;
            }
        if (index < 0) {
            WorkerRequests.need(issuer, requested, 1);
            pause(npc, "pickaxe");
            return false;
        }
        var next = stock.get(index).copyWithCount(1);
        stock.get(index).shrink(1);
        if (!tool.isEmpty() && !InventoryTransactions.add(stock, tool)) {
            pause(npc, "stockroom_full");
            return false;
        }
        InventoryTransactions.commit(chest, stock);
        cargo.setItem(0, next);
        cargo.setChanged();
        WorkerRequests.supplied(issuer, requested);
        return false;
    }

    private WorkerLogistics() {}
}
