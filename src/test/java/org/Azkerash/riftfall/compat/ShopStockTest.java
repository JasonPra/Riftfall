package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.shop.ShopRules;

import org.junit.jupiter.api.Test;

import java.util.*;

class ShopStockTest {
    @Test
    void upgradesKeepExistingOffersAndAddUniqueStockWithinTheWireLimit() {
        var pool =
                java.util.stream.IntStream.range(0, 50)
                        .mapToObj(i -> new ShopRules.Candidate("entry:" + i, 10, 0, false))
                        .toList();
        var base = ShopRules.draw(pool, 0, ShopStock.capacity(4, 0), 123);
        for (int tier = 1; tier <= 3; tier++) {
            var expanded = ShopRules.draw(pool, 0, ShopStock.capacity(4, tier), 123);
            assertEquals(4 + 4 * tier, expanded.size());
            assertEquals(base, expanded.subList(0, base.size()));
            assertEquals(expanded.size(), new HashSet<>(expanded).size());
            assertTrue(expanded.size() <= ShopStock.MAX_OFFERS);
        }
        assertEquals(16, ShopStock.capacity(100, 100));
        assertEquals(1, ShopStock.capacity(-1, -1));
    }
}
