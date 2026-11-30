package org.Azkerash.riftfall.mixin;

import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;

import net.minecraft.world.entity.Entity;

import org.Azkerash.riftfall.construction.binding.BlueprintBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntitySubLevelUtil.class, remap = false)
public abstract class BoundBlueprintNpcMixin {
    @Inject(method = "shouldKick", at = @At("HEAD"), cancellable = true)
    private static void riftfall$retainBoundPassengers(
            Entity entity, CallbackInfoReturnable<Boolean> ci) {
        if (entity.getPersistentData().hasUUID(BlueprintBinding.KEY)) ci.setReturnValue(false);
    }
}
