package org.Azkerash.riftfall.association;

import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.world.capabilities.entitypatch.*;

/**
 * A standard biped combatant: native weapon colliders, reactions and synchronized attack motions.
 */
public final class AssociationCombatPatch extends HumanoidMobPatch<AssociationNpc> {
    public AssociationCombatPatch(AssociationNpc npc) {
        super(npc, Factions.VILLAGER);
    }

    @Override
    public void initAnimator(Animator animator) {
        super.initAnimator(animator);
        commonAggresiveMobAnimatorInit(animator);
        NpcSprint.animations(animator);
        animator.addLivingAnimation(
                yesman.epicfight.api.animation.LivingMotions.BLOCK,
                yesman.epicfight.gameasset.Animations.BIPED_BLOCK);
    }

    @Override
    public void updateMotion(boolean considerInaction) {
        if (original.isSleeping() && original.isAlive()) {
            currentLivingMotion = yesman.epicfight.api.animation.LivingMotions.SLEEP;
            currentCompositeMotion = yesman.epicfight.api.animation.LivingMotions.NONE;
            return;
        }
        commonAggressiveMobUpdateMotion(considerInaction);
        if (NpcSprint.running(original, getEntityState().inaction()))
            currentLivingMotion = yesman.epicfight.api.animation.LivingMotions.RUN;
        if (GuardSkills.blocking(original) && !getEntityState().inaction())
            currentCompositeMotion = yesman.epicfight.api.animation.LivingMotions.BLOCK;
    }

    @Override
    public yesman.epicfight.api.utils.AttackResult tryHurt(
            net.minecraft.world.damagesource.DamageSource source, float amount) {
        return GuardSkills.defend(this, source, super.tryHurt(source, amount));
    }

    @Override
    public void setAIAsInfantry(boolean ranged) {
        if (original.role() == AssociationNpc.Role.GUARD) {
            super.setAIAsInfantry(ranged);
        }
    }
}
