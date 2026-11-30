package org.Azkerash.riftfall.association;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.neoforged.neoforge.registries.*;

public final class AssociationEntities {
    public static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, "riftfall");
    public static final DeferredHolder<EntityType<?>, EntityType<AssociationNpc>> STAFF =
            TYPES.register(
                    "association_npc",
                    () ->
                            EntityType.Builder.of(AssociationNpc::new, MobCategory.CREATURE)
                                    .sized(.6f, 2f)
                                    .clientTrackingRange(8)
                                    .build("riftfall:association_npc"));

    public static final DeferredHolder<EntityType<?>, EntityType<VillageResident>> RESIDENT =
            TYPES.register(
                    "village_resident",
                    () ->
                            EntityType.Builder.of(VillageResident::new, MobCategory.MISC)
                                    .sized(.6f, 1.95f)
                                    .clientTrackingRange(10)
                                    .build("riftfall:village_resident"));
    public static final DeferredHolder<EntityType<?>, EntityType<WanderingMerchant>> MERCHANT =
            TYPES.register(
                    "wandering_merchant",
                    () ->
                            EntityType.Builder.of(WanderingMerchant::new, MobCategory.CREATURE)
                                    .sized(.6f, 1.95f)
                                    .clientTrackingRange(10)
                                    .build("riftfall:wandering_merchant"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChurchPriest>> PRIEST =
            TYPES.register(
                    "church_priest",
                    () ->
                            EntityType.Builder.of(ChurchPriest::new, MobCategory.CREATURE)
                                    .sized(.6f, 1.95f)
                                    .clientTrackingRange(10)
                                    .build("riftfall:church_priest"));

    private AssociationEntities() {}
}
