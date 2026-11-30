package org.Azkerash.riftfall.economy;

/** Coin denomination and bounded stock pressure, shared by client quotes and server settlement. */
public final class TradePricing {
    public static final int COINS_PER_EMERALD = 10;

    public static long quote(int emeralds, int stock, int target, boolean merchantBuying) {
        if (emeralds <= 0) {
            return 0;
        }
        double supply = Math.clamp((double) stock / Math.max(1, target), 0, 2);
        double multiplier = 1.5 - .5 * supply;
        return Math.max(1, Math.round((long) emeralds * COINS_PER_EMERALD * multiplier));
    }

    private TradePricing() {}
}
