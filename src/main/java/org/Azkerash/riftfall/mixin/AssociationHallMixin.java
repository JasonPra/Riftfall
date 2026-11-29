package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;

import dev.kubas.playersystem.dungeon.DungeonRank;
import dev.kubas.playersystem.gate.OutpostRules;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.Azkerash.riftfall.compat.settlement.AdventurersAssociation;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.gate.OutpostBuilder", remap = false)
public abstract class AssociationHallMixin {
    @Inject(method = "build", at = @At("TAIL"))
    private static void riftfall$hall(
            WorldGenLevel level,
            BlockPos base,
            DungeonRank rank,
            long seed,
            BoundingBox clip,
            CallbackInfo callback) {
        if (OutpostRules.kindFor(rank) != OutpostRules.Kind.RUINED) {
            AdventurersAssociation.build(level, base, clip);
        }
    }

    @WrapOperation(
            method = "populate",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/kubas/playersystem/gate/OutpostBuilder;spot(Lnet/minecraft/core/BlockPos;Ljava/util/Random;)Lnet/minecraft/core/BlockPos;"))
    private static BlockPos riftfall$safeInterior(
            BlockPos base,
            Random random,
            Operation<BlockPos> original,
            WorldGenLevel level,
            BlockPos origin,
            DungeonRank rank,
            OutpostRules.Kind kind,
            long seed) {
        if (kind == OutpostRules.Kind.RUINED) {
            return original.call(base, random);
        }
        var chunk = new net.minecraft.world.level.ChunkPos(base);
        int x =
                Math.clamp(
                        base.getX() + random.nextInt(5) - 2,
                        chunk.getMinBlockX() + 1,
                        chunk.getMaxBlockX() - 1);
        int z =
                Math.clamp(
                        base.getZ() + random.nextInt(8) - 3,
                        chunk.getMinBlockZ() + 1,
                        chunk.getMaxBlockZ() - 1);
        return new BlockPos(x, base.getY(), z);
    }
}
