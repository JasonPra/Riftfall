package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.client.shop.ShopScroll;
import org.Azkerash.riftfall.client.shop.ShopScrollbar;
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
            var widgets = callback.getReturnValue();
            double sx = width / 4, sy = height / 2.6;
            double x = ShopScrollbar.X * sx, w = ShopScrollbar.WIDTH * sx;
            double thumbY = ShopScrollbar.thumbTop(count) * sy;
            double thumbH = ShopScrollbar.thumbHeight(count) * sy;
            widgets.add(
                    new PanelWidget.Swatch(
                            x, ShopScrollbar.TOP * sy, w, ShopScrollbar.HEIGHT * sy, 0xFF071423));
            widgets.add(new PanelWidget.Swatch(x, thumbY, w, thumbH, 0xFFA5D8F1));
            widgets.add(
                    new PanelWidget.Swatch(
                            x + .012 * sx,
                            thumbY + .012 * sy,
                            w - .024 * sx,
                            thumbH - .024 * sy,
                            0xFF416985));
            widgets.add(
                    new PanelWidget.Tip(
                            x,
                            ShopScrollbar.TOP * sy,
                            w,
                            ShopScrollbar.HEIGHT * sy,
                            List.of(
                                    new PanelWidget.TipLine(
                                            "shop.riftfall.scrollbar",
                                            List.of(),
                                            PanelWidget.Style.NORMAL))));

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
