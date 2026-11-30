package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.AABB;

import org.Azkerash.riftfall.justice.PrisonBunk;

import java.util.*;

/** Real bed occupancy, interruptible by nearby danger, with coordinated village guard shifts. */
public final class CivicRestGoal extends Goal {
    private static final net.minecraft.resources.ResourceLocation PATH_RANGE =
            net.minecraft.resources.ResourceLocation.parse("riftfall:rest_pathfinding");
    private static final Set<Mob> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private final PathfinderMob npc;
    private BlockPos bed;
    private boolean ticket;
    private int retry, route;

    public CivicRestGoal(PathfinderMob npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    public static boolean resting(Mob npc) {
        return ACTIVE.contains(npc);
    }

    public static boolean due(Mob npc) {
        boolean night = GuardShiftPolicy.night(npc.level().getDayTime());
        if (npc instanceof AssociationNpc staff && staff.isGuard()) {
            if (npc.level().getGameTime() >= npc.getPersistentData().getLong("GuardShiftCheck")
                    || !npc.getPersistentData().contains("GuardDayShift")) {
                var anchor = staff.home() == null ? npc.blockPosition() : staff.home();
                var start =
                        org.Azkerash.riftfall.construction.ArchitectProjects.start(
                                (ServerLevel) npc.level(), anchor);
                var area =
                        start.isValid()
                                ? AABB.of(start.getBoundingBox()).inflate(24)
                                : new AABB(anchor).inflate(96);
                var guards =
                        npc.level()
                                .getEntitiesOfClass(
                                        AssociationNpc.class,
                                        area,
                                        guard -> guard.isAlive() && guard.isGuard());
                var day = GuardShiftPolicy.dayShift(guards.stream().map(Entity::getUUID).toList());
                for (var guard : guards) {
                    guard.getPersistentData()
                            .putBoolean("GuardDayShift", day.contains(guard.getUUID()));
                    guard.getPersistentData()
                            .putLong("GuardShiftCheck", npc.level().getGameTime() + 200);
                }
            }
            return npc.getPersistentData().getBoolean("GuardDayShift") ? night : !night;
        }
        return night;
    }

    public static void maintain(Mob npc) {
        if (npc.level().isClientSide
                || npc.isNoAi()
                || npc.getPersistentData()
                        .hasUUID(org.Azkerash.riftfall.construction.binding.BlueprintBinding.KEY))
            return;
        // Sleeping animation patches can suspend goal evaluation. Wake independently of AI.
        if (npc.isSleeping() && (!due(npc) || !safe(npc))) npc.stopSleeping();
        if (resting(npc)) return;
        npc.getPersistentData().remove("CivicResting");
        if (!due(npc)) {
            if (npc.isSleeping()) npc.stopSleeping();
            releaseReservation(npc);
        }
    }

    public static void releaseReservation(Mob npc) {
        var saved = npc.getPersistentData();
        if (!(npc.level() instanceof ServerLevel level) || !saved.contains("CivicBed")) return;
        var dimension =
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.DIMENSION,
                        net.minecraft.resources.ResourceLocation.parse(
                                saved.getString("CivicBedDimension")));
        var bedLevel = level.getServer().getLevel(dimension);
        var pos = BlockPos.of(saved.getLong("CivicBed"));
        if (bedLevel != null
                && bedLevel.hasChunkAt(pos)
                && bedLevel.getPoiManager().existsAtPosition(PoiTypes.HOME, pos))
            bedLevel.getPoiManager().release(pos);
        saved.remove("CivicBed");
        saved.remove("CivicBedDimension");
    }

    private static boolean safe(Mob npc) {
        return npc.isAlive()
                && npc.getTarget() == null
                && !npc.isInWaterOrBubble()
                && npc.hurtTime == 0
                && (npc.getLastHurtByMob() == null
                        || npc.tickCount - npc.getLastHurtByMobTimestamp() > 200)
                && npc.level()
                        .getEntitiesOfClass(
                                Monster.class,
                                npc.getBoundingBox().inflate(12),
                                m -> m.isAlive() && npc.hasLineOfSight(m))
                        .isEmpty();
    }

