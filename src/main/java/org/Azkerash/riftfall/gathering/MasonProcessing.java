package org.Azkerash.riftfall.gathering;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.compat.settlement.MasonsQuarry;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

/** Assistant-operated processing: nothing runs without an operator at the actual sieve. */
final class MasonProcessing {
    static boolean needsSand(ServerLevel level, Container stock, long village) {
        int sand = FluidCollectionGoal.count(stock, Items.SAND);
        // A small working reserve supports glass even before an architect orders it.
        return sand
                < Math.max(
                        64,
                        Math.min(256, Masonry.demands(level, village).getOrDefault(Items.SAND, 0)));
    }

    static java.util.List<ItemStack> output(int ironRoll, int goldRoll, int redstoneRoll) {
        var out = new java.util.ArrayList<ItemStack>();
        out.add(new ItemStack(Items.SAND));
        if (ironRoll < 20) out.add(new ItemStack(Items.IRON_NUGGET));
        if (goldRoll < 5) out.add(new ItemStack(Items.GOLD_NUGGET));
        if (redstoneRoll < 2) out.add(new ItemStack(Items.REDSTONE));
        return out;
    }

    static boolean sift(WorkerCargo cargo, net.minecraft.util.RandomSource random) {
        if (!cargo.getItem(1).is(Items.GRAVEL)) return false;
        // Reserve the worst case before rolling, so a full pack never rerolls a reward.
        var worst = InventoryTransactions.copy(cargo, 9);
        worst.get(1).shrink(1);
        for (var i :
                java.util.List.of(Items.SAND, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.REDSTONE))
            if (!InventoryTransactions.add(worst, new ItemStack(i), 2)) return false;
        var pack = InventoryTransactions.copy(cargo, 9);
        pack.get(1).shrink(1);
        for (var stack : output(random.nextInt(1000), random.nextInt(1000), random.nextInt(1000)))
            if (!InventoryTransactions.add(pack, stack, 2))
                throw new IllegalStateException("Sieve capacity changed");
        InventoryTransactions.commit(cargo, pack);
        return true;
    }

    static void tick(
            VillageResident npc,
            VillageResident master,
            org.Azkerash.riftfall.economy.StockChest stock,
            WorkerCargo cargo,
            CompoundTag building) {
        var data = npc.getPersistentData();
        var level = (ServerLevel) npc.level();
        if (!cargo.getItem(1).is(Items.GRAVEL)) {
            if (WorkerLogistics.carrying(cargo)) {
                if (WorkerLogistics.unload(npc, cargo, stock, stock.getBlockPos())) {
                    int work = data.getInt("SieveWork");
                    if (work >= 16) {
                        org.Azkerash.riftfall.construction.NpcAccounts.contribution(npc, work / 16);
                        data.putInt("SieveWork", work % 16);
                    }
                }
                return;
            }
            if (!needsSand(level, stock, data.getLong("WorkerVillage"))) return;
            if (!WorkerLogistics.approach(npc, stock.getBlockPos(), 3)) return;
            for (int i = 0; i < stock.getContainerSize(); i++)
                if (stock.getItem(i).is(Items.GRAVEL)) {
                    int take = Math.min(16, stock.getItem(i).getCount());
                    cargo.setItem(1, stock.removeItem(i, take));
                    cargo.setChanged();
                    stock.setChanged();
                    data.putInt("SieveProgress", 0);
                    return;
                }
            data.putString("GatherStatus", "gravel");
            return;
        }
        var sieve = QuarryGenerator.at(building, MasonsQuarry.SIEVE);
        if (!level.getBlockState(sieve).is(GatheringContent.SIEVE.get())) {
            WorkerLogistics.pause(npc, "workplace");
            return;
        }
        if (!WorkerLogistics.approach(npc, sieve, 2.5)) return;
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        data.putString("GatherStatus", "sieving");
        int progress = data.getInt("SieveProgress") + 10;
        data.putInt("SieveProgress", progress);
        if (progress < 60) return;
        if (!sift(cargo, npc.getRandom())) {
            WorkerLogistics.pause(npc, "cargo_full");
            return;
        }
        data.putInt("SieveProgress", 0);
        data.putInt("SieveWork", data.getInt("SieveWork") + 1);
        org.Azkerash.riftfall.construction.NpcAccounts.worked(npc);
        level.sendParticles(
                ParticleTypes.DUST_PLUME,
                sieve.getX() + .5,
                sieve.getY() + .9,
                sieve.getZ() + .5,
                2,
                .15,
                .05,
                .15,
                0);
    }

    private MasonProcessing() {}
}
