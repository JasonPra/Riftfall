package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;

/**
 * A reward adapter owns currency/reputation policy; the shared service owns redemption receipts.
 */
public final class QuestRewards {
    public interface Grant {
        boolean canGrant();

        void grant();
    }

    public static boolean grantOnce(CompoundTag receipts, String id, Grant grant) {
        if (id.isBlank() || receipts.getBoolean(id) || !grant.canGrant()) {
            return false;
        }
        grant.grant();
        receipts.putBoolean(id, true);
        return true;
    }

    private QuestRewards() {}
}
