package org.Azkerash.riftfall.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.WebBlock;

/** Cobwebs have no collision shape, so check blocks intersecting the actual body. */
public final class WebDodgeRestriction {
    public static boolean webbed(Entity entity) {
        return entity.level()
                .getBlockStatesIfLoaded(entity.getBoundingBox().deflate(1.0E-5))
                .anyMatch(state -> state.getBlock() instanceof WebBlock);
    }

    private WebDodgeRestriction() {}
}
