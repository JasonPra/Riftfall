package org.Azkerash.riftfall.association;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.CrossbowItem;

import java.util.*;

/** A recruited ranger physically returns to its post for actual ammunition. */
final class GuardResupplyGoal extends Goal {
    private final AssociationNpc npc;
    private BlockPos post;

    GuardResupplyGoal(AssociationNpc npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.role() != AssociationNpc.Role.RANGER
                || !npc.getOffhandItem().isEmpty()
                || CrossbowItem.isCharged(npc.getMainHandItem())
                || !npc.getPersistentData().contains("GuardPost")
                || !npc.level()
                        .dimension()
                        .location()
                        .toString()
                        .equals(npc.getPersistentData().getString("GuardPostDimension")))
            return false;
        post = BlockPos.of(npc.getPersistentData().getLong("GuardPost"));
        if (!npc.level().hasChunkAt(post)
                || !(npc.level().getBlockEntity(post) instanceof GuardArmory chest)) return false;
        for (int i = 0; i < chest.getContainerSize(); i++)
            if (chest.getItem(i).is(net.minecraft.tags.ItemTags.ARROWS)) return true;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        if (npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(post)) > 9) {
            npc.getNavigation().moveTo(post.getX() + .5, post.getY(), post.getZ() + .5, 1.2);
            return;
        }
        npc.getNavigation().stop();
        if (!(npc.level().getBlockEntity(post) instanceof GuardArmory chest)) return;
        for (int i = 0; i < chest.getContainerSize(); i++)
            if (chest.getItem(i).is(net.minecraft.tags.ItemTags.ARROWS)) {
                var stack = chest.getItem(i);
                npc.setItemSlot(EquipmentSlot.OFFHAND, stack.split(Math.min(64, stack.getCount())));
                chest.setChanged();
                break;
            }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }
}
