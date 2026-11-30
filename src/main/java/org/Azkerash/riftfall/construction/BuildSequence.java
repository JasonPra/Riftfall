package org.Azkerash.riftfall.construction;

import java.util.*;

/** Stable blueprint indices: solo clockwise rings; teams work opposite X halves per layer. */
public final class BuildSequence {
    public record Cell(int x, int y, int z, int stage) {
        public Cell(int x, int y, int z) {
            this(x, y, z, 0);
        }
    }

    public static int[] order(List<Cell> cells, boolean team) {
        return order(cells, team, false);
    }

    public static int[] order(List<Cell> cells, boolean team, boolean descending) {
        if (cells.isEmpty()) return new int[0];
        int minX = cells.stream().mapToInt(Cell::x).min().orElse(0),
                maxX = cells.stream().mapToInt(Cell::x).max().orElse(0);
        int minZ = cells.stream().mapToInt(Cell::z).min().orElse(0),
                maxZ = cells.stream().mapToInt(Cell::z).max().orElse(0);
        double cx = (minX + maxX) / 2.0, cz = (minZ + maxZ) / 2.0;
        var indices = new ArrayList<Integer>();
        for (int i = 0; i < cells.size(); i++) indices.add(i);
        Comparator<Integer> compare =
                Comparator.<Integer>comparingInt(i -> cells.get(i).stage())
                        .thenComparingInt(i -> descending ? -cells.get(i).y() : cells.get(i).y());
        if (team)
            compare =
                    compare.thenComparingInt(i -> cells.get(i).z())
                            .thenComparingInt(i -> cells.get(i).x());
        else
            compare =
                    compare.thenComparingInt(
                                    i -> {
                                        var c = cells.get(i);
                                        return Math.min(
                                                Math.min(c.x() - minX, maxX - c.x()),
                                                Math.min(c.z() - minZ, maxZ - c.z()));
                                    })
                            .thenComparingDouble(
                                    i -> {
                                        var c = cells.get(i);
                                        return Math.atan2(c.z() - cz, c.x() - cx);
                                    })
                            .thenComparingInt(i -> cells.get(i).z())
                            .thenComparingInt(i -> cells.get(i).x());
        indices.sort(compare);
        return indices.stream().mapToInt(Integer::intValue).toArray();
    }

    public static int side(List<Cell> cells, int index) {
        int min = cells.stream().mapToInt(Cell::x).min().orElse(0),
                max = cells.stream().mapToInt(Cell::x).max().orElse(0);
        return cells.get(index).x() * 2 <= min + max ? 0 : 1;
    }

    private BuildSequence() {}
}
