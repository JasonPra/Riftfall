package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;

import java.util.*;

/** Never place a solid block through a person; fellow builders make room without teleporting. */
final class BuildClearance {
    static boolean occupied(Mob builder, BlockPos target) {
        boolean blocked = false;
        for (var entity :
                builder.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(target).deflate(.001),
                                e -> e != builder && !e.isSpectator())) {
            blocked = true;
            if (entity instanceof Mob other && ArchitectConstruction.isArchitect(other)) {
                if (other.getPersistentData().getLong("BuildYieldUntil")
                        > other.level().getGameTime()) continue;
                var choices = new ArrayList<BlockPos>();
                for (var p :
                        BlockPos.betweenClosed(target.offset(-5, -3, -5), target.offset(5, 2, 5))) {
                    if (p.distSqr(target) < 4
                            || !other.level().hasChunkAt(p)
                            || !other.level()
                                    .getBlockState(p.below())
                                    .isFaceSturdy(other.level(), p.below(), Direction.UP)
                            || !other.level()
                                    .noCollision(
                                            other,
                                            other.getBoundingBox()
                                                    .move(
                                                            Vec3.atBottomCenterOf(p)
                                                                    .subtract(other.position()))))
                        continue;
                    choices.add(p.immutable());
                }
                choices.sort(
                        Comparator.comparingDouble(
                                p -> other.distanceToSqr(Vec3.atBottomCenterOf(p))));
                for (var p : choices) {
                    var path = other.getNavigation().createPath(p, 0);
                    if (path != null && path.canReach()) {
                        other.getPersistentData().putLong("BuildYieldPos", p.asLong());
                        other.getPersistentData().putLong("BuildYieldBlock", target.asLong());
                        other.getPersistentData()
                                .putLong("BuildYieldUntil", other.level().getGameTime() + 80);
                        other.getNavigation().moveTo(path, 1);
                        break;
                    }
                }
            }
        }
        return blocked;
    }

    static boolean move(Mob npc) {
        var data = npc.getPersistentData();
        if (data.getLong("BuildYieldUntil") <= npc.level().getGameTime()) return false;
        var block = BlockPos.of(data.getLong("BuildYieldBlock"));
        if (!npc.getBoundingBox().intersects(new AABB(block).inflate(.4))) {
            data.remove("BuildYieldUntil");
            return false;
        }
        var pos = BlockPos.of(data.getLong("BuildYieldPos"));
        npc.getNavigation().moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 1);
        return true;
    }

    private BuildClearance() {}
}
