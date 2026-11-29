package org.Azkerash.riftfall.client.shop;

import dev.kubas.playersystem.data.ShopView;

import java.util.List;

public final class ShopScroll {
    public static final int VISIBLE = 4;
    private static List<String> entries = List.of();
    private static int offset;

    public static List<ShopView.Offer> visible(List<ShopView.Offer> offers) {
        var ids = offers.stream().map(ShopView.Offer::entry).toList();
        if (!entries.equals(ids)) {
            entries = ids;
            offset = 0;
        }
        offset = clamp(offset, offers.size());
        return offers.subList(offset, Math.min(offset + VISIBLE, offers.size()));
    }

    public static int clamp(int offset, int count) {
        return Math.clamp(offset, 0, Math.max(0, count - VISIBLE));
    }

    public static void scroll(double delta, int count) {
        offset = clamp(offset + (delta < 0 ? 1 : -1), count);
    }

    public static void setOffset(int value, int count) {
        offset = clamp(value, count);
    }

    public static int offset() {
        return offset;
    }

    public static void reset() {
        entries = List.of();
        offset = 0;
    }

    private ShopScroll() {}
}
