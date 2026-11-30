package org.Azkerash.riftfall.territory;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.saveddata.SavedData;

import org.Azkerash.riftfall.construction.*;

import java.util.*;

/** Persistent borders. Tickets themselves are transient and depend on online player presence. */
public final class SettlementRegions extends SavedData {
    private CompoundTag regions = new CompoundTag();
    private static final Factory<SettlementRegions> FACTORY =
            new Factory<>(
                    SettlementRegions::new,
                    (tag, access) -> {
                        var d = new SettlementRegions();
                        d.regions = tag.getCompound("Regions");
                        return d;
                    },
                    null);

    public static SettlementRegions get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "riftfall_settlement_regions");
    }

    public void put(String id, Set<Long> chunks) {
        var tag = regions.getCompound(id);
        long[] desired = chunks.stream().mapToLong(Long::longValue).sorted().toArray();
        if (java.util.Arrays.equals(tag.getLongArray("Border"), desired)) return;
        tag.putLongArray("Border", desired);
        regions.put(id, tag);
        setDirty();
    }

    public void annex(String id, String worksite, Set<Long> chunks) {
        if (!regions.contains(id)) return;
        var annexes = regions.getCompound(id).getCompound("Annexes");
        annexes.putLongArray(worksite, chunks.stream().mapToLong(Long::longValue).toArray());
        regions.getCompound(id).put("Annexes", annexes);
        setDirty();
    }

    public void removeAnnex(String id, String worksite) {
        var tag = regions.getCompound(id).getCompound("Annexes");
        tag.remove(worksite);
        setDirty();
    }

    public void remove(String id) {
        regions.remove(id);
        setDirty();
    }

    public Map<String, RegionShape> shapes() {
        var result = new HashMap<String, RegionShape>();
        for (String id : regions.getAllKeys()) {
            var tag = regions.getCompound(id);
            var border = new HashSet<Long>();
            for (long p : tag.getLongArray("Border")) border.add(p);
            var dependencies = new HashSet<Long>();
            var annexes = tag.getCompound("Annexes");
            for (String key : annexes.getAllKeys())
                for (long p : annexes.getLongArray(key)) dependencies.add(p);
            result.put(id, new RegionShape(border, dependencies));
        }
        return result;
    }

    public static String village(long chunk) {
        return "village:" + chunk;
    }

    public void discover(ServerLevel level) {
        // Looking up a structure near a player uses already-loaded structure references.
        for (var player : level.players()) {
            var start = ArchitectProjects.start(level, player.blockPosition());
            if (!start.isValid()) continue;
            var box = start.getBoundingBox();
            String id = village(start.getChunkPos().toLong());
            var tag = regions.getCompound(id);
            tag.putIntArray(
                    "NativeBounds",
                    new int[] {
                        box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()
                    });
            regions.put(id, tag);
        }
        var towns = VillageConstructionData.get(level).records();
        for (String id : new ArrayList<>(regions.getAllKeys())) {
            var tag = regions.getCompound(id);
            int[] a = tag.getIntArray("NativeBounds");
            if (a.length != 6) continue;
            var box = new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]);
            long town;
            try {
                town = Long.parseLong(id.substring("village:".length()));
            } catch (RuntimeException invalid) {
                continue;
            }
            var record = towns.get(town);
            if (record != null) {
                var buildings = record.getCompound("Buildings");
                for (String key : buildings.getAllKeys()) {
                    int[] b = buildings.getCompound(key).getIntArray("Bounds");
                    if (b.length == 6)
                        box.encapsulate(
                                new BoundingBox(
                                        b[0] - 3, b[1], b[2] - 3, b[3] + 3, b[4], b[5] + 3));
                }
                for (var site : ConstructionSites.records(record)) {
                    var project = site.getCompound("Project");
                    if (project.contains("Template") && !project.contains("Inline")) {
                        var idTemplate =
                                net.minecraft.resources.ResourceLocation.tryParse(
                                        project.getString("Template"));
                        if (idTemplate != null) {
                            var template = level.getStructureManager().get(idTemplate);
                            if (template.isPresent()) {
                                var bounds =
                                        template.get()
                                                .getBoundingBox(
                                                        new StructurePlaceSettings()
                                                                .setRotation(
                                                                        Rotation.valueOf(
                                                                                project.getString(
                                                                                        "Rotation"))),
                                                        BlockPos.of(project.getLong("Origin")));
                                box.encapsulate(
                                        new BoundingBox(
                                                bounds.minX() - 3,
                                                bounds.minY(),
                                                bounds.minZ() - 3,
                                                bounds.maxX() + 3,
                                                bounds.maxY(),
                                                bounds.maxZ() + 3));
                            }
                        }
                    }
                }
            }
            put(id, RegionShape.rectangle(box.minX(), box.minZ(), box.maxX(), box.maxZ()));
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
        tag.put("Regions", regions.copy());
        return tag;
    }
}
