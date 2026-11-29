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
        // Reserve two full-height rows above the reset buttons, including the next-step banner.
        double oldMana =
                out.stream()
                        .filter(
                                w ->
                                        w instanceof PanelWidget.Label l
                                                && l.textKey()
                                                        .equals("panel.player_system.build.mana"))
                        .map(w -> ((PanelWidget.Label) w).y())
                        .findFirst()
                        .orElse(-1.0);
        String[] totals = {"melee", "health", "speed", "mana"};
        for (int i = 0; i < out.size(); i++) {
            if (out.get(i) instanceof PanelWidget.Tip tip
                    && Math.abs(tip.x() - 2.65 * sx) < .0001
                    && Math.abs(tip.y() - (oldMana - .01 * sy)) < .0001) {
                out.set(i, new PanelWidget.Tip(tip.x(), 1.68 * sy, tip.w(), .13 * sy, tip.lines()));
            }
            if (out.get(i) instanceof PanelWidget.Label label) {
                for (int n = 0; n < totals.length; n++)
                    { if (label.textKey().equals("panel.player_system.build." + totals[n])) {
                        out.set(
                                i,
                                new PanelWidget.Label(
                                        label.x(),
                                        (1.30 + n * .13) * sy,
                                        label.textKey(),
                                        label.arg(),
                                        label.style(),
                                        label.maxChars(),
                                        label.align(),
                                        label.compactNumbers(),
                                        label.moreArgs(),
                                        label.translated(),
                                        label.size()));
                    } }
            }
        }
        out.add(
                new PanelWidget.Label(
                                2.70 * sx,
                                1.82 * sy,
                                "stat.riftfall.luck",
                                "",
                                PanelWidget.Style.NORMAL,
                                22)
                        .withSize(1));
        out.add(
                new PanelWidget.Label(
                                3.49 * sx,
                                1.82 * sy,
                                "stat.riftfall.luck.value",
                                HiddenStats.luck(),
                                HiddenStats.value() > 0
                                        ? PanelWidget.Style.GOOD
                                        : HiddenStats.value() < 0
                                                ? PanelWidget.Style.BAD
                                                : PanelWidget.Style.DIM,
                                9)
                        .withSize(1));
        out.add(
                new PanelWidget.Tip(
                        2.65 * sx,
                        1.81 * sy,
                        1.22 * sx,
                        .13 * sy,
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
        var tier = org.Azkerash.riftfall.compat.RollLoad.tier(HiddenStats.equipmentWeight());
        String tierName =
                net.minecraft.network.chat.Component.translatable(
                                "equipment.riftfall.tier."
                                        + tier.name().toLowerCase(java.util.Locale.ROOT))
                        .getString();
        out.add(
                new PanelWidget.Label(
                                2.70 * sx,
                                1.95 * sy,
                                "stat.riftfall.equipment",
                                "",
                                PanelWidget.Style.NORMAL,
                                14)
                        .withSize(1));
        out.add(
                new PanelWidget.Label(
                                3.15 * sx,
                                1.95 * sy,
                                "stat.riftfall.equipment.value",
                                HiddenStats.equipment() + " " + tierName,
                                tier == org.Azkerash.riftfall.compat.RollLoad.Tier.HEAVY
                                        ? PanelWidget.Style.BAD
                                        : tier == org.Azkerash.riftfall.compat.RollLoad.Tier.MEDIUM
                                                ? PanelWidget.Style.WARN
                                                : PanelWidget.Style.GOOD,
                                16)
                        .withSize(1));
        out.add(
                new PanelWidget.Tip(
                        2.65 * sx,
                        1.94 * sy,
                        1.22 * sx,
                        .13 * sy,
                        List.of(
                                new PanelWidget.TipLine(
                                        "stat.riftfall.equipment.current",
                                        List.of(HiddenStats.equipment(), tierName),
                                        PanelWidget.Style.NORMAL),
                                new PanelWidget.TipLine(
                                        "stat.riftfall.equipment.sources",
                                        List.of(),
                                        PanelWidget.Style.DIM),
                                new PanelWidget.TipLine(
                                        "stat.riftfall.equipment.utility",
                                        List.of(),
                                        PanelWidget.Style.DIM),
                                new PanelWidget.TipLine(
                                        "stat.riftfall.equipment.roll",
                                        List.of(),
                                        PanelWidget.Style.DIM))));
    }
}
