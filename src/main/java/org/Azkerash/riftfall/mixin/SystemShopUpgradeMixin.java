package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.kubas.playersystem.skill.SkillDefinition;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Class-only excludes random rewards/tree learning; these specific system upgrades are shop goods.
 */
@Pseudo
@Mixin(targets = "dev.kubas.playersystem.shop.SkillShopService", remap = false)
public abstract class SystemShopUpgradeMixin {
    @ModifyReturnValue(method = "sold", at = @At("RETURN"))
    private static boolean riftfall$systemUpgrade(boolean original, SkillDefinition definition) {
        return original || org.Azkerash.riftfall.compat.ExpandedStock.ID.equals(definition.id());
    }
}
