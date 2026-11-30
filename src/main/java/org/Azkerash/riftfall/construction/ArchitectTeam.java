package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/** Two persistent seats per village project; an unloaded worker keeps their seat. */
final class ArchitectTeam {
    static boolean join(ServerLevel level, CompoundTag record, Mob npc) {
        ConstructionSites.shared(record, "ArchitectRoster").putBoolean(npc.getStringUUID(), true);
        if (!record.hasUUID("Architect")) record.putUUID("Architect", npc.getUUID());
        return true;
    }

    static boolean leader(Mob npc) {
        var r = ArchitectProjects.record(npc);
        return r.hasUUID("Architect") && r.getUUID("Architect").equals(npc.getUUID());
    }

    static boolean member(Mob npc) {
        var r = ArchitectProjects.record(npc);
        return leader(npc)
                || r.hasUUID("AssistantArchitect")
                        && r.getUUID("AssistantArchitect").equals(npc.getUUID());
    }

    static Mob other(Mob npc) {
        var r = ArchitectProjects.record(npc);
        String key = leader(npc) ? "AssistantArchitect" : "Architect";
        if (!r.hasUUID(key)) return null;
        var entity = ((ServerLevel) npc.level()).getEntity(r.getUUID(key));
        return entity instanceof Mob m && m.isAlive() && ArchitectConstruction.isArchitect(m)
                ? m
                : null;
    }

    static void death(Mob npc) {
        var r = ArchitectProjects.record(npc);
        if (leader(npc)) {
            if (r.hasUUID("AssistantArchitect"))
                r.putUUID("Architect", r.getUUID("AssistantArchitect"));
            else r.remove("Architect");
            r.remove("AssistantArchitect");
        } else if (r.hasUUID("AssistantArchitect")
                && r.getUUID("AssistantArchitect").equals(npc.getUUID()))
            r.remove("AssistantArchitect");
        ConstructionSites.died(npc);
        ArchitectProjects.dirty(npc);
    }

    static void completed(Mob npc, CompoundTag project) {
        int budget = Math.min(60, 10 + Math.max(0, project.getInt("WorkPlaced")) / 30);
        var work = project.getCompound("CrewWork");
        int total = work.getAllKeys().stream().mapToInt(work::getInt).sum();
        if (total == 0) {
            NpcAccounts.completionShare(npc, budget);
            return;
        }
        for (String id : work.getAllKeys()) {
            var entity = ((ServerLevel) npc.level()).getEntity(java.util.UUID.fromString(id));
            if (entity instanceof Mob worker && worker.isAlive())
                NpcAccounts.completionShare(worker, budget * work.getInt(id) / total);
        }
    }

    private ArchitectTeam() {}
}
