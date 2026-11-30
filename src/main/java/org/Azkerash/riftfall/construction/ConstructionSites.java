package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import org.Azkerash.riftfall.compat.settlement.CivicPlots;

import java.util.*;
import java.util.function.Supplier;

/**
 * Live adapter: every site keeps its own progress, scaffolding, receipts and escrow while paused.
 */
public final class ConstructionSites {
    private record Context(Mob npc, CompoundTag record) {}

    private static final ThreadLocal<Context> CONTEXT = new ThreadLocal<>();

    static CompoundTag root(Mob npc) {
        return VillageConstructionData.get((ServerLevel) npc.level())
                .village(npc.getPersistentData().getLong("BuilderVillage"));
    }

    public static <T> T withRecord(Mob npc, CompoundTag record, Supplier<T> action) {
        if (record != root(npc)) view(root(npc), record);
        var previous = CONTEXT.get();
        CONTEXT.set(new Context(npc, record));
        try {
            return action.get();
        } finally {
            if (previous == null) CONTEXT.remove();
            else CONTEXT.set(previous);
        }
    }

    static CompoundTag board(CompoundTag root) {
        if (!root.contains("ConstructionJobs")) root.put("ConstructionJobs", new CompoundTag());
        return root.getCompound("ConstructionJobs");
    }

    static CompoundTag shared(CompoundTag root, String key) {
        if (!root.contains(key)) root.put(key, new CompoundTag());
        return root.getCompound(key);
    }

    static void bindQuest(CompoundTag root, CompoundTag state) {
        var quests = shared(root, "QuestLedgers");
        String id = state.getString("QuestId");
        if (state.contains("Quest")) {
            var quest = state.getCompound("Quest");
            String present = quest.getString("Id");
            if (!present.isEmpty()) {
                id = present;
                if (!quests.contains(id)) quests.put(id, quest);
                state.putString("QuestId", id);
            }
        }
        if (!id.isEmpty() && quests.contains(id)) state.put("Quest", quests.getCompound(id));
    }

    static void remember(Mob npc, CompoundTag state, CompoundTag project) {
        boolean outstanding = false;
        for (var tag : project.getList("Orders", Tag.TAG_COMPOUND)) {
            var order = (CompoundTag) tag;
            if (order.hasUUID("Claimant") && !order.getBoolean("Done")) {
                outstanding = true;
                break;
            }
        }
        if (!outstanding || project.getString("Id").isEmpty()) return;
        var root = root(npc);
        bindQuest(root, state);
        var contract = new CompoundTag();
        var copy = project.copy();
        for (String field : List.of("Scaffold", "ScaffoldCursor", "WorkDone", "WorkstationMoves"))
            copy.remove(field);
        if (!copy.contains("MaterialStore") && copy.getString("Kind").equals("builders_hut"))
            copy.putLong(
                    "MaterialStore",
                    ArchitectProjects.position(copy, new BlockPos(9, 1, 4)).asLong());
        contract.put("Project", copy);
        contract.putBoolean("CompletedContract", true);
        contract.putBoolean("SiteRecord", true);
        if (state.hasUUID("Architect")) contract.putUUID("Architect", state.getUUID("Architect"));
        if (state.contains("QuestId")) contract.putString("QuestId", state.getString("QuestId"));
        shared(root, "ContractArchives").put(copy.getString("Id"), contract);
    }

    static CompoundTag view(CompoundTag root, CompoundTag state) {
        bindQuest(root, state);
        for (String key : List.of("Buildings", "PendingRewards", "Damage"))
            state.put(key, shared(root, key));
        for (String key : root.getAllKeys())
            if (key.startsWith("Completed_")) state.putBoolean(key, root.getBoolean(key));
        return state;
    }

    static CompoundTag record(Mob npc) {
        var override = CONTEXT.get();
        if (override != null && override.npc() == npc) return override.record();
        var root = root(npc);
        var board = board(root);
        var key = ConstructionJobQueue.assigned(board, npc.getUUID());
        return key.isEmpty() ? root : view(root, ConstructionJobQueue.state(board, key));
    }

    public static List<CompoundTag> records(CompoundTag root) {
        var result = new ArrayList<CompoundTag>();
        result.add(root);
        var b = board(root);
        for (String key : ConstructionJobQueue.keys(b)) {
            var state = ConstructionJobQueue.state(b, key);
            if (state.contains("Project")) result.add(view(root, state));
        }
        return result;
    }

