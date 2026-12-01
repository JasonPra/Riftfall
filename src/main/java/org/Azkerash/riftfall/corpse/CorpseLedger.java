package org.Azkerash.riftfall.corpse;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Cross-dimensional corpse ownership, shared by physics, settled blocks, looting and harvesting.
 */
public final class CorpseLedger extends SavedData {
    private final Map<UUID, CorpseRecord> records = new HashMap<>();
    private static final Factory<CorpseLedger> FACTORY =
            new Factory<>(
                    CorpseLedger::new,
                    (tag, access) -> {
                        var result = new CorpseLedger();
                        for (var entry : tag.getList("Corpses", Tag.TAG_COMPOUND))
                            result.add(CorpseRecord.load((CompoundTag) entry, access));
                        return result;
                    },
                    null);

    public static CorpseLedger get(ServerLevel level) {
        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(FACTORY, "riftfall_corpses");
    }

    public CorpseRecord get(UUID id) {
        return records.get(id);
    }

    public boolean add(CorpseRecord corpse) {
        if (records.putIfAbsent(corpse.id, corpse) != null) return false;
        corpse.onChange(this::setDirty);
        setDirty();
        return true;
    }

    public boolean move(
            UUID id,
            CorpsePlacement.Form form,
            String holder,
            long revision,
            CorpsePlacement.Form next,
            String destination) {
        var record = get(id);
        if (record == null || !record.placement.move(form, holder, revision, next, destination))
            return false;
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
        var list = new ListTag();
        records.values().forEach(c -> list.add(c.save(access)));
        tag.put("Corpses", list);
        return tag;
    }
}
