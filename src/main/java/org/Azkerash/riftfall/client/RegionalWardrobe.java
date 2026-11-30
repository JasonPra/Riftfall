package org.Azkerash.riftfall.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biomes;

import org.Azkerash.riftfall.association.*;

/**
 * Real Tempest Almanac seasons (including its Serene Seasons bridge), with profession-preserving
 * layers.
 */
public final class RegionalWardrobe {
    public enum Cut {
        STANDARD,
        DESERT,
        TROPICAL,
        WINTER
    }

    public static Cut cut(LivingEntity npc) {
        BlockPos home =
                npc instanceof AssociationNpc staff && staff.home() != null
                        ? staff.home()
                        : npc.blockPosition();
        boolean winter =
                net.neoforged.fml.ModList.get().isLoaded("tempest_almanac")
                        && dev.kubas.tempestalmanac.Seasons.isWinter(
                                dev.kubas.tempestalmanac.SeasonReader.subSeason(npc.level()));
        if (npc instanceof VillageResident resident) {
            var type = resident.getVillagerData().getType();
            if (type == net.minecraft.world.entity.npc.VillagerType.SNOW) {
                return Cut.WINTER;
            }
            if (type == net.minecraft.world.entity.npc.VillagerType.JUNGLE
                    || type == net.minecraft.world.entity.npc.VillagerType.SWAMP) {
                return Cut.TROPICAL;
            }
            if (type == net.minecraft.world.entity.npc.VillagerType.DESERT
                    || type == net.minecraft.world.entity.npc.VillagerType.SAVANNA) {
                return Cut.DESERT;
            }
            return winter ? Cut.WINTER : Cut.STANDARD;
        }
        var biome = npc.level().getBiome(home);
        float warmth = biome.value().getBaseTemperature();
        boolean humid =
                biome.is(net.minecraft.tags.BiomeTags.IS_JUNGLE)
                        || biome.is(Biomes.SWAMP)
                        || biome.is(Biomes.MANGROVE_SWAMP);
        if (warmth <= .2 || winter && warmth < 1 && !humid) {
            return Cut.WINTER;
        }
        if (warmth >= 1.2 && !humid) {
            return Cut.DESERT;
        }
        return humid ? Cut.TROPICAL : Cut.STANDARD;
    }

    private RegionalWardrobe() {}
}