    public static CompoundTag project(CompoundTag root, String id) {
        for (var r : records(root))
            if (r.getCompound("Project").getString("Id").equals(id)) return r;
        var archived = root.getCompound("ContractArchives").getCompound(id);
        return archived.contains("Project") ? view(root, archived) : null;
    }

    static String workshopKey(Mob npc) {
        var root = root(npc);
        var owners = shared(root, "WorkshopOwners");
        if (owners.contains(npc.getStringUUID())) return owners.getString(npc.getStringUUID());
        var buildings = root.getCompound("Buildings");
        var candidates = new ArrayList<>(buildings.getAllKeys());
        candidates.sort(
                Comparator.comparingDouble(
                        key ->
                                ArchitectProjects.position(
                                                buildings.getCompound(key), new BlockPos(9, 1, 4))
                                        .distSqr(npc.blockPosition())));
        for (String key : candidates) {
            var building = buildings.getCompound(key);
            if (!building.getString("Kind").equals("builders_hut")
                    || owners.getAllKeys().stream()
                            .anyMatch(id -> owners.getString(id).equals(key))) continue;
            var pos = ArchitectProjects.position(building, new BlockPos(9, 1, 4));
            if (!npc.level().hasChunkAt(pos)
                    || !(npc.level().getBlockEntity(pos)
                            instanceof org.Azkerash.riftfall.economy.StockChest chest)
                    || chest.owner() != null && !chest.owner().equals(npc.getUUID())) continue;
            owners.putString(npc.getStringUUID(), key);
            chest.claim(npc.getUUID());
            VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
            return key;
        }
        return "builders_hut:" + npc.getStringUUID();
    }

    static boolean hasWorkshop(Mob npc) {
        var b = root(npc).getCompound("Buildings").getCompound(workshopKey(npc));
        if (b.isEmpty()) return false;
        var p = ArchitectProjects.position(b, new BlockPos(9, 1, 4));
        if (npc.level().hasChunkAt(p)
                && npc.level().getBlockEntity(p)
                        instanceof org.Azkerash.riftfall.economy.StockChest) return true;
        for (var record : records(root(npc))) {
            var project = record.getCompound("Project");
            var move = project.getCompound(RelocationJobs.KEY);
            if (move.getString("BuildingKey").equals(workshopKey(npc)) && move.hasUUID("Body"))
                return true;
        }
        return false;
    }

    static boolean intersects(BoundingBox a, BoundingBox b) {
        return a.minX() - 2 <= b.maxX()
                && a.maxX() + 2 >= b.minX()
                && a.minZ() - 2 <= b.maxZ()
                && a.maxZ() + 2 >= b.minZ();
    }

    public static List<BoundingBox> footprints(ServerLevel level, CompoundTag p) {
        var result = new ArrayList<BoundingBox>();
        if (Demolition.active(p)) return java.util.List.of(Demolition.bounds(p));
        if (RelocationJobs.active(p)) {
            var r = p.getCompound(RelocationJobs.KEY);
            for (String key : List.of("SourceBounds", "TargetBounds", "TransitBounds"))
                if (r.getIntArray(key).length == 6) result.add(RelocationJobs.box(r, key));
            return result;
        }
        if (!p.contains("Template")) return result;
        net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate t;
        if (p.contains("Inline")) {
            t = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
            t.load(
                    level.holderLookup(net.minecraft.core.registries.Registries.BLOCK),
                    p.getCompound("Inline"));
        } else {
            var found =
                    level.getStructureManager()
                            .get(
                                    net.minecraft.resources.ResourceLocation.parse(
                                            p.getString("Template")));
            if (found.isEmpty()) return result;
            t = found.get();
        }
        result.add(
                t.getBoundingBox(
                        new StructurePlaceSettings()
                                .setRotation(Rotation.valueOf(p.getString("Rotation"))),
                        BlockPos.of(p.getLong("Origin"))));
        return result;
    }

    public static boolean reserved(ServerLevel level, CompoundTag root, BoundingBox box) {
        for (var r : records(root))
            for (var footprint : footprints(level, r.getCompound("Project")))
                if (intersects(footprint, box)) return true;
        return false;
    }

