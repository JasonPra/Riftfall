package org.Azkerash.riftfall.mixin;

import net.minecraft.network.chat.*;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets = "dev.kubas.quintessence.client.gui.DiscoveryToast", remap = false)
public abstract class QuintDiscoveryWheelHintMixin {
    @Redirect(
            method = "render",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent riftfall$wheelRoute(String key, Object[] args) {
        return key.equals("quintessence.toast.open")
                ? org.Azkerash.riftfall.client.wheel.CodexWheelHint.shortRoute().copy()
                : Component.translatable(key, args);
    }

    @ModifyConstant(
            method = "render",
            constant = {
                @Constant(longValue = 5000L),
                @Constant(longValue = 6500L),
                @Constant(longValue = 8000L)
            })
    private long riftfall$readableDuration(long original) {
        return Math.max(15000, original);
    }
}
