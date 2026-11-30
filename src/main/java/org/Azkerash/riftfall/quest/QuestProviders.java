package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Opaque locators allow every NPC system to own its domain state and storage. */
public final class QuestProviders {
    public interface Provider {
        Task resolve(QuestActor actor, CompoundTag locator);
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

    private QuestProviders() {}
}
