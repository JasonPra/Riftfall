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
    }

    @Override
    public void updateMotion(boolean considerInaction) {
        commonAggressiveMobUpdateMotion(considerInaction);
    }

    @Override
    public void setAIAsInfantry(boolean ranged) {
        if (original.role() == AssociationNpc.Role.GUARD) { super.setAIAsInfantry(ranged); }
    }
}
