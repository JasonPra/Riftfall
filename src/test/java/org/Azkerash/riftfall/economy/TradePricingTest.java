package org.Azkerash.riftfall.economy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TradePricingTest {
    @Test
    void shortagesRaisePricesAndSurplusesLowerThem() {
        assertEquals(150, TradePricing.quote(10, 0, 40, false));
        assertEquals(100, TradePricing.quote(10, 40, 40, false));
        assertEquals(50, TradePricing.quote(10, 80, 40, false));
        assertEquals(50, TradePricing.quote(10, 800, 40, false));
    }

    @Test
    void demandChangesBothPurchasesAndSales() {
        for (boolean buying : new boolean[] {false, true}) {
            assertTrue(
                    TradePricing.quote(8, 1, 32, buying) > TradePricing.quote(8, 64, 32, buying));
        }
    }

    @Test
    void barterAndLowDenominationsRemainValid() {
        assertEquals(0, TradePricing.quote(0, 0, 0, false));
        assertEquals(5, TradePricing.quote(1, 100, 1, true));
        assertTrue(TradePricing.quote(Integer.MAX_VALUE, 0, 1, true) > Integer.MAX_VALUE);
    }
}
