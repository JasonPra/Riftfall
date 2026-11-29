package org.Azkerash.riftfall.mixin;

import net.neoforged.neoforge.client.event.RenderHandEvent;

import org.Azkerash.riftfall.equipment.player.EquipmentState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/** Keep vanilla's equipped-hand rendering when idle or when Epic Fight has no first-person pose. */
@Mixin(value = RenderEngine.class, remap = false)
public abstract class EquipmentFirstPersonMixin {
    @Inject(method = "epicfight$renderHand", at = @At("HEAD"), cancellable = true)
    private void riftfall$idleHands(RenderHandEvent event, CallbackInfo callback) {
        var patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch != null
                && EquipmentState.available(patch.getOriginal())
                && (!EquipmentState.ready(patch.getOriginal())
                        || (!patch.getEntityState().inaction() && !patch.isHoldingAny())
                        || patch.getFirstPersonLayer().isOff()
                        || patch.getPovSettings() == null)) {
            // Cancel this handler, not the hand event. Vanilla reads our active equipment hands;
            // the reserve pair never enters ItemInHandRenderer's main/offhand caches.
            callback.cancel();
        }
    }
}
