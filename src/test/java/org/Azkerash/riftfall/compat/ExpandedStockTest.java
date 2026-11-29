package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.rank.Rank;
import dev.kubas.playersystem.shop.SkillShopRules;
import dev.kubas.playersystem.skill.SkillState;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.*;

class ExpandedStockTest {
    @Test
    void eachTierRequiresItsExactPlusGradeAndAnIncreasingPrice() {
        long previous = 1000;
        for (int tier = 1; tier <= 3; tier++) {
            int rank = Rank.parse(ExpandedStock.grade(tier)).orElseThrow().index();
            assertEquals(
                    SkillShopRules.Status.NEED_RANK.ordinal(),
                    ExpandedStock.offer(tier - 1, rank - 1).status());
            assertEquals(
                    SkillShopRules.Status.BUYABLE.ordinal(),
                    ExpandedStock.offer(tier - 1, rank).status());
            assertTrue(ExpandedStock.price(tier) > previous);
            previous = ExpandedStock.price(tier);
        }
        assertEquals(1656, ExpandedStock.price(1));
        assertNull(ExpandedStock.offer(3, 999));
    }

    @Test
    void oldPurchasesMigrateWithoutDuplicatingOrDowngradingExistingProgress() {
        var unrelated = ResourceLocation.parse("player_system:system_storage");
        for (int tier = 1; tier <= 3; tier++) {
            var old =
                    SkillState.EMPTY
                            .withSkillPoints(17)
                            .withOwned(Map.of(ExpandedStock.legacy(tier), 1, unrelated, 2));
            var migrated =
                    ExpandedStock.migrated(
                            old.withPinned(List.of(ExpandedStock.legacy(tier)))
                                    .withSeen(List.of(ExpandedStock.legacy(tier))));
            assertEquals(List.of(ExpandedStock.ID), migrated.pinned());
            assertEquals(List.of(ExpandedStock.ID), migrated.seen());
            assertEquals(tier, migrated.level(ExpandedStock.ID));
            assertEquals(2, migrated.level(unrelated));
            assertEquals(17, migrated.skillPoints());
            assertEquals(2, migrated.owned().size());
            assertSame(migrated, ExpandedStock.migrated(migrated));
        }
        var both =
                SkillState.EMPTY.withOwned(
                        Map.of(
                                ExpandedStock.ID,
                                3,
                                ExpandedStock.legacy(1),
                                1,
                                ExpandedStock.legacy(2),
                                1));
        assertEquals(Map.of(ExpandedStock.ID, 3), ExpandedStock.migrated(both).owned());
    }
}
