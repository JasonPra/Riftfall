package org.Azkerash.riftfall.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/** Server-owned extension point for future player plots/homes; no ownership is invented here. */
public final class VillageProperty {
    private static final CopyOnWriteArrayList<BiPredicate<ServerLevel, BlockPos>> OWNED =
            new CopyOnWriteArrayList<>();

    public static void registerPlayerLand(BiPredicate<ServerLevel, BlockPos> provider) {
        OWNED.add(java.util.Objects.requireNonNull(provider));
    }

    public static boolean playerLand(ServerLevel level, BlockPos pos) {
        return OWNED.stream().anyMatch(p -> p.test(level, pos));
    }

    private VillageProperty() {}
}
