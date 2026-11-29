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
        var hit = Minecraft.getInstance().hitResult;
        boolean block =
                hit instanceof BlockHitResult
                        && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
        boolean npc =
                hit instanceof net.minecraft.world.phys.EntityHitResult entityHit
                        && (entityHit.getEntity()
                                        instanceof org.Azkerash.riftfall.association.AssociationNpc
                                || entityHit.getEntity()
                                        instanceof
                                        org.Azkerash.riftfall.association.ResidentAppearance);
        if (event.isUseItem() && (block || npc)) {
            // Leave the input event intact so vanilla sends the real use-on-block packet.
            // Guard input itself and attack/mining input continue through their normal handlers.
            callback.cancel();
        }
    }
}
