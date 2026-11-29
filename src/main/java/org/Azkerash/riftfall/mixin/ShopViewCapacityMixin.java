package org.Azkerash.riftfall.mixin;

import org.Azkerash.riftfall.compat.ShopStock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.data.ShopView", remap = false)
public abstract class ShopViewCapacityMixin {
    @ModifyConstant(
            method = "<init>(Ljava/util/List;Ljava/util/List;JZZLjava/util/List;)V",
            constant = @Constant(intValue = 4))
    private int riftfall$offerLimit(int original) {
        return ShopStock.MAX_OFFERS;
    }

    @ModifyConstant(method = "read", constant = @Constant(intValue = 4))
    private static int riftfall$wireLimit(int original) {
        return ShopStock.MAX_OFFERS;
    }
}
