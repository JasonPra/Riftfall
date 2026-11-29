package org.Azkerash.riftfall.mixin;

import net.minecraft.world.phys.Vec3;

import org.Azkerash.riftfall.compat.WebDodgeRestriction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.api.animation.types.*;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

@Mixin(value = ActionAnimation.class, remap = false)
public abstract class WebDodgeMotionMixin {
    @Inject(method = "getCoordVector", at = @At("HEAD"), cancellable = true)
    private void riftfall$snared(
            LivingEntityPatch<?> patch,
            AssetAccessor<? extends DynamicAnimation> animation,
            CallbackInfoReturnable<Vec3> callback) {
        if ((Object) this instanceof DodgeAnimation
                && WebDodgeRestriction.webbed(patch.getOriginal())) {
            callback.setReturnValue(Vec3.ZERO);
        }
    }
}
