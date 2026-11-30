package org.Azkerash.riftfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.shapes.*;

import org.Azkerash.riftfall.compat.worldgen.TerrainSurvey;
import org.Azkerash.riftfall.compat.worldgen.VillageFoundations;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Reject a bad candidate before reserving space or attaching children; vanilla tries alternatives.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class VillageBuildingSiteMixin {
    @Shadow @Final private ChunkGenerator chunkGenerator;
    @Shadow @Final private StructureTemplateManager structureTemplateManager;
    @Unique private TerrainSurvey riftfall$survey;

    @WrapOperation(
            method = "tryPlacingChildren",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"))
    private boolean riftfall$stableBuilding(
            VoxelShape a,
            VoxelShape b,
            BooleanOp op,
            Operation<Boolean> original,
            @Local(ordinal = 1) StructurePoolElement candidate,
            @Local(ordinal = 1) Rotation rotation,
            @Local(ordinal = 5) BlockPos origin,
            @Local(argsOnly = true) LevelHeightAccessor level,
            @Local(argsOnly = true) RandomState random) {
        if (original.call(a, b, op)) {
            return true;
        }
        if (riftfall$survey == null) {
            riftfall$survey = new TerrainSurvey(chunkGenerator, level, random);
        }
        return !VillageFoundations.fits(
                candidate, structureTemplateManager, origin, rotation, riftfall$survey);
    }
}