    @Override
    public boolean canUse() {
        return npc.level() instanceof ServerLevel
                && due(npc)
                && safe(npc)
                && (!(npc instanceof net.minecraft.world.entity.npc.AbstractVillager merchant)
                        || merchant.getTradingPlayer() == null);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        ACTIVE.add(npc);
        var range =
                npc.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
        if (range != null) {
            range.removeModifier(PATH_RANGE);
            range.addTransientModifier(
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            PATH_RANGE,
                            64,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation
                                    .ADD_VALUE));
        }
        npc.getNavigation().setMaxVisitedNodesMultiplier(2);
        var saved = npc.getPersistentData();
        if (saved.contains("CivicBed")
                && saved.getString("CivicBedDimension")
                        .equals(npc.level().dimension().location().toString())) {
            bed = BlockPos.of(saved.getLong("CivicBed"));
            ticket = true;
        }
        npc.getNavigation().stop();
        if (npc instanceof VillageResident resident) {
            resident.getBrain().stopAll((ServerLevel) npc.level(), resident);
            resident.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            resident.getBrain().eraseMemory(MemoryModuleType.PATH);
        }
        retry = 0;
    }

    private boolean usable(BlockPos pos) {
        var level = npc.level();
        if (!level.hasChunkAt(pos)) return false;
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof BedBlock
                && !(state.getBlock() instanceof PrisonBunk)
                && (!state.getValue(BedBlock.OCCUPIED)
                        || npc.getSleepingPos().filter(pos::equals).isPresent());
    }

    @Override
    public void tick() {
        var level = (ServerLevel) npc.level();
        if (bed != null && !usable(bed)) release();
        if (bed == null && npc.tickCount >= retry) {
            retry = npc.tickCount + 100;
            if (npc instanceof VillageResident resident) {
                var home = resident.getBrain().getMemory(MemoryModuleType.HOME);
                if (home.isPresent()
                        && home.get().dimension() == level.dimension()
                        && usable(home.get().pos())) bed = home.get().pos();
            }
            if (bed == null) {
                var selected =
                        level.getPoiManager()
                                .take(
                                        p -> p.is(PoiTypes.HOME),
                                        (p, pos) -> {
                                            if (!usable(pos)) return false;
                                            var path = npc.getNavigation().createPath(pos, 1);
                                            return path != null && path.canReach();
                                        },
                                        npc.blockPosition(),
                                        64);
                if (selected.isPresent()) {
                    bed = selected.get();
                    ticket = true;
                    npc.getPersistentData().putLong("CivicBed", bed.asLong());
                    npc.getPersistentData()
                            .putString(
                                    "CivicBedDimension", level.dimension().location().toString());
                    if (npc instanceof VillageResident resident) {
                        resident.getBrain()
                                .setMemory(
                                        MemoryModuleType.HOME,
                                        GlobalPos.of(level.dimension(), bed));
                        ticket = false; // The household retains its own reserved bed across nights.
                        npc.getPersistentData().remove("CivicBed");
                        npc.getPersistentData().remove("CivicBedDimension");
                    }
                }
            }
        }
        if (bed == null) {
            npc.getPersistentData().putString("RoutineStatus", "no_bed");
            return;
        }
        npc.getPersistentData().putString("RoutineStatus", "resting");
        if (npc.isSleeping()) return;
        if (npc.distanceToSqr(bed.getX() + .5, bed.getY(), bed.getZ() + .5) < 4 && visible(bed)) {
            npc.getNavigation().stop();
            npc.startSleeping(bed);
        } else if (npc.tickCount >= route) {
            route = npc.tickCount + 20;
            if (!npc.getNavigation().moveTo(bed.getX() + .5, bed.getY(), bed.getZ() + .5, 1)) {
                release();
                retry = npc.tickCount + 100;
            }
        }
    }

    private boolean visible(BlockPos pos) {
        var hit =
                npc.level()
                        .clip(
                                new net.minecraft.world.level.ClipContext(
                                        npc.getEyePosition(),
                                        net.minecraft.world.phys.Vec3.atCenterOf(pos),
                                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        npc));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                || hit.getBlockPos().equals(pos);
    }

    private void release() {
        if (npc.isSleeping()) npc.stopSleeping();
        if (ticket && bed != null) {
            var pois = ((ServerLevel) npc.level()).getPoiManager();
            if (pois.existsAtPosition(PoiTypes.HOME, bed)) pois.release(bed);
        }
        bed = null;
        ticket = false;
        npc.getPersistentData().remove("CivicBed");
        npc.getPersistentData().remove("CivicBedDimension");
    }

    @Override
    public void stop() {
        release();
        npc.getNavigation().stop();
        ACTIVE.remove(npc);
        var range =
                npc.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
        if (range != null) range.removeModifier(PATH_RANGE);
        npc.getNavigation().setMaxVisitedNodesMultiplier(1);
        npc.getPersistentData().remove("RoutineStatus");
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
