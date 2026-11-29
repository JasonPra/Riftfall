package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.kubas.playersystem.dungeon.mob.behavior.BehaviorContext;
import dev.kubas.playersystem.dungeon.mob.behavior.TelegraphShape;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

import org.Azkerash.riftfall.compat.NativeOrcCast;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

/** The warning ring and the actual native hit test must describe the same footprint. */
@Pseudo
@Mixin(
        targets = "dev.kubas.playersystem.dungeon.mob.behavior.Wave2Behaviors$TelegraphAttack",
        remap = false)
public abstract class OrcStompShapeMixin {
    @ModifyExpressionValue(
            method = "onTick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/kubas/playersystem/dungeon/mob/behavior/Wave2Behaviors$TelegraphAttack;shape(Ldev/kubas/playersystem/dungeon/mob/behavior/Wave2Behaviors$StrikeValues;)Ldev/kubas/playersystem/dungeon/mob/behavior/TelegraphShape;"))
    private TelegraphShape riftfall$radial(TelegraphShape original, BehaviorContext ctx) {
        return NativeOrcCast.isOrc(ctx.mob()) ? TelegraphShape.circle(original.size()) : original;
    }

    @ModifyExpressionValue(
            method = "strike",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/kubas/playersystem/dungeon/mob/behavior/Wave2Behaviors$TelegraphAttack;shape(Ldev/kubas/playersystem/dungeon/mob/behavior/Wave2Behaviors$StrikeValues;)Ldev/kubas/playersystem/dungeon/mob/behavior/TelegraphShape;"))
    private static TelegraphShape riftfall$radialHit(TelegraphShape original, BehaviorContext ctx) {
        return NativeOrcCast.isOrc(ctx.mob()) ? TelegraphShape.circle(original.size()) : original;
    }

    @WrapOperation(
            method = "strike",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
    private static int riftfall$stompDust(
            ServerLevel level,
            ParticleOptions particle,
            double x,
            double y,
            double z,
            int count,
            double dx,
            double dy,
            double dz,
            double speed,
            Operation<Integer> original,
            BehaviorContext ctx) {
        // The native forward slash would contradict the circular stomp presentation.
        if (NativeOrcCast.isOrc(ctx.mob()) && particle == ParticleTypes.SWEEP_ATTACK) {
            return 0;
        }
        return original.call(level, particle, x, y, z, count, dx, dy, dz, speed);
    }
}