    public static String enqueue(
            ServerLevel level,
            long village,
            CompoundTag project,
            int priority,
            UUID workshopOwner) {
        var root = VillageConstructionData.get(level).village(village);
        var state = new CompoundTag();
        var p = project.copy();
        if (!p.contains("Id")) p.putString("Id", UUID.randomUUID().toString());
        if (workshopOwner != null) {
            p.putBoolean("OwnWorkshop", true);
            p.putUUID("WorkshopOwner", workshopOwner);
        }
        state.put("Project", p);
        state.putBoolean("SiteRecord", true);
        String id = p.getString("Id");
        ConstructionJobQueue.enqueue(
                board(root), id, state, priority, workshopOwner, workshopOwner != null);
        VillageConstructionData.get(level).setDirty();
        return id;
    }

    static void detachShared(CompoundTag root) {
        var all = new ArrayList<CompoundTag>();
        for (String key : ConstructionJobQueue.keys(board(root)))
            all.add(ConstructionJobQueue.state(board(root), key));
        for (String key : root.getCompound("ContractArchives").getAllKeys())
            all.add(root.getCompound("ContractArchives").getCompound(key));
        for (var state : all) {
            if (state.contains("QuestId")) state.remove("Quest");
            for (String common : List.of("Buildings", "PendingRewards", "Damage"))
                state.remove(common);
            for (String field : new ArrayList<>(state.getAllKeys()))
                if (field.startsWith("Completed_")) state.remove(field);
        }
    }

    static CompoundTag storeHut(Mob npc, CompoundTag record) {
        var project = record.getCompound("Project");
        if (!record.getBoolean("SiteRecord"))
            return ArchitectProjects.building(npc, "builders_hut");
        UUID owner = record.hasUUID("Architect") ? record.getUUID("Architect") : npc.getUUID();
        if (project.getBoolean("OwnWorkshop")) owner = project.getUUID("WorkshopOwner");
        var root = root(npc);
        String key = shared(root, "WorkshopOwners").getString(owner.toString());
        return root.getCompound("Buildings")
                .getCompound(key.isEmpty() ? "builders_hut:" + owner : key);
    }

    static int priority(CompoundTag project) {
        return project.getBoolean("OwnWorkshop")
                ? 10000
                : java.util.Set.of(
                                        "foresters_hut",
                                        "miners_lodge",
                                        "masons_quarry",
                                        "warehouse",
                                        "smithing_workshop")
                                .contains(project.getString("Kind"))
                        ? ConstructionJobQueue.PRODUCTION
                        : project.getString("Kind").equals("village_repairs")
                                        || project.getBoolean("Renovation")
                                ? ConstructionJobQueue.REPAIR
                                : ConstructionJobQueue.CIVIC;
    }

    static String archive(Mob npc) {
        var root = root(npc);
        if (!root.contains("Project")) return "";
        var state = new CompoundTag();
        state.putBoolean("SiteRecord", true);
        for (String key :
                List.of("Project", "ConstructionSupplies", "Quest", "QuestId", "NextKind"))
            if (root.contains(key)) {
                state.put(key, root.get(key));
                root.remove(key);
            }
        var p = state.getCompound("Project");
        if (!p.contains("Id")) p.putString("Id", UUID.randomUUID().toString());
        String key = p.getString("Id");
        ConstructionJobQueue.enqueue(
                board(root),
                key,
                state,
                priority(p),
                p.hasUUID("WorkshopOwner") ? p.getUUID("WorkshopOwner") : null,
                p.getBoolean("OwnWorkshop"));
        ArchitectProjects.dirty(npc);
        return key;
    }

    static void migrate(Mob npc) {
        var root = root(npc);
        if (!root.contains("Project")) return;
        var p = root.getCompound("Project");
        if (p.getString("Kind").equals("builders_hut")) {
            p.putBoolean("OwnWorkshop", true);
            p.putUUID(
                    "WorkshopOwner",
                    root.hasUUID("Architect") ? root.getUUID("Architect") : npc.getUUID());
        }
        archive(npc);
    }

    static void crew(CompoundTag root, String key) {
        var b = board(root);
        var state = ConstructionJobQueue.state(b, key);
        var ids = new ArrayList<>(ConstructionJobQueue.crew(b, key));
        ids.sort(Comparator.naturalOrder());
        if (state.hasUUID("Architect") && ids.remove(state.getUUID("Architect")))
            ids.add(0, state.getUUID("Architect"));
        state.remove("Architect");
        state.remove("AssistantArchitect");
        if (!ids.isEmpty()) state.putUUID("Architect", ids.get(0));
        if (ids.size() > 1) state.putUUID("AssistantArchitect", ids.get(1));
    }

