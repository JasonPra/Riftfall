package org.Azkerash.riftfall.client.shop;

import java.util.Locale;

public final class HiddenStats {
    private static double luck = Double.NaN;
    private static double equipmentWeight = Double.NaN;

    public static void accept(double value) {
        luck = value;
    }

    public static void accept(double value, double weight) {
        luck = value;
        equipmentWeight = weight;
    }

    public static double equipmentWeight() {
        return equipmentWeight;
    }

    public static String equipment() {
        return Double.isFinite(equipmentWeight)
                ? String.format(Locale.ROOT, "%.1f", equipmentWeight).replaceAll("\\.?0+$", "")
                : "…";
    }

    public static void clear() {
        luck = Double.NaN;
        equipmentWeight = Double.NaN;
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
