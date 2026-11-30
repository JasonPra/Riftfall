package org.Azkerash.riftfall.association;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;

import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.schedule.Activity;

import java.util.Optional;

/** Profession and household behavior, without bell meetings, gossip or social wandering. */
public final class ResidentRoutine {
    public static void configure(VillageResident npc, Brain<Villager> brain) {
        var profession = npc.getVillagerData().getProfession();
        brain.addActivity(
                Activity.CORE,
                ImmutableList.of(
                        Pair.of(0, new Swim(.8F)),
                        Pair.of(0, InteractWithDoor.create()),
                        Pair.of(0, new LookAtTargetSink(45, 90)),
                        Pair.of(0, new VillagerPanicTrigger()),
                        Pair.of(0, SetRaidStatus.create()),
                        Pair.of(
                                0,
                                ValidateNearbyPoi.create(
                                        profession.heldJobSite(), MemoryModuleType.JOB_SITE)),
                        Pair.of(
                                0,
                                ValidateNearbyPoi.create(
                                        profession.acquirableJobSite(),
                                        MemoryModuleType.POTENTIAL_JOB_SITE)),
                        Pair.of(1, new MoveToTargetSink()),
                        Pair.of(2, PoiCompetitorScan.create()),
                        Pair.of(3, new LookAndFollowTradingPlayerSink(.5F)),
                        Pair.of(
                                6,
                                AcquirePoi.create(
                                        profession.acquirableJobSite(),
                                        MemoryModuleType.JOB_SITE,
                                        MemoryModuleType.POTENTIAL_JOB_SITE,
                                        true,
                                        Optional.empty())),
                        Pair.of(7, new GoToPotentialJobSite(.5F)),
                        Pair.of(8, YieldJobSite.create(.5F)),
                        Pair.of(
                                10,
                                AcquirePoi.create(
                                        p ->
                                                p.is(
                                                        net.minecraft.world.entity.ai.village.poi
                                                                .PoiTypes.HOME),
                                        MemoryModuleType.HOME,
                                        false,
                                        Optional.empty())),
                        Pair.of(10, AssignProfessionFromJobSite.create()),
                        Pair.of(10, ResetProfession.create())));
        var work =
                ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Villager>>>builder();
        work.add(
                Pair.of(
                        2,
                        SetWalkTargetFromBlockMemory.create(
                                MemoryModuleType.JOB_SITE, .5F, 2, 100, 1200)));
        work.add(
                Pair.of(
                        5,
                        profession == VillagerProfession.FARMER
                                ? new WorkAtComposter()
                                : new WorkAtPoi()));
        work.add(Pair.of(10, new ShowTradesToPlayer(400, 1600)));
        if (profession == VillagerProfession.FARMER) {
            work.add(Pair.of(5, new HarvestFarmland()));
            work.add(Pair.of(6, new UseBonemeal()));
        }
        brain.addActivity(Activity.WORK, work.build());
        brain.addActivity(
                Activity.IDLE,
                ImmutableList.of(
                        Pair.of(
                                2,
                                SetWalkTargetFromBlockMemory.create(
                                        MemoryModuleType.HOME, .5F, 4, 150, 1200))));
        brain.addActivity(Activity.REST, ImmutableList.of());
        brain.addActivity(Activity.PANIC, VillagerGoalPackages.getPanicPackage(profession, .5F));
        brain.addActivity(Activity.HIDE, VillagerGoalPackages.getHidePackage(profession, .5F));
        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.setActiveActivityIfPossible(Activity.IDLE);
        brain.eraseMemory(MemoryModuleType.MEETING_POINT);
        brain.eraseMemory(MemoryModuleType.INTERACTION_TARGET);
    }

    public static void activity(VillageResident npc) {
        var brain = npc.getBrain();
        if (brain.isActive(Activity.PANIC) || brain.isActive(Activity.HIDE)) return;
        brain.setActiveActivityIfPossible(
                brain.hasMemoryValue(MemoryModuleType.JOB_SITE) && !npc.isBaby()
                        ? Activity.WORK
                        : Activity.IDLE);
    }

    private ResidentRoutine() {}
}
