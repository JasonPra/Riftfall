package org.Azkerash.riftfall.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import org.Azkerash.riftfall.compat.worldgen.VillageFoundations;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PoolElementStructurePiece.class)
public abstract class VillageFoundationMixin {
    @Shadow @Final private StructureTemplateManager structureTemplateManager;

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void riftfall$foundation(
            WorldGenLevel level,
            StructureManager structures,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox chunk,
            ChunkPos chunkPos,
            BlockPos pos,
            CallbackInfo ci) {
        var piece = (PoolElementStructurePiece) (Object) this;
        org.Azkerash.riftfall.compat.worldgen.VillageRoads.smooth(piece, level, generator, chunk);
        VillageFoundations.support(
                piece.getElement(),
                structureTemplateManager,
                level,
                piece.getPosition(),
                piece.getRotation(),
                chunk);
        VillageFoundations.approaches(
                piece.getElement(),
                structureTemplateManager,
                level,
                piece.getPosition(),
                piece.getRotation(),
                chunk);
    }
}
