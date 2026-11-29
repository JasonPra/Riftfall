package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.rank.RankTier;
import dev.kubas.playersystem.skill.*;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.*;

class ShopUpgradeCatalogTest {
    private ResourceLocation id(int tier) {
        return ResourceLocation.parse("riftfall:expanded_shop_" + tier);
    }

    private SkillDefinition definition(int tier) {
        return new SkillDefinition(
                        id(tier),
                        SkillKind.PASSIVE,
                        RankTier.G,
                        1,
                        0,
                        0,
                        0,
                        List.of(),
                        tier == 1 ? List.of() : List.of(id(tier - 1)),
                        0,
                        Optional.empty(),
                        Optional.empty(),
                        false)
                .withClassOnly(true);
    }

    @Test
    void existingCharactersSeeCoinOnlyUpgradesAndAdvanceAfterBuying() {
        var defs = List.of(definition(1), definition(2), definition(3));
        var state = SkillState.EMPTY.withSkillPoints(100);
        var ready = ShopUpgradeCatalog.learnable(List.of(), state, defs);
        assertEquals(List.of(id(1)), ready.stream().map(row -> row.id()).toList());
        assertEquals(0, defs.getFirst().treeCost());
        assertTrue(defs.getFirst().classOnly());
        var locked = ShopUpgradeCatalog.locked(List.of(), state, defs);
        assertEquals(2, locked.size());
        assertEquals(List.of(id(1)), locked.getFirst().reason().ids());
        state = state.withOwned(Map.of(id(1), 1));
        assertEquals(
                List.of(id(2)),
                ShopUpgradeCatalog.learnable(List.of(), state, defs).stream()
                        .map(row -> row.id())
                        .toList());
        assertEquals(
                List.of(id(3)),
                ShopUpgradeCatalog.locked(List.of(), state, defs).stream()
                        .map(row -> row.id())
                        .toList());
        assertEquals(ready, ShopUpgradeCatalog.learnable(ready, SkillState.EMPTY, defs));
        assertFalse(ShopUpgradeCatalog.isUpgrade(ResourceLocation.parse("other:expanded_shop_1")));
        assertFalse(
                ShopUpgradeCatalog.isUpgrade(ResourceLocation.parse("riftfall:expanded_shop_4")));
    }
}
