package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.AABB;

import org.Azkerash.riftfall.gathering.ProductionWorkplaces;

import java.util.*;

/** Positive replacement evidence feeds the existing shared demolition/construction queue. */
public final class VillagePlanner {
    static final int GRACE = 2400;
    private static final Set<String> PRODUCTION =
            Set.of(
                    "foresters_hut",
                    "miners_lodge",
                    "masons_quarry",
                    "warehouse",
                    "smithing_workshop");

    static String replacementKind(CompoundTag old) {
        var kind = old.getString("Kind");
        if (PRODUCTION.contains(kind)) return kind;
        var id = ResourceLocation.tryParse(old.getString("Template"));
        if (id != null
                && id.getNamespace().equals("minecraft")
                && id.getPath().contains("/houses/")) {
            String name = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
            if (name.matches("[a-z]+_(weaponsmith|tool_smith|armorer_house)_[0-9]+"))
                return "smithing_workshop";
        }
        return "";
    }

    private static boolean inUse(
            ServerLevel l, CompoundTag root, String key, CompoundTag old, String ignoredJob) {
        var box = RelocationJobs.box(old, "Bounds");
        for (String owner : root.getCompound("WorkshopOwners").getAllKeys())
            if (root.getCompound("WorkshopOwners").getString(owner).equals(key)) return true;
        for (var r : ConstructionSites.records(root)) {
            var p = r.getCompound("Project");
            if (!p.isEmpty()
                    && !p.getString("Id").equals(ignoredJob)
                    && (p.getString("BuildingKey").equals(key)
                            || !p.getString("Kind").isEmpty() && p.getString("Kind").equals(key)))
                return true;
        }
        for (var p : RelocationJobs.positions(box)) {
            if (!l.hasChunkAt(p)
                    || VillageProperty.playerLand(l, p)
                    || l.getBlockState(p).getBlock() instanceof BedBlock) return true;
        }
        for (var e : l.getAllEntities()) {
            if (e instanceof Villager v && v.isAlive())
                for (var memory :
                        List.of(
                                MemoryModuleType.HOME,
                                MemoryModuleType.JOB_SITE,
                                MemoryModuleType.POTENTIAL_JOB_SITE,
                                MemoryModuleType.MEETING_POINT)) {
                    var pos = v.getBrain().getMemory(memory);
                    if (pos.isPresent()
                            && pos.get().dimension() == l.dimension()
                            && box.isInside(pos.get().pos())) return true;
                }
        }
        return !l.getEntitiesOfClass(
                        LivingEntity.class,
                        AABB.of(box),
                        e ->
                                e.isAlive()
                                        && !e.isSpectator()
                                        && !(e instanceof Mob m
                                                && ArchitectConstruction.isArchitect(m)))
                .isEmpty();
    }

    private static String replacement(
            ServerLevel l, CompoundTag root, String key, CompoundTag old, String ignoredJob) {
        String next = replacementKind(old);
        if (next.isEmpty() || next.equals(key) || old.getIntArray("Bounds").length != 6) return "";
        var newer = root.getCompound("Buildings").getCompound(next);
        if (newer.getIntArray("Bounds").length != 6
                || RelocationJobs.box(old, "Bounds").intersects(RelocationJobs.box(newer, "Bounds"))
                || !ProductionWorkplaces.intact(l, newer)
                || inUse(l, root, key, old, ignoredJob)) return "";
        return next;
    }

    /** Recheck usage/replacement before every destructive step, including after a reload. */
    static boolean canProceed(Mob architect, CompoundTag project) {
        var d = project.getCompound(Demolition.KEY);
        if (!d.getBoolean("Automatic")) return true;
        var root = ConstructionSites.root(architect);
        String key = project.getString("BuildingKey");
        var old = root.getCompound("Buildings").getCompound(key);
        String next =
                replacement(
                        (ServerLevel) architect.level(), root, key, old, project.getString("Id"));
        return !next.isEmpty()
                && next.equals(d.getString("Replacement"))
                && Arrays.equals(
                        root.getCompound("Buildings").getCompound(next).getIntArray("Bounds"),
                        d.getIntArray("ReplacementBounds"));
    }

    static void tick(Mob architect) {
        if (!(architect.level() instanceof ServerLevel l)
                || !ConstructionSites.hasWorkshop(architect)) return;
        var root = ConstructionSites.root(architect);
        long now = l.getGameTime();
        if (root.getLong("NextCondemnationCheck") > now) return;
        root.putLong("NextCondemnationCheck", now + 200);
        var buildings = root.getCompound("Buildings");
        for (String key : new TreeSet<>(buildings.getAllKeys())) {
            var old = buildings.getCompound(key);
            // Existing shared jobs already own this site; execution revalidates its safety.
            if (ConstructionSites.records(root).stream()
                    .anyMatch(
                            r ->
                                    Demolition.active(r.getCompound("Project"))
                                            && r.getCompound("Project")
                                                    .getString("BuildingKey")
                                                    .equals(key))) continue;
            String next = replacement(l, root, key, old, "");
            if (next.isEmpty()) {
                old.remove("Condemnation");
                continue;
            }
            var notice = old.getCompound("Condemnation");
            var bounds = buildings.getCompound(next).getIntArray("Bounds");
            if (!notice.getString("Replacement").equals(next)
                    || !Arrays.equals(bounds, notice.getIntArray("ReplacementBounds"))) {
                notice = new CompoundTag();
                notice.putLong("Since", now);
                notice.putString("Replacement", next);
                notice.putIntArray("ReplacementBounds", bounds);
                notice.putString("Reason", "Replaced by a completed village workplace");
                old.put("Condemnation", notice);
            }
            if (now - notice.getLong("Since") < GRACE || !Demolition.request(architect, key))
                continue;
            for (var r : ConstructionSites.records(root)) {
                var p = r.getCompound("Project");
                if (Demolition.active(p) && p.getString("BuildingKey").equals(key)) {
                    var d = p.getCompound(Demolition.KEY);
                    d.putBoolean("Automatic", true);
                    d.putString("Replacement", next);
                    d.putIntArray("ReplacementBounds", bounds);
                }
            }
            break;
        }
        VillageConstructionData.get(l).setDirty();
    }

    private VillagePlanner() {}
}
