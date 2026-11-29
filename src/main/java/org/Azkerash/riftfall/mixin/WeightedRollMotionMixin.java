package org.Azkerash.riftfall.mixin;

import net.minecraft.world.phys.Vec3;

import org.Azkerash.riftfall.compat.RollEncumbrance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.api.animation.types.*;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

@Mixin(value = ActionAnimation.class, remap = false)
public abstract class WeightedRollMotionMixin {
    @Inject(method = "getCoordVector", at = @At("RETURN"), cancellable = true)
    private void riftfall$distance(
            LivingEntityPatch<?> patch,
            AssetAccessor<? extends DynamicAnimation> animation,
            CallbackInfoReturnable<Vec3> ci) {
        if (RollEncumbrance.isRoll(this) && patch instanceof PlayerPatch<?> player) {
            float factor = RollEncumbrance.profile(player).distance;
            var v = ci.getReturnValue();
            ci.setReturnValue(new Vec3(v.x * factor, v.y, v.z * factor));
        }
    }
}
