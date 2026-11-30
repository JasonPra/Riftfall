package org.Azkerash.riftfall.mixin;

import io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Structure-spawn home discovery is transient native state, not part of Iron's saved NBT. */
@Mixin(PriestEntity.class)
public interface PriestStateAccess {
    @Accessor("shouldLookForPoi")
    boolean riftfall$lookingForHome();

    @Accessor("shouldLookForPoi")
    void riftfall$lookingForHome(boolean value);
}
