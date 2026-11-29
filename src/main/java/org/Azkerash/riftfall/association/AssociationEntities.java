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

    private AssociationEntities() {}
}
