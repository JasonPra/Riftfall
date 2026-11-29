package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import org.Azkerash.riftfall.compat.worldgen.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

@Mixin(net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement.class)
public abstract class LandStructureStartMixin {
    @Inject(
            method = "addPieces",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/structure/PoolElementStructurePiece;move(III)V",
                            shift = At.Shift.AFTER),
            cancellable = true)
    private static void riftfall$dryStart(
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> ci,
            @Local(argsOnly = true) Structure.GenerationContext context,
            @Local(argsOnly = true) Holder<StructureTemplatePool> startPool,
            @Local PoolElementStructurePiece piece) {
        var id = startPool.unwrapKey().map(k -> k.location()).orElse(null);
        boolean tower =
                id != null
                        && id.getNamespace().equals("irons_spellbooks")
                        && (id.getPath().equals("mountain_tower_pool")
                                || id.getPath().equals("pyromancer_tower/start_pool"));
        boolean fits =
                tower
                        ? LandStructureSites.tower(context, piece)
                        : VillageFoundations.fits(
                                piece.getElement(),
                                context.structureTemplateManager(),
                                piece.getPosition(),
                                piece.getRotation(),
                                p ->
                                        LandStructureSites.dryGround(
                                                context.chunkGenerator(),
                                                context.heightAccessor(),
                                                context.randomState(),
                                                p));
        if (!fits) { ci.setReturnValue(Optional.empty()); }
    }
}
