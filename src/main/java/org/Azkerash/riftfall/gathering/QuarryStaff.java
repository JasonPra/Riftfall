package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.construction.*;

import java.util.*;

/** Temporary employment never consumes a permanent POI or locks a citizen's profession. */
public final class QuarryStaff {
    static final String EMPLOYER = "QuarryEmployer", RETURN = "QuarryReturn", DEPOT = "QuarryDepot";

    public static boolean employed(VillageResident npc) {
        return npc.getPersistentData().hasUUID(EMPLOYER);
    }

    public static boolean sieving(VillageResident npc) {
        return employed(npc) && npc.getPersistentData().getBoolean("QuarrySieve");
    }

    static int desired(int stone, boolean miner, boolean demand, int current) {
        if (!miner) return demand && stone < 96 ? 2 : 1;
        if (stone >= 256 || !demand) return 0;
        return stone < 96 ? 2 : Math.min(2, current);
    }

    static boolean vacancy(VillageResident npc) {
        var level = (ServerLevel) npc.level();
        return level.getPoiManager()
                .findClosest(
                        h ->
                                BuiltInRegistries.VILLAGER_PROFESSION.stream()
                                        .anyMatch(
                                                p ->
                                                        p != VillagerProfession.NONE
                                                                && p != VillagerProfession.NITWIT
                                                                && p.acquirableJobSite().test(h)),
                        npc.blockPosition(),
                        48,
                        PoiManager.Occupancy.HAS_SPACE)
                .isPresent();
    }

    static int stone(ServerLevel level, long village) {
        int count = 0;
        var buildings =
                VillageConstructionData.get(level).village(village).getCompound("Buildings");
        for (var key : buildings.getAllKeys()) {
            var b = buildings.getCompound(key);
            var kind = b.getString("Kind");
            if (!Set.of("miners_lodge", "masons_quarry", "builders_hut").contains(kind)) continue;
            var p =
                    ArchitectProjects.worldPosition(
                            b, new BlockPos(9, 1, kind.equals("builders_hut") ? 4 : 3));
            if (level.hasChunkAt(p)
                    && level.getBlockEntity(p)
                            instanceof org.Azkerash.riftfall.economy.StockChest stock)
                for (int i = 0; i < stock.getContainerSize(); i++) {
                    var s = stock.getItem(i);
                    if (s.is(Items.COBBLESTONE)
                            || s.is(Items.STONE)
                            || s.is(Items.COBBLED_DEEPSLATE)) count += s.getCount();
                }
        }
        return count;
    }

    static void tick(VillageResident master, org.Azkerash.riftfall.economy.StockChest stock) {
        if (master.tickCount % 100 != 0) return;
        var level = (ServerLevel) master.level();
        long village = master.getPersistentData().getLong("WorkerVillage");
        var crew = new ArrayList<VillageResident>();
        var candidates = new ArrayList<VillageResident>();
        boolean miner = false;
        for (var e : level.getAllEntities())
            if (e instanceof VillageResident n && n.isAlive()) {
                if (MiningGoal.profession(n)
                        && n.getPersistentData().contains("WorkerVillage")
                        && n.getPersistentData().getLong("WorkerVillage") == village) miner = true;
                if (employed(n) && n.getPersistentData().getUUID(EMPLOYER).equals(master.getUUID()))
                    crew.add(n);
                else if (!employed(n)
                        && !n.isNoAi()
                        && !n.isBaby()
                        && n.getVillagerData().getProfession() == VillagerProfession.NONE
                        && n.distanceToSqr(master) < 80 * 80
                        && n.getPersistentData().getLong("QuarryCooldown") < level.getGameTime())
                    candidates.add(n);
            }
        var sievers = new ArrayList<VillageResident>();
        crew.removeIf(
                n -> {
                    if (sieving(n)) {
                        sievers.add(n);
                        return true;
                    }
                    return false;
                });
        int target =
                desired(
                        stone(level, village),
                        miner,
                        !Masonry.demands(level, village).isEmpty(),
                        crew.size());
        crew.sort(java.util.Comparator.comparing(VillageResident::getUUID));
        int active = 0;
        for (var n : crew) {
            if (active >= target
                    || n.getVillagerData().getProfession() != VillagerProfession.NONE
                    || vacancy(n)
                    || n.getBrain()
                            .hasMemoryValue(
                                    net.minecraft.world.entity.ai.memory.MemoryModuleType
                                            .POTENTIAL_JOB_SITE))
                n.getPersistentData().putBoolean(RETURN, true);
            else if (!n.getPersistentData().getBoolean(RETURN)) active++;
        }
        candidates.sort(java.util.Comparator.comparingDouble(n -> n.distanceToSqr(master)));
        for (var n : candidates) {
            if (active >= target) break;
            if (vacancy(n)
                    || n.getBrain()
                            .hasMemoryValue(
                                    net.minecraft.world.entity.ai.memory.MemoryModuleType
                                            .POTENTIAL_JOB_SITE)) continue;
            n.getPersistentData().putUUID(EMPLOYER, master.getUUID());
            n.getPersistentData().putLong(DEPOT, stock.getBlockPos().asLong());
            n.getPersistentData().putLong("WorkerVillage", village);
            active++;
        }
        boolean needsSieve =
                MasonProcessing.needsSand(level, stock, village)
                        && (FluidCollectionGoal.count(stock, Items.GRAVEL) > 0
                                || FluidCollectionGoal.count(stock, Items.COBBLESTONE) > 0
                                || sievers.stream()
                                        .anyMatch(
                                                n ->
                                                        FluidCollectionGoal.count(
                                                                        new WorkerCargo(n),
                                                                        Items.GRAVEL)
                                                                > 0));
        int sieveActive = 0;
        for (var n : sievers) {
            if (!needsSieve
                    || sieveActive >= 1
                    || n.getVillagerData().getProfession() != VillagerProfession.NONE
                    || vacancy(n)
                    || n.getBrain()
                            .hasMemoryValue(
                                    net.minecraft.world.entity.ai.memory.MemoryModuleType
                                            .POTENTIAL_JOB_SITE))
                n.getPersistentData().putBoolean(RETURN, true);
            else if (!n.getPersistentData().getBoolean(RETURN)) sieveActive++;
        }
        if (needsSieve && sieveActive == 0)
            for (var n : candidates) {
                if (employed(n)
                        || vacancy(n)
                        || n.getBrain()
                                .hasMemoryValue(
                                        net.minecraft.world.entity.ai.memory.MemoryModuleType
                                                .POTENTIAL_JOB_SITE)) continue;
                n.getPersistentData().putUUID(EMPLOYER, master.getUUID());
                n.getPersistentData().putLong(DEPOT, stock.getBlockPos().asLong());
                n.getPersistentData().putLong("WorkerVillage", village);
                n.getPersistentData().putBoolean("QuarrySieve", true);
                break;
            }
    }

    private QuarryStaff() {}
}
