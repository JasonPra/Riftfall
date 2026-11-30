package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * One stable right-of-way decision per doorway, with a physical retreat for the waiting citizen.
 */
public final class DoorYieldGoal extends Goal {
    private static final Map<ServerLevel, Map<BlockPos, Passage>> DOORS = new WeakHashMap<>();
    private static final Set<Mob> WAITING = Collections.newSetFromMap(new WeakHashMap<>());

    private static final class Passage {
        final BlockPos door;
        final UUID winner;
        final int entrySide;
        final long expires;

        Passage(BlockPos door, Mob winner) {
            this.door = door;
            this.winner = winner.getUUID();
            entrySide = side(winner, door);
            expires = winner.level().getGameTime() + 160;
        }
    }

    private final Mob npc;
    private Passage passage;
    private Path original;
    private double originalSpeed = 1;
    private BlockPos refuge;

    public DoorYieldGoal(Mob npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    public static boolean waiting(Mob npc) {
        return WAITING.contains(npc);
    }

    private static boolean citizen(Mob npc) {
        return npc instanceof VillageResident
                || npc instanceof AssociationNpc
                || npc instanceof ChurchPriest;
    }

    private static int side(Mob npc, BlockPos door) {
        var state = npc.level().getBlockState(door);
        var axis =
                state.hasProperty(DoorBlock.FACING)
                        ? state.getValue(DoorBlock.FACING).getAxis()
                        : Direction.Axis.X;
        double delta =
                axis == Direction.Axis.X
                        ? npc.getX() - door.getX() - .5
                        : npc.getZ() - door.getZ() - .5;
        return delta < 0 ? -1 : 1;
    }

    private static BlockPos nextDoor(Mob mob) {
        var path = mob.getNavigation().getPath();
        if (path == null || path.isDone()) return null;
        for (int i = Math.max(0, path.getNextNodeIndex() - 1);
                i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 4);
                i++) {
            var node = path.getNode(i);
            var pos = new BlockPos(node.x, node.y, node.z);
            for (var p : List.of(pos, pos.above())) {
                var state = mob.level().getBlockState(p);
                if (DoorBlock.isWoodenDoor(mob.level(), p))
                    return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? p.below() : p;
            }
        }
        return null;
    }

    private static boolean valid(ServerLevel level, Passage p) {
        var winner = level.getEntity(p.winner);
        if (!(winner instanceof Mob mob)
                || !mob.isAlive()
                || level.getGameTime() >= p.expires
                || !DoorBlock.isWoodenDoor(level, p.door)) return false;
        // Do not hand the door over while the winner's body is still in its opening.
        return !(side(mob, p.door) != p.entrySide
                && mob.distanceToSqr(Vec3.atBottomCenterOf(p.door)) > 3.24);
    }

    @Override
    public boolean canUse() {
        if (!(npc.level() instanceof ServerLevel level)
                || npc.getTarget() != null
                || npc.hurtTime > 0) return false;
        var doors = DOORS.computeIfAbsent(level, l -> new HashMap<>());
        doors.entrySet().removeIf(e -> !valid(level, e.getValue()));
        var door = nextDoor(npc);
        if (door == null || npc.distanceToSqr(Vec3.atBottomCenterOf(door)) > 12.25) return false;
        var existing = doors.get(door);
        if (existing != null) {
            passage = existing;
            return claimWait(!existing.winner.equals(npc.getUUID()));
        }
        for (var other :
                level.getEntitiesOfClass(
                        Mob.class,
                        npc.getBoundingBox().inflate(3.5),
                        m -> m != npc && citizen(m) && m.isAlive() && !waiting(m))) {
            if (!door.equals(nextDoor(other))
                    || other.distanceToSqr(Vec3.atBottomCenterOf(door)) > 12.25) continue;
            var winner = npc.getRandom().nextBoolean() ? npc : other;
            passage = new Passage(door, winner);
            doors.put(door, passage);
            return claimWait(winner != npc);
        }
        return false;
    }

    private boolean claimWait(boolean yield) {
        // Capture before the previous MOVE goal is stopped by the goal selector.
        if (yield) {
            original = npc.getNavigation().getPath();
            originalSpeed = npc.getMoveControl().getSpeedModifier();
        }
        return yield;
    }

    @Override
    public void start() {
        if (original == null) original = npc.getNavigation().getPath();
        WAITING.add(npc);
        npc.getNavigation().stop();
        refuge = findRefuge();
        if (refuge != null)
            npc.getNavigation().moveTo(refuge.getX() + .5, refuge.getY(), refuge.getZ() + .5, .8);
    }

    private BlockPos findRefuge() {
        var door = passage.door;
        var state = npc.level().getBlockState(door);
        var facing = state.getValue(DoorBlock.FACING);
        int ownSide = side(npc, door);
        var normal = facing.getAxis() == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        if (ownSide < 0) normal = normal.getOpposite();
        var sideways = normal.getClockWise();
        // Try an alcove beside the approach first; backing straight up is the fallback.
        for (int offset : new int[] {1, -1, 2, -2, 0}) {
            var p = door.relative(normal, 2).relative(sideways, offset);
            if (!npc.level().getBlockState(p).getCollisionShape(npc.level(), p).isEmpty()
                    || !npc.level()
                            .getBlockState(p.above())
                            .getCollisionShape(npc.level(), p.above())
                            .isEmpty()
                    || !npc.level()
                            .getBlockState(p.below())
                            .isFaceSturdy(npc.level(), p.below(), Direction.UP)) continue;
            var path = npc.getNavigation().createPath(p, 0);
            if (path != null && path.canReach()) return p;
        }
        return null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return passage != null
                && npc.getTarget() == null
                && npc.hurtTime == 0
                && valid((ServerLevel) npc.level(), passage);
    }

    @Override
    public void tick() {
        var state = npc.level().getBlockState(passage.door);
        if (state.getBlock() instanceof DoorBlock door)
            door.setOpen(npc, npc.level(), state, passage.door, true);
        npc.getLookControl()
                .setLookAt(passage.door.getX() + .5, npc.getEyeY(), passage.door.getZ() + .5);
        if (refuge != null
                && npc.getNavigation().isDone()
                && npc.distanceToSqr(Vec3.atBottomCenterOf(refuge)) > .04)
            npc.getMoveControl()
                    .setWantedPosition(refuge.getX() + .5, refuge.getY(), refuge.getZ() + .5, .6);
    }

    @Override
    public void stop() {
        WAITING.remove(npc);
        npc.getNavigation().stop();
        if (original != null && !original.isDone()) {
            // We stepped aside, so restore the destination with a path from our new position.
            var resumed = npc.getNavigation().createPath(original.getTarget(), 0);
            npc.getNavigation()
                    .moveTo(
                            resumed != null && resumed.canReach() ? resumed : original,
                            originalSpeed);
        }
        original = null;
        refuge = null;
        passage = null;
    }
}
