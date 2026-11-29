package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.kubas.playersystem.client.ClientData;
import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.compat.ExpandedStock;
import org.Azkerash.riftfall.compat.ShopUpgradeCatalog;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.SkillDetailWidgets", remap = false)
public abstract class ShopUpgradeButtonsMixin {
    @Inject(method = "buttons", at = @At("RETURN"))
    private static void riftfall$removePointLearning(
            List<PanelWidget> out,
            @Coerce Object scale,
            SkillView skills,
            SkillRows.Row row,
            ShopView.SkillOffer offer,
            boolean shopOpen,
            long coins,
            CallbackInfo callback) {
        if (ShopUpgradeCatalog.isUpgrade(row.id())) {
            out.removeIf(
                    widget ->
                            widget instanceof PanelWidget.Button button
                                    && (button.textKey().equals("panel.player_system.button.learn")
                                            || button.action() instanceof PanelAction.ToggleSkill));
            if (row.state() == SkillRows.State.LEARNED) {
                var sc = (ShopScaleAccess) scale;
                int next = row.level() + 1;
                var stockOffer =
                        ClientData.view().shop().skills().stream()
                                .filter(o -> o.skill().equals(row.id().toString()))
                                .findFirst()
                                .orElse(null);
                boolean enabled =
                        stockOffer != null
                                && stockOffer.status() == 0
                                && shopOpen
                                && coins >= stockOffer.price();
                out.add(
                        new PanelWidget.Button(
                                sc.riftfall$x(2.56),
                                sc.riftfall$y(2.2),
                                sc.riftfall$x(1.22),
                                sc.riftfall$y(.12),
                                next > 3
                                        ? "shop.riftfall.upgrade.max"
                                        : "shop.riftfall.upgrade.next",
                                enabled,
                                new PanelAction.SkillShopBuy(row.id().toString()),
                                ExpandedStock.roman(next),
                                PanelWidget.Button.Kind.SECONDARY));
                if (next <= 3) {
                    out.add(
                            new PanelWidget.Tip(
                                    sc.riftfall$x(2.56),
                                    sc.riftfall$y(2.2),
                                    sc.riftfall$x(1.22),
                                    sc.riftfall$y(.12),
                                    List.of(
                                            new PanelWidget.TipLine(
                                                    "shop.riftfall.upgrade.next",
                                                    List.of(ExpandedStock.roman(next)),
                                                    PanelWidget.Style.TITLE),
                                            new PanelWidget.TipLine(
                                                    "shop.riftfall.upgrade.cost",
                                                    List.of(
                                                            Long.toString(
                                                                    ExpandedStock.price(next))),
                                                    PanelWidget.Style.REWARD),
                                            new PanelWidget.TipLine(
                                                    "shop.riftfall.upgrade.need_grade",
                                                    List.of(ExpandedStock.grade(next)),
                                                    PanelWidget.Style.NORMAL),
                                            new PanelWidget.TipLine(
                                                    "shop.riftfall.upgrade.capacity",
                                                    List.of(Integer.toString(4 + 4 * next)),
                                                    PanelWidget.Style.NORMAL))));
                }
            }
        }
    }

    @ModifyReturnValue(method = "offer", at = @At("RETURN"))
    private static ShopView.SkillOffer riftfall$ownedOffer(
            ShopView.SkillOffer original, ShopView shop, SkillRows.Row row) {
        if (!ShopUpgradeCatalog.isUpgrade(row.id())) {
            return original;
        }
        return shop.skills().stream()
                .filter(o -> o.skill().equals(row.id().toString()))
                .findFirst()
                .orElse(null);
    }

    @Inject(method = "trainLine", at = @At("HEAD"), cancellable = true)
    private static void riftfall$noTraining(
            List<?> lines, SkillRows.Row row, SkillView.Detail detail, CallbackInfo callback) {
        if (ShopUpgradeCatalog.isUpgrade(row.id())) {
            callback.cancel();
        }
    }
}
