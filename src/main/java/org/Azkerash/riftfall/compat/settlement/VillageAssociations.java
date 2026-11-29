package org.Azkerash.riftfall.compat.settlement;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.*;

import org.Azkerash.riftfall.mixin.VillagePoolElementAccess;

import java.util.*;

/** A street-connected Association center for inhabited vanilla villages on supported terrain. */
public final class VillageAssociations {
    public static final Set<String> STYLES =
            Set.of("plains", "desert", "savanna", "taiga", "snowy");

    public static Optional<String> style(ResourceLocation pool) {
        if (pool == null || !pool.getNamespace().equals("minecraft")) {
            return Optional.empty();
        }
        var parts = pool.getPath().split("/");
        return parts.length == 3
                        && parts[0].equals("village")
                        && parts[2].equals("town_centers")
                        && STYLES.contains(parts[1])
                ? Optional.of(parts[1])
                : Optional.empty();
    }

    public static ResourceLocation id(String style) {
        return ResourceLocation.fromNamespaceAndPath(
                "riftfall", "village/" + style + "/association");
    }

    public static boolean isHall(ResourceLocation id) {
        return id.getNamespace().equals("riftfall")
                && STYLES.stream().anyMatch(s -> id.equals(id(s)));
    }

    public static boolean isHall(StructurePoolElement element) {
        return element instanceof SinglePoolElement single
                && ((VillagePoolElementAccess) single)
                        .riftfall$template()
                        .left()
                        .filter(VillageAssociations::isHall)
                        .isPresent();
    }

    public static StructurePoolElement element(String style) {
        return StructurePoolElement.single(id(style).toString())
                .apply(StructureTemplatePool.Projection.RIGID);
    }

    private VillageAssociations() {}
}
