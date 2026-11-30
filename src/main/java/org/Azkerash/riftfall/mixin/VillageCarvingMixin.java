package org.Azkerash.riftfall.mixin;

import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Preserve shallow village ground before cave/ravine carvers run; leave deeper caves untouched. */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class VillageCarvingMixin {
    @Inject(method = "applyCarvers", at = @At("HEAD"))
    private void riftfall$protectVillageGround(
            net.minecraft.server.level.WorldGenRegion region,
            long seed,
            RandomState random,
            BiomeManager biome,
            StructureManager structures,
            ChunkAccess chunk,
            GenerationStep.Carving step,
            CallbackInfo ci) {
        if (!(chunk instanceof ProtoChunk proto)) {
            return;
        }
        var registry =
                region.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for (var start :
                structures.startsForStructure(
                        chunk.getPos(),
                        structure -> {
                            var key = registry.getKey(structure);
                            return key != null
                                    && key.getNamespace().equals("minecraft")
                                    && key.getPath().startsWith("village_");
                        })) {
            var box = start.getBoundingBox();
            var cp = chunk.getPos();
            var mask = proto.getOrCreateCarvingMask(step);
            for (int x = Math.max(cp.getMinBlockX(), box.minX() - 4);
                    x <= Math.min(cp.getMaxBlockX(), box.maxX() + 4);
                    x++) {
                for (int z = Math.max(cp.getMinBlockZ(), box.minZ() - 4);
                        z <= Math.min(cp.getMaxBlockZ(), box.maxZ() + 4);
                        z++) {
                    for (int y = Math.max(region.getMinBuildHeight(), box.minY() - 12);
                            y < region.getMaxBuildHeight();
                            y++) {
                        mask.set(x & 15, y, z & 15);
                    }
                }
            }
        }
    }
}
