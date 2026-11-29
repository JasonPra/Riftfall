package org.Azkerash.riftfall.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

@Mixin(value = ServerPlayerPatch.class, remap = false)
public abstract class AlwaysEpicServerMixin {
    @Inject(method = "toVanillaMode", at = @At("HEAD"), cancellable = true)
    private void riftfall$stayEpic(boolean sync, CallbackInfo ci) {
        ci.cancel();
    }
}
