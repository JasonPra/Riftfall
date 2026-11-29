package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.data.SkillView;
import dev.kubas.playersystem.panel.*;

import org.Azkerash.riftfall.compat.ShopUpgradeCatalog;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.panel.SkillsTab", remap = false)
public abstract class ShopUpgradeStatusMixin {
    @Inject(method = "addStatus", at = @At("HEAD"), cancellable = true)
    private static void riftfall$coinOnly(
            List<PanelWidget> out,
            @Coerce Object rawScale,
            SkillView skills,
            SkillRows.Row row,
            double x,
            double y,
            int maxChars,
            CallbackInfo callback) {
        if (ShopUpgradeCatalog.isUpgrade(row.id()) && row.state() == SkillRows.State.LEARNABLE) {
            var scale = (ShopScaleAccess) rawScale;
            out.add(
                    new PanelWidget.Label(
                            scale.riftfall$x(x),
                            scale.riftfall$y(y),
                            "shop.riftfall.upgrade.coins_only",
                            "",
                            PanelWidget.Style.REWARD,
                            maxChars));
            callback.cancel();
        }
    }
}
