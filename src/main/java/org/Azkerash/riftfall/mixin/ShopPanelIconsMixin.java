package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.data.ShopView;
import dev.kubas.playersystem.panel.PanelWidget;

import org.Azkerash.riftfall.client.shop.ShopIcons;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.ShopTab", remap = false)
public abstract class ShopPanelIconsMixin {
    @Inject(
            method =
                    "row(Ljava/util/List;Ldev/kubas/playersystem/panel/StatusPanelModel$Scale;Ldev/kubas/playersystem/data/ShopView$Offer;DDJZ)V",
            at = @At("TAIL"))
    private static void riftfall$itemIcon(
            List<PanelWidget> out,
            @Coerce Object rawScale,
            ShopView.Offer offer,
            double y,
            double height,
            long coins,
            boolean open,
            CallbackInfo callback) {
        var scale = (ShopScaleAccess) rawScale;
        double pad = height < .26 ? .035 : .055;
        for (int i = out.size() - 1; i >= 0; i--) {
            if (out.get(i) instanceof PanelWidget.Label label
                    && label.textKey().equals("panel.player_system.shop.offer")
                    && label.arg().equals(offer.nameKey())
                    && Math.abs(label.y() - scale.riftfall$y(y + pad)) < .0001) {
                out.set(
                        i,
                        new PanelWidget.Label(
                                label.x() + scale.riftfall$x(.22),
                                label.y(),
                                label.textKey(),
                                label.arg(),
                                label.style(),
                                26,
                                label.align(),
                                label.compactNumbers(),
                                label.moreArgs(),
                                label.translated(),
                                label.size()));
                break;
            }
        }
        int token = ShopIcons.token(offer.entry());
        if (token == -1) {
            return;
        }
        double x = scale.riftfall$x(.35),
                iy = scale.riftfall$y(y + (height - .18) / 2),
                w = scale.riftfall$x(.18),
                h = scale.riftfall$y(.18);
        out.add(new PanelWidget.Icon(x, iy, w, h, token, 0xFFFFFFFF));
        var lines = ShopIcons.tooltip(offer.entry());
        if (!lines.isEmpty()) {
            out.add(new PanelWidget.Tip(x, iy, w, h, lines));
        }
    }
}
