package org.Azkerash.riftfall.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Real, reachable standing positions rather than horizontal, ground-level placement range. */
final class ConstructionAccess {
    private static final class Travel {
        BlockPos target, candidate;
        net.minecraft.world.phys.Vec3 last;
        long progress;
        java.util.Map<BlockPos, Long> blocked = new java.util.HashMap<>();
    }

    private static final java.util.Map<Mob, Travel> TRAVEL = new java.util.WeakHashMap<>();

    static boolean approach(Mob npc, BlockPos target) {
        return approach(npc, target, false);
    }

    static boolean removal(Mob npc, BlockPos target) {
        return approach(npc, target, true);
    }

    private static boolean approach(Mob npc, BlockPos target, boolean removing) {
        double dx = target.getX() + .5 - npc.getX(), dz = target.getZ() + .5 - npc.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > 16) {
            double direction = Math.atan2(dz, dx);
            for (double angle : new double[] {0, .3, -.3, .6, -.6, 1, -1}) {
                int x = (int) Math.floor(npc.getX() + Math.cos(direction + angle) * 12),
                        z = (int) Math.floor(npc.getZ() + Math.sin(direction + angle) * 12);
                var point = new BlockPos(x, 0, z);
                if (!npc.level().hasChunkAt(point)) continue;
                point =
                        point.atY(
                                npc.level()
                                        .getHeight(
                                                net.minecraft.world.level.levelgen.Heightmap.Types
                                                        .MOTION_BLOCKING_NO_LEAVES,
                                                x,
                                                z));
                var path = npc.getNavigation().createPath(point, 0);
                if (safe(path)) {
                    npc.getNavigation().moveTo(path, 1);
                    return false;
                }
            }
            return false;
        }
        var center = Vec3.atCenterOf(target);
        if ((!removing || !npc.blockPosition().below().equals(target))
                && !npc.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(target))
                && npc.getEyePosition().distanceToSqr(center) <= 20.25
                && visible(npc, npc.getEyePosition(), target)) {
            TRAVEL.remove(npc);
            npc.getNavigation().stop();
            return true;
        }
        long now = npc.level().getGameTime();
        var travel = TRAVEL.computeIfAbsent(npc, k -> new Travel());
        if (!target.equals(travel.target)) {
            travel.target = target.immutable();
            travel.blocked.clear();
            travel.candidate = null;
            travel.last = npc.position();
            travel.progress = now;
        }
        if (travel.last == null || npc.position().distanceToSqr(travel.last) > .25) {
            travel.last = npc.position();
            travel.progress = now;
        }
        if (now - travel.progress > 60) {
            if (travel.candidate != null) travel.blocked.put(travel.candidate, now + 160);
            npc.getNavigation().stop();
            travel.progress = now;
        }
        travel.blocked.entrySet().removeIf(e -> e.getValue() <= now);
        var candidates = new java.util.ArrayList<BlockPos>();
        for (var p : BlockPos.betweenClosed(target.offset(-4, -4, -4), target.offset(4, 4, 4))) {
            if ((removing && p.below().equals(target))
                    || p.equals(target)
                    || p.above().equals(target)
                    || !npc.level().hasChunkAt(p)
                    || !npc.level()
                            .getBlockState(p.below())
                            .isFaceSturdy(npc.level(), p.below(), net.minecraft.core.Direction.UP)
                    || !npc.level().getBlockState(p).getCollisionShape(npc.level(), p).isEmpty()
                    || !npc.level()
                            .getBlockState(p.above())
                            .getCollisionShape(npc.level(), p.above())
                            .isEmpty()
                    || standing(p, target).add(0, npc.getEyeHeight(), 0).distanceToSqr(center)
                            > 4.5 * 4.5) continue;
            if (!npc.level()
                            .noCollision(
                                    npc,
                                    npc.getBoundingBox()
                                            .move(standing(p, target).subtract(npc.position())))
                    || !visible(npc, standing(p, target).add(0, npc.getEyeHeight(), 0), target))
                continue;
            candidates.add(p.immutable());
        }
        candidates.sort(
                java.util.Comparator.comparingDouble(
                        p -> npc.distanceToSqr(Vec3.atBottomCenterOf(p))));
        for (var p : candidates) {
            if (travel.blocked.containsKey(p)) continue;
            var path = npc.getNavigation().createPath(p, 0);
            if (safe(path)) {
                if (!p.equals(travel.candidate)) {
                    travel.candidate = p;
                    travel.progress = now;
                    travel.last = npc.position();
                }
                npc.getNavigation().moveTo(path, 1);
                // Finish precisely: navigation's last-node radius can leave a shoulder in the
                // target.
                if (npc.distanceToSqr(Vec3.atBottomCenterOf(p)) < 2.25) {
                    npc.getMoveControl()
                            .setWantedPosition(
                                    standing(p, target).x, p.getY(), standing(p, target).z, .7);
                }
                return false;
            }
        }
        // Route long climbs and descents through completed scaffold lifts. A direct search
        // can choose an unsafe shortcut even when the staircase is reachable in stages.
        var lifts = new java.util.ArrayList<BlockPos>();
        boolean descending = npc.getY() > target.getY() - 1;
        for (var tag :
                ArchitectProjects.record(npc)
                        .getCompound("Project")
                        .getList("Scaffold", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var entry = (net.minecraft.nbt.CompoundTag) tag;
            if (!entry.getBoolean("Placed")) continue;
            var block = BlockPos.of(entry.getLong("Pos"));
            var stand = block.above();
            if ((descending
                            ? stand.getY() >= npc.getY() - .5 || stand.getY() < npc.getY() - 1.5
                            : stand.getY() <= npc.getY() + .5 || stand.getY() > target.getY() + 1)
                    || removing && block.equals(target)
                    || !npc.level().getBlockState(block).is(ConstructionContent.SCAFFOLD.get())
                    || !npc.level()
                            .noCollision(
                                    npc,
                                    npc.getBoundingBox()
                                            .move(
                                                    Vec3.atBottomCenterOf(stand)
                                                            .subtract(npc.position())))) continue;
            lifts.add(stand);
        }
        lifts.sort(
                java.util.Comparator.<BlockPos>comparingInt(BlockPos::getY)
                        .thenComparingDouble(p -> npc.distanceToSqr(Vec3.atBottomCenterOf(p))));
        for (var stand : lifts) {
            if (travel.blocked.containsKey(stand)) continue;
            var path = npc.getNavigation().createPath(stand, 0);
            if (safe(path)) {
                if (!stand.equals(travel.candidate)) {
                    travel.candidate = stand;
                    travel.progress = now;
                    travel.last = npc.position();
                }
                npc.getNavigation().moveTo(path, 1);
                return false;
            }
        }
        return false;
    }

    /**
     * Keep most of the feet on a verified support block while looking into a narrow repair hole.
     */
    private static Vec3 standing(BlockPos support, BlockPos target) {
        var feet = Vec3.atBottomCenterOf(support);
        if (target.getY() < support.getY() - 1)
            return feet.add(
                    Math.signum(target.getX() - support.getX()) * .25,
                    0,
                    Math.signum(target.getZ() - support.getZ()) * .25);
        return feet;
    }

    static boolean safe(net.minecraft.world.level.pathfinder.Path path) {
        if (path == null || !path.canReach()) return false;
        for (int i = 1; i < path.getNodeCount(); i++)
            if (path.getNode(i - 1).y - path.getNode(i).y > 1) return false;
        return true;
    }

    private static boolean visible(Mob npc, Vec3 eye, BlockPos target) {
        for (var direction : net.minecraft.core.Direction.values()) {
            var point =
                    Vec3.atCenterOf(target)
                            .add(
                                    direction.getStepX() * .45,
                                    direction.getStepY() * .45,
                                    direction.getStepZ() * .45);
            var hit =
                    npc.level()
                            .clip(
                                    new net.minecraft.world.level.ClipContext(
                                            eye,
                                            point,
                                            net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                            net.minecraft.world.level.ClipContext.Fluid.NONE,
                                            npc));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                    || hit.getBlockPos().equals(target)) return true;
        }
        return false;
    }

    private ConstructionAccess() {}
}
