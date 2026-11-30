package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import org.Azkerash.riftfall.behavior.skills.MobSkillLoadout;

import yesman.epicfight.skill.SkillSlots;

import java.util.*;

/** Close a genuine rear opening to critical-hit reach; never circle an actively attacking enemy. */
final class GuardFlankGoal extends Goal {
    private final AssociationNpc npc;
    private long until;
    private Vec3 side;

    GuardFlankGoal(AssociationNpc npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean opportunity() {
        var target = npc.getTarget();
        if (npc.role() != AssociationNpc.Role.GUARD
                || !npc.onGround()
                || npc.isInWaterOrBubble()
                || DoorYieldGoal.waiting(npc)
                || target instanceof net.minecraft.world.entity.monster.Creeper
                || !GuardSkills.ready(npc, target)
                || GuardSkills.threatening(target)
                || !MobSkillLoadout.ready(npc, SkillSlots.IDENTITY)
                || MobSkillLoadout.equipped(npc, SkillSlots.IDENTITY)
                        != org.Azkerash.riftfall.RiftfallSkills.BACKSTAB.get()
                || npc.distanceToSqr(target) > 64
                || org.Azkerash.riftfall.BackstabSequence.canStart(npc, target)) return false;
        var offset = npc.position().subtract(target.position()).multiply(1, 0, 1);
        boolean behind =
                offset.normalize().dot(target.getLookAngle().multiply(1, 0, 1).normalize()) < -.35;
        return behind || target instanceof Mob mob && mob.getTarget() != npc;
    }

    @Override
    public boolean canUse() {
        if (npc.level().getGameTime() < npc.getPersistentData().getLong("GuardFlankRetry")
                || !opportunity()) return false;
        var target = npc.getTarget();
        var rear =
                target.position()
                        .subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.05));
        if (!npc.level().noCollision(npc, npc.getBoundingBox().move(rear.subtract(npc.position()))))
            return false;
        var path = npc.getNavigation().createPath(BlockPos.containing(rear), 0);
        return path != null && path.canReach();
    }

    @Override
    public void start() {
        until = npc.level().getGameTime() + 80;
        var target = npc.getTarget();
        var forward = target.getLookAngle().multiply(1, 0, 1).normalize();
        var offset = npc.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        if (offset.dot(forward) < -.35) side = null;
        else {
            var right = new Vec3(forward.z, 0, -forward.x);
            if (offset.dot(right) < 0) right = right.scale(-1);
            side = target.position().add(right.scale(1.6));
        }
    }

    @Override
    public boolean canContinueToUse() {
        return npc.level().getGameTime() < until && opportunity();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        var target = npc.getTarget();
        if (target == null) return;
        npc.getLookControl().setLookAt(target, 90, 90);
        if (side != null && npc.position().distanceToSqr(side) < 1) side = null;
        var destination =
                side != null
                        ? side
                        : target.position()
                                .subtract(
                                        target.getLookAngle()
                                                .multiply(1, 0, 1)
                                                .normalize()
                                                .scale(1.05));
        var floor = BlockPos.containing(destination.add(0, -.1, 0));
        if (!npc.level().getBlockState(floor).isFaceSturdy(npc.level(), floor, Direction.UP)) {
            until = 0;
            return;
        }
        npc.getNavigation().moveTo(destination.x, destination.y, destination.z, 1);
        if (npc.position().distanceToSqr(destination) < 2.25)
            npc.getMoveControl().setWantedPosition(destination.x, destination.y, destination.z, .7);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        npc.getPersistentData()
                .putLong(
                        "GuardFlankRetry",
                        npc.level().getGameTime() + (npc.level().getGameTime() >= until ? 80 : 10));
    }
}
