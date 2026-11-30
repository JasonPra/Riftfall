package org.Azkerash.riftfall.construction;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Village-owned projects survive architect death, entity unloads and server restarts. */
public final class VillageConstructionData extends SavedData {
    private CompoundTag villages = new CompoundTag();
    private static final Factory<VillageConstructionData> FACTORY =
            new Factory<>(
                    VillageConstructionData::new,
                    (tag, access) -> {
                        var data = new VillageConstructionData();
                        data.villages = tag.getCompound("Villages");
                        return data;
                    },
                    null);

    public static VillageConstructionData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "riftfall_village_construction");
    }

    public CompoundTag village(long id) {
        String key = Long.toString(id);
        if (!villages.contains(key)) {
            villages.put(key, new CompoundTag());
            setDirty();
        }
        return villages.getCompound(key);
    }

    /** Saved backing for the priority scheduler; active-site integration is a separate adapter. */
    public CompoundTag jobBoard(long village) {
        var record = village(village);
        if (!record.contains("ConstructionJobs")) record.put("ConstructionJobs", new CompoundTag());
        setDirty();
        return record.getCompound("ConstructionJobs");
    }

    public java.util.Map<Long, CompoundTag> records() {
        var result = new java.util.HashMap<Long, CompoundTag>();
        for (String key : villages.getAllKeys()) {
            try {
                result.put(Long.parseLong(key), villages.getCompound(key));
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
        for (var root : records().values()) ConstructionSites.detachShared(root);
        tag.put("Villages", villages.copy());
        return tag;
    }
}
