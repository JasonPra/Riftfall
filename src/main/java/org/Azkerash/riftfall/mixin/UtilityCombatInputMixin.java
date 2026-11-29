package org.Azkerash.riftfall.mixin;

import org.Azkerash.riftfall.equipment.player.EquipmentState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

@Mixin(value = ControlEngine.class, remap = false)
public abstract class UtilityCombatInputMixin {
    @Inject(method = "switchMode", at = @At("HEAD"), cancellable = true)
    private void riftfall$noR(CallbackInfo ci) {
        if (net.minecraft.client.Minecraft.getInstance().player != null)
            { net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                    new org.Azkerash.riftfall.equipment.player.NextLoadoutPayload()); }
        ci.cancel();
    }

    @Inject(method = "shouldDisableVanillaAttack", at = @At("HEAD"), cancellable = true)
    private static void riftfall$mine(CallbackInfoReturnable<Boolean> ci) {
        var p = net.minecraft.client.Minecraft.getInstance().player;
        if (p != null && !EquipmentState.ready(p)) { ci.setReturnValue(false); }
    }

    @Inject(method = "shouldDisableSwapHandItems", at = @At("HEAD"), cancellable = true)
    private static void riftfall$allowHolster(CallbackInfoReturnable<Boolean> ci) {
        var patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        ci.setReturnValue(patch != null && patch.getEntityState().inaction());
    }
}
