package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.gate.GatePiece", remap = false)
public abstract class GateGroundAnchorMixin {
    @Shadow @Final private BlockPos centre;

    @WrapOperation(
            method = "postProcess",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/WorldGenLevel;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int riftfall$plannedGround(
            WorldGenLevel level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        return centre.getY() + 1;
    }
}
