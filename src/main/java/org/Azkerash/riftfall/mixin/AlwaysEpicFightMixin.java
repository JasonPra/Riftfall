package org.Azkerash.riftfall.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

@Mixin(value = PlayerPatch.class, remap = false)
public abstract class AlwaysEpicFightMixin {
    @Shadow protected PlayerPatch.PlayerMode playerMode;

    @Inject(method = "toVanillaMode", at = @At("HEAD"), cancellable = true)
    private void riftfall$stayEpic(boolean sync, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(
            method =
                    "onJoinWorld(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Z)V",
            at = @At("RETURN"))
    private void riftfall$defaultEpic(
            Player player, Level level, boolean worldgen, CallbackInfo ci) {
        playerMode = PlayerPatch.PlayerMode.EPICFIGHT;
    }
}
