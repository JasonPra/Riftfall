package org.Azkerash.riftfall.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import org.Azkerash.riftfall.compat.UnarmedProficiency;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.skill.SkillService", remap = false)
public abstract class UnarmedLearningMixin {
    @Inject(method = "learn", at = @At("HEAD"), cancellable = true)
    private static void riftfall$trainPoints(
            ServerPlayer player, ResourceLocation id, CallbackInfoReturnable<Boolean> ci) {
        if (UnarmedProficiency.ID.equals(id))
            { ci.setReturnValue(UnarmedProficiency.advance(player, false)); }
    }
}
