package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.pools.*;

import org.Azkerash.riftfall.compat.settlement.VillageAssociations;
import org.Azkerash.riftfall.compat.worldgen.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An Association can anchor a village; unsupported plots retain the native center. */
@Mixin(net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement.class)
public abstract class VillageAssociationCenterMixin {
    @WrapOperation(
            method =
                    "addPieces(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/core/BlockPos;ZLjava/util/Optional;ILnet/minecraft/world/level/levelgen/structure/pools/alias/PoolAliasLookup;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)Ljava/util/Optional;",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getRandomTemplate(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/level/levelgen/structure/pools/StructurePoolElement;"))
    private static StructurePoolElement riftfall$associationCenter(
            StructureTemplatePool pool,
            RandomSource random,
            Operation<StructurePoolElement> original,
            @Local(argsOnly = true) GenerationContext context,
            @Local(argsOnly = true) BlockPos pos,
            @Local Rotation rotation) {
        var nativeCenter = original.call(pool, random);
        var registry =
                context.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL);
        var style = VillageAssociations.style(registry.getKey(pool));
        if (style.isEmpty() || random.nextInt(3) != 0) { return nativeCenter; }
        var hall = VillageAssociations.element(style.get());
        var box = hall.getBoundingBox(context.structureTemplateManager(), pos, rotation);
        int x = (box.minX() + box.maxX()) / 2, z = (box.minZ() + box.maxZ()) / 2;
        int height =
                context.chunkGenerator()
                        .getFirstFreeHeight(
                                x,
                                z,
                                Heightmap.Types.WORLD_SURFACE_WG,
                                context.heightAccessor(),
                                context.randomState());
        var origin =
                pos.offset(0, pos.getY() + height - box.minY() - hall.getGroundLevelDelta(), 0);
        return VillageFoundations.fits(
                        hall,
                        context.structureTemplateManager(),
                        origin,
                        rotation,
                        p ->
                                LandStructureSites.dryGround(
                                        context.chunkGenerator(),
                                        context.heightAccessor(),
                                        context.randomState(),
                                        p))
                ? hall
                : nativeCenter;
    }
}
