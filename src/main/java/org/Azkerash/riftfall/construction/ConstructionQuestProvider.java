package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;

import org.Azkerash.riftfall.construction.binding.BlueprintBinding;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/**
 * The only ledger adapter that knows about villages, architect worksites or construction orders.
 */
public final class ConstructionQuestProvider implements QuestProviders.Provider {
    public static final ResourceLocation ID = ResourceLocation.parse("riftfall:construction");

    @Override
    public List<QuestProviders.SupplyOffer> supplies(QuestActor actor, long village) {
        if (!(actor.entity().level() instanceof ServerLevel level)) return List.of();
        var out = new ArrayList<QuestProviders.SupplyOffer>();
        var root = VillageConstructionData.get(level).village(village);
        for (var record : ConstructionSites.records(root)) {
            var project = record.getCompound("Project");
            if (project.getString("Id").isEmpty() || !project.contains("MaterialStore")) continue;
            var pos = net.minecraft.core.BlockPos.of(project.getLong("MaterialStore"));
            if (!level.hasChunkAt(pos)
                    || !(level.getBlockEntity(pos)
                            instanceof org.Azkerash.riftfall.economy.StockChest)) continue;
            for (var tag : project.getList("Orders", Tag.TAG_COMPOUND)) {
                var order = (CompoundTag) tag;
                if (order.getBoolean("Done") || order.hasUUID("Claimant")) continue;
                var token = new CompoundTag();
                token.putString("Provider", ID.toString());
                token.putString("Owner", actor.id().toString());
                token.putString("Dimension", level.dimension().location().toString());
                token.putLong("Village", village);
                token.putString("Project", project.getString("Id"));
                token.putString("Order", order.getString("Id"));
                out.add(
                        new QuestProviders.SupplyOffer(
                                token,
                                pos,
                                MaterialOrders.requirements(order),
                                () -> {
                                    if (!QuestClaims.claim(order, actor.id(), QuestClaims.Kind.NPC))
                                        return false;
                                    VillageConstructionData.get(level).setDirty();
                                    return true;
                                }));
            }
        }
        return out;
    }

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
        var root = VillageConstructionData.get(level).village(locator.getLong("Village"));
        var r = ConstructionSites.project(root, locator.getString("Project"));
        if (r == null) return null;
        var p = r.getCompound("Project");
        for (var tag : p.getList("Orders", Tag.TAG_COMPOUND)) {
            var order = (CompoundTag) tag;
            if (order.getString("Id").equals(locator.getString("Order"))
                    && !order.getBoolean("Done")
                    && QuestClaims.owns(order, actor.id(), actor.kind())) {
                return new QuestProviders.Task() {
                    public net.minecraft.core.BlockPos destination() {
                        var chest = stock();
                        return chest == null ? null : chest.getBlockPos();
                    }

                    private Mob issuer() {
                        if (r.hasUUID("Architect")
                                && level.getEntity(r.getUUID("Architect")) instanceof Mob npc
                                && npc.isAlive()
                                && ArchitectConstruction.isArchitect(npc)) return npc;
                        for (String id : root.getCompound("ArchitectRoster").getAllKeys()) {
                            var entity = level.getEntity(java.util.UUID.fromString(id));
                            if (entity instanceof Mob npc
                                    && npc.isAlive()
                                    && ArchitectConstruction.isArchitect(npc)
                                    && BlueprintBinding.distanceSquared(npc, actor.entity()) < 64)
                                return npc;
                        }
                        return null;
                    }

                    public List<QuestRequirement> requirements() {
                        return MaterialOrders.requirements(order);
                    }

                    public CompoundTag progress() {
                        ConstructionSites.bindQuest(root, r);
                        return r.getCompound("Quest").getCompound("Progress");
                    }

                    private org.Azkerash.riftfall.economy.StockChest stock() {
                        var project = r.getCompound("Project");
                        if (!project.contains("MaterialStore")) return null;
                        var pos = net.minecraft.core.BlockPos.of(project.getLong("MaterialStore"));
                        return level.hasChunkAt(pos)
                                        && level.getBlockEntity(pos)
                                                instanceof
                                                org.Azkerash.riftfall.economy.StockChest chest
                                ? chest
                                : null;
                    }

                    private boolean nearStock(QuestActor subject) {
                        var chest = stock();
                        if (chest == null
                                || subject.entity().level() != level
                                || BlueprintBinding.worldPoint(level, subject.entity().position())
                                                .distanceToSqr(
                                                        BlueprintBinding.worldPoint(
                                                                level,
                                                                net.minecraft.world.phys.Vec3
                                                                        .atCenterOf(
                                                                                chest
                                                                                        .getBlockPos())))
                                        > 12.25) return false;
                        var hit =
                                level.clip(
                                        new net.minecraft.world.level.ClipContext(
                                                BlueprintBinding.worldPoint(
                                                        level, subject.entity().getEyePosition()),
                                                BlueprintBinding.worldPoint(
                                                        level,
                                                        net.minecraft.world.phys.Vec3.atCenterOf(
                                                                chest.getBlockPos())),
                                                net.minecraft.world.level.ClipContext.Block
                                                        .COLLIDER,
                                                net.minecraft.world.level.ClipContext.Fluid.NONE,
                                                subject.entity()));
                        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                                || hit.getBlockPos().equals(chest.getBlockPos());
                    }

                    public boolean canSubmit(QuestActor subject) {
                        var npc = issuer();
                        boolean nearby =
                                !order.getBoolean("Done")
                                        && QuestClaims.owns(order, subject.id(), subject.kind())
                                        && subject.entity().level() == level
                                        && (nearStock(subject)
                                                || subject.kind() == QuestClaims.Kind.PLAYER
                                                        && npc != null
                                                        && BlueprintBinding.distanceSquared(
                                                                        npc, subject.entity())
                                                                < 64
                                                        && BlueprintBinding.sight(
                                                                npc, subject.entity()));
                        if (!nearby) return false;
                        var chest = stock();
                        return chest == null
                                || org.Azkerash.riftfall
                                        .quest
                                        .QuestHandIns
                                        .plan(
                                                requirements(),
                                                subject.inventory(),
                                                chest,
                                                progress(),
                                                s -> 0)
                                        .isPresent();
                    }

                    public boolean submit(QuestActor subject) {
                        if (!canSubmit(subject)) return false;
                        var npc = issuer();
                        var chest = stock();
                        if (nearStock(subject) && chest != null)
                            return MaterialOrders.fulfillAtStock(
                                    level, root, r, subject, order, chest, npc);
                        return npc != null
                                && ConstructionSites.withRecord(
                                        npc,
                                        r,
                                        () -> MaterialOrders.fulfillActor(npc, subject, order));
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
