package org.Azkerash.riftfall.compat.settlement;

import java.util.Collection;

/**
 * Full-footprint support and clearance; never approves a shelf just because its center is sound.
 */
public final class TerrainRules {
    public enum Cell {
        CLEAR,
        GROUND,
        BLOCKED,
        FLUID
    }

    public record Column(int x, int z) {}

    @FunctionalInterface
    public interface Sampler {
        Cell at(int x, int y, int z);
    }

    public static boolean fits(
            Collection<Column> footprint, int base, int height, int depth, Sampler sampler) {
        if (footprint.isEmpty()) {
            return false;
        }
        for (var col : footprint) {
            boolean supported = false;
            for (int down = 0; down <= depth; down++) {
                Cell cell = sampler.at(col.x(), base - down, col.z());
                if (cell == Cell.GROUND) {
                    supported = true;
                    break;
                }
                if (cell != Cell.CLEAR) {
                    return false;
                }
            }
            if (!supported) {
                return false;
            }
            for (int up = 1; up <= height; up++) {
                if (sampler.at(col.x(), base + up, col.z()) != Cell.CLEAR) {
                    return false;
                }
            }
        }
        return true;
    }

    private TerrainRules() {}
}
