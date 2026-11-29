package org.Azkerash.riftfall.mixin;

import org.Azkerash.riftfall.compat.RollEncumbrance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

@Mixin(value = DodgeAnimation.class, remap = false)
public abstract class WeightedRollBeginMixin {
    @Inject(method = "begin", at = @At("HEAD"))
    private void riftfall$load(LivingEntityPatch<?> patch, CallbackInfo ci) {
        if (RollEncumbrance.isRoll(this) && patch instanceof PlayerPatch<?> player)
            { RollEncumbrance.begin(player); }
    }
}
