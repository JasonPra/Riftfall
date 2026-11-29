package org.Azkerash.riftfall.client.shop;

import static org.junit.jupiter.api.Assertions.*;

import dev.kubas.playersystem.data.ShopView;

import org.junit.jupiter.api.Test;

import java.util.*;

class ShopScrollTest {
    private List<ShopView.Offer> offers(int count, int left) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> new ShopView.Offer("entry:" + i, "item.test", 1, 100, left))
                .toList();
    }

    @Test
    void everyOfferCanBeReachedAndPurchaseUpdatesKeepScrollPosition() {
        ShopScroll.reset();
        var offers = offers(16, 1);
        var seen = new HashSet<String>();
        for (int i = 0; i < 30; i++) {
            ShopScroll.visible(offers).forEach(o -> seen.add(o.entry()));
            ShopScroll.scroll(-1, 16);
        }
        assertEquals(16, seen.size());
        assertEquals("entry:15", ShopScroll.visible(offers).getLast().entry());
        assertEquals(12, ShopScroll.offset());
        ShopScroll.visible(offers(16, 0));
        assertEquals(12, ShopScroll.offset());
        for (int i = 0; i < 30; i++) {
            ShopScroll.scroll(1, 16);
        }
        assertEquals(0, ShopScroll.offset());
    }

    @Test
    void changedStockResetsAndShortListsStayWithinBounds() {
        ShopScroll.reset();
        ShopScroll.visible(offers(16, 1));
        ShopScroll.scroll(-1, 16);
        ShopScroll.visible(offers(2, 1));
        assertEquals(0, ShopScroll.offset());
        ShopScroll.scroll(-1, 2);
        assertEquals(0, ShopScroll.offset());
        assertTrue(ShopScroll.visible(List.of()).isEmpty());
    }
}
