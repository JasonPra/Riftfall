package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;

import dev.kubas.playersystem.dungeon.DungeonRank;
import dev.kubas.playersystem.gate.*;
import dev.kubas.playersystem.gate.layout.GateLayout;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

import org.Azkerash.riftfall.compat.settlement.StructureSites;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.kubas.playersystem.gate.GateStructure", remap = false)
public abstract class StructureSitePlanningMixin {
    @WrapOperation(
            method = "find",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/kubas/playersystem/gate/GateStructure;surface(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Ldev/kubas/playersystem/gate/RankBands$Environment;III)I"))
    private int riftfall$gateSite(
            GenerationContext context,
            RankBands.Environment env,
            int x,
            int z,
            int room,
            Operation<Integer> original,
            @Local DungeonRank rank,
            @Local GateStyle style,
            @Local Direction facing) {
        int y = original.call(context, env, x, z, room);
        if (y == Integer.MIN_VALUE) {
            return y;
        }
        int height =
                style.isNew()
                        ? GateLayout.groundDepth(rank) + 1 + GateLayout.height(style, rank) + 2
                        : 15;
        return StructureSites.choose(
                context, x, y, z, StructureSites.gateFootprint(rank, style, facing), height);
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "outpostFor",
            at = @At("HEAD"),
            cancellable = true)
    private static void riftfall$campSite(
            GenerationContext context,
            RankBands.Environment env,
            net.minecraft.core.BlockPos centre,
            Direction facing,
            DungeonRank rank,
            int gateY,
            net.minecraft.util.RandomSource random,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<
                            java.util.Optional<OutpostPiece>>
                    callback) {
        long seed = random.nextLong();
        if (env != RankBands.Environment.OVERWORLD
                || random.nextDouble() >= OutpostRules.chance(rank)) {
            callback.setReturnValue(java.util.Optional.empty());
            return;
        }
        var site =
                org.Azkerash.riftfall.compat.settlement.RiftCampSites.find(
                        context,
                        org.Azkerash.riftfall.compat.settlement.RiftCampSites.besideGate(
                                centre, facing, OutpostRules.distanceFromGate(rank)),
                        gateY - 5,
                        gateY + 5);
        callback.setReturnValue(site.map(p -> new OutpostPiece(p.position(), rank, seed)));
    }
}
