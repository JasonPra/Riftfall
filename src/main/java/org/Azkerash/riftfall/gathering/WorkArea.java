package org.Azkerash.riftfall.gathering;

/** Forestry permits cover the marker's chunk and five chunks in each direction. */
public record WorkArea(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public static final int RADIUS = 5, SCAN_BUDGET = 96;

    public static WorkArea forest(int chunkX, int chunkZ, int bottom, int top) {
        return new WorkArea(
                (chunkX - RADIUS) * 16,
                bottom,
                (chunkZ - RADIUS) * 16,
                (chunkX + RADIUS + 1) * 16 - 1,
                top,
                (chunkZ + RADIUS + 1) * 16 - 1);
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public int width() {
        return maxX - minX + 1;
    }

    public int depth() {
        return maxZ - minZ + 1;
    }

    /**
     * A complete coprime traversal, beginning near home instead of repeatedly checking one edge.
     */
    public int column(long cursor, int start) {
        return Math.floorMod(start + cursor * 7919L, width() * depth());
    }
}
