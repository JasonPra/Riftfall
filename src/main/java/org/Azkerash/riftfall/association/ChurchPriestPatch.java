package org.Azkerash.riftfall.association;

import yesman.epicfight.api.animation.*;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.*;

/** Keep Iron's support, spellcasting and retaliation goals; Epic Fight only supplies the rig. */
public final class ChurchPriestPatch extends HumanoidMobPatch<ChurchPriest> {
    public ChurchPriestPatch(ChurchPriest priest) {
        super(priest, Factions.VILLAGER);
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
        animator.addLivingAnimation(LivingMotions.SPELLCAST, Animations.EVOKER_CAST_SPELL);
        animator.addLivingAnimation(LivingMotions.DRINK, Animations.BIPED_DRINK);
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
            currentLivingMotion = LivingMotions.RUN;
        if (original.isAlive() && !state.inaction()) {
            if (original.isDrinkingPotion()) {
                currentCompositeMotion = LivingMotions.DRINK;
            } else if (original.isCasting()) {
                currentCompositeMotion = LivingMotions.SPELLCAST;
            }
        }
    }
}
