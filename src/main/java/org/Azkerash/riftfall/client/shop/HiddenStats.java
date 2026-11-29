package org.Azkerash.riftfall.client.shop;

import java.util.Locale;

public final class HiddenStats {
    private static double luck = Double.NaN;

    public static void accept(double value) {
        luck = value;
    }

    public static void clear() {
        luck = Double.NaN;
    }

    public static String luck() {
        return Double.isFinite(luck)
                ? String.format(Locale.ROOT, "%.2f", luck).replaceAll("\\.?0+$", "")
                : "…";
    }

    public static double value() {
        return luck;
    }

    private HiddenStats() {}
}
