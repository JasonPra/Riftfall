package org.Azkerash.riftfall.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Prison rest advances simulation ticks, never the vanilla overnight time jump. */
@Mixin(SleepStatus.class)
public abstract class PrisonSleepStatusMixin {
    @Redirect(
            method = "update",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/server/level/ServerPlayer;isSleeping()Z"))
    private boolean riftfall$excludePrisonRest(ServerPlayer player) {
        return player.isSleeping() && !org.Azkerash.riftfall.justice.JailService.inCustody(player);
    }
}
