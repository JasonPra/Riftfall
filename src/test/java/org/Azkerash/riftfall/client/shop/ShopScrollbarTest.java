package org.Azkerash.riftfall.client.shop;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ShopScrollbarTest {
    @Test
    void thumbRepresentsVisibleStockAndTracksBothEnds() {
        ShopScroll.reset();
        assertFalse(ShopScrollbar.contains(ShopScrollbar.X, ShopScrollbar.TOP, 4));
        for (int count : new int[] {8, 12, 16}) {
            assertEquals(ShopScrollbar.HEIGHT * 4 / count, ShopScrollbar.thumbHeight(count), 1e-8);
            ShopScroll.setOffset(0, count);
            assertEquals(ShopScrollbar.TOP, ShopScrollbar.thumbTop(count), 1e-8);
            ShopScroll.setOffset(count - 4, count);
            assertEquals(
                    ShopScrollbar.TOP + ShopScrollbar.HEIGHT,
                    ShopScrollbar.thumbTop(count) + ShopScrollbar.thumbHeight(count),
                    1e-8);
        }
        ShopScroll.reset();
    }

    @Test
    void draggingPreservesGrabPointClampsAndReachesEveryOffer() {
        int count = 16;
        double grab = ShopScrollbar.thumbHeight(count) / 3;
        for (int offset = 0; offset <= count - 4; offset++) {
            ShopScroll.setOffset(offset, count);
            assertEquals(
                    offset,
                    ShopScrollbar.offsetAt(ShopScrollbar.thumbTop(count) + grab, grab, count));
        }
        assertEquals(0, ShopScrollbar.offsetAt(-100, grab, count));
        assertEquals(12, ShopScrollbar.offsetAt(100, grab, count));
        assertEquals(0, ShopScrollbar.offsetAt(1, 0, 4));
        ShopScroll.reset();
    }
}
