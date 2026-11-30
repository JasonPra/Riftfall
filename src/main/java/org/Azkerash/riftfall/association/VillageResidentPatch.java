package org.Azkerash.riftfall.association;

import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.world.capabilities.entitypatch.*;

/** Epic Fight biped animation and damage reactions for residents with profession routines. */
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
