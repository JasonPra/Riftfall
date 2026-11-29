package org.Azkerash.riftfall.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

@Mixin(value = LivingEntityPatch.class, remap = false)
public abstract class UnarmedEpicFightMixin {
    @Inject(method = "getAttackSpeed", at = @At("HEAD"), cancellable = true)
    private void riftfall$bothFists(InteractionHand hand, CallbackInfoReturnable<Float> ci) {
        var patch = (LivingEntityPatch<?>) (Object) this;
        // Upstream uses the bare base attribute for an empty offhand; both fists need training.
        if (hand == InteractionHand.OFF_HAND
                && patch.getOriginal() instanceof Player p
                && p.getMainHandItem().isEmpty()
                && p.getOffhandItem().isEmpty())
            { ci.setReturnValue(patch.getAttackSpeed(InteractionHand.MAIN_HAND)); }
    }
}
