package org.Azkerash.riftfall.territory;

import java.util.*;

/** Immutable chunk borders, usable for a village, an irregular territory or a future nation. */
public record RegionShape(Set<Long> border, Set<Long> dependencies) {
    public RegionShape {
        border = Set.copyOf(border);
        dependencies = Set.copyOf(dependencies);
    }

    public boolean contains(long chunk) {
        return border.contains(chunk);
    }

    public Set<Long> loaded() {
        var result = new HashSet<>(border);
        result.addAll(dependencies);
        return Set.copyOf(result);
    }

    public static long chunk(int x, int z) {
        return (long) x & 0xffffffffL | ((long) z & 0xffffffffL) << 32;
    }

    public static Set<Long> rectangle(int minBlockX, int minBlockZ, int maxBlockX, int maxBlockZ) {
        if (maxBlockX < minBlockX || maxBlockZ < minBlockZ)
            throw new IllegalArgumentException("Inverted region");
        var result = new HashSet<Long>();
        for (int x = Math.floorDiv(minBlockX, 16); x <= Math.floorDiv(maxBlockX, 16); x++)
            for (int z = Math.floorDiv(minBlockZ, 16); z <= Math.floorDiv(maxBlockZ, 16); z++)
                result.add(chunk(x, z));
        return result;
    }

    public static Set<Long> active(Collection<RegionShape> regions, Set<Long> players) {
        var result = new HashSet<Long>();
        for (var region : regions)
            if (players.stream().anyMatch(region::contains)) result.addAll(region.loaded());
        return result;
    }
}
