package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.kubas.playersystem.data.SkillView;
import dev.kubas.playersystem.skill.*;

import org.Azkerash.riftfall.compat.ShopUpgradeCatalog;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

import java.util.*;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.skill.SkillCatalog", remap = false)
public abstract class ShopUpgradeCatalogMixin {
    @ModifyReturnValue(method = "learnable", at = @At("RETURN"))
    private static List<SkillView.Learnable> riftfall$shopRows(
            List<SkillView.Learnable> original,
            SkillState state,
            Collection<SkillDefinition> definitions) {
        return ShopUpgradeCatalog.learnable(original, state, definitions);
    }

    @ModifyReturnValue(method = "locked", at = @At("RETURN"))
    private static List<SkillView.Locked> riftfall$lockedShopRows(
            List<SkillView.Locked> original,
            SkillState state,
            Collection<SkillDefinition> definitions) {
        return ShopUpgradeCatalog.locked(original, state, definitions);
    }
}
