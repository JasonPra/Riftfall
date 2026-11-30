package org.Azkerash.riftfall.association;

import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.world.capabilities.entitypatch.*;

public final class WanderingMerchantPatch extends HumanoidMobPatch<WanderingMerchant> {
    public WanderingMerchantPatch(WanderingMerchant merchant) {
        super(merchant, Factions.VILLAGER);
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
            return;
        }
        commonMobUpdateMotion(inaction);
        if (NpcSprint.running(original, getEntityState().inaction()))
            currentLivingMotion = yesman.epicfight.api.animation.LivingMotions.RUN;
    }
}
