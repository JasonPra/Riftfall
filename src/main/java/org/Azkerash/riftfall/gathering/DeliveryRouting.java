package org.Azkerash.riftfall.gathering;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.quest.QuestProviders;

/** Couriers can register per-request coverage; busy/unavailable couriers must return false. */
public final class DeliveryRouting {
    private static final java.util.List<
                    java.util.function.BiPredicate<VillageResident, QuestProviders.SupplyOffer>>
            PREFERRED = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void registerPreferred(
            java.util.function.BiPredicate<VillageResident, QuestProviders.SupplyOffer> coverage) {
        PREFERRED.add(java.util.Objects.requireNonNull(coverage));
    }

    static boolean fallbackAllowed(VillageResident worker, QuestProviders.SupplyOffer offer) {
        return PREFERRED.stream().noneMatch(p -> p.test(worker, offer));
    }

    private DeliveryRouting() {}
}
