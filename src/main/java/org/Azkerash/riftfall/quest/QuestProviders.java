package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Opaque locators allow every NPC system to own its domain state and storage. */
public final class QuestProviders {
    public interface Provider {
        Task resolve(QuestActor actor, CompoundTag locator);

        default QuestMarkers.Marker marker(
                net.minecraft.world.entity.Mob npc,
                net.minecraft.server.level.ServerPlayer viewer) {
            return null;
        }
    }

    public interface Task {
        List<QuestRequirement> requirements();

        default CompoundTag progress() {
            return new CompoundTag();
        }

        boolean canSubmit(QuestActor actor);

        boolean submit(QuestActor actor);

        boolean release(QuestActor actor);
    }

    private static final Map<ResourceLocation, Provider> PROVIDERS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static void register(ResourceLocation id, Provider provider) {
        if (PROVIDERS.putIfAbsent(id, provider) != null) {
            throw new IllegalStateException("Duplicate quest provider " + id);
        }
    }

    public static Task resolve(QuestActor actor, CompoundTag locator) {
        if (!actor.id().toString().equals(locator.getString("Owner"))) {
            return null;
        }
        var id = ResourceLocation.tryParse(locator.getString("Provider"));
        var provider = id == null ? null : PROVIDERS.get(id);
        return provider == null ? null : provider.resolve(actor, locator);
    }

    public static QuestMarkers.Marker marker(
            net.minecraft.world.entity.Mob npc, net.minecraft.server.level.ServerPlayer viewer) {
        for (var provider : PROVIDERS.values()) {
            var marker = provider.marker(npc, viewer);
            if (marker != null) {
                return marker;
            }
        }
        return null;
    }

    private QuestProviders() {}
}