    public static void schedule(Mob npc) {
        var root = root(npc);
        migrate(npc);
        var b = board(root);
        for (String id : new ArrayList<>(shared(root, "ArchitectRoster").getAllKeys())) {
            var entity = ((ServerLevel) npc.level()).getEntity(UUID.fromString(id));
            if (entity instanceof Mob former
                    && (!former.isAlive()
                            || !ArchitectConstruction.isArchitect(former)
                            || former.getPersistentData()
                                    .hasUUID(
                                            org.Azkerash.riftfall
                                                    .construction
                                                    .binding
                                                    .BlueprintBinding
                                                    .KEY))) {
                String prior = ConstructionJobQueue.assigned(b, former.getUUID());
                ConstructionJobQueue.release(b, former.getUUID());
                if (!prior.isEmpty()) crew(root, prior);
                if (!former.getPersistentData()
                        .hasUUID(org.Azkerash.riftfall.construction.binding.BlueprintBinding.KEY))
                    shared(root, "ArchitectRoster").remove(id);
            }
        }

        if (hasWorkshop(npc)) {
            for (String key : ConstructionJobQueue.keys(b)) {
                var state = ConstructionJobQueue.state(b, key);
                var project = state.getCompound("Project");
                if (!project.getBoolean("OwnWorkshop")
                        || !project.hasUUID("WorkshopOwner")
                        || !project.getUUID("WorkshopOwner").equals(npc.getUUID())
                        || project.getInt("WorkPlaced") > 0) continue;
                // Keep claimed receipts and supplied goods intact; stop redundant construction.
                ConstructionJobQueue.blocked(b, key, true);
                boolean claimed =
                        project.getList("Orders", Tag.TAG_COMPOUND).stream()
                                .map(CompoundTag.class::cast)
                                .anyMatch(
                                        order ->
                                                order.hasUUID("Claimant")
                                                        || order.getBoolean("Done"));
                if (!project.getBoolean("Approved")
                        && !claimed
                        && !state.contains("ConstructionSupplies")) {
                    ConstructionJobQueue.complete(b, key);
                    state.remove("Project");
                }
            }
        }
        if (!hasWorkshop(npc)
                && ConstructionJobQueue.keys(b).stream()
                        .noneMatch(
                                k -> {
                                    var p = ConstructionJobQueue.state(b, k).getCompound("Project");
                                    return p.getBoolean("OwnWorkshop")
                                            && p.hasUUID("WorkshopOwner")
                                            && p.getUUID("WorkshopOwner").equals(npc.getUUID());
                                })) {
            withRecord(
                    npc,
                    root,
                    () -> {
                        if (ArchitectProjects.planNew(npc, CivicPlots.Kind.BUILDER)) {
                            var p = root.getCompound("Project");
                            p.putBoolean("OwnWorkshop", true);
                            p.putUUID("WorkshopOwner", npc.getUUID());
                            p.putString("BuildingKey", workshopKey(npc));
                            archive(npc);
                        }
                        return null;
                    });
        }
        String previous = ConstructionJobQueue.assigned(b, npc.getUUID());
        String next = ConstructionJobQueue.assign(b, npc.getUUID(), hasWorkshop(npc));
        if (!previous.equals(next)) npc.getNavigation().stop();
        if (!previous.isEmpty()) {
            crew(root, previous);
            var old = view(root, ConstructionJobQueue.state(b, previous));
            if (!previous.equals(next)
                    && old.contains("Project")
                    && ConstructionJobQueue.crew(b, previous).isEmpty())
                ContributionPayments.pause(npc, old);
        }
        if (!next.isEmpty()) {
            crew(root, next);
            var state = view(root, ConstructionJobQueue.state(b, next));
            withRecord(
                    npc,
                    state,
                    () -> {
                        MaterialOrders.ensure(npc);
                        return null;
                    });
        }
        ArchitectProjects.dirty(npc);
    }

    static boolean paused(CompoundTag root, CompoundTag state) {
        if (state.getBoolean("CompletedContract")) return true;
        for (String key : ConstructionJobQueue.keys(board(root)))
            if (ConstructionJobQueue.state(board(root), key) == state)
                return ConstructionJobQueue.crew(board(root), key).isEmpty();
        return false;
    }

