package org.Azkerash.riftfall.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Real, reachable standing positions rather than horizontal, ground-level placement range. */
final class ConstructionAccess {
    static boolean approach(Mob npc, BlockPos target) {
        var center = Vec3.atCenterOf(target);
        if (!npc.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(target))
                && npc.getEyePosition().distanceToSqr(center) <= 20.25
                && visible(npc, npc.getEyePosition(), target)) {
            npc.getNavigation().stop();
            return true;
        }
        var candidates = new java.util.ArrayList<BlockPos>();
        for (var p : BlockPos.betweenClosed(target.offset(-3, -4, -3), target.offset(3, 1, 3))) {
            if (p.equals(target)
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
                    || Vec3.atBottomCenterOf(p).add(0, npc.getEyeHeight(), 0).distanceToSqr(center)
                            > 16) continue;
            if (!visible(npc, Vec3.atBottomCenterOf(p).add(0, npc.getEyeHeight(), 0), target))
                continue;
            candidates.add(p.immutable());
        }
        candidates.sort(
                java.util.Comparator.comparingDouble(
                        p -> npc.distanceToSqr(Vec3.atBottomCenterOf(p))));
        for (var p : candidates) {
            var path = npc.getNavigation().createPath(p, 0);
            if (path != null && path.canReach()) {
                npc.getNavigation().moveTo(path, 1);
                // Finish precisely: navigation's last-node radius can leave a shoulder in the
                // target.
                if (npc.distanceToSqr(Vec3.atBottomCenterOf(p)) < 2.25) {
                    npc.getMoveControl()
                            .setWantedPosition(p.getX() + .5, p.getY(), p.getZ() + .5, .7);
                }
                return false;
            }
        }
        return false;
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
