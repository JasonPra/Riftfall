package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import org.Azkerash.riftfall.construction.VillageConstructionData;

import java.util.*;

/** Persistent permits, relocation requests and exclusions shared by all resource workers. */
@EventBusSubscriber(modid = "riftfall")
public final class Worksites extends SavedData {
    private CompoundTag sites = new CompoundTag(), placed = new CompoundTag();
    private static final Factory<Worksites> FACTORY =
            new Factory<>(
                    Worksites::new,
                    (tag, lookup) -> {
                        var d = new Worksites();
                        d.sites = tag.getCompound("Sites");
                        d.placed = tag.getCompound("Placed");
                        return d;
                    },
                    null);

    public static Worksites get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "riftfall_worksites");
    }

    public CompoundTag site(BlockPos station) {
        String key = Long.toString(station.asLong());
        if (!sites.contains(key)) {
            sites.put(key, new CompoundTag());
            setDirty();
        }
        return sites.getCompound(key);
    }

    public Optional<WorkArea> area(CompoundTag site, ServerLevel level) {
        if (!site.contains("Marker")) return Optional.empty();
        var p = BlockPos.of(site.getLong("Marker"));
        return Optional.of(
                WorkArea.forest(
                        p.getX() >> 4,
                        p.getZ() >> 4,
                        level.getMinBuildHeight(),
                        level.getMaxBuildHeight() - 1));
    }

    public void remove(BlockPos station) {
        sites.remove(Long.toString(station.asLong()));
        setDirty();
    }

    public static boolean protectedBlock(ServerLevel level, BlockPos pos) {
        if (get(level).placed.contains(Long.toString(pos.asLong()))) return true;
        if (level.structureManager()
                .getStructureWithPieceAt(pos, net.minecraft.tags.StructureTags.VILLAGE)
                .isValid()) return true;
        for (var r : VillageConstructionData.get(level).records().values()) {
            var buildings = r.getCompound("Buildings");
            for (String id : buildings.getAllKeys()) {
                int[] b = buildings.getCompound(id).getIntArray("Bounds");
                if (b.length == 6
                        && new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]).isInside(pos))
                    return true;
            }
            for (var site : org.Azkerash.riftfall.construction.ConstructionSites.records(r)) {
                var p = site.getCompound("Project");
                if (p.contains("Template")) {
                    var t =
                            level.getStructureManager()
                                    .get(
                                            net.minecraft.resources.ResourceLocation.parse(
                                                    p.getString("Template")));
                    if (t.isPresent()
                            && t.get()
                                    .getBoundingBox(
                                            new net.minecraft.world.level.levelgen.structure
                                                            .templatesystem.StructurePlaceSettings()
                                                    .setRotation(
                                                            net.minecraft.world.level.block.Rotation
                                                                    .valueOf(
                                                                            p.getString(
                                                                                    "Rotation"))),
                                            BlockPos.of(p.getLong("Origin")))
                                    .isInside(pos)) return true;
                }
            }
        }
        return false;
    }

    /** Architect requests relocation; the owner physically retrieves and replaces the marker. */
    public boolean requestRelocation(BoundingBox footprint) {
        boolean pending = false;
        for (String key : sites.getAllKeys()) {
            var s = sites.getCompound(key);
            if (s.contains("Marker") && footprint.isInside(BlockPos.of(s.getLong("Marker")))) {
                s.putBoolean("Relocate", true);
                s.putIntArray(
                        "Avoid",
                        new int[] {
                            footprint.minX(),
                            footprint.minY(),
                            footprint.minZ(),
                            footprint.maxX(),
                            footprint.maxY(),
                            footprint.maxZ()
                        });
                pending = true;
                setDirty();
            }
        }
        return pending;
    }

    @SubscribeEvent
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && event.getEntity() instanceof net.minecraft.world.entity.player.Player) {
            var d = get(level);
            d.placed.putBoolean(Long.toString(event.getPos().asLong()), true);
            d.setDirty();
        }
    }

    @SubscribeEvent
    public static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var d = get(level);
            d.placed.remove(Long.toString(event.getPos().asLong()));
            d.setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("Sites", sites.copy());
        tag.put("Placed", placed.copy());
        return tag;
    }
}
