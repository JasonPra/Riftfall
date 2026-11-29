package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.skill.SkillDefinition;

import org.Azkerash.riftfall.compat.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extend only this skill past upstream's data-file maximum of ten. */
@Pseudo
@Mixin(value = SkillDefinition.class, remap = false)
public abstract class UnarmedDefinitionMixin {
    @Inject(method = "maxLevel", at = @At("HEAD"), cancellable = true)
    private void riftfall$masteryCap(CallbackInfoReturnable<Integer> ci) {
        if (UnarmedProficiency.ID.equals(((SkillDefinition) (Object) this).id()))
            { ci.setReturnValue(100); }
    }
}
