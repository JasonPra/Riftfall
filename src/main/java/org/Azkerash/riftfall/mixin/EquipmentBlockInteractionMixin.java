package org.Azkerash.riftfall.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import yesman.epicfight.client.events.engine.ControlEngine;

/** Block use takes precedence over Epic Fight's optional guard/use cancellation. */
@Mixin(value = ControlEngine.class, remap = false)
public abstract class EquipmentBlockInteractionMixin {
    @Inject(
            method = "epicfight$interactionKeyMappingTriggered",
            at = @At("HEAD"),
            cancellable = true)
    private void riftfall$useBlocks(InteractionKeyMappingTriggered event, CallbackInfo callback) {
        if (event.isUseItem()
                && Minecraft.getInstance().hitResult instanceof BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            // Leave the input event intact so vanilla sends the real use-on-block packet.
            // Guard input itself and attack/mining input continue through their normal handlers.
            callback.cancel();
        }
    }
}
