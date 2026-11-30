package org.Azkerash.riftfall.association;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.*;

/**
 * Vacancies survive unloads. Only a confirmed death or removed station frees a living guard seat.
 */
@EventBusSubscriber(modid = "riftfall")
public final class GuardRoster extends SavedData {
    private CompoundTag posts = new CompoundTag();
    private static final Factory<GuardRoster> FACTORY =
            new Factory<>(
                    GuardRoster::new,
                    (tag, lookup) -> {
                        var r = new GuardRoster();
                        r.posts = tag.getCompound("Posts");
                        return r;
                    },
                    null);

    public static GuardRoster get(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(FACTORY, "riftfall_guard_roster");
    }

    public Optional<UUID> guard(BlockPos pos) {
        var p = posts.getCompound(Long.toString(pos.asLong()));
        return p.hasUUID("Guard") ? Optional.of(p.getUUID("Guard")) : Optional.empty();
    }

    public boolean bind(BlockPos pos, UUID guard) {
        if (guard(pos).isPresent()) return false;
        var tag = new CompoundTag();
        tag.putUUID("Guard", guard);
        posts.put(Long.toString(pos.asLong()), tag);
        setDirty();
        return true;
    }

    public void remove(BlockPos pos) {
        posts.remove(Long.toString(pos.asLong()));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("Posts", posts.copy());
        return tag;
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AssociationNpc npc)
                || !(npc.level() instanceof ServerLevel current)
                || !npc.getPersistentData().contains("GuardPost")) return;
        var dimension =
                net.minecraft.resources.ResourceLocation.tryParse(
                        npc.getPersistentData().getString("GuardPostDimension"));
        if (dimension == null) return;
        var level =
                current.getServer()
                        .getLevel(
                                net.minecraft.resources.ResourceKey.create(
                                        net.minecraft.core.registries.Registries.DIMENSION,
                                        dimension));
        if (level == null) return;
        var pos = BlockPos.of(npc.getPersistentData().getLong("GuardPost"));
        var roster = get(level);
        if (roster.guard(pos).filter(npc.getUUID()::equals).isEmpty()) return;
        roster.remove(pos);
        // POI data can be released without loading or generating the station's chunk.
        if (level.getPoiManager().existsAtPosition(GuardStations.SITE, pos))
            level.getPoiManager().release(pos);
    }
}
