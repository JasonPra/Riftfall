package org.Azkerash.riftfall.association;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Regional population weights are a worldbuilding approximation, never a forced uniform palette.
 */
public final class RegionalAppearance {
    public enum Region {
        COLD,
        TEMPERATE,
        SUNNY
    }

    public static int skin(int seed, Region region) {
        int[] weights =
                switch (region) {
                    case COLD -> new int[] {36, 28, 18, 10, 6, 2};
                    case TEMPERATE -> new int[] {8, 16, 26, 26, 16, 8};
                    case SUNNY -> new int[] {2, 6, 10, 18, 28, 36};
                };
        int roll =
                new java.util.Random(Integer.toUnsignedLong(seed) * 0xBF58476D1CE4E5B9L)
                        .nextInt(100);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) {
                return i;
            }
        }
        return 5;
    }

    public static int eyes(int seed, Region region) {
        int[] weights =
                switch (region) {
                    case COLD -> new int[] {24, 20, 14, 12, 18, 12};
                    case TEMPERATE -> new int[] {18, 18, 20, 16, 12, 16};
                    case SUNNY -> new int[] {12, 12, 24, 14, 10, 28};
                };
        int roll =
                new java.util.Random(
                                Integer.toUnsignedLong(seed ^ 0x243F6A88) * 0x9E3779B97F4A7C15L)
                        .nextInt(100);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) {
                return i;
            }
        }
        return 5;
    }

    public static AssociationAppearance at(Level level, BlockPos pos, int seed) {
        var biome = level.getBiome(pos);
        float temperature = biome.value().getBaseTemperature();
        Region region =
                temperature <= .2
                        ? Region.COLD
                        : temperature >= 1.2 || biome.is(net.minecraft.tags.BiomeTags.IS_JUNGLE)
                                ? Region.SUNNY
                                : Region.TEMPERATE;
        var base = AssociationAppearance.seeded(seed);
        return new AssociationAppearance(
                base.female(), skin(seed, region), eyes(seed, region), base.hair());
    }

    private RegionalAppearance() {}
}
