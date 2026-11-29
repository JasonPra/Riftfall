package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.rank.RankTier;
import dev.kubas.playersystem.skill.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class ShopUpgradeCatalogTest {
    @Test
    void unownedCoinOnlySkillIsVisibleAndOwnedSkillDoesNotDuplicateIt() {
        var def =
                new SkillDefinition(
                                ExpandedStock.ID,
                                SkillKind.PASSIVE,
                                RankTier.G,
                                3,
                                0,
                                0,
                                0,
                                List.of(),
                                List.of(),
                                0,
                                Optional.empty(),
                                Optional.empty(),
                                false)
                        .withClassOnly(true);
        var defs = List.of(def);
        var ready = ShopUpgradeCatalog.learnable(List.of(), SkillState.EMPTY, defs);
        assertEquals(List.of(ExpandedStock.ID), ready.stream().map(r -> r.id()).toList());
        assertEquals(ready, ShopUpgradeCatalog.learnable(ready, SkillState.EMPTY, defs));
        assertEquals(0, def.treeCost());
        assertTrue(
                ShopUpgradeCatalog.learnable(
                                List.of(),
                                SkillState.EMPTY.withOwned(Map.of(ExpandedStock.ID, 1)),
                                defs)
                        .isEmpty());
        assertFalse(ShopUpgradeCatalog.isUpgrade(ExpandedStock.legacy(1)));
    }
}
