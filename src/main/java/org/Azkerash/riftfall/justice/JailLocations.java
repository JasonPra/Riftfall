package org.Azkerash.riftfall.justice;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Jail addresses outlive loaded chunks, including jailhouses completed by an architect. */
public final class JailLocations extends SavedData {
    private CompoundTag moves = new CompoundTag();
    private final Set<Long> positions = new HashSet<>();
    private static final Factory<JailLocations> FACTORY =
            new Factory<>(
                    JailLocations::new,
                    (tag, access) -> {
                        var result = new JailLocations();
                        for (long pos : tag.getLongArray("Jails")) {
                            result.positions.add(pos);
                        }
                        result.moves = tag.getCompound("Moved").copy();
                        return result;
                    },
                    null);

    public static JailLocations get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "riftfall_jails");
    }

    public Set<BlockPos> positions() {
        var result = new HashSet<BlockPos>();
        positions.forEach(p -> result.add(BlockPos.of(p)));
        return result;
    }

    public BlockPos resolve(BlockPos original) {
        var pos = original;
        var seen = new HashSet<Long>();
        while (moves.contains(Long.toString(pos.asLong())) && seen.add(pos.asLong()))
            pos = BlockPos.of(moves.getLong(Long.toString(pos.asLong())));
        return pos;
    }

    public void moved(BlockPos old, BlockPos next) {
        positions.remove(old.asLong());
        positions.add(next.asLong());
        moves.putLong(Long.toString(old.asLong()), next.asLong());
        setDirty();
    }

    public void add(BlockPos pos) {
        if (positions.add(pos.asLong())) {
            setDirty();
        }
    }

    public void remove(BlockPos pos) {
        if (positions.remove(pos.asLong())) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
        tag.put("Moved", moves.copy());
        tag.putLongArray("Jails", positions.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }
}
