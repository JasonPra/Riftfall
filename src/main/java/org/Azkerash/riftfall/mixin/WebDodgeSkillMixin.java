package org.Azkerash.riftfall.mixin;

import org.Azkerash.riftfall.compat.WebDodgeRestriction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.skill.dodge.KnockdownWakeupSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

@Mixin(
        value = {DodgeSkill.class, KnockdownWakeupSkill.class},
        remap = false)
public abstract class WebDodgeSkillMixin {
    @Inject(method = "isExecutableState", at = @At("HEAD"), cancellable = true)
    private void riftfall$webbed(
            PlayerPatch<?> executor, CallbackInfoReturnable<Boolean> callback) {
        if (WebDodgeRestriction.webbed(executor.getOriginal())) {
            callback.setReturnValue(false);
        }
    }
}
