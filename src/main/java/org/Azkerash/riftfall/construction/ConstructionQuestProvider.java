package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;

import org.Azkerash.riftfall.quest.*;

import java.util.*;

/**
 * The only ledger adapter that knows about villages, architect worksites or construction orders.
 */
public final class ConstructionQuestProvider implements QuestProviders.Provider {
    public static final ResourceLocation ID = ResourceLocation.parse("riftfall:construction");

    @Override
    public QuestMarkers.Marker marker(Mob npc, ServerPlayer viewer) {
        if (!ArchitectConstruction.isArchitect(npc)
                || !npc.getPersistentData().contains("BuilderVillage")) {
            return null;
        }
        if (!ArchitectProjects.pending(npc, viewer).isEmpty()) {
            return new QuestMarkers.Marker(QuestMarkers.Icon.READY, false);
        }
        var record = ArchitectProjects.record(npc);
        if (!record.contains("Project")) {
            return null;
        }
        var project = record.getCompound("Project");
        var candidates = new ArrayList<CompoundTag>();
        for (var tag : project.getList("Orders", Tag.TAG_COMPOUND)) {
            var order = (CompoundTag) tag;
            if (MaterialOrders.visible(order, viewer.getUUID())) {
                candidates.add(order);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        boolean involved =
                record.getCompound("Quest").getCompound("Members").contains(viewer.getStringUUID());
        if (!involved) {
            return new QuestMarkers.Marker(QuestMarkers.Icon.AVAILABLE, false);
        }
        String missing = project.getString("Missing");
        candidates.sort(
                Comparator.<CompoundTag>comparingInt(order -> shortagePriority(order, missing))
                        .thenComparingInt(
                                order ->
                                        QuestClaims.owns(
                                                        order,
                                                        viewer.getUUID(),
                                                        QuestClaims.Kind.PLAYER)
                                                ? 0
                                                : 1)
                        .thenComparingInt(order -> order.getInt("Phase")));
        var order = candidates.getFirst();
        var icon =
                switch (MaterialOrders.Category.valueOf(order.getString("Category"))) {
                    case WOOD -> QuestMarkers.Icon.WOOD;
                    case MASONRY -> QuestMarkers.Icon.STONE;
                    case METAL -> QuestMarkers.Icon.METAL;
                    case FURNISHINGS -> QuestMarkers.Icon.FURNISHINGS;
                    case TOOLS -> QuestMarkers.Icon.TOOL;
                };
        return new QuestMarkers.Marker(icon, true);
    }

    private static int shortagePriority(CompoundTag order, String missing) {
        if (missing.isEmpty()) {
            return 1;
        }
        if (missing.equals("a building tool")) {
            return order.getString("Category").equals(MaterialOrders.Category.TOOLS.name()) ? 0 : 1;
        }
        return MaterialOrders.needs(order).stream()
                        .anyMatch(
                                need ->
                                        new net.minecraft.world.item.ItemStack(need.item())
                                                .getHoverName()
                                                .getString()
                                                .equals(missing))
                ? 0
                : 1;
    }

    @Override
    public QuestProviders.Task resolve(QuestActor actor, CompoundTag locator) {
        if (!(actor.entity().level() instanceof ServerLevel current)) {
            return null;
        }
        var dimension = ResourceLocation.tryParse(locator.getString("Dimension"));
        if (dimension == null) {
            return null;
        }
        var level =
                current.getServer()
                        .getLevel(
                                ResourceKey.create(
                                        net.minecraft.core.registries.Registries.DIMENSION,
                                        dimension));
        if (level == null) {
            return null;
        }
        var r = VillageConstructionData.get(level).village(locator.getLong("Village"));
        var p = r.getCompound("Project");
        if (!locator.getString("Project").equals(p.getString("Id"))) {
            return null;
        }
        for (var tag : p.getList("Orders", Tag.TAG_COMPOUND)) {
            var order = (CompoundTag) tag;
            if (order.getString("Id").equals(locator.getString("Order"))
                    && !order.getBoolean("Done")
                    && QuestClaims.owns(order, actor.id(), actor.kind())) {
                return new QuestProviders.Task() {
                    private Mob issuer() {
                        return r.hasUUID("Architect")
                                        && level.getEntity(r.getUUID("Architect"))
                                                instanceof Mob npc
                                        && ArchitectConstruction.isArchitect(npc)
                                        && npc.isAlive()
                                ? npc
                                : null;
                    }

                    public List<QuestRequirement> requirements() {
                        return MaterialOrders.requirements(order);
                    }

                    public CompoundTag progress() {
                        return r.getCompound("Quest").getCompound("Progress");
                    }

                    public boolean canSubmit(QuestActor subject) {
                        var npc = issuer();
                        return npc != null
                                && subject.entity().level() == level
                                && npc.distanceToSqr(subject.entity()) < 64;
                    }

                    public boolean submit(QuestActor subject) {
                        var npc = issuer();
                        return canSubmit(subject)
                                && npc != null
                                && MaterialOrders.fulfillActor(npc, subject, order);
                    }

                    public boolean release(QuestActor subject) {
                        if (!QuestClaims.release(order, subject.id(), subject.kind())) {
                            return false;
                        }
                        VillageConstructionData.get(level).setDirty();
                        return true;
                    }
                };
            }
        }
        return null;
    }
}
