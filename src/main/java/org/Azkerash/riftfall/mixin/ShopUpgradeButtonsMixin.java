package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.data.*;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.compat.ShopUpgradeCatalog;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.SkillDetailWidgets", remap = false)
public abstract class ShopUpgradeButtonsMixin {
    @Inject(method = "buttons", at = @At("TAIL"))
    private static void riftfall$removePointLearning(
            List<PanelWidget> out,
            @Coerce Object scale,
            SkillView skills,
            SkillRows.Row row,
            ShopView.SkillOffer offer,
            boolean shopOpen,
            long coins,
            CallbackInfo callback) {
        if (ShopUpgradeCatalog.isUpgrade(row.id()) && row.state() != SkillRows.State.LEARNED) {
            out.removeIf(
                    widget ->
                            widget instanceof PanelWidget.Button button
                                    && button.textKey().equals("panel.player_system.button.learn"));
        }
    }
}
