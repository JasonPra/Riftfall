package org.Azkerash.riftfall.client.shop;

/** Panel-space geometry shared by the scrollbar drawing and pointer input. */
public final class ShopScrollbar {
    public static final double X = 3.80, WIDTH = .065, TOP = .92, HEIGHT = 1.16;

    public static double thumbHeight(int count) {
        return HEIGHT * Math.min(1, (double) ShopScroll.VISIBLE / Math.max(1, count));
    }

    public static double thumbTop(int count) {
        int limit = Math.max(0, count - ShopScroll.VISIBLE);
        return TOP + (limit == 0 ? 0 : (HEIGHT - thumbHeight(count)) * ShopScroll.offset() / limit);
    }

    public static boolean contains(double x, double y, int count) {
        return count > ShopScroll.VISIBLE
                && x >= X - .015
                && x <= X + WIDTH + .015
                && y >= TOP
                && y <= TOP + HEIGHT;
    }

    public static int offsetAt(double pointerY, double grabOffset, int count) {
        double travel = HEIGHT - thumbHeight(count);
        if (travel <= 0) {
            return 0;
        }
        double fraction = Math.clamp((pointerY - TOP - grabOffset) / travel, 0, 1);
        return (int) Math.round(fraction * Math.max(0, count - ShopScroll.VISIBLE));
    }

    private ShopScrollbar() {}
}
