package org.Azkerash.riftfall.association;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.gameasset.Animations;

/** Shared human locomotion: urgency chooses sprinting; ordinary village life keeps walking. */
@EventBusSubscriber(modid = "riftfall")
public final class NpcSprint {
    public static boolean choose(
            boolean navigating,
            boolean danger,
            boolean urgent,
            boolean blocked,
            boolean exhausted) {
        return navigating && (danger || urgent) && !blocked && !exhausted;
    }

    public static void animations(Animator animator) {
        animator.addLivingAnimation(LivingMotions.RUN, Animations.BIPED_RUN);
        animator.addLivingAnimation(LivingMotions.SLEEP, Animations.BIPED_SLEEPING);
    }

    public static boolean running(Mob npc, boolean inaction) {
        return npc.isAlive()
                && !npc.isSleeping()
                && npc.isSprinting()
                && !inaction
                && (npc.getDeltaMovement().horizontalDistanceSqr() > .0001
                        || npc.walkAnimation.speed() > .01);
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob npc)
                || npc.level().isClientSide
                || !(npc instanceof ResidentAppearance || npc instanceof AssociationNpc)) return;
        if (npc instanceof AssociationNpc guard && guard.isGuard()) GuardSkills.install(guard);
        boolean panic =
                npc.getBrain().hasMemoryValue(MemoryModuleType.IS_PANICKING)
                        || npc.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY);
        var target = npc.getTarget();
        boolean pursuit =
                npc instanceof AssociationNpc guard
                        && guard.isGuard()
                        && target != null
                        && target.isAlive()
                        && npc.distanceToSqr(target) > 9;
        boolean urgent =
                npc.getMoveControl().getSpeedModifier() > 1.05
                        || npc.getPersistentData().getLong("NpcUrgentUntil")
                                > npc.level().getGameTime();
        var patch =
                yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(
                        npc,
                        yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch.class);
        boolean blocked =
                npc.isNoAi()
                        || !npc.isAlive()
                        || npc.isSleeping()
                        || npc.isUsingItem()
                        || DoorYieldGoal.waiting(npc)
                        || patch != null && patch.getEntityState().inaction()
                        || npc instanceof ChurchPriest priest
                                && (priest.isCasting() || priest.isDrinkingPotion());
        boolean run =
                choose(
                        !npc.getNavigation().isDone(),
                        panic || pursuit,
                        urgent,
                        blocked,
                        org.Azkerash.riftfall.stamina.MobStamina.panting(npc));
        if (run && !org.Azkerash.riftfall.stamina.MobStamina.sprintAllowed(npc)) run = false;
        if (npc.isSprinting() != run) npc.setSprinting(run);
    }

    private NpcSprint() {}
}
