package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.client.shop.ShopScroll;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.ShopTab", remap = false)
public abstract class ShopScrollingMixin {
    @WrapOperation(
            method = "build",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/kubas/playersystem/data/ShopView;offers()Ljava/util/List;"))
    private List<ShopView.Offer> riftfall$visibleStock(
            ShopView view, Operation<List<ShopView.Offer>> original) {
        return ShopScroll.visible(original.call(view));
    }

    @Inject(method = "build", at = @At("RETURN"))
    private void riftfall$scrollHint(
            StatusView view,
            double width,
            double height,
            CallbackInfoReturnable<List<PanelWidget>> callback) {
        int count = view.shop().offers().size();
        if (count > ShopScroll.VISIBLE && TabSections.current(PanelTabs.SHOP, 2) == 0) {

            callback.getReturnValue()
                    .add(
                            new PanelWidget.Label(
                                    width / 4 * .34,
                                    height / 2.6 * .66,
                                    "shop.riftfall.offer_range",
                                    (ShopScroll.offset() + 1)
                                            + "–"
                                            + Math.min(count, ShopScroll.offset() + 4)
                                            + " / "
                                            + count,
                                    PanelWidget.Style.DIM,
                                    35));
        }
    }
}
