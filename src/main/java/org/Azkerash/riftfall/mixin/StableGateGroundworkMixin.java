package org.Azkerash.riftfall.mixin;

import dev.kubas.playersystem.gate.GateData;

import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.Azkerash.riftfall.compat.settlement.GateGroundwork;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.gate.GateBuilder", remap = false)
public abstract class StableGateGroundworkMixin {
    @Inject(
            method =
                    "build(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Ldev/kubas/playersystem/gate/GateData;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;)Lnet/minecraft/core/BlockPos;",
            at = @At("HEAD"))
    private static void riftfall$groundwork(
            LevelAccessor level,
            BlockPos base,
            Direction facing,
            GateData data,
            BoundingBox clip,
            CallbackInfoReturnable<BlockPos> callback) {
        if (clip != null && !data.temporary() && level instanceof WorldGenLevel world) {
            GateGroundwork.prepare(world, base, facing, data, clip);
        }
    }
}
