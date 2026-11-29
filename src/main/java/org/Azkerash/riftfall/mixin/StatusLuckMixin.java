package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.data.StatusView;
import dev.kubas.playersystem.panel.PanelWidget;

import org.Azkerash.riftfall.client.shop.HiddenStats;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.StatusTab", remap = false)
public abstract class StatusLuckMixin {
    @Inject(method = "build", at = @At("RETURN"))
    private void riftfall$readOnlyLuck(
            StatusView view,
            double width,
            double height,
            CallbackInfoReturnable<List<PanelWidget>> callback) {
        var out = callback.getReturnValue();
        double sx = width / 4, sy = height / 2.6;
        // The Build card leaves this line between mana and its reset buttons.
        out.add(
                new PanelWidget.Label(
                                2.70 * sx,
                                1.99 * sy,
                                "stat.riftfall.luck",
                                "",
                                PanelWidget.Style.NORMAL,
                                22)
                        .withSize(.8));
        out.add(
                new PanelWidget.Label(
                                3.49 * sx,
                                1.99 * sy,
                                "stat.riftfall.luck.value",
                                HiddenStats.luck(),
                                HiddenStats.value() > 0
                                        ? PanelWidget.Style.GOOD
                                        : HiddenStats.value() < 0
                                                ? PanelWidget.Style.BAD
                                                : PanelWidget.Style.DIM,
                                9)
                        .withSize(.8));
        out.add(
                new PanelWidget.Tip(
                        2.65 * sx,
                        1.97 * sy,
                        1.22 * sx,
                        .12 * sy,
                        List.of(
                                new PanelWidget.TipLine(
                                        "stat.riftfall.luck.current",
                                        List.of(HiddenStats.luck()),
                                        PanelWidget.Style.NORMAL),
                                new PanelWidget.TipLine(
                                        "stat.riftfall.luck.sources",
                                        List.of(),
                                        PanelWidget.Style.DIM),
                                new PanelWidget.TipLine(
                                        "stat.riftfall.luck.read_only",
                                        List.of(),
                                        PanelWidget.Style.DIM))));
    }
}
