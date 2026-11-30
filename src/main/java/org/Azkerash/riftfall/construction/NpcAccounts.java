package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;

/**
 * Transfers from a finite village reserve; calendar changes never mint wages or catch-up jackpots.
 */
public final class NpcAccounts {
    public static long balance(Mob npc) {
        var tag = npc.getPersistentData();
        if (!tag.getBoolean("MerchantPurseInitialized")) {
            tag.putBoolean("MerchantPurseInitialized", true);
            tag.putLong("MerchantCoins", ArchitectConstruction.isArchitect(npc) ? 60 : 400);
        }
        return Math.max(0, tag.getLong("MerchantCoins"));
    }

    public static void balance(Mob npc, long value) {
        npc.getPersistentData().putBoolean("MerchantPurseInitialized", true);
        npc.getPersistentData().putLong("MerchantCoins", Math.max(0, value));
    }

    static CompoundTag town(Mob npc) {
        if (!(npc.level() instanceof ServerLevel level)) {
            return null;
        }
        if (npc.getPersistentData().contains("BuilderVillage")) {
            return VillageConstructionData.get(level)
                    .village(npc.getPersistentData().getLong("BuilderVillage"));
        }
        if (npc.getPersistentData().contains("WorkerVillage"))
            return VillageConstructionData.get(level)
                    .village(npc.getPersistentData().getLong("WorkerVillage"));
        var start = ArchitectProjects.start(level, ArchitectConstruction.home(npc));
        return start.isValid()
                ? VillageConstructionData.get(level).village(start.getChunkPos().toLong())
                : null;
    }

    private static long reserve(CompoundTag town) {
        if (!town.getBoolean("ReserveInitialized")) {
            town.putBoolean("ReserveInitialized", true);
            town.putLong("Reserve", 2500);
        }
        return Math.max(0, town.getLong("Reserve"));
    }

    public static long reserve(Mob npc) {
        var town = town(npc);
        if (town == null) {
            return 0;
        }
        long value = reserve(town);
        VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
        return value;
    }

    private static long pay(Mob npc, long amount) {
        var town = town(npc);
        if (town == null) {
            return 0;
        }
        long paid = Math.min(Math.max(0, amount), reserve(town));
        paid = Math.min(paid, Long.MAX_VALUE - balance(npc));
        town.putLong("Reserve", reserve(town) - paid);
        balance(npc, balance(npc) + paid);
        org.Azkerash.riftfall.association.CivicParticles.paid(npc, paid);
        VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
        return paid;
    }

    public static long levy(Mob npc, long income) {
        var town = town(npc);
        if (town == null || income <= 0) {
            return 0;
        }
        long tax = Math.min(income, income / 50);
        tax = Math.min(tax, Long.MAX_VALUE - reserve(town));
        town.putLong("Reserve", reserve(town) + tax);
        VillageConstructionData.get((ServerLevel) npc.level()).setDirty();
        return tax;
    }

    public static void contribution(Mob npc, long amount) {
        worked(npc);
        long paid = pay(npc, amount);
        if (paid < amount)
            npc.getPersistentData()
                    .putLong(
                            "AssociationWorkOwed",
                            Math.min(
                                            Long.MAX_VALUE - amount,
                                            npc.getPersistentData().getLong("AssociationWorkOwed"))
                                    + amount
                                    - paid);
    }

    public static void worked(Mob npc) {
        npc.getPersistentData().putLong("AssociationWorkDay", npc.level().getGameTime() / 24000);
    }

    public static void completed(Mob npc, int placed) {
        worked(npc);
        pay(npc, Math.min(60, 10 + Math.max(0, placed) / 30));
    }

    static void completionShare(Mob npc, int amount) {
        worked(npc);
        pay(npc, amount);
    }

    public static void tick(Mob npc) {
        if (npc.level().isClientSide || npc.tickCount % 200 != 0) {
            return;
        }
        var tag = npc.getPersistentData();
        long owed = tag.getLong("AssociationWorkOwed");
        if (owed > 0) tag.putLong("AssociationWorkOwed", owed - pay(npc, owed));
        long day = npc.level().getGameTime() / 24000;
        if (npc instanceof Villager villager
                && villager.getBrain()
                                .getMemory(MemoryModuleType.LAST_WORKED_AT_POI)
                                .orElse(-24000L)
                        >= npc.level().getGameTime() - 1200) {
            worked(npc);
        }
        if (!tag.contains("AssociationSalaryDay")) {
            tag.putLong("AssociationSalaryDay", day);
            return;
        }
        if (day > tag.getLong("AssociationSalaryDay")) {
            if (tag.contains("AssociationWorkDay")
                    && tag.getLong("AssociationWorkDay") >= day - 1) {
                pay(npc, 2);
            }
            tag.putLong("AssociationSalaryDay", day);
        }
    }

    private NpcAccounts() {}
}
