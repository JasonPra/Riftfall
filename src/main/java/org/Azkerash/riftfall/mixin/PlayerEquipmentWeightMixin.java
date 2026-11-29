package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.player.Player;

import org.Azkerash.riftfall.equipment.player.EquipmentWeight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

@Mixin(value = LivingEntityPatch.class, remap = false)
public abstract class PlayerEquipmentWeightMixin {
    @Inject(method = "getWeight", at = @At("HEAD"), cancellable = true)
    private void riftfall$load(CallbackInfoReturnable<Float> ci) {
        if (((LivingEntityPatch<?>) (Object) this).getOriginal() instanceof Player player)
            { ci.setReturnValue(40F + (float) EquipmentWeight.total(player)); }
    }
}
