package org.Azkerash.riftfall.mixin;

import org.Azkerash.riftfall.equipment.player.EquipmentState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

@Mixin(value = LocalPlayerPatch.class, remap = false)
public abstract class UtilityAttackInputMixin {
    @Inject(method = "canPlayAttackAnimation", at = @At("HEAD"), cancellable = true)
    private void riftfall$utility(CallbackInfoReturnable<Boolean> ci) {
        var p = net.minecraft.client.Minecraft.getInstance().player;
        if (p != null && !EquipmentState.ready(p)) { ci.setReturnValue(false); }
    }
}
