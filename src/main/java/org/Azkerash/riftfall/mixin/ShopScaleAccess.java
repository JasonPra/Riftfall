package org.Azkerash.riftfall.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "dev.kubas.playersystem.panel.StatusPanelModel$Scale", remap = false)
public interface ShopScaleAccess {
    @Invoker("x")
    double riftfall$x(double value);

    @Invoker("y")
    double riftfall$y(double value);
}
