package org.Azkerash.riftfall.mixin;

import dev.kubas.quintessence.magic.hints.Hint;
import dev.kubas.quintessence.network.HintPayload;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.kubas.quintessence.client.HintClient", remap = false)
public abstract class QuintCodexHintMixin {
    @Inject(method = "receive", at = @At("HEAD"), cancellable = true)
    private static void riftfall$wheelInstructions(HintPayload payload, CallbackInfo ci) {
        if (Hint.byId(payload.id()) == Hint.CODEX_KEY) {
            if (net.minecraft.client.Minecraft.getInstance().player != null
                    && Boolean.TRUE.equals(
                            dev.kubas.quintessence.core.QClientConfig.get(
                                    dev.kubas.quintessence.core.QClientConfig.HINTS))) {
                org.Azkerash.riftfall.client.wheel.CodexWheelHint.show();
            }
            ci.cancel();
        }
    }
}
