package org.Azkerash.riftfall.association;

import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.world.capabilities.entitypatch.*;

/** Keep the native village brain; Epic Fight supplies biped animation and damage reactions. */
public final class VillageResidentPatch extends HumanoidMobPatch<VillageResident> {
    public VillageResidentPatch(VillageResident resident) {
        super(resident, Factions.VILLAGER);
    }

    @Override
    protected void initAI() {}

    @Override
    public void setAIAsInfantry(boolean ranged) {}

    @Override
    public void initAnimator(Animator animator) {
        super.initAnimator(animator);
        commonAggresiveMobAnimatorInit(animator);
        NpcSprint.animations(animator);
        animator.addLivingAnimation(
                yesman.epicfight.api.animation.LivingMotions.SLEEP,
                yesman.epicfight.gameasset.Animations.BIPED_SLEEPING);
    }

    @Override
    public void updateMotion(boolean inaction) {
        if (original.isSleeping() && original.isAlive()) {
            currentLivingMotion = yesman.epicfight.api.animation.LivingMotions.SLEEP;
            currentCompositeMotion = yesman.epicfight.api.animation.LivingMotions.NONE;
        } else {
            commonMobUpdateMotion(inaction);
            if (NpcSprint.running(original, getEntityState().inaction()))
                currentLivingMotion = yesman.epicfight.api.animation.LivingMotions.RUN;
        }
    }
}
