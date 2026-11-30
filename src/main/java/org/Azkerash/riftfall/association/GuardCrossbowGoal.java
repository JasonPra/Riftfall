package org.Azkerash.riftfall.association;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.*;

import java.util.EnumSet;

/**
 * Vanilla crossbow charging/projectiles with stand-off range; retreat goals have higher priority.
 */
public final class GuardCrossbowGoal extends Goal {
    private final AssociationNpc npc;
    private int cooldown;

    public GuardCrossbowGoal(AssociationNpc npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return npc.role() == AssociationNpc.Role.RANGER
                && npc.getTarget() != null
                && npc.getTarget().isAlive()
                && npc.getMainHandItem().getItem() instanceof CrossbowItem
                && (CrossbowItem.isCharged(npc.getMainHandItem())
                        || !npc.getProjectile(npc.getMainHandItem()).isEmpty());
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        var target = npc.getTarget();
        if (target == null) {
            return;
        }
        npc.getLookControl().setLookAt(target, 30, 30);
        double distance = npc.distanceToSqr(target);
        boolean visible = npc.getSensing().hasLineOfSight(target);
        if (distance > 22 * 22 || !visible) {
            if (distance > 8 * 8) {
                npc.getNavigation().moveTo(target, 1);
            }
            return;
        }
        npc.getNavigation().stop();
        var weapon = npc.getMainHandItem();
        if (npc.isUsingItem()) {
            if (npc.getTicksUsingItem() >= CrossbowItem.getChargeDuration(weapon, npc)) {
                npc.releaseUsingItem();
                npc.setChargingCrossbow(false);
                cooldown = 20;
            }
            return;
        }
        if (CrossbowItem.isCharged(weapon)) {
            if (cooldown-- <= 0 && distance >= 6 * 6) {
                npc.performRangedAttack(target, 1);
                cooldown = 30;
            }
        } else {
            npc.startUsingItem(InteractionHand.MAIN_HAND);
            npc.setChargingCrossbow(true);
        }
    }

    @Override
    public void stop() {
        npc.stopUsingItem();
        npc.setChargingCrossbow(false);
        npc.getNavigation().stop();
    }
}
