package org.Azkerash.riftfall.construction;

import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;

/** Validate uncommitted jobs even while our construction goal owns the villager brain. */
public final class ArchitectWorkstations {
    public static void tick(Villager resident) {
        if (!(resident.level() instanceof ServerLevel level)
                || resident.tickCount % 20 != 0
                || resident.getVillagerData().getProfession() != ConstructionContent.ARCHITECT.get()
                || resident.getVillagerXp() > 0) {
            return;
        }
        if (WorkstationMoves.holdProfession(resident)) {
            return;
        }
        if (locked(resident)) {
            resident.setVillagerXp(Math.max(1, resident.getVillagerXp()));
            return;
        }
        var brain = resident.getBrain();
        var job = brain.getMemory(MemoryModuleType.JOB_SITE);
        if (job.isPresent()) {
            var site = job.get();
            var jobLevel = level.getServer().getLevel(site.dimension());
            // An unloaded worksite is not a broken worksite.
            if (jobLevel == null || !jobLevel.hasChunkAt(site.pos())) {
                return;
            }
            if (jobLevel.getBlockState(site.pos()).is(ConstructionContent.TABLE.get())) {
                return;
            }
            if (jobLevel.getPoiManager()
                    .existsAtPosition(ConstructionContent.SITE_KEY, site.pos())) {
                jobLevel.getPoiManager().release(site.pos());
            }
            brain.eraseMemory(MemoryModuleType.JOB_SITE);
        }
        var replacement =
                level.getPoiManager()
                        .take(
                                holder -> holder.is(ConstructionContent.SITE_KEY),
                                (holder, pos) -> {
                                    if (!level.hasChunkAt(pos)
                                            || !level.getBlockState(pos)
                                                    .is(ConstructionContent.TABLE.get())) {
                                        return false;
                                    }
                                    var path = resident.getNavigation().createPath(pos, 1);
                                    return path != null && path.canReach();
                                },
                                resident.blockPosition(),
                                48);
        if (replacement.isPresent()) {
            brain.setMemory(
                    MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), replacement.get()));
        } else {
            brain.eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            resident.setVillagerData(
                    resident.getVillagerData().setProfession(VillagerProfession.NONE));
            resident.refreshBrain(level);
        }
    }

    public static boolean locked(Villager resident) {
        if (resident.getVillagerXp() > 0) {
            return true;
        }
        if (resident.getVillagerData().getProfession() == ConstructionContent.ARCHITECT.get()
                && resident.getPersistentData().contains("BuilderVillage")) {
            var record = ArchitectProjects.record(resident);
            return record.contains("Project")
                    && (record.contains("Quest")
                            || record.getCompound("Project").getBoolean("Approved"));
        }
        return false;
    }

    private ArchitectWorkstations() {}
}
