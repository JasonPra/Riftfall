package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.skill.*;

import org.Azkerash.riftfall.compat.ExpandedStock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.skill.SkillTraining", remap = false)
public abstract class ExpandedStockTrainingMixin {
    @Inject(method = "train", at = @At("HEAD"), cancellable = true)
    private static void riftfall$coinOnly(
            SkillState state,
            SkillDefinition def,
            CallbackInfoReturnable<Optional<SkillState>> callback) {
        if (ExpandedStock.ID.equals(def.id())
                || org.Azkerash.riftfall.compat.UnarmedProficiency.ID.equals(def.id())) {
            callback.setReturnValue(Optional.empty());
        }
    }
}