    static boolean planner(Mob npc) {
        var root = root(npc);
        var level = (ServerLevel) npc.level();
        if (root.hasUUID("Architect")
                && level.getEntity(root.getUUID("Architect")) instanceof Mob current
                && current.isAlive()
                && ArchitectConstruction.isArchitect(current)) return current == npc;
        return shared(root, "ArchitectRoster").getAllKeys().stream()
                        .map(UUID::fromString)
                        .sorted()
                        .map(level::getEntity)
                        .filter(
                                e ->
                                        e instanceof Mob m
                                                && m.isAlive()
                                                && ArchitectConstruction.isArchitect(m))
                        .findFirst()
                        .orElse(null)
                == npc;
    }

    static void plan(Mob npc) {
        if (!planner(npc) || !hasWorkshop(npc)) return;
        var root = root(npc);
        var b = board(root);
        for (String key : ConstructionJobQueue.keys(b)) {
            var state = view(root, ConstructionJobQueue.state(b, key));
            if (!state.contains("Project") && state.contains("NextKind"))
                withRecord(
                        npc,
                        state,
                        () -> {
                            if (ArchitectProjects.planNew(npc, CivicPlots.Kind.ASSOCIATION)) {
                                state.remove("NextKind");
                                ConstructionJobQueue.blocked(b, key, false);
                                ConstructionJobQueue.configure(
                                        b, key, ConstructionJobQueue.CIVIC, null, false);
                            }
                            return null;
                        });
        }
        withRecord(
                npc,
                root,
                () -> {
                    ArchitectProjects.planWaiting(npc);
                    archive(npc);
                    return null;
                });
    }

    static boolean pending(Mob npc, String kind) {
        return records(root(npc)).stream()
                .anyMatch(r -> r.getCompound("Project").getString("Kind").equals(kind));
    }

    static void finished(Mob npc, CompoundTag completed) {
        var root = root(npc);
        var b = board(root);
        var key = ConstructionJobQueue.assigned(b, npc.getUUID());
        if (completed.getBoolean("OwnWorkshop")) {
            var owner = completed.getUUID("WorkshopOwner");
            shared(root, "WorkshopOwners")
                    .putString(
                            owner.toString(),
                            completed.contains("BuildingKey")
                                    ? completed.getString("BuildingKey")
                                    : "builders_hut");
        }
        root.putBoolean("Completed_" + completed.getString("Kind"), true);
        if (key.isEmpty()) return;
        var state = ConstructionJobQueue.state(b, key);
        if (!state.contains("Project")) {
            if (state.contains("NextKind")) {
                ConstructionJobQueue.configure(b, key, ConstructionJobQueue.CIVIC, null, false);
                ConstructionJobQueue.blocked(b, key, true);
            } else ConstructionJobQueue.complete(b, key);
        } else {
            var p = state.getCompound("Project");
            ConstructionJobQueue.configure(b, key, priority(p), null, false);
        }
        ArchitectProjects.dirty(npc);
    }

    static void died(Mob npc) {
        var root = root(npc);
        var b = board(root);
        String key = ConstructionJobQueue.assigned(b, npc.getUUID());
        ConstructionJobQueue.release(b, npc.getUUID());
        if (!key.isEmpty()) crew(root, key);
        shared(root, "ArchitectRoster").remove(npc.getStringUUID());
        var owners = shared(root, "WorkshopOwners");
        String workshop = owners.getString(npc.getStringUUID());
        owners.remove(npc.getStringUUID());
        var building = root.getCompound("Buildings").getCompound(workshop);
        if (!building.isEmpty()) {
            var pos = ArchitectProjects.position(building, new BlockPos(9, 1, 4));
            if (npc.level().hasChunkAt(pos)
                    && npc.level().getBlockEntity(pos)
                            instanceof org.Azkerash.riftfall.economy.StockChest chest
                    && npc.getUUID().equals(chest.owner())) chest.claim(null);
        }
        for (String player : root.getCompound("PendingRewards").getAllKeys())
            for (var tag : root.getCompound("PendingRewards").getList(player, Tag.TAG_COMPOUND)) {
                var receipt = (CompoundTag) tag;
                if (receipt.hasUUID("Issuer") && receipt.getUUID("Issuer").equals(npc.getUUID()))
                    receipt.remove("Issuer");
            }
        for (String id : root.getCompound("QuestLedgers").getAllKeys()) {
            var q = root.getCompound("QuestLedgers").getCompound(id);
            if (q.hasUUID("Issuer") && q.getUUID("Issuer").equals(npc.getUUID())) {
                q.remove("Issuer");
                q.remove("IssuerName");
            }
        }
    }

    private ConstructionSites() {}
}
