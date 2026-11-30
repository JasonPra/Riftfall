package org.Azkerash.riftfall.compat.worldgen;

/** Remove isolated road bumps and constrain consecutive walking surfaces to one block. */
public final class RoadProfile {
    public static int[] smooth(int[] input) {
        int[] out = input.clone();
        for (int i = 1; i < input.length - 1; i++) {
            int[] neighborhood = {input[i - 1], input[i], input[i + 1]};
            java.util.Arrays.sort(neighborhood);
            out[i] = neighborhood[1];
        }
        for (int i = 1; i < out.length; i++) {
            out[i] = Math.clamp(out[i], out[i - 1] - 1, out[i - 1] + 1);
        }
        for (int i = out.length - 2; i >= 0; i--) {
            out[i] = Math.clamp(out[i], out[i + 1] - 1, out[i + 1] + 1);
        }
        return out;
    }

    private RoadProfile() {}
}
