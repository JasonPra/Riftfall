package org.Azkerash.riftfall.mixin;

import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

import org.Azkerash.riftfall.client.shop.ShopScrollbarInput;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.client.panel.PanelInput", remap = false)
public abstract class ShopScrollbarInputMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private static void riftfall$scrollbarClick(
            InputEvent.MouseButton.Pre event, CallbackInfo callback) {
        if (ShopScrollbarInput.mouse(event.getButton(), event.getAction())) {
            event.setCanceled(true);
            callback.cancel();
        }
    }

    @Inject(method = "onTick", at = @At("TAIL"))
    private static void riftfall$scrollbarDrag(ClientTickEvent.Post event, CallbackInfo callback) {
        ShopScrollbarInput.tick();
    }
}
