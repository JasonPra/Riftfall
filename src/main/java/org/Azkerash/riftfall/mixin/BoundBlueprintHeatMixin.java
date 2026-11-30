package org.Azkerash.riftfall.mixin;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager;

import org.Azkerash.riftfall.construction.binding.BlueprintBinding;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The binding joins every blueprint block, including disconnected lamps and decorations. */
@Mixin(value = SubLevelHeatMapManager.class, remap = false)
public abstract class BoundBlueprintHeatMixin {
    @Shadow @Final private ServerSubLevel subLevel;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void riftfall$keepBlueprintTogether(CallbackInfo ci) {
        if (BlueprintBinding.bound(subLevel)) ci.cancel();
    }
}
