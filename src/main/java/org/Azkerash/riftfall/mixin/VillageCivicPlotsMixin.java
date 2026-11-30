package org.Azkerash.riftfall.mixin;

import net.minecraft.core.*;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import org.Azkerash.riftfall.compat.settlement.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

@Mixin(JigsawPlacement.class)
public abstract class VillageCivicPlotsMixin {
    @Inject(
            method =
                    "addPieces(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/core/BlockPos;ZLjava/util/Optional;ILnet/minecraft/world/level/levelgen/structure/pools/alias/PoolAliasLookup;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)Ljava/util/Optional;",
            at = @At("RETURN"),
            cancellable = true)
    private static void riftfall$civicPlots(
            Structure.GenerationContext context,
            Holder<StructureTemplatePool> pool,
            Optional<net.minecraft.resources.ResourceLocation> name,
            int depth,
            BlockPos pos,
            boolean expansion,
            Optional<net.minecraft.world.level.levelgen.Heightmap.Types> heightmap,
            int distance,
            PoolAliasLookup aliases,
            DimensionPadding padding,
            LiquidSettings liquids,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> ci) {
        var style =
                VillageAssociations.style(
                        context.registryAccess()
                                .registryOrThrow(
                                        net.minecraft.core.registries.Registries.TEMPLATE_POOL)
                                .getKey(pool.value()));
        if (style.isEmpty() || ci.getReturnValue().isEmpty()) {
            return;
        }
        var stub = ci.getReturnValue().get();
        var builder = stub.getPiecesBuilder();
        // Civic institutions are required. Do not leave a half-equipped new village when no safe
        // plots exist.
        if (!CivicPlots.attachAll(context, style.get(), builder, liquids)) {
            ci.setReturnValue(Optional.empty());
            return;
        }
        ci.setReturnValue(
                Optional.of(
                        new Structure.GenerationStub(
                                stub.position(),
                                com.mojang.datafixers.util.Either.right(builder))));
    }
}
